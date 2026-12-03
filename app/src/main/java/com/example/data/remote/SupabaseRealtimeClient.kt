package com.example.data.remote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.atomic.AtomicInteger

data class RealtimeChangeSignal(
    val table: String,
    val eventType: String
)

class SupabaseRealtimeClient(
    private val httpClient: OkHttpClient = SupabaseClient.defaultOkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refCounter = AtomicInteger(1)

    private var activeWebSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var activeShopId: String = ""
    private var activeAccessToken: String = ""

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _changes = MutableSharedFlow<RealtimeChangeSignal>(extraBufferCapacity = 32)
    val changes: SharedFlow<RealtimeChangeSignal> = _changes.asSharedFlow()

    fun connect(
        baseUrl: String,
        anonKey: String,
        accessToken: String,
        shopId: String
    ) {
        if (baseUrl.isBlank() || anonKey.isBlank() || accessToken.isBlank() || shopId.isBlank()) {
            disconnect()
            return
        }
        if (
            activeWebSocket != null &&
            activeShopId == shopId &&
            activeAccessToken == accessToken &&
            _connected.value
        ) {
            return
        }
        disconnect()
        activeShopId = shopId
        activeAccessToken = accessToken

        val parsed = baseUrl.toHttpUrlOrNull() ?: return
        val wsScheme = if (parsed.isHttps) "wss" else "ws"
        val wsUrl = parsed.newBuilder()
            .scheme(wsScheme)
            .addPathSegment("realtime")
            .addPathSegment("v1")
            .addPathSegment("websocket")
            .addQueryParameter("apikey", anonKey)
            .addQueryParameter("vsn", "1.0.0")
            .build()
            .toString()

        val topic = "realtime:public:shop_$shopId"
        val request = Request.Builder().url(wsUrl).build()

        activeWebSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connected.value = true
                val joinMsg = buildJsonObject {
                    put("topic", topic)
                    put("event", "phx_join")
                    put("payload", buildJsonObject {
                        put("config", buildJsonObject {
                            put("postgres_changes", buildJsonArray {
                                val shopScopedTables = SupabaseTables.ORDERED_SYNC_TABLES + listOf(
                                    SupabaseTables.USER_PROFILES,
                                    SupabaseTables.SYNC_TOMBSTONES
                                )
                                shopScopedTables.forEach { tableName ->
                                    add(buildJsonObject {
                                        put("event", "*")
                                        put("schema", "public")
                                        put("table", tableName)
                                        put("filter", "shop_id=eq.$shopId")
                                    })
                                }
                                add(buildJsonObject {
                                    put("event", "*")
                                    put("schema", "public")
                                    put("table", SupabaseTables.SHOPS)
                                    put("filter", "id=eq.$shopId")
                                })
                            })
                        })
                        put("access_token", accessToken)
                    })
                    put("ref", refCounter.getAndIncrement().toString())
                }
                webSocket.send(joinMsg.toString())
                startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val root = json.parseToJsonElement(text).jsonObject
                    val event = root["event"]?.jsonPrimitive?.content.orEmpty()
                    if (event == "postgres_changes") {
                        val data = root["payload"]?.jsonObject?.get("data")?.jsonObject
                        val table = data?.get("table")?.jsonPrimitive?.content.orEmpty()
                        val type = data?.get("type")?.jsonPrimitive?.content.orEmpty()
                        if (table.isNotBlank()) {
                            _changes.tryEmit(RealtimeChangeSignal(table = table, eventType = type))
                        }
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connected.value = false
                heartbeatJob?.cancel()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connected.value = false
                heartbeatJob?.cancel()
            }
        })
    }

    private fun startHeartbeat(webSocket: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && activeWebSocket === webSocket) {
                delay(25_000L)
                val hb = buildJsonObject {
                    put("topic", "phoenix")
                    put("event", "heartbeat")
                    put("payload", buildJsonObject { })
                    put("ref", refCounter.getAndIncrement().toString())
                }
                if (!webSocket.send(hb.toString())) break
            }
        }
    }

    fun disconnect() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        activeWebSocket?.close(1000, "disconnect")
        activeWebSocket = null
        activeShopId = ""
        activeAccessToken = ""
        _connected.value = false
    }
}
