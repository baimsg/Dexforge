package com.baimsg.framework.mcp.server

import com.baimsg.framework.mcp.model.CallToolResult
import com.baimsg.framework.mcp.model.ImplementationInfo
import com.baimsg.framework.mcp.model.InitializeResult
import com.baimsg.framework.mcp.model.JsonRpcError
import com.baimsg.framework.mcp.model.JsonRpcRequest
import com.baimsg.framework.mcp.model.JsonRpcResponse
import com.baimsg.framework.mcp.model.ListResourcesResult
import com.baimsg.framework.mcp.model.ListToolsResult
import com.baimsg.framework.mcp.model.ReadResourceResult
import com.baimsg.framework.mcp.model.ServerCapabilities
import com.baimsg.framework.mcp.resources.McpResourceRegistry
import com.baimsg.framework.mcp.tools.McpToolRegistry
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * MCP JSON-RPC 2.0 协议消息处理器（MCP Protocol Handler）。
 *
 * ## 职责与设计
 * 统一解析由 PC 端 AI 宿主经由 HTTP POST `/message` 送达的 JSON-RPC 载荷，
 * 依据方法名分流至能力层并组装标准响应：
 * 1. `initialize`: 握手协商协议版本与双端能力；
 * 2. `notifications/initialized`: 客户端就绪确认（无须回包）；
 * 3. `tools/list`: 暴露 DexForge 逆向工具集；
 * 4. `tools/call`: 执行脱壳、策略下发、产物导出等具体工具动作；
 * 5. `resources/list`: 声明事件流与 APK 清单等资源；
 * 6. `resources/read`: 读取指定 URI 资源内容；
 * 7. `ping`: 心跳保活探测。
 */
@Inject
@SingleIn(AppScope::class)
public class McpProtocolHandler(
    private val toolRegistry: McpToolRegistry,
    private val resourceRegistry: McpResourceRegistry,
) {

    private val json: Json = Json {
        encodeDefaults = true
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    /**
     * 处理单条 JSON-RPC 请求并生成对应的响应。
     * 若请求为 notification（如 `notifications/initialized`，没有 `id` 字段），则返回 null。
     *
     * @param request 解析后的 [JsonRpcRequest]
     * @return 待发送给客户端的 [JsonRpcResponse]，通知类消息返回 null
     */
    public suspend fun handleRequest(request: JsonRpcRequest): JsonRpcResponse? {
        // 如果是通知，且方法为 initialized，不需要回复
        if (request.method == "notifications/initialized") {
            return null
        }

        val id = request.id

        return try {
            val resultJson: JsonElement = when (request.method) {
                "initialize" -> {
                    val initResult = InitializeResult(
                        protocolVersion = "2024-11-05",
                        capabilities = ServerCapabilities(
                            tools = buildJsonObject {},
                            resources = buildJsonObject {},
                        ),
                        serverInfo = ImplementationInfo(
                            name = "dexforge-mcp",
                            version = "1.0.0",
                        ),
                    )
                    json.encodeToJsonElement(InitializeResult.serializer(), initResult)
                }

                "tools/list" -> {
                    val listResult = ListToolsResult(tools = toolRegistry.listTools())
                    json.encodeToJsonElement(ListToolsResult.serializer(), listResult)
                }

                "tools/call" -> {
                    val params = request.params?.jsonObject
                        ?: throw IllegalArgumentException("Missing params object for tools/call")
                    val name = requireNotNull(params["name"]?.jsonPrimitive?.content) {
                        "Missing tool name in tools/call params"
                    }
                    val args = params["arguments"] as? JsonObject
                    val callResult = toolRegistry.callTool(name, args)
                    json.encodeToJsonElement(CallToolResult.serializer(), callResult)
                }

                "resources/list" -> {
                    val resourcesResult = ListResourcesResult(resources = resourceRegistry.listResources())
                    json.encodeToJsonElement(ListResourcesResult.serializer(), resourcesResult)
                }

                "resources/read" -> {
                    val params = request.params?.jsonObject
                        ?: throw IllegalArgumentException("Missing params object for resources/read")
                    val uri = requireNotNull(params["uri"]?.jsonPrimitive?.content) {
                        "Missing resource uri in resources/read params"
                    }
                    val readResult = resourceRegistry.readResource(uri)
                    json.encodeToJsonElement(ReadResourceResult.serializer(), readResult)
                }

                "ping" -> {
                    buildJsonObject {}
                }

                else -> {
                    return JsonRpcResponse(
                        id = id,
                        error = JsonRpcError(
                            code = JsonRpcError.METHOD_NOT_FOUND,
                            message = "Method '${request.method}' not found",
                        ),
                    )
                }
            }

            JsonRpcResponse(
                id = id,
                result = resultJson,
            )
        } catch (t: Throwable) {
            JsonRpcResponse(
                id = id,
                error = JsonRpcError(
                    code = JsonRpcError.INTERNAL_ERROR,
                    message = t.message ?: t.toString(),
                ),
            )
        }
    }
}
