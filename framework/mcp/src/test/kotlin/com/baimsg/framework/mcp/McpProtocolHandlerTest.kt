package com.baimsg.framework.mcp

import android.app.Application
import com.baimsg.data.task.TaskConfigInjector
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.data.task.TaskObserver
import com.baimsg.framework.mcp.model.JsonRpcError
import com.baimsg.framework.mcp.model.JsonRpcRequest
import com.baimsg.framework.mcp.resources.McpResourceRegistry
import com.baimsg.framework.mcp.server.McpProtocolHandler
import com.baimsg.framework.mcp.tools.McpToolRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class McpProtocolHandlerTest {

    private lateinit var handler: McpProtocolHandler
    private lateinit var toolRegistry: McpToolRegistry
    private lateinit var resourceRegistry: McpResourceRegistry

    private class TestApp : Application()

    @Before
    fun setUp() {
        val app = TestApp()
        val injector = TaskConfigInjector()
        val observer = TaskObserver()
        val coordinator = TaskCoordinator(injector, observer)

        toolRegistry = McpToolRegistry(app, coordinator)
        resourceRegistry = McpResourceRegistry(app, coordinator)
        handler = McpProtocolHandler(toolRegistry, resourceRegistry)
    }

    @Test
    fun testInitialize() = runBlocking {
        val request = JsonRpcRequest(
            id = JsonPrimitive(1),
            method = "initialize",
        )
        val response = handler.handleRequest(request)
        assertNotNull(response)
        assertEquals(JsonPrimitive(1), response?.id)
        assertNull(response?.error)

        val result = response?.result?.jsonObject
        assertNotNull(result)
        assertEquals("2024-11-05", result?.get("protocolVersion")?.jsonPrimitive?.content)
    }

    @Test
    fun testNotificationInitializedReturnsNull() = runBlocking {
        val request = JsonRpcRequest(
            method = "notifications/initialized",
        )
        val response = handler.handleRequest(request)
        assertNull(response)
    }

    @Test
    fun testToolsList() = runBlocking {
        val request = JsonRpcRequest(
            id = JsonPrimitive(2),
            method = "tools/list",
        )
        val response = handler.handleRequest(request)
        assertNotNull(response)
        assertNull(response?.error)

        val tools = response?.result?.jsonObject?.get("tools")?.jsonArray
        assertNotNull(tools)
        assertEquals(6, tools?.size)

        val toolNames = tools?.map { it.jsonObject["name"]?.jsonPrimitive?.content }
        assertTrue(toolNames?.contains("get_engine_status") == true)
        assertTrue(toolNames?.contains("list_installed_apps") == true)
        assertTrue(toolNames?.contains("apply_policy") == true)
        assertTrue(toolNames?.contains("start_task") == true)
        assertTrue(toolNames?.contains("get_task_status") == true)
        assertTrue(toolNames?.contains("export_artifacts") == true)
    }

    @Test
    fun testResourcesList() = runBlocking {
        val request = JsonRpcRequest(
            id = JsonPrimitive(3),
            method = "resources/list",
        )
        val response = handler.handleRequest(request)
        assertNotNull(response)
        assertNull(response?.error)

        val resources = response?.result?.jsonObject?.get("resources")?.jsonArray
        assertNotNull(resources)
        assertEquals(2, resources?.size)

        val uris = resources?.map { it.jsonObject["uri"]?.jsonPrimitive?.content }
        assertTrue(uris?.contains("dexforge://tasks/{id}/events") == true)
        assertTrue(uris?.contains("dexforge://apps/{pkg}/manifest") == true)
    }

    @Test
    fun testMethodNotFound() = runBlocking {
        val request = JsonRpcRequest(
            id = JsonPrimitive(99),
            method = "unknown_method",
        )
        val response = handler.handleRequest(request)
        assertNotNull(response)
        assertEquals(JsonPrimitive(99), response?.id)
        assertNotNull(response?.error)
        assertEquals(JsonRpcError.METHOD_NOT_FOUND, response?.error?.code)
    }
}
