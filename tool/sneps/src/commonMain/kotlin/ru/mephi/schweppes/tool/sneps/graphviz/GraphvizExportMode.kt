package ru.mephi.schweppes.tool.sneps.graphviz

enum class GraphvizExportMode(
    val cliName: String,
    val displayName: String,
) {
    RAW_INTERNAL(
        cliName = "raw-internal",
        displayName = "Внутренний граф",
    ),
    SEMANTIC_FULL(
        cliName = "semantic-full",
        displayName = "Семантическая сеть: полная",
    ),
    SEMANTIC_SHORT(
        cliName = "semantic-short",
        displayName = "Семантическая сеть: краткая",
    ),
    FRAME_MODEL(
        cliName = "frame-model",
        displayName = "Фреймовая модель",
    );

    companion object {
        fun fromToken(token: String): GraphvizExportMode? {
            val normalized = token.trim()
                .lowercase()
                .replace('_', '-')
                .replace(' ', '-')

            return values().firstOrNull { mode ->
                mode.cliName == normalized || mode.name.lowercase().replace('_', '-') == normalized
            } ?: when (normalized) {
                "raw", "debug", "internal" -> RAW_INTERNAL
                "full", "semantic", "semantic-network-full" -> SEMANTIC_FULL
                "short", "semantic-network-short" -> SEMANTIC_SHORT
                "frame", "frames", "frame-models" -> FRAME_MODEL
                else -> null
            }
        }
    }
}
