package com.n8nvalidator.app.validation

import kotlin.test.Test
import kotlin.test.assertEquals

// Mirrors tests/integration.test.ts + its snapshot: runs the full pipeline
// against every fixture under src/test/resources/fixtures and checks the
// verdict and (sorted) issue ids match the original TypeScript engine.
class IntegrationTest {
    private fun fixture(name: String): String {
        val stream = javaClass.classLoader?.getResourceAsStream("fixtures/$name")
            ?: error("missing fixture: $name")
        return stream.bufferedReader().readText()
    }

    private fun check(name: String, expectedVerdict: Verdict, expectedIssueIds: List<String>) {
        val report = runValidation(fixture(name))
        assertEquals(expectedVerdict, report.verdict, "verdict mismatch for $name")
        assertEquals(expectedIssueIds.sorted(), report.issues.map { it.id }.sorted(), "issue ids mismatch for $name")
    }

    @Test
    fun `cyclic-no-exit matches expected verdict and issues`() {
        check("cyclic-no-exit.json", Verdict.HAS_ISSUES, listOf("infinite-loop"))
    }

    @Test
    fun `dangling-connection matches expected verdict and issues`() {
        check("dangling-connection.json", Verdict.HAS_ISSUES, listOf("dangling-connection-target"))
    }

    @Test
    fun `disconnected-node matches expected verdict and issues`() {
        check("disconnected-node.json", Verdict.READY, listOf("isolated-node"))
    }

    @Test
    fun `duplicate-names matches expected verdict and issues`() {
        check("duplicate-names.json", Verdict.HAS_ISSUES, listOf("duplicate-node-name"))
    }

    @Test
    fun `malformed matches expected verdict and issues`() {
        check("malformed.txt", Verdict.HAS_ISSUES, listOf("invalid-json"))
    }

    @Test
    fun `missing-trigger matches expected verdict and issues`() {
        check(
            "missing-trigger.json",
            Verdict.HAS_ISSUES,
            listOf("no-trigger-node", "unreachable-node", "unreachable-node"),
        )
    }

    @Test
    fun `valid-simple matches expected verdict and issues`() {
        check("valid-simple.json", Verdict.READY, emptyList())
    }

    @Test
    fun `valid-with-loop matches expected verdict and issues`() {
        check("valid-with-loop.json", Verdict.READY, listOf("loop-detected"))
    }
}
