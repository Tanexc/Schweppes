package ru.mephi.schweppes.tool.sneps.graphviz.semantic

import ru.mephi.schweppes.tool.sneps.core.SnepsSnapshot
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportResult

internal class SnepsGraphvizExporter {
    fun export(snapshot: SnepsSnapshot, mode: GraphvizExportMode): GraphvizExportResult {
        require(mode != GraphvizExportMode.RAW_INTERNAL) {
            "RAW_INTERNAL export is produced by SnepsNetwork.toDot()."
        }

        val projected = SnepsSemanticGraphProjector().project(snapshot, mode)
        val normalized = SemanticRoleNormalizer().normalize(projected)
        val validationDiagnostics = SemanticGraphValidator().validate(normalized)
        val graph = normalized.copy(diagnostics = normalized.diagnostics + validationDiagnostics)
        val dot = GraphvizDotRenderer(GraphvizNotationProfile(mode)).render(graph)

        return GraphvizExportResult(
            dot = dot,
            diagnostics = graph.diagnostics.map(SemanticDiagnostic::render),
        )
    }
}
