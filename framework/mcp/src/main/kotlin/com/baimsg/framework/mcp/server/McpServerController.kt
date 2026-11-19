package com.baimsg.framework.mcp.server

import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.framework.mcp.model.JsonRpcRequest
import com.baimsg.framework.mcp.model.JsonRpcResponse
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.CacheControl
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.request.receiveText
import io.ktor.server.response.cacheControl
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.response.respondTextWriter
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * 端侧轻量级 MCP SSE 服务器核心总控制器（MCP Server Controller）。
 *
 * ## 架构与规范
 * 严格遵循官方 Model Context Protocol (JSON-RPC 2.0 over Server-Sent Events) 标准：
 * 1. **连接建立 (`GET /sse`)**：
 *    - 建立全双工长连接通道，返回 `Content-Type: text/event-stream`；
 *    - 首包发送 `event: endpoint`，指明客户端应当推送 JSON-RPC 请求的消息端点：`data: /message?sessionId=<uuid>`；
 * 2. **指令下发 (`POST /message?sessionId=<uuid>`)**：
 *    - 接收客户端发送的 JSON-RPC 请求载荷，调度 [McpProtocolHandler] 执行；
 *    - 执行结果通过 SSE 事件流 (`event: message`) 异步推送给客户端，并同步回写 HTTP 响应体，提供最高级别客户端兼容性；
 * 3. **跨域与连接状态管理**：
 *    - 开启 CORS 允许任意源访问（满足浏览器或 Electron 宿主直连）；
 *    - 维护多客户端并发连接字典与活动连接数监控流 [activeClientCount]。
 */
@Inject
@SingleIn(AppScope::class)
public class McpServerController(
    private val protocolHandler: McpProtocolHandler,
) {

    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val json: Json = Json {
        encodeDefaults = true
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    private val _isRunning = MutableStateFlow(false)
    public val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _port = MutableStateFlow(DEFAULT_PORT)
    public val port: StateFlow<Int> = _port.asStateFlow()

    private val _activeClientCount = MutableStateFlow(0)
    public val activeClientCount: StateFlow<Int> = _activeClientCount.asStateFlow()

    private val activeSessions = ConcurrentHashMap<String, Channel<String>>()
    private var engine: io.ktor.server.engine.EmbeddedServer<*, *>? = null

    public companion object {
        public const val DEFAULT_PORT: Int = 8080
    }

    /**
     * 启动嵌入式 Ktor MCP Server 服务端。
     *
     * @param serverPort 监听端口，默认为 8080
     */
    @Synchronized
    public fun start(serverPort: Int = DEFAULT_PORT) {
        if (_isRunning.value) {
            logI("McpServerController: Server is already running on port ${_port.value}")
            return
        }

        _port.value = serverPort

        try {
            val server = embeddedServer(CIO, port = serverPort, host = "0.0.0.0") {
                install(CORS) {
                    anyHost()
                    allowHeader(HttpHeaders.ContentType)
                    allowHeader(HttpHeaders.Authorization)
                    allowHeader(HttpHeaders.Accept)
                    allowMethod(HttpMethod.Options)
                    allowMethod(HttpMethod.Get)
                    allowMethod(HttpMethod.Post)
                }

                routing {
                    // 服务状态探活
                    get("/") {
                        call.respondText(
                            text = "DexForge MCP Server (Ktor 3.x) is running.\nActive sessions: ${activeSessions.size}",
                            contentType = ContentType.Text.Plain,
                        )
                    }

                    // MCP SSE 建立通道
                    get("/sse") {
                        val sessionId = UUID.randomUUID().toString()
                        val sessionChannel = Channel<String>(Channel.BUFFERED)
                        activeSessions[sessionId] = sessionChannel
                        _activeClientCount.value = activeSessions.size
                        logI("McpServerController: New SSE connection established, sessionId=$sessionId")

                        try {
                            call.response.cacheControl(CacheControl.NoCache(null))
                            call.respondTextWriter(contentType = ContentType.Text.EventStream) {
                                // 1. 发送 MCP 约定的 endpoint 事件
                                write("event: endpoint\n")
                                write("data: /message?sessionId=$sessionId\n\n")
                                flush()

                                // 2. 持续消费并推送服务端消息
                                for (message in sessionChannel) {
                                    write("event: message\n")
                                    write("data: $message\n\n")
                                    flush()
                                }
                            }
                        } catch (t: Throwable) {
                            logI("McpServerController: SSE connection closed for sessionId=$sessionId: ${t.message}")
                        } finally {
                            activeSessions.remove(sessionId)
                            sessionChannel.close()
                            _activeClientCount.value = activeSessions.size
                        }
                    }

                    // MCP 指令投递端点
                    post("/message") {
                        val sessionId = call.request.queryParameters["sessionId"]
                        val requestText = call.receiveText()

                        try {
                            val request = json.decodeFromString(JsonRpcRequest.serializer(), requestText)
                            val response = protocolHandler.handleRequest(request)

                            if (response != null) {
                                val responseJson = json.encodeToString(JsonRpcResponse.serializer(), response)

                                // 双路投递：向对应 SSE 会话投递
                                if (sessionId != null) {
                                    activeSessions[sessionId]?.trySend(responseJson)
                                }

                                // 并在 HTTP POST 响应中同步回传
                                call.respondText(
                                    text = responseJson,
                                    contentType = ContentType.Application.Json,
                                    status = HttpStatusCode.OK,
                                )
                            } else {
                                call.respond(HttpStatusCode.Accepted)
                            }
                        } catch (t: Throwable) {
                            logE("McpServerController: Error handling JSON-RPC message: $requestText, err=$t")
                            call.respondText(
                                text = """{"jsonrpc":"2.0","error":{"code":-32700,"message":"Parse error: ${t.message}"}}""",
                                contentType = ContentType.Application.Json,
                                status = HttpStatusCode.BadRequest,
                            )
                        }
                    }
                }
            }

            scope.launch {
                server.start(wait = true)
            }

            engine = server
            _isRunning.value = true
            logI("McpServerController: Successfully started MCP server on port $serverPort")
        } catch (t: Throwable) {
            logE("McpServerController: Failed to start MCP server on port $serverPort: $t")
            _isRunning.value = false
        }
    }

    /**
     * 优雅停止 MCP Server 并释放全部客户端连接。
     */
    @Synchronized
    public fun stop() {
        if (!_isRunning.value) return

        try {
            for ((_, channel) in activeSessions) {
                channel.close()
            }
            activeSessions.clear()
            _activeClientCount.value = 0

            engine?.stop(gracePeriodMillis = 1000L, timeoutMillis = 2000L)
            engine = null
            _isRunning.value = false
            logI("McpServerController: MCP Server stopped")
        } catch (t: Throwable) {
            logE("McpServerController: Error while stopping server: $t")
        }
    }
}
