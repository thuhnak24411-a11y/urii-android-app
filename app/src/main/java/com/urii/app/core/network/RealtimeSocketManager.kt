package com.urii.app.core.network

import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

data class RealtimeEvent(
    val type: String,
    val payload: String
)

/**
 * Single consolidated Socket.IO v4 client connected to `/user` namespace,
 * replacing the two duplicate Angular socket services (`realtime.service.ts` and `user-socket.service.ts`).
 */
@Singleton
class RealtimeSocketManager @Inject constructor(
    @param:Named("socket") private val okHttpClient: OkHttpClient,
    private val cookieJar: PersistentCookieJar
) {
    private var socket: Socket? = null
    private var activeToken: String? = null
    private var activeUserId: String? = null

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    @Synchronized
    fun connect(token: String?, userId: String?) {
        val current = socket
        if (current != null && activeToken == token && activeUserId == userId) {
            if (!current.connected()) {
                current.connect()
            }
            return
        }
        disconnect()
        activeToken = token
        activeUserId = userId
        val options = IO.Options.builder()
            .setTransports(arrayOf("websocket", "polling"))
            .setReconnection(true)
            .build()
            .apply {
                callFactory = okHttpClient
                webSocketFactory = okHttpClient
                if (!token.isNullOrBlank()) {
                    auth = mapOf("token" to token)
                }
                cookieJar.cookieHeaderFor(NetworkConfig.apiBaseUrl)?.let { cookieHeader ->
                    extraHeaders = mapOf("Cookie" to listOf(cookieHeader))
                }
            }

        val client = runCatching { IO.socket(NetworkConfig.userSocketUrl, options) }.getOrNull() ?: return
        client.on(Socket.EVENT_CONNECT) {
            _connected.value = true
            if (!userId.isNullOrBlank()) {
                client.emit("identify", userId)
            }
        }
        client.on(Socket.EVENT_DISCONNECT) {
            _connected.value = false
        }
        val watchedEvents = listOf(
            "crud:changed",
            "catalog:updated",
            "user:update",
            "chat:update",
            "notification:new",
            "chat:message",
            "chat:status"
        )
        watchedEvents.forEach { eventName ->
            client.on(eventName) { args ->
                val raw = args.firstOrNull()?.let {
                    if (it is JSONObject) it.toString() else it.toString()
                } ?: "{}"
                _events.tryEmit(RealtimeEvent(type = eventName, payload = raw))
            }
        }
        socket = client
        client.connect()
    }

    fun joinChat(sessionId: String) {
        if (sessionId.isNotBlank()) socket?.emit("chat:join", sessionId)
    }

    fun leaveChat(sessionId: String) {
        if (sessionId.isNotBlank()) socket?.emit("chat:leave", sessionId)
    }

    @Synchronized
    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        socket = null
        activeToken = null
        activeUserId = null
        _connected.value = false
    }
}
