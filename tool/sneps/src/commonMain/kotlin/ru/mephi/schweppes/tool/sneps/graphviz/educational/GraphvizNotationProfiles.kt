package ru.mephi.schweppes.tool.sneps.graphviz.educational

import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal data class GraphvizLayoutConfig(
    val rankdir: String,
    val splines: String = "polyline",
    val nodesep: Double = 0.42,
    val ranksep: Double = 0.58,
    val fontName: String = "DejaVu Sans",
    val clusterNodes: Boolean = false,
)

internal data class DotAttributes(
    val values: Map<String, String>,
    val htmlLabel: String? = null,
)

internal interface GraphvizNotationProfile {
    val mode: GraphvizExportMode
    val layout: GraphvizLayoutConfig

    fun nodeAttributes(node: EducationalNode): DotAttributes

    fun edgeAttributes(edge: EducationalEdge): Map<String, String>
}

internal object SemanticFullNotationProfile : BaseGraphvizNotationProfile(
    mode = GraphvizExportMode.SEMANTIC_FULL,
    layout = GraphvizLayoutConfig(rankdir = "TB"),
)

internal object SemanticShortNotationProfile : BaseGraphvizNotationProfile(
    mode = GraphvizExportMode.SEMANTIC_SHORT,
    layout = GraphvizLayoutConfig(rankdir = "TB"),
)

internal object FrameModelNotationProfile : BaseGraphvizNotationProfile(
    mode = GraphvizExportMode.FRAME_MODEL,
    layout = GraphvizLayoutConfig(rankdir = "TB"),
)

internal fun GraphvizNotationProfile(mode: GraphvizExportMode): GraphvizNotationProfile =
    when (mode) {
        GraphvizExportMode.SEMANTIC_FULL -> SemanticFullNotationProfile
        GraphvizExportMode.SEMANTIC_SHORT -> SemanticShortNotationProfile
        GraphvizExportMode.FRAME_MODEL -> FrameModelNotationProfile
        GraphvizExportMode.RAW_INTERNAL -> SemanticShortNotationProfile
    }

