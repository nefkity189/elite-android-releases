package com.elite.sch.app.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import org.webrtc.PeerConnection
import java.io.IOException

/** Owns presence and peer connections for one explicitly joined voice channel. */
internal class RaceVoiceChannel(
    private val context: Context,
    private val missionId: String,
    private val uid: String,
    private val onMicrophoneCount: (Int) -> Unit,
    private val onReconnecting: (Boolean) -> Unit,
    private val onError: (String) -> Unit,
) : AutoCloseable {
    private data class Signal(val from: String, val session: String, val kind: String, val body: String)
    private data class Peer(val session: String, val connection: RaceVoicePeer, var state: PeerConnection.IceConnectionState? = null,
        var recovery: Job? = null, var relayed: Boolean = false, var lastSpeech: Long = 0)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val peers = mutableMapOf<String, Peer>()
    private val queued = mutableListOf<Signal>()
    private val direct = listOf(PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer())
    private var audio: RaceVoiceAudio? = null
    private var qap: RaceVoiceQapRecognizer? = null
    private val floor = RaceVoiceFloor()
    private var ducking: RaceVoiceDucking? = null
    private val speech = RaceVoiceSpeechWindow()
    private var signaling: RaceVoiceSignaling? = null
    private var session: String? = null
    private var closed = false
    private val relayLock = Mutex()
    private val presenceLock = Mutex()
    private var microphoneEnabled = false
    private var relayCache: Pair<Long, List<PeerConnection.IceServer>>? = null
    private var recovery: Job? = null

    suspend fun join() {
        check(!closed && session == null)
        val result = retryVoiceConnection {
            RaceVoiceApi.call("Enter", uid, JSONObject().put("missionId", missionId))
        }
        if (closed) return
        session = result.getString("session")
        try {
            qap = RaceVoiceQapRecognizer(context) {
                peers.forEach { (id, peer) -> signaling?.send(id, peer.session, "qap", "1") }
            }
            audio = RaceVoiceAudio(context) { samples -> qap?.samples(samples) }
            ducking = RaceVoiceDucking(context)
            startSignaling()
            scope.launch {
                RunTrackingService.announcementSpeaking.collect { speaking ->
                    peers.forEach { (id, peer) -> peer.connection.setRemoteVolume(if (speaking) 0.2 else if (floor.holder == null || floor.holder == id) 1.0 else 0.35) }
                }
            }
            scope.launch {
                while (!closed) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    peers.toMap().forEach { (id, peer) ->
                        if (peer.lastSpeech != 0L && now - peer.lastSpeech > 1200) { floor.stop(id); peer.lastSpeech = 0 }
                        peer.connection.setRemoteVolume(if (RunTrackingService.announcementSpeaking.value) 0.2 else if (floor.holder == null || floor.holder == id) 1.0 else 0.35)
                        peer.connection.readAudioLevel { level ->
                            val time = android.os.SystemClock.elapsedRealtime()
                            speech.update(level, time)
                            if (level >= 0.02 && peers[id] === peer) { peer.lastSpeech = time; floor.start(id) }
                        }
                    }
                    ducking?.update(speech.speaking(android.os.SystemClock.elapsedRealtime()) && !RunTrackingService.announcementSpeaking.value)
                    delay(300)
                }
            }
            scope.launch {
                while (!closed) {
                    delay(30000)
                    try {
                        keepVoicePresence()
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { fail("Falha de conexão com o canal de voz. Verifique a internet e tente novamente."); close() }
                }
            }
        } catch (e: Exception) { close(); throw e }
    }

    fun microphone(enabled: Boolean) {
        audio?.microphone(enabled)
        microphoneEnabled = enabled
        if (enabled) runCatching { qap?.start() }.onFailure { qap?.stop() } else qap?.stop()
        scope.launch {
            try { keepVoicePresence() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { fail("Falha de conexão com o canal de voz. Verifique a internet e tente novamente."); close() }
        }
    }

    private fun startSignaling() {
        signaling?.close()
        signaling = RaceVoiceSignaling(missionId, uid, requireNotNull(session), ::members, onMicrophoneCount, ::message) { exception ->
            if (!exception.isTransientRaceVoiceFailure()) {
                fail("Não foi possível manter a conexão com o canal de voz.")
                close()
            } else if (recovery?.isActive != true) recovery = scope.launch {
                try { keepVoicePresence() }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { fail("Falha de conexão com o canal de voz. Verifique a internet e tente novamente."); close() }
            }
        }.also { it.start() }
    }

    private suspend fun keepVoicePresence() = retryVoiceConnection {
        presenceLock.withLock {
            val renewed = RaceVoiceApi.call("Presence", uid,
                request().put("leave", false).put("microphoneEnabled", microphoneEnabled))
            if (renewed.getBoolean("active")) return@withLock renewed

            val fresh = RaceVoiceApi.call("Enter", uid, JSONObject().put("missionId", missionId))
            session = fresh.getString("session")
            peers.values.forEach { it.recovery?.cancel(); it.connection.close() }
            peers.clear()
            startSignaling()
            JSONObject().put("active", true)
        }
    }

    private suspend fun <T> retryVoiceConnection(request: suspend () -> T): T {
        val deadline = android.os.SystemClock.elapsedRealtime() + RECONNECT_WINDOW_MS
        var delayMs = 1000L
        while (true) {
            if (closed || !currentCoroutineContext().isActive) throw CancellationException("Canal de voz encerrado.")
            try {
                val result = request()
                onReconnecting(false)
                return result
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (!e.isTransientRaceVoiceFailure()) throw e
                val remaining = deadline - android.os.SystemClock.elapsedRealtime()
                if (remaining <= 0) throw IOException("Falha de conexão com o canal de voz.", e)
                onReconnecting(true)
                delay(minOf(delayMs, remaining))
                delayMs = minOf(delayMs * 2, 30_000L)
            }
        }
    }

    private fun request() = JSONObject().put("missionId", missionId).put("session", session)

    private fun members(members: Map<String, String>) {
        peers.keys.toList().filter { members[it] != peers[it]?.session }.forEach { id ->
            floor.stop(id)
            peers.remove(id)?.let { it.recovery?.cancel(); it.connection.close() }
        }
        members.forEach { (id, memberSession) ->
            if (id !in peers) {
                val voice = audio ?: return
                val connection = RaceVoicePeer(voice, direct,
                    { kind, body -> signaling?.send(id, memberSession, kind, body) },
                    { state -> stateChanged(id, state) }, ::fail)
                peers[id] = Peer(memberSession, connection)
                if (uid < id) connection.offer()
            }
        }
        val ready = queued.filter { members[it.from] == it.session }
        queued.removeAll(ready.toSet())
        ready.forEach(::deliver)
    }

    private fun message(from: String, fromSession: String, kind: String, body: String) {
        val signal = Signal(from, fromSession, kind, body)
        if (peers[from]?.session == fromSession) deliver(signal)
        else if (queued.size < 256) queued.add(signal)
    }

    private fun deliver(signal: Signal) {
        val peer = peers[signal.from] ?: return
        if (signal.kind == "qap") {
            peer.lastSpeech = android.os.SystemClock.elapsedRealtime()
            floor.start(signal.from); floor.priority(signal.from)
        } else if (signal.kind == "restart") {
            if (uid < signal.from) requestRelay(signal.from, peer)
        } else peer.connection.receive(signal.kind, signal.body)
    }

    private fun stateChanged(id: String, state: PeerConnection.IceConnectionState) {
        val peer = peers[id] ?: return
        peer.state = state
        peer.recovery?.cancel()
        if (state == PeerConnection.IceConnectionState.FAILED || state == PeerConnection.IceConnectionState.DISCONNECTED) {
            peer.recovery = scope.launch {
                if (state == PeerConnection.IceConnectionState.DISCONNECTED) delay(15000)
                val manager = context.getSystemService(ConnectivityManager::class.java)
                val online = manager?.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                if (online && peers[id] === peer && !peer.relayed) {
                    if (uid < id) requestRelay(id, peer) else signaling?.send(id, peer.session, "restart", "1")
                }
            }
        }
    }

    private fun requestRelay(id: String, peer: Peer) {
        if (peer.relayed) return
        peer.relayed = true
        scope.launch {
            try {
                val relay = relayLock.withLock {
                    relayCache?.takeIf { it.first > System.currentTimeMillis() + 30000 }?.second ?: run {
                        val response = retryVoiceConnection {
                            RaceVoiceApi.call("Fallback", uid, request().put("directFailed", true))
                        }
                        val servers = response.getJSONArray("iceServers")
                        val result = (0 until servers.length()).map { index ->
                            val server = servers.getJSONObject(index)
                            val urls = server.getJSONArray("urls")
                            PeerConnection.IceServer.builder((0 until urls.length()).map(urls::getString))
                                .setUsername(server.optString("username")).setPassword(server.optString("credential")).createIceServer()
                        }
                        relayCache = response.getLong("expiresAt") to result
                        result
                    }
                }
                if (peers[id] !== peer || closed) return@launch
                peer.connection.relay(direct + relay)
                peer.connection.offer(restart = true)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                peer.relayed = false
                fail("Falha de conexão com o canal de voz. Verifique a internet e tente novamente.")
                close()
            }
        }
    }

    private fun fail(message: String?) { if (!closed) onError(message ?: "Falha de conexão com o canal de voz. Verifique a internet e tente novamente.") }

    override fun close() {
        if (closed) return
        closed = true
        recovery?.cancel()
        val leavingSession = session
        signaling?.close(); signaling = null
        peers.values.forEach { it.recovery?.cancel(); it.connection.close() }; peers.clear()
        audio?.close(); audio = null
        qap?.close(); qap = null
        ducking?.close(); ducking = null
        scope.cancel()
        if (leavingSession != null) CoroutineScope(Dispatchers.Main).launch {
            try { RaceVoiceApi.call("Presence", uid, JSONObject().put("missionId", missionId).put("session", leavingSession).put("leave", true)) }
            catch (_: Exception) { /* Presence expires automatically if the device is offline. */ }
        }
    }

    private companion object { const val RECONNECT_WINDOW_MS = 120_000L }
}
