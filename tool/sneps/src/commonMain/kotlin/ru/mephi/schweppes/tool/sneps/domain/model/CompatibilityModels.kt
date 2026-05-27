package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CompatibilityReport(
    val total: Int,
    val passed: Int,
    val failed: Int,
    val skipped: Int,
    val results: List<DemoCompatibilityResult>
)

@Serializable
data class DemoCompatibilityResult(
    val name: String,
    val status: CompatibilityStatus,
    val executedCommands: Int,
    val errors: List<String>,
    val notes: List<String> = emptyList()
)

@Serializable
enum class CompatibilityStatus {
    Passed,
    Failed,
    Skipped,
    PartiallyPassed
}

@Serializable
data class FeatureCoverageItem(
    val subsystem: String,
    val feature: String,
    val status: FeatureStatus,
    val notes: String = ""
)

@Serializable
enum class FeatureStatus {
    Implemented,
    ImplementedWithKnownDifferences,
    Stubbed,
    NotStarted
}