internal open class BaseGraphvizNotationProfile(
    override val mode: GraphvizExportMode,
    override val layout: GraphvizLayoutConfig,
) : GraphvizNotationProfile {
    override fun nodeAttributes(node: EducationalNode): DotAttributes {
        val base = linkedMapOf(
            "fontname" to layout.fontName,
            "fontsize" to "12",
            "color" to "#333333",
            "fontcolor" to "#333333",
            "fillcolor" to "white",
            "penwidth" to "1.0",
        )
        node.tooltip?.let { tooltip -> base["tooltip"] = tooltip }

        when (node.type) {
            EducationalNodeType.CONCEPT -> {
                base["label"] = node.label
                base["shape"] = "ellipse"
                base["style"] = "filled"
                base["fillcolor"] = "#F7F7F7"
            }
            EducationalNodeType.VARIABLE -> {
                base["label"] = node.label
                base["shape"] = "circle"
                base["style"] = "dashed,filled"
                base["fillcolor"] = "white"
                base["fixedsize"] = "true"
                base["width"] = "0.35"
                base["height"] = "0.35"
            }
            EducationalNodeType.CONSTANT -> {
                base["label"] = node.label
                base["shape"] = "ellipse"
                base["style"] = "dashed,filled"
                base["fillcolor"] = "white"
            }
            EducationalNodeType.PREDICATE -> {
                base["label"] = node.label
                base["shape"] = "rectangle"
                base["style"] = "rounded,filled"
                base["fillcolor"] = "#FFFFFF"
            }
            EducationalNodeType.PROPOSITION -> {
                base["label"] = node.label
                base["shape"] = "circle"
                base["style"] = "filled"
                base["fillcolor"] = "#FFFFFF"
                base["fixedsize"] = "true"
                base["width"] = "0.48"
                base["height"] = "0.48"
            }
            EducationalNodeType.LOGICAL_CONNECTIVE -> {
                base["label"] = node.label
                base["shape"] = "triangle"
                base["style"] = "filled"
                base["fillcolor"] = "#FFFFFF"
                base["fixedsize"] = "true"
                base["width"] = "0.6"
                base["height"] = "0.6"
            }
            EducationalNodeType.QUANTIFIER -> {
                base["label"] = node.label
                base["shape"] = "diamond"
                base["style"] = "solid"
            }
            EducationalNodeType.EVENT_FRAME,
            EducationalNodeType.CHARACTERISTIC_FRAME,
            EducationalNodeType.FUNCTIONAL_FRAME -> {
                base["label"] = frameRecordLabel(node)
                base["shape"] = "record"
                base["style"] = "rounded,filled"
                base["fillcolor"] = "#FFFFFF"
            }
            EducationalNodeType.FRAME_INSTANCE -> {
                base["label"] = node.label
                base["shape"] = "record"
                base["style"] = "rounded,filled"
                base["fillcolor"] = "#FFFFFF"
            }
            EducationalNodeType.ROLE_PORT -> {
                base["label"] = node.label
                base["shape"] = "plaintext"
                base["style"] = "solid"
            }
        }

        return DotAttributes(base)
    }

    override fun edgeAttributes(edge: EducationalEdge): Map<String, String> {
        val base = linkedMapOf(
            "label" to edge.label,
            "fontname" to layout.fontName,
            "fontsize" to "11",
            "color" to "#333333",
            "fontcolor" to "#333333",
            "arrowsize" to "0.8",
            "penwidth" to "1.0",
        )
        when (edge.type) {
            EducationalEdgeType.TYPING -> {
                base["style"] = "dashed"
                base["color"] = "#666666"
                base["fontcolor"] = "#666666"
                base["weight"] = "1"
            }
            EducationalEdgeType.ISA -> {
                base["weight"] = "2"
            }
            EducationalEdgeType.ARGUMENT,
            EducationalEdgeType.FRAME_ROLE,
            EducationalEdgeType.CHARACTERISTIC_ROLE,
            EducationalEdgeType.VALUE_ROLE -> {
                base["weight"] = reportEdgeWeight(edge)
            }
            EducationalEdgeType.PRED -> {
                base["weight"] = "2"
            }
            EducationalEdgeType.SUPPORT -> {
                base["weight"] = "3"
            }
            else -> Unit
        }
        return base
    }

    private fun frameRecordLabel(node: EducationalNode): String {
        val slots = if (node.frameSlots.isNotEmpty()) {
            node.frameSlots
        } else {
            node.roles.map { role -> EducationalFrameSlot(role, emptyList()) }
        }
        val slotLabels = slots.joinToString("|") { slot ->
            "{<${slot.role.dotPortName()}> ${slot.role.recordEscape()}|${slot.values.joinToString(", ") { it.frameValueLabel().recordEscape() }}}"
        }
        return "{${node.label.recordEscape()}|$slotLabels}"
    }

    private fun reportEdgeWeight(edge: EducationalEdge): String =
        when (edge.originalTargetKey?.lowercase()) {
            "kotlinbackend", "lectureintro" -> "4"
            "assignmentone", "groupb23514" -> "3"
            else -> "1"
        }
}

private fun String.recordEscape(): String =
    replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("{", "\\{")
        .replace("}", "\\}")
        .replace("|", "\\|")
        .replace("<", "\\<")
        .replace(">", "\\>")

private fun String.dotPortName(): String =
    map { char -> if (char.isLetterOrDigit() || char == '_') char else '_' }
        .joinToString("")
        .ifBlank { "port" }

private fun String.frameValueLabel(): String =
    if (shouldQuoteFrameValue()) "\"$this\"" else this

private fun String.shouldQuoteFrameValue(): Boolean =
    any(Char::isWhitespace) || all { char -> char.isDigit() || char == '-' || char == '.' || char == ':' }
