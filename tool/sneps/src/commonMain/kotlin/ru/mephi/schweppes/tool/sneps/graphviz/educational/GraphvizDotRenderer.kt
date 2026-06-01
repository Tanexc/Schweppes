package ru.mephi.schweppes.tool.sneps.graphviz.educational

internal class GraphvizDotRenderer(
    private val profile: GraphvizNotationProfile,
) {
    fun render(graph: EducationalGraph): String = buildString {
        appendLine("digraph sneps_educational {")
        appendGraphAttributes()
        appendDefaultNodeAttributes()
        appendDefaultEdgeAttributes()

        val clusteredNodeIds = if (profile.layout.clusterNodes) {
            graph.nodes
                .mapNotNull(EducationalNode::cluster)
                .distinct()
                .flatMap { cluster -> appendCluster(cluster, graph.nodes.filter { it.cluster == cluster }) }
                .toSet()
        } else {
            emptySet()
        }

        graph.nodes
            .filterNot { node -> node.id in clusteredNodeIds }
            .forEach { node -> appendNode(node, indent = "  ") }

        appendReportRanks(graph)

        graph.edges.forEach { edge ->
            appendLine("  ${edge.source.dotEndpoint(edge.sourcePort)} -> ${edge.target.dotEndpoint(edge.targetPort)} ${edgeAttributes(edge)};")
        }

        appendLine("}")
    }

    private fun StringBuilder.appendGraphAttributes() {
        val layout = profile.layout
        appendLine("  graph [")
        appendLine("    bgcolor=\"white\",")
        appendLine("    rankdir=\"${layout.rankdir}\",")
        appendLine("    splines=\"${layout.splines}\",")
        appendLine("    overlap=\"false\",")
        appendLine("    concentrate=\"false\",")
        appendLine("    outputorder=\"edgesfirst\",")
        appendLine("    nodesep=\"${layout.nodesep}\",")
        appendLine("    ranksep=\"${layout.ranksep}\",")
        appendLine("    margin=\"0.12\",")
        appendLine("    pad=\"0.08\"")
        appendLine("  ];")
    }

    private fun StringBuilder.appendDefaultNodeAttributes() {
        appendLine("  node [")
        appendLine("    fontname=${profile.layout.fontName.dotValue()},")
        appendLine("    fontsize=\"12\",")
        appendLine("    color=\"#333333\",")
        appendLine("    fontcolor=\"#333333\",")
        appendLine("    style=\"solid\",")
        appendLine("    penwidth=\"1.0\"")
        appendLine("  ];")
    }

    private fun StringBuilder.appendDefaultEdgeAttributes() {
        appendLine("  edge [")
        appendLine("    fontname=${profile.layout.fontName.dotValue()},")
        appendLine("    fontsize=\"11\",")
        appendLine("    color=\"#333333\",")
        appendLine("    fontcolor=\"#333333\",")
        appendLine("    arrowsize=\"0.8\",")
        appendLine("    penwidth=\"1.0\"")
        appendLine("  ];")
    }

    private fun StringBuilder.appendReportRanks(graph: EducationalGraph) {
        if (graph.mode == ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode.RAW_INTERNAL) return

        appendPropositionRanks(graph)
        appendPredicateRanks(graph)
        appendFrameRanks(graph)
        appendKnownInstanceRanks(graph)
        appendConceptRanks(graph)
    }

    private fun StringBuilder.appendPropositionRanks(graph: EducationalGraph) {
        val propositions = graph.nodes
            .filter { node -> node.type == EducationalNodeType.PROPOSITION && node.label.matches(Regex("P\\d+")) }
            .sortedBy { node -> node.label.drop(1).toIntOrNull() ?: Int.MAX_VALUE }
        if (propositions.isEmpty()) return

        graph.nodes.firstOrNull { node -> node.id == "P0" }?.let { node ->
            appendLine("  { rank=min; ${node.id.dotId()}; }")
        }
        propositions.chunked(5).forEach { chunk -> appendRankSame(chunk.map(EducationalNode::id)) }
        appendInvisibleChain(propositions.map(EducationalNode::id))
    }

    private fun StringBuilder.appendPredicateRanks(graph: EducationalGraph) {
        val relationPredicates = graph.nodes
            .filter { node -> node.type == EducationalNodeType.PREDICATE && node.originalKey?.matches(Regex("R\\d+", RegexOption.IGNORE_CASE)) == true }
            .sortedBy { node -> node.originalKey?.drop(1)?.toIntOrNull() ?: Int.MAX_VALUE }
        if (relationPredicates.isEmpty()) return

        relationPredicates.chunked(4).forEach { chunk -> appendRankSame(chunk.map(EducationalNode::id)) }
        relationPredicates.chunked(4).forEach { chunk -> appendInvisibleChain(chunk.map(EducationalNode::id)) }
    }

    private fun StringBuilder.appendFrameRanks(graph: EducationalGraph) {
        val eventFrames = graph.nodes
            .filter { node ->
                node.type == EducationalNodeType.EVENT_FRAME &&
                    node.originalKey?.matches(Regex("R\\d+", RegexOption.IGNORE_CASE)) == true
            }
            .sortedBy { node -> node.originalKey?.drop(1)?.toIntOrNull() ?: Int.MAX_VALUE }
        eventFrames.chunked(4).forEach { chunk -> appendRankSame(chunk.map(EducationalNode::id)) }

        val characteristicFrames = graph.nodes
            .filter { node -> node.type == EducationalNodeType.CHARACTERISTIC_FRAME }
        characteristicFrames.chunked(5).forEach { chunk -> appendRankSame(chunk.map(EducationalNode::id)) }
    }

    private fun StringBuilder.appendKnownInstanceRanks(graph: EducationalGraph) {
        val ids = graph.nodes.associateBy { node -> node.label.lowercase() }
        listOf(
            listOf("petrov", "anna", "gregory", "mephi"),
            listOf("kotlinbackend"),
            listOf("groupb23514", "lectureintro", "assignmentone"),
            listOf("slidesintro", "annasubmissionone", "chatmessageone"),
        ).forEach { labels ->
            appendRankSame(labels.mapNotNull { label -> ids[label]?.id })
        }
    }

    private fun StringBuilder.appendConceptRanks(graph: EducationalGraph) {
        val ids = graph.nodes.associateBy { node -> node.label.lowercase() }
        listOf(
            listOf("student", "teacher", "course", "lecture", "learningmaterial", "assignment", "submission", "organization", "group", "message"),
            listOf("user", "learningcontent"),
            listOf("person"),
        ).forEach { labels ->
            appendRankSame(labels.mapNotNull { label -> ids[label]?.id })
        }
    }

    private fun StringBuilder.appendRankSame(ids: List<String>) {
        if (ids.size < 2) return
        appendLine("  { rank=same; ${ids.joinToString("; ") { it.dotId() }}; }")
    }

    private fun StringBuilder.appendInvisibleChain(ids: List<String>) {
        if (ids.size < 2) return
        appendLine("  edge [style=\"invis\", weight=\"10\"];")
        appendLine("  ${ids.joinToString(" -> ") { it.dotId() }};")
        appendLine("  edge [style=\"solid\", weight=\"1\"];")
    }

    private fun StringBuilder.appendCluster(cluster: String, nodes: List<EducationalNode>): List<String> {
        if (nodes.isEmpty()) return emptyList()

        appendLine("  subgraph cluster_${cluster.dotName()} {")
        appendLine("    label=${cluster.clusterLabel().dotValue()};")
        appendLine("    color=\"black\";")
        appendLine("    style=\"rounded\";")
        appendLine("    penwidth=\"0.8\";")
        nodes.forEach { node -> appendNode(node, indent = "    ") }
        appendLine("  }")
        return nodes.map(EducationalNode::id)
    }

    private fun StringBuilder.appendNode(node: EducationalNode, indent: String) {
        val attributes = profile.nodeAttributes(node)
        appendLine("$indent${node.id.dotId()} ${nodeAttributes(attributes)};")
    }

    private fun nodeAttributes(attributes: DotAttributes): String {
        val values = attributes.values.toMutableMap()
        val rendered = mutableListOf<String>()
        attributes.htmlLabel?.let { htmlLabel ->
            values.remove("label")
            rendered += "label=<$htmlLabel>"
        }
        rendered += values.map { (key, value) -> "$key=${value.dotValue()}" }
        return rendered.joinToString(separator = ", ", prefix = "[", postfix = "]")
    }

    private fun edgeAttributes(edge: EducationalEdge): String =
        profile.edgeAttributes(edge)
            .map { (key, value) -> "$key=${value.dotValue()}" }
            .joinToString(separator = ", ", prefix = "[", postfix = "]")
}

private fun String.dotEndpoint(port: String?): String =
    dotId() + port?.let { ":${it.dotName()}" }.orEmpty()

private fun String.dotId(): String =
    dotValue()

private fun String.dotValue(): String =
    "\"${replace("\\", "\\\\").replace("\"", "\\\"")}\""

private fun String.dotName(): String =
    map { char -> if (char.isLetterOrDigit() || char == '_') char else '_' }
        .joinToString("")
        .ifBlank { "node" }

private fun String.clusterLabel(): String =
    when (this) {
        "concepts" -> "Concepts"
        "isa" -> "ISA"
        "predicates" -> "Predicates"
        "frames" -> "Frames"
        "characteristics" -> "Characteristic frames"
        "events" -> "Event frames"
        "variables" -> "Variables"
        else -> replaceFirstChar { char -> char.uppercase() }
    }
