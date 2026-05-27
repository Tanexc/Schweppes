package ru.mephi.schweppes.tool.sneps.domain.service

import ru.mephi.schweppes.tool.sneps.domain.model.NodeId
import ru.mephi.schweppes.tool.sneps.domain.model.SemanticNode
import ru.mephi.schweppes.tool.sneps.domain.model.SnepsPath
import ru.mephi.schweppes.tool.sneps.domain.model.UnitPath

class PathEvaluator(
    private val nodeProvider: () -> Collection<SemanticNode>
) {
    fun follow(start: Set<NodeId>, path: SnepsPath): Set<NodeId> = when (path) {
        is SnepsPath.Unit -> followUnit(start, path.unitPath)
        is SnepsPath.Compose -> path.paths.fold(start) { current, part -> follow(current, part) }
        is SnepsPath.Or -> path.paths.flatMapTo(linkedSetOf()) { follow(start, it) }
        is SnepsPath.And -> path.paths.map { follow(start, it) }.reduceOrNull { acc, set -> acc.intersect(set) } ?: emptySet()
        is SnepsPath.Not -> allNodeIds() - follow(start, path.path)
        is SnepsPath.KStar -> closure(start, path.path, includeStart = true)
        is SnepsPath.KPlus -> closure(start, path.path, includeStart = false)
        is SnepsPath.RelativeComplement -> follow(start, path.include) - follow(start, path.exclude)
        is SnepsPath.IrreflexiveRestrict -> follow(start, path.path) - start
        is SnepsPath.DomainRestrict -> start.filterTo(linkedSetOf()) { node -> path.node in follow(setOf(node), path.restriction) }
            .let { follow(it, path.path) }
        is SnepsPath.RangeRestrict -> follow(start, path.path).filterTo(linkedSetOf()) { node -> path.node in follow(setOf(node), path.restriction) }
    }

    private fun followUnit(start: Set<NodeId>, unitPath: UnitPath): Set<NodeId> {
        val nodes = nodeProvider().associateBy { it.id }
        return when (unitPath) {
            is UnitPath.Forward -> start.flatMapTo(linkedSetOf()) { nodes[it]?.outgoing?.get(unitPath.relation).orEmpty() }
            is UnitPath.Converse -> {
                val result = linkedSetOf<NodeId>()
                nodeProvider().forEach { node ->
                    if (node.outgoing[unitPath.relation].orEmpty().any { it in start }) result.add(node.id)
                }
                result
            }
        }
    }

    private fun closure(start: Set<NodeId>, path: SnepsPath, includeStart: Boolean): Set<NodeId> {
        val result = linkedSetOf<NodeId>()
        val frontier = ArrayDeque<NodeId>()
        if (includeStart) result.addAll(start)
        start.forEach(frontier::add)
        while (frontier.isNotEmpty()) {
            val current = frontier.removeFirst()
            follow(setOf(current), path).forEach { next ->
                if (result.add(next)) frontier.add(next)
            }
        }
        return result
    }

    private fun allNodeIds(): Set<NodeId> = nodeProvider().mapTo(linkedSetOf()) { it.id }
}
