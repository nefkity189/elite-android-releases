package com.elite.sch.app.service

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.elite.sch.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class HeartSensorState(val status: String = "Desconectado", val devices: List<Pair<String, String>> = emptyList(), val bpm: Int? = null, val measuredAt: Long = 0, val canDisconnect: Boolean = false, val showHryFineHelp: Boolean = false, val compatible: Set<String> = emptySet())

internal fun parseHeartRate(value: ByteArray): Int? {
    if (value.size < 2) return null
    val flags = value[0].toInt() and 0xff
    if (flags and 0x06 == 0x04) return null
    val bpm = if (flags and 1 == 0) value[1].toInt() and 0xff else if (value.size >= 3) (value[1].toInt() and 0xff) or ((value[2].toInt() and 0xff) shl 8) else return null
    return bpm.takeIf { it in 30..250 }
}

object HeartRateSensor {
    private val serviceId = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    private val measurementId = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    private val cccdId = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    private val mutable = MutableStateFlow(HeartSensorState())
    val state = mutable.asStateFlow()
    private val handler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var scanner: BluetoothLeScanner? = null
    private var scanning = false
    private var generation = 0
    private val reconnectPolicy = HeartReconnectPolicy()
    private var scanTimeout: Runnable? = null
    private var reconnectTimer: Runnable? = null
    private val hryFine = HryFineProtocol()
    private var hryFineMode = false
    private val fitPro = FitProProtocol()
    private var fitProMode = false
    private var measurementTimer: Runnable? = null
    private var hryFineHelpTimer: Runnable? = null
    private val writeQueue = java.util.ArrayDeque<ByteArray>()
    private var writing = false

    private fun allowed(context: Context, permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    fun hasPermissions(context: Context): Boolean = if (Build.VERSION.SDK_INT >= 31) allowed(context, Manifest.permission.BLUETOOTH_SCAN) && allowed(context, Manifest.permission.BLUETOOTH_CONNECT) else allowed(context, Manifest.permission.ACCESS_FINE_LOCATION)

    @SuppressLint("MissingPermission")
    @Synchronized fun scan(context: Context) {
        if (!hasPermissions(context)) { mutable.value = HeartSensorState(status = "Permita o acesso ao Bluetooth."); return }
        stopScan()
        if (Build.VERSION.SDK_INT <= 30 && !androidx.core.location.LocationManagerCompat.isLocationEnabled(context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager)) {
            mutable.value = mutable.value.copy(status = "Ligue a localização do celular para procurar pulseiras.")
            return
        }
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        if (adapter?.isEnabled != true) { mutable.value = HeartSensorState(status = "Ative o Bluetooth."); return }
        scanner = adapter.bluetoothLeScanner
        if (scanner == null) { mutable.value = HeartSensorState(status = "Bluetooth indisponível neste aparelho."); return }
        mutable.value = mutable.value.copy(status = "Procurando sensores...", devices = emptyList(), compatible = emptySet())
        try {
            scanning = true
            scanner?.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCallback)
            scanTimeout = Runnable { synchronized(HeartRateSensor) { stopScan(); if (mutable.value.status == "Procurando sensores...") mutable.value = mutable.value.copy(status = "Busca concluída. Selecione uma pulseira.") } }.also { handler.postDelayed(it, 15000) }
        } catch (_: SecurityException) { scanning = false; mutable.value = mutable.value.copy(status = "Permissão Bluetooth não concedida.") }
    }
    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission") override fun onScanResult(callbackType: Int, result: ScanResult): Unit = synchronized(HeartRateSensor) {
            if (!scanning) return
            val device = result.device ?: return
            val name = try { result.scanRecord?.deviceName ?: device.name ?: "Sensor de batimentos" } catch (_: SecurityException) { "Sensor de batimentos" }
            val services = result.scanRecord?.serviceUuids.orEmpty().map { it.uuid }
                val hasStandardService = serviceId in services
                val hasHryFineService = UUID.fromString(HryFineProtocol.SERVICE) in services
                val hasFitProService = UUID.fromString(FitProProtocol.SERVICE) in services
                val nameLower = name.lowercase()
                val nameMatchesTF2 = nameLower.contains("tf2") || nameLower.contains("fit") || nameLower.contains("band") || nameLower.contains("smart") || nameLower.contains("watch")

                // Aceita qualquer dispositivo com serviço compatível OU nome relevante OU RSSI forte (-80dBm)
                if (!hasStandardService && !hasHryFineService && !hasFitProService && !nameMatchesTF2 && result.rssi < -85) return

