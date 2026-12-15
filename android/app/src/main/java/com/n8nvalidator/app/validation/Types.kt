package com.n8nvalidator.app.validation

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

// A workflow that has passed structural validation: `nodes` is a non-empty
// list and `connections` is an object, but individual node/connection
// entries may still be malformed. Non-object entries in `nodes` are
// normalized to empty objects so a single malformed entry can be reported
// via the missing-id/name/type rules instead of crashing the whole batch.
data class Workflow(
    val raw: JsonObject,
    val nodes: List<JsonObject>,
    val connections: JsonObject,
) {
    val name: JsonElement? get() = raw["name"]
    val active: JsonElement? get() = raw["active"]
}

enum class Severity { ERROR, WARNING, INFO }

data class ValidationIssue(
    val id: String,
    val severity: Severity,
    val message: String,
    val nodeName: String? = null,
)

enum class NodeBadge {
    TRIGGER,
    REACHABLE,
    UNREACHABLE,
    DISABLED,
    HAS_CREDENTIALS,
    UNRECOGNIZED_TYPE,
}

data class NodeRow(
    val id: String,
    val name: String,
    val type: String,
    val badges: List<NodeBadge>,
)

enum class Verdict { READY, HAS_ISSUES }

data class ValidationSummary(
    val errorCount: Int,
    val warningCount: Int,
    val infoCount: Int,
)

data class ValidationReport(
    val verdict: Verdict,
    val issues: List<ValidationIssue>,
    val nodes: List<NodeRow>,
    val summary: ValidationSummary,
)

fun JsonElement?.asStringOrNull(): String? {
    val primitive = this as? JsonPrimitive ?: return null
    if (!primitive.isString) return null
    return primitive.contentOrNull
}

fun JsonElement?.asBooleanOrNull(): Boolean? {
    val primitive = this as? JsonPrimitive ?: return null
    if (primitive.isString) return null
    return primitive.booleanOrNull
}

fun JsonElement.isJsonNumber(): Boolean {
    val primitive = this as? JsonPrimitive ?: return false
    if (primitive.isString) return false
    return primitive.doubleOrNull != null
}
