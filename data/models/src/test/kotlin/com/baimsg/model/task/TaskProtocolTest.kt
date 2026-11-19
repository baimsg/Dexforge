package com.baimsg.model.task

import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TaskProtocolTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Test
    fun testTaskConfigSpecificProcessDoesNotIncludeChildProcesses() {
        // libart 的 TaskConfig::IsValid 要求：限定 process 时 include_child_processes 必须为 false。
        val config = TaskConfig(
            task = TaskIdentity(id = "sample-process"),
            target = TaskTarget(process = "com.example.app"),
            output = TaskOutput(root = "/data/data/com.example.app/dexforge-output"),
            stages = TaskConfig.STAGE_DISCOVER,
            restore = null,
        )

        val encoded = json.encodeToString(config)
        assertTrue(encoded.contains("\"process\":\"com.example.app\""))
        assertTrue(encoded.contains("\"include_child_processes\":false"))
        assertTrue(encoded.contains("\"root\":\"/data/data/com.example.app/dexforge-output\""))
    }

    @Test
    fun testTaskConfigDiscoverSerialization() {
        val config = TaskConfig(
            task = TaskIdentity(id = "sample-01"),
            target = TaskTarget(process = null, includeChildProcesses = false),
            stages = TaskConfig.STAGE_DISCOVER,
            discover = DiscoverConfig(
                firstScanDelayMs = 5000,
                maxDexRecords = 128,
            ),
            restore = null,
        )

        val encoded = json.encodeToString(config)
        // stages = discover 时，restore 字段必须缺省
        assertFalse(encoded.contains("\"restore\""))
        assertTrue(encoded.contains("\"sample-01\""))
        assertTrue(encoded.contains("\"first_scan_delay_ms\":5000"))

        val decoded = json.decodeFromString<TaskConfig>(encoded)
        assertEquals("sample-01", decoded.task.id)
        assertEquals(5000, decoded.discover.firstScanDelayMs)
        assertNull(decoded.restore)
    }

    @Test
    fun testTaskConfigRestoreSerialization() {
        val config = TaskConfig(
            task = TaskIdentity(id = "sample-restore-01"),
            stages = TaskConfig.STAGE_RESTORE,
            restore = RestoreConfig(
                selection = RestoreSelection(
                    candidateMode = RestoreSelection.MODE_STUB,
                    stubKinds = RestoreSelection.DEFAULT_STUB_KINDS,
                    dexIds = listOf("0123456789abcdef"),
                ),
                execution = RestoreExecution(
                    maxRuntimeMs = 300000,
                    stallTimeoutMs = 5000,
                ),
            ),
        )

        val encoded = json.encodeToString(config)
        assertTrue(encoded.contains("\"restore\""))
        assertTrue(encoded.contains("\"stub\""))
        assertTrue(encoded.contains("\"stall_timeout_ms\":5000"))

        val decoded = json.decodeFromString<TaskConfig>(encoded)
        assertNotNull(decoded.restore)
        assertEquals(RestoreSelection.MODE_STUB, decoded.restore.selection.candidateMode)
        assertEquals(listOf("0123456789abcdef"), decoded.restore.selection.dexIds)
        assertEquals(5000, decoded.restore.execution.stallTimeoutMs)
    }

    @Test
    fun testManifestDeserialization() {
        val sampleManifestJson = """
            {
              "schema_version": 1,
              "task_id": "sample-06-r1",
              "run_id": "run-20261027-001",
              "config_digest": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
              "status": "running",
              "active_stage": "discovering",
              "outcome": "none",
              "reason": "",
              "revision": 12,
              "dexes_revision": 4,
              "last_event_sequence": 7,
              "updated_at_ms": 1793030400000,
              "completed_stages": [],
              "discover_summary": {
                "dex_count": 2,
                "class_count": 10,
                "method_count": 100,
                "captured_method_count": 0,
                "skipped_method_count": 0,
                "failed_method_count": 0
              },
              "restore_summary": {
                "dex_count": 0,
                "class_count": 0,
                "method_count": 0,
                "captured_method_count": 0,
                "skipped_method_count": 0,
                "failed_method_count": 0
              },
              "dexes": [
                {
                  "dex_id": "0123456789abcdef",
                  "logical_id": "family-01",
                  "location": "/data/app/test/base.apk!classes.dex",
                  "sha256": "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789",
                  "artifact_path": "artifacts/dex/dex_0123456789abcdef.dex",
                  "restore_family_id": "family-01",
                  "kind": "dex",
                  "source_mask": 5,
                  "byte_size": 1048576,
                  "inventory": {
                    "class_count": 10,
                    "method_id_count": 100,
                    "coded_method_count": 80,
                    "native_method_count": 5,
                    "abstract_method_count": 10,
                    "stub_method_count": 5,
                    "complete": true
                  },
                  "canonical": true,
                  "repaired": false,
                  "available": true
                }
              ],
              "quality_flags": ["discover_artifact_write_failed"]
            }
        """.trimIndent()

        val manifest = json.decodeFromString<TaskManifest>(sampleManifestJson)
        assertEquals("sample-06-r1", manifest.taskId)
        assertEquals(ManifestStatus.RUNNING, manifest.statusEnum)
        assertEquals(ManifestActiveStage.DISCOVERING, manifest.activeStageEnum)
        assertEquals(ManifestOutcome.NONE, manifest.outcomeEnum)
        assertEquals(1, manifest.dexes.size)

        val dex = manifest.dexes[0]
        assertEquals("0123456789abcdef", dex.dexId)
        assertEquals(1048576L, dex.byteSize)
        assertTrue(dex.canonical)
        assertTrue(dex.available)
        assertTrue(dex.inventory.complete)
        assertEquals(listOf("discover_artifact_write_failed"), manifest.qualityFlags)
    }

    @Test
    fun testCheckpointDeserialization() {
        val sampleCheckpointJson = """
            {
              "schema_version": 1,
              "task_id": "sample-06-r1",
              "run_id": "run-20261027-003",
              "config_digest": "abcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdef",
              "stage": "restoring",
              "phase": "restore_invoke",
              "family_id": "0123456789abcdef",
              "dex_id": "0123456789abcdef",
              "class_cursor": 18,
              "method_cursor": 42,
              "discovery_round": 0,
              "attempt": 3,
              "pending_recovery_count": 2,
              "manifest_revision": 43,
              "revision": 17
            }
        """.trimIndent()

        val checkpoint = json.decodeFromString<TaskCheckpoint>(sampleCheckpointJson)
        assertEquals("sample-06-r1", checkpoint.taskId)
        assertEquals("restoring", checkpoint.stage)
        assertEquals("restore_invoke", checkpoint.phase)
        assertEquals(18, checkpoint.classCursor)
        assertEquals(42, checkpoint.methodCursor)
        assertEquals(3, checkpoint.attempt)
    }

    @Test
    fun testEventDeserialization() {
        val sampleEventLine = """
            {"schema_version":1,"task_id":"sample-06-r1","run_id":"run-001","config_digest":"abc","sequence":3,"attempt":1,"occurred_at_ms":1793030670000,"stage":"discovering","event":"discover_paused","status":"paused","entity_type":"","entity_id":"","reason":"discover_runtime_limit"}
        """.trimIndent()

        val event = json.decodeFromString<TaskEvent>(sampleEventLine)
        assertEquals(3L, event.sequence)
        assertEquals("discover_paused", event.event)
        assertEquals(ManifestStatus.PAUSED, event.statusEnum)
        assertEquals("discover_runtime_limit", event.reason)

        val reasonInfo = ReasonCatalog.resolve(event.reason)
        assertEquals(ReasonCatalog.Severity.RESUME, reasonInfo.severity)
        assertTrue(reasonInfo.description.contains("时间预算"))
    }
}