                if (BuildConfig.DEBUG) {
                                    Log.d("HryFine", "Scan: name=$name, address=${device.address}, services=$services, hasStandard=$hasStandardService, hasHryFine=$hasHryFineService, nameMatchesTF2=$nameMatchesTF2")
                }
            
            val item = device.address to name
            val isCompatible = hasStandardService || hasHryFineService || hasFitProService || name.replace(" ", "").replace("-", "").startsWith("TF2", ignoreCase = true)
            mutable.value = mutable.value.copy(
                devices = (mutable.value.devices + item).distinctBy { it.first },
                compatible = if (isCompatible) mutable.value.compatible + device.address else mutable.value.compatible
            )
        }
        override fun onScanFailed(errorCode: Int): Unit = synchronized(HeartRateSensor) { stopScan(); mutable.value = mutable.value.copy(status = "Não foi possível procurar sensores ($errorCode).") }
    }
    @Synchronized @SuppressLint("MissingPermission") private fun stopScan() {
        scanTimeout?.let { handler.removeCallbacks(it) }; scanTimeout = null
        if (scanning) try { scanner?.stopScan(scanCallback) } catch (_: SecurityException) {}
        scanning = false
    }

    @SuppressLint("MissingPermission")
    @Synchronized fun connect(context: Context, address: String, retry: Boolean = false) {
        if (!BluetoothAdapter.checkBluetoothAddress(address)) { mutable.value = mutable.value.copy(status = "Pulseira inválida. Procure novamente."); return }
        reconnectTimer?.let { handler.removeCallbacks(it) }; reconnectTimer = null
        if (!retry) reconnectPolicy.reset()
        initialize(context)
        if (!hasPermissions(context)) { mutable.value = mutable.value.copy(status = "Permita o acesso ao Bluetooth."); return }
        stopScan()
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        if (adapter?.isEnabled != true) { mutable.value = mutable.value.copy(status = "Ative o Bluetooth."); return }
        generation++
        resetHryFine()
        try {
            gatt?.close()
            gatt = null
            mutable.value = mutable.value.copy(status = "Conectando...", canDisconnect = true, bpm = null, measuredAt = 0)
            gatt = adapter.getRemoteDevice(address).connectGatt(context.applicationContext, false, callback, BluetoothDevice.TRANSPORT_LE)
            context.getSharedPreferences("health_settings", Context.MODE_PRIVATE).edit().putString("sensorAddress", address).apply()
        } catch (_: Exception) { mutable.value = mutable.value.copy(status = "Não foi possível conectar.") }
    }
    @Synchronized @SuppressLint("MissingPermission") fun disconnect(context: Context, forget: Boolean = true) {
        generation++
        resetHryFine()
        reconnectTimer?.let { handler.removeCallbacks(it) }; reconnectTimer = null
        reconnectPolicy.reset()
        if (forget) context.getSharedPreferences("health_settings", Context.MODE_PRIVATE).edit().remove("sensorAddress").apply()
        stopScan()
        try { gatt?.disconnect(); gatt?.close() } catch (_: SecurityException) {}
        gatt = null
        mutable.value = HeartSensorState()
    }
    @Synchronized fun reconnect(context: Context, retry: Boolean = false) {
        if (gatt == null) context.getSharedPreferences("health_settings", Context.MODE_PRIVATE).getString("sensorAddress", null)?.let { connect(context, it, retry) }
    }
    private val callback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission") override fun onConnectionStateChange(connection: BluetoothGatt, status: Int, newState: Int): Unit = synchronized(HeartRateSensor) {
            if (connection !== gatt) { try { connection.close() } catch (_: SecurityException) {}; return }
            try {
                if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                    mutable.value = mutable.value.copy(status = "Conectado. Preparando sensor...")
                    if (!connection.discoverServices()) mutable.value = mutable.value.copy(status = "Falha ao preparar sensor.")
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                    resetHryFine()
                    mutable.value = mutable.value.copy(status = "Sensor desconectado. Tentando reconectar...", bpm = null, measuredAt = 0)
                    connection.close(); gatt = null
                    val delay = reconnectPolicy.nextDelay()
                    if (delay != null) {
                        val expected = generation
                        reconnectTimer?.let { handler.removeCallbacks(it) }
                        reconnectTimer = Runnable { synchronized(HeartRateSensor) { if (expected == generation && gatt == null) appContext?.let { reconnect(it, retry = true) } } }.also { handler.postDelayed(it, delay) }
                    } else mutable.value = mutable.value.copy(status = "Reconexão encerrada. Procure a pulseira novamente.")
                }
            } catch (_: SecurityException) { mutable.value = mutable.value.copy(status = "Permissão Bluetooth não concedida.", bpm = null) }
        }
        @SuppressLint("MissingPermission") override fun onServicesDiscovered(connection: BluetoothGatt, status: Int): Unit = synchronized(HeartRateSensor) {
            if (connection !== gatt) return
            val standard = connection.getService(serviceId)?.getCharacteristic(measurementId)
            val proprietary = connection.getService(UUID.fromString(HryFineProtocol.SERVICE))
            val fitProService = connection.getService(UUID.fromString(FitProProtocol.SERVICE))
            val writeChar = proprietary?.getCharacteristic(UUID.fromString(HryFineProtocol.WRITE))
            val notifyChar = proprietary?.getCharacteristic(UUID.fromString(HryFineProtocol.NOTIFY))
            val fitProWriteChar = fitProService?.getCharacteristic(UUID.fromString(FitProProtocol.WRITE))
            val fitProNotifyChar = fitProService?.getCharacteristic(UUID.fromString(FitProProtocol.NOTIFY))
            
            hryFineMode = standard == null && writeChar != null
            fitProMode = standard == null && fitProWriteChar != null

            val characteristic = standard ?: if (hryFineMode) notifyChar else if (fitProMode) fitProNotifyChar else null
            val descriptor = characteristic?.getDescriptor(cccdId)

                    if (BuildConfig.DEBUG) {
                        val services = connection.services?.map { it.uuid.toString() } ?: emptyList()
                        val chars = proprietary?.characteristics?.map { it.uuid.toString() } ?: emptyList()
                        Log.d("HryFine", "Services discovered: $services")
                        Log.d("HryFine", "HryFine characteristics: $chars")
                        Log.d("HryFine", "hryFineMode=$hryFineMode, standard=$standard, writeChar=$writeChar, notifyChar=$notifyChar")
                    }
            
            if (status != BluetoothGatt.GATT_SUCCESS || characteristic == null || descriptor == null) { mutable.value = mutable.value.copy(status = "Sensor sem serviço de batimentos compatível."); return }
            try {
                if (!connection.setCharacteristicNotification(characteristic, true)) { mutable.value = mutable.value.copy(status = "Não foi possível receber batimentos."); return }
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                val started = connection.writeDescriptor(descriptor)
                if (!started) mutable.value = mutable.value.copy(status = "Não foi possível ativar batimentos.")
            } catch (_: SecurityException) { mutable.value = mutable.value.copy(status = "Permissão Bluetooth não concedida.") }
        }
        override fun onDescriptorWrite(connection: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int): Unit = synchronized(HeartRateSensor) {
            if (connection === gatt && descriptor.uuid == cccdId) {
                if (status == BluetoothGatt.GATT_SUCCESS) reconnectPolicy.reset()
                mutable.value = mutable.value.copy(status = if (status == BluetoothGatt.GATT_SUCCESS) "Conectado. Aguardando batimentos..." else "Não foi possível ativar batimentos.")
                if (status == BluetoothGatt.GATT_SUCCESS && hryFineMode) {
                            mutable.value = mutable.value.copy(status = "HryFine conectado. Solicitando medição no relógio...", showHryFineHelp = false)
                    queueHryFine(HryFineProtocol.startMeasurement())
                            hryFineHelpTimer?.let { handler.removeCallbacks(it) }
                            val expected = generation
                            hryFineHelpTimer = Runnable { synchronized(HeartRateSensor) {
                                if (expected == generation && hryFineMode && gatt != null && mutable.value.bpm == null) {
                                    mutable.value = mutable.value.copy(status = "Abra a medição de batimento no relógio", showHryFineHelp = true)
                                }
                            } }.also { handler.postDelayed(it, 60_000) }
                } else if (status == BluetoothGatt.GATT_SUCCESS && fitProMode) {
                    mutable.value = mutable.value.copy(status = "FitPro conectado. Sincronizando relógio...", showHryFineHelp = false)
                    // Envia comando de sincronização de tempo / ativar HR (CD 00 10 12 01 11 ...)
                    val syncBytes = byteArrayOf(0xCD.toByte(), 0x00, 0x10, 0x12, 0x01, 0x11, 0x00, 0x0B, 0x01, 0x00, 0xE8.toByte(), 0xAE.toByte(), 0xB8.toByte(), 0xE6.toByte(), 0x9C.toByte(), 0x9D.toByte(), 0xE4.toByte(), 0xBC.toByte(), 0x9F.toByte())
                    queueFitPro(syncBytes)
                } else if (status == BluetoothGatt.GATT_SUCCESS && !hryFineMode && !fitProMode) {
                            // Standard HR service (0x180D) - show help after 60s if no BPM received
                            hryFineHelpTimer?.let { handler.removeCallbacks(it) }
                            val expected = generation
                            hryFineHelpTimer = Runnable { synchronized(HeartRateSensor) {
                                if (expected == generation && !hryFineMode && gatt != null && mutable.value.bpm == null) {
                                    mutable.value = mutable.value.copy(status = "Ative a transmissão de batimento no relógio", showHryFineHelp = true)
                                }
                            } }.also { handler.postDelayed(it, 60_000) }
                }
            }
        }
        override fun onCharacteristicWrite(connection: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int): Unit = synchronized(HeartRateSensor) {
            if (connection === gatt && hryFineMode && characteristic.uuid == UUID.fromString(HryFineProtocol.WRITE)) {
                writing = false
                        if (BuildConfig.DEBUG) {
                            Log.d("HryFine", "Write result: status=$status (${if (status == BluetoothGatt.GATT_SUCCESS) "SUCCESS" else "FAIL"})")
                        }
                if (status == BluetoothGatt.GATT_SUCCESS) sendNextHryFine()
                else { writeQueue.clear(); mutable.value = mutable.value.copy(status = "HryFine: não foi possível solicitar a medição. Inicie pelo relógio.") }
            }
        }
        @Deprecated("Deprecated in Android 13") override fun onCharacteristicChanged(connection: BluetoothGatt, characteristic: BluetoothGattCharacteristic): Unit = synchronized(HeartRateSensor) { if (connection === gatt) { @Suppress("DEPRECATION") receive(characteristic.uuid, characteristic.value ?: return) } }
        override fun onCharacteristicChanged(connection: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray): Unit = synchronized(HeartRateSensor) { if (connection === gatt) receive(characteristic.uuid, value) }
    }
    private var appContext: Context? = null
    @Synchronized fun initialize(context: Context) { appContext = context.applicationContext }
    @Synchronized private fun receive(uuid: UUID, value: ByteArray) {
        if (hryFineMode && uuid == UUID.fromString(HryFineProtocol.NOTIFY)) {
            val now = System.currentTimeMillis()
            if (BuildConfig.DEBUG) {
                val hex = value.joinToString(" ") { String.format("%02X", it) }
                Log.d("HryFine", "Frame received: len=${value.size}, hex=$hex, now=$now")
            }
            for (frame in hryFine.accept(value)) {
                if (BuildConfig.DEBUG) {
                    val fhex = frame.joinToString(" ") { String.format("%02X", it) }
                    Log.d("HryFine", "Parsed frame: len=${frame.size}, hex=$fhex")
                }
                if (frame[0] != 0xdf.toByte()) continue
                queueHryFine(HryFineProtocol.acknowledge(frame))
                val bpm = hryFine.heartRate(frame) ?: continue
                reconnectPolicy.reset()
                mutable.value = mutable.value.copy(status = "Conectado", bpm = bpm, measuredAt = SystemClock.elapsedRealtime(), showHryFineHelp = false)
                measurementTimer?.let { handler.removeCallbacks(it) }
                val expected = generation
                measurementTimer = Runnable { synchronized(HeartRateSensor) {
                    if (expected == generation && hryFineMode && gatt != null) {
                        repeat(6) { queueHryFine(HryFineProtocol.startMeasurementFast()) }
                    }
                } }.also { handler.postDelayed(it, 5_000) }
            }
            return
        }
        if (fitProMode && uuid == UUID.fromString(FitProProtocol.NOTIFY)) {
            val now = System.currentTimeMillis()
            if (BuildConfig.DEBUG) {
                val hex = value.joinToString(" ") { String.format("%02X", it) }
                Log.d("FitPro", "Frame received: len=${value.size}, hex=$hex, now=$now")
            }
            for (frame in fitPro.accept(value)) {
                if (BuildConfig.DEBUG) {
                    val fhex = frame.joinToString(" ") { String.format("%02X", it) }
                    Log.d("FitPro", "Parsed frame: len=${frame.size}, hex=$fhex")
                }
                val bpm = fitPro.heartRate(frame)
                if (BuildConfig.DEBUG) {
                    Log.d("FitPro", "Parsed BPM: $bpm")
                }
                if (bpm == null) continue
                reconnectPolicy.reset()
                mutable.value = mutable.value.copy(status = "Conectado", bpm = bpm, measuredAt = SystemClock.elapsedRealtime(), showHryFineHelp = false)
                
                // Força medição a cada 5s, semelhante ao HryFine
                measurementTimer?.let { handler.removeCallbacks(it) }
                val expected = generation
                measurementTimer = Runnable { synchronized(HeartRateSensor) {
                    if (expected == generation && fitProMode && gatt != null) {
                        // Envia comando para forçar atualização (usando a mesma sync bytes do init)
                        val syncBytes = byteArrayOf(0xCD.toByte(), 0x00, 0x10, 0x12, 0x01, 0x11, 0x00, 0x0B, 0x01, 0x00, 0xE8.toByte(), 0xAE.toByte(), 0xB8.toByte(), 0xE6.toByte(), 0x9C.toByte(), 0x9D.toByte(), 0xE4.toByte(), 0xBC.toByte(), 0x9F.toByte())
                        queueFitPro(syncBytes)
                    }
                } }.also { handler.postDelayed(it, 5_000) }
            }
            return
        }

        if (uuid != measurementId || value.size < 2) return
        val flags = value[0].toInt() and 0xff
        if (flags and 0x06 == 0x04) { mutable.value = mutable.value.copy(status = "Ajuste o sensor à pele.", bpm = null, measuredAt = 0); return }
        val bpm = parseHeartRate(value) ?: return
        reconnectPolicy.reset()
        mutable.value = mutable.value.copy(status = "Conectado", bpm = bpm, measuredAt = SystemClock.elapsedRealtime())
    }

    private fun resetHryFine() {
        measurementTimer?.let { handler.removeCallbacks(it) }; measurementTimer = null
        hryFineHelpTimer?.let { handler.removeCallbacks(it) }; hryFineHelpTimer = null
        hryFine.reset(); hryFineMode = false; writeQueue.clear(); writing = false
        fitPro.reset(); fitProMode = false
    }

    @SuppressLint("MissingPermission") private fun queueHryFine(bytes: ByteArray) {
        if (writeQueue.size >= 16) return
        writeQueue.addLast(bytes)
        sendNextHryFine()
    }

    @SuppressLint("MissingPermission") private fun sendNextHryFine() {
        if (writing || writeQueue.isEmpty()) return
        val connection = gatt ?: return
        val characteristic = connection.getService(UUID.fromString(HryFineProtocol.SERVICE))?.getCharacteristic(UUID.fromString(HryFineProtocol.WRITE)) ?: return
        val bytes = writeQueue.removeFirst()
            if (BuildConfig.DEBUG) {
                val hex = bytes.joinToString(" ") { String.format("%02X", it) }
                Log.d("HryFine", "Write queued: len=${bytes.size}, hex=$hex")
            }
        try {
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            @Suppress("DEPRECATION")
            characteristic.value = bytes
            writing = true
            @Suppress("DEPRECATION")
            if (!connection.writeCharacteristic(characteristic)) { writing = false; writeQueue.clear() }
        } catch (_: SecurityException) { writing = false; writeQueue.clear() }
    }

    @Synchronized private fun queueFitPro(bytes: ByteArray) {
        if (writeQueue.size >= 16) return
        writeQueue.addLast(bytes)
        sendNextFitPro()
    }

    @SuppressLint("MissingPermission") private fun sendNextFitPro() {
        if (writing || writeQueue.isEmpty()) return
        val connection = gatt ?: return
        val characteristic = connection.getService(UUID.fromString(FitProProtocol.SERVICE))?.getCharacteristic(UUID.fromString(FitProProtocol.WRITE)) ?: return
        val bytes = writeQueue.removeFirst()
        try {
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            @Suppress("DEPRECATION")
            characteristic.value = bytes
            writing = true
            @Suppress("DEPRECATION")
            if (!connection.writeCharacteristic(characteristic)) { writing = false; writeQueue.clear() }
        } catch (_: SecurityException) { writing = false; writeQueue.clear() }
    }
}

internal class HeartReconnectPolicy {
    private var attempts = 0
    fun reset() { attempts = 0 }
    fun nextDelay(): Long? = if (attempts >= 6) null else ++attempts * 5000L
}
