package com.elite.sch.app.service

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.webrtc.DataChannel
import org.webrtc.AudioTrack
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

/** One audio-only WebRTC connection; all negotiation runs on the main thread. */
internal class RaceVoicePeer(
    audio: RaceVoiceAudio,
    iceServers: List<PeerConnection.IceServer>,
    private val send: (String, String) -> Unit,
    private val onState: (PeerConnection.IceConnectionState) -> Unit,
    private val onError: (String) -> Unit,
) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private val pending = mutableListOf<IceCandidate>()
    private var closed = false
    private var remoteReady = false
    private val connection: PeerConnection = checkNotNull(audio.factory.createPeerConnection(
        PeerConnection.RTCConfiguration(iceServers), object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) { main.post { if (!closed) onState(state) } }
            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) = Unit
            override fun onIceCandidate(candidate: IceCandidate) {
                main.post { if (!closed) send("candidate", JSONObject().put("mid", candidate.sdpMid)
                    .put("line", candidate.sdpMLineIndex).put("sdp", candidate.sdp).toString()) }
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) = Unit
            override fun onAddStream(stream: MediaStream) = Unit
            override fun onRemoveStream(stream: MediaStream) = Unit
            override fun onDataChannel(channel: DataChannel) = Unit
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver, streams: Array<out MediaStream>) = Unit
        }))

    init { connection.addTrack(audio.track, listOf("elite-voice")) }

    fun offer(restart: Boolean = false) {
        connection.createOffer(sdpObserver { setLocal(it, "offer") }, MediaConstraints().apply {
            if (restart) mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
        })
    }

    fun relay(iceServers: List<PeerConnection.IceServer>) {
        check(connection.setConfiguration(PeerConnection.RTCConfiguration(iceServers))) { "Não foi possível recuperar a conexão de voz." }
    }

    fun readAudioLevel(callback: (Double) -> Unit) {
        if (closed) return
        connection.getStats { report ->
            val level = report.statsMap.values.asSequence()
                .filter { it.type == "inbound-rtp" && (it.members["kind"] == "audio" || it.members["mediaType"] == "audio") }
                .mapNotNull { (it.members["audioLevel"] as? Number)?.toDouble() }
                .maxOrNull() ?: 0.0
            main.post { if (!closed) callback(level) }
        }
    }

    fun setRemoteVolume(volume: Double) {
        if (!closed) connection.receivers.forEach { (it.track() as? AudioTrack)?.setVolume(volume) }
    }

    fun receive(kind: String, body: String) {
        if (closed) return
        try {
            when (kind) {
                "offer", "answer" -> {
                    val description = SessionDescription(if (kind == "offer") SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER, body)
                    remoteReady = false
                    connection.setRemoteDescription(setObserver {
                        remoteReady = true
                        pending.forEach(connection::addIceCandidate)
                        pending.clear()
                        if (kind == "offer") connection.createAnswer(sdpObserver { setLocal(it, "answer") }, MediaConstraints())
                    }, description)
                }
                "candidate" -> {
                    val json = JSONObject(body)
                    val candidate = IceCandidate(json.optString("mid"), json.getInt("line"), json.getString("sdp"))
                    if (!remoteReady) {
                        check(pending.size < 256) { "Muitos candidatos de rede para a voz." }
                        pending.add(candidate)
                    } else connection.addIceCandidate(candidate)
                }
            }
        } catch (e: Exception) { onError(e.message ?: "Não foi possível conectar a voz.") }
    }

    private fun setLocal(description: SessionDescription, kind: String) {
        connection.setLocalDescription(setObserver { send(kind, description.description) }, description)
    }

    private fun sdpObserver(success: (SessionDescription) -> Unit) = object : SdpObserver {
        override fun onCreateSuccess(description: SessionDescription) { main.post { if (!closed) success(description) } }
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String) { main.post { if (!closed) onError(error) } }
        override fun onSetFailure(error: String) { main.post { if (!closed) onError(error) } }
    }

    private fun setObserver(success: () -> Unit) = object : SdpObserver {
        override fun onCreateSuccess(description: SessionDescription) = Unit
        override fun onSetSuccess() { main.post { if (!closed) success() } }
        override fun onCreateFailure(error: String) { main.post { if (!closed) onError(error) } }
        override fun onSetFailure(error: String) { main.post { if (!closed) onError(error) } }
    }

    override fun close() { closed = true; pending.clear(); connection.close(); connection.dispose() }
}
