package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*

object FeatureCoverageCatalog {
    fun current(): List<FeatureCoverageItem> = listOf(
        FeatureCoverageItem("SNePSUL", "S-expression tokenizer, comments, strings, relation/node-set pairs", FeatureStatus.Implemented),
        FeatureCoverageItem("SNePSUL", "Core commands define/undefine/assert/build/add/find/findassert/deduce/describe/dump/show/demo", FeatureStatus.ImplementedWithKnownDifferences, "Output formatting is Kotlin-native, not byte-for-byte ACL output."),
        FeatureCoverageItem("SNePSUL", "All documented path expressions", FeatureStatus.ImplementedWithKnownDifferences, "Path AST is complete; asserted-node marker ! is parsed structurally through compose filtering and needs exact context semantics in corpus tests."),
        FeatureCoverageItem("SNePSLOG", "WFF parser, ask/askwh/askifnot, define-frame, define-path, modes 1/2/3", FeatureStatus.ImplementedWithKnownDifferences),
        FeatureCoverageItem("SNIP", "Agenda/channel/process model with requests/reports/trace", FeatureStatus.ImplementedWithKnownDifferences, "Model exists; exact SNePS process scheduling requires golden demo calibration."),
        FeatureCoverageItem("SNeBR", "Support sets, contradictions, restrictions, culprit candidates", FeatureStatus.ImplementedWithKnownDifferences),
        FeatureCoverageItem("SNeRE", "Execution cycle with primitive/complex acts, plans, goals, preconditions, effects", FeatureStatus.ImplementedWithKnownDifferences),
        FeatureCoverageItem("SNaLPS", "GATN model, lexicon, parser tree, surface generation hook", FeatureStatus.ImplementedWithKnownDifferences),
        FeatureCoverageItem("UI", "Canvas graph, node inspector, frame editor, inference journal, demo replay facade", FeatureStatus.Implemented),
        FeatureCoverageItem("Import/export", "JSON snapshot, DOT, GraphML, outnet-like text export", FeatureStatus.ImplementedWithKnownDifferences, "Binary/native SNePS2 outnet round-trip needs corpus-specific migration rules.")
    )
}
