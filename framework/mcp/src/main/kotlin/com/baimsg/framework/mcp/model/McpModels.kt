package com.baimsg.framework.mcp.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Model Context Protocol (MCP) 与 JSON-RPC 2.0 基础数据模型集合。
 *
 * 遵循官方 MCP 规范 (2024-11-05 版本) 与 JSON-RPC 2.0 规范，
 * 用于驱动端侧 Ktor MCP Server 与外部 AI 宿主（Cursor / Claude Desktop / Antigravity）之间的通信。
 */

/**
 * 标准 JSON-RPC 2.0 请求载荷。
 */
@Serializable
public data class JsonRpcRequest(
    @SerialName("jsonrpc")
    public val jsonrpc: String = "2.0",
    @SerialName("id")
    public val id: JsonElement? = null,
    @SerialName("method")
    public val method: String,
    @SerialName("params")
    public val params: JsonElement? = null,
)

/**
 * 标准 JSON-RPC 2.0 响应载荷。
 */
@Serializable
public data class JsonRpcResponse(
    @SerialName("jsonrpc")
    public val jsonrpc: String = "2.0",
    @SerialName("id")
    public val id: JsonElement? = null,
    @SerialName("result")
    public val result: JsonElement? = null,
    @SerialName("error")
    public val error: JsonRpcError? = null,
)

/**
 * 标准 JSON-RPC 2.0 错误体。
 */
@Serializable
public data class JsonRpcError(
    @SerialName("code")
    public val code: Int,
    @SerialName("message")
    public val message: String,
    @SerialName("data")
    public val data: JsonElement? = null,
) {
    public companion object {
        public const val PARSE_ERROR: Int = -32700
        public const val INVALID_REQUEST: Int = -32600
        public const val METHOD_NOT_FOUND: Int = -32601
        public const val INVALID_PARAMS: Int = -32602
        public const val INTERNAL_ERROR: Int = -32603
    }
}

/**
 * MCP 初始化结果数据结构。
 */
@Serializable
public data class InitializeResult(
    @SerialName("protocolVersion")
    public val protocolVersion: String = "2024-11-05",
    @SerialName("capabilities")
    public val capabilities: ServerCapabilities = ServerCapabilities(),
    @SerialName("serverInfo")
    public val serverInfo: ImplementationInfo = ImplementationInfo(),
)

/**
 * 服务端能力声明。
 */
@Serializable
public data class ServerCapabilities(
    @SerialName("tools")
    public val tools: JsonObject = JsonObject(emptyMap()),
    @SerialName("resources")
    public val resources: JsonObject = JsonObject(emptyMap()),
)

/**
 * 软件实现信息。
 */
@Serializable
public data class ImplementationInfo(
    @SerialName("name")
    public val name: String = "dexforge-mcp",
    @SerialName("version")
    public val version: String = "1.0.0",
)

/**
 * MCP Tool 工具能力定义描述。
 */
@Serializable
public data class McpTool(
    @SerialName("name")
    public val name: String,
    @SerialName("description")
    public val description: String,
    @SerialName("inputSchema")
    public val inputSchema: JsonObject,
)

/**
 * MCP Tools 列表响应。
 */
@Serializable
public data class ListToolsResult(
    @SerialName("tools")
    public val tools: List<McpTool>,
)

/**
 * MCP Tool 调用执行结果内容项。
 */
@Serializable
public data class ToolContent(
    @SerialName("type")
    public val type: String = "text",
    @SerialName("text")
    public val text: String,
)

/**
 * MCP Tool 调用总体结果。
 */
@Serializable
public data class CallToolResult(
    @SerialName("content")
    public val content: List<ToolContent>,
    @SerialName("isError")
    public val isError: Boolean = false,
)

/**
 * MCP Resource 资源元数据描述。
 */
@Serializable
public data class McpResource(
    @SerialName("uri")
    public val uri: String,
    @SerialName("name")
    public val name: String,
    @SerialName("description")
    public val description: String,
    @SerialName("mimeType")
    public val mimeType: String,
)

/**
 * MCP Resources 列表响应。
 */
@Serializable
public data class ListResourcesResult(
    @SerialName("resources")
    public val resources: List<McpResource>,
)

/**
 * MCP Resource 内容读取项。
 */
@Serializable
public data class ResourceContent(
    @SerialName("uri")
    public val uri: String,
    @SerialName("mimeType")
    public val mimeType: String,
    @SerialName("text")
    public val text: String,
)

/**
 * MCP Resources 读取响应。
 */
@Serializable
public data class ReadResourceResult(
    @SerialName("contents")
    public val contents: List<ResourceContent>,
)
