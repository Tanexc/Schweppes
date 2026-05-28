package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

/**
 * Spec-aligned sealed node hierarchy. This co-exists with [SemanticNode] which is the
 * canonical runtime representation used by [ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine].
 * The hierarchy below is provided for callers (UI / SNePSUL builders / serializers) that need
 * to work with a typed model where the kind is encoded in the class itself.
 */
@Serializable
sealed class SnepsNode {
    abstract val id: NodeId
    abstract val label: String

    fun asSemantic(outgoing: Map<RelationName, Set<NodeId>> = emptyMap(), assertedIn: Set<ContextName> = emptySet()): SemanticNode =
        SemanticNode(id = id, kind = kind(), displayName = label, outgoing = outgoing, assertedIn = assertedIn)

    fun kind(): NodeKind = when (this) {
        is BaseNode -> NodeKind.Base
        is VariableNode -> NodeKind.Variable
        is MolecularNode -> NodeKind.Molecular
        is PatternNode -> NodeKind.Pattern
        is ActNode -> NodeKind.Act
    }
}

/** Atomic, individual constant node. */
@Serializable
data class BaseNode(
    override val id: NodeId,
    override val label: String = id.value
) : SnepsNode()

/** Free or quantified variable node. */
@Serializable
data class VariableNode(
    override val id: NodeId,
    override val label: String = id.value,
    val variableName: String = id.value
) : SnepsNode()

/**
 * Closed structural node with no free variables. Equality is *structural* and based on the
 * sorted wires only, so that the SNePS Uniqueness Principle is preserved across calls.
 */
@Serializable
data class MolecularNode(
    override val id: NodeId,
    override val label: String = id.value,
    val wires: List<Wire> = emptyList()
) : SnepsNode(), PropositionNode {
    fun structuralKey(): String = Wire.canonicalKey(wires)

    override fun equals(other: Any?): Boolean {
        if (other !is MolecularNode) return false
        return structuralKey() == other.structuralKey()
    }

    override fun hashCode(): Int = structuralKey().hashCode()
}

/** Open structural node containing variable slots. */
@Serializable
data class PatternNode(
    override val id: NodeId,
    override val label: String = id.value,
    val wires: List<Wire> = emptyList(),
    val variableSlots: List<String> = emptyList()
) : SnepsNode() {
    fun structuralKey(): String = Wire.canonicalKey(wires) + "|vars=" + variableSlots.sorted().joinToString(",")
}

/** Node representing an executable SNeRE action. */
@Serializable
data class ActNode(
    override val id: NodeId,
    override val label: String = id.value,
    val actionName: String,
    val args: List<NodeId> = emptyList()
) : SnepsNode()

/** Marker for nodes that can be asserted in a context (molecular and rule nodes). */
interface PropositionNode

/**
 * A labeled wire fanning out from a molecular/pattern node to one or more fillers.
 * The filler set is rendered with a stable ordering (by [NodeId.value]) for hashing/serialization.
 */
@Serializable
data class Wire(
    val relation: Relation,
    val fillers: Set<NodeId>
) {
    val orderedFillers: List<NodeId> get() = fillers.sortedBy { it.value }

    companion object {
        fun canonicalKey(wires: List<Wire>): String = wires
            .sortedBy { it.relation.name }
            .joinToString("|") { wire ->
                wire.relation.name + ":" + wire.orderedFillers.joinToString(",") { it.value }
            }
    }
}

/** Definition of a labeled arc that may have an inverse "converse" name and a predefined flag. */
@Serializable
data class Relation(
    val name: String,
    val converse: String? = null,
    val isPredefined: Boolean = false
)

/** Lightweight alias used by graph adapters that only care about the arc name. */
@Serializable
data class ArcLabel(val name: String)

/**
 * A directional edge between two nodes carrying a relation label.
 * Used by the incoming/outgoing arc indices in the knowledge base.
 */
@Serializable
data class Arc(
    val source: NodeId,
    val target: NodeId,
    val relation: String
)

/**
 * Spec-shaped path expression. Mirrors [SnepsPath] one-to-one but introduces the
 * additional combinators required by the SNePSUL specification (`exception`, `+`, `&`, `-`,
 * `asserted` marker). It can be converted to/from [SnepsPath] via [PathExpressions].
 */
@Serializable
sealed interface PathExpression {
    @Serializable
    data class Forward(val relation: String) : PathExpression

    @Serializable
    data class Converse(val relation: String) : PathExpression

    @Serializable
    data class Compose(val parts: List<PathExpression>) : PathExpression

    @Serializable
    data class Or(val parts: List<PathExpression>) : PathExpression

    @Serializable
    data class And(val parts: List<PathExpression>) : PathExpression

    @Serializable
    data class Not(val expression: PathExpression) : PathExpression

    @Serializable
    data class KStar(val expression: PathExpression) : PathExpression

    @Serializable
    data class KPlus(val expression: PathExpression) : PathExpression

    @Serializable
    data class RelativeComplement(val include: PathExpression, val exclude: PathExpression) : PathExpression

    @Serializable
    data class IrreflexiveRestrict(val expression: PathExpression) : PathExpression

    @Serializable
    data class Exception(val expression: PathExpression, val except: PathExpression) : PathExpression

    @Serializable
    data class DomainRestrict(val restriction: PathExpression, val node: NodeId, val expression: PathExpression) : PathExpression

    @Serializable
    data class RangeRestrict(val expression: PathExpression, val restriction: PathExpression, val node: NodeId) : PathExpression

    /** `union(A, B)` corresponds to SNePSUL `+`. */
    @Serializable
    data class Union(val parts: List<PathExpression>) : PathExpression

    /** `intersect(A, B)` corresponds to SNePSUL `&`. */
    @Serializable
    data class Intersect(val parts: List<PathExpression>) : PathExpression

    /** `difference(A, B)` corresponds to SNePSUL `-`. */
    @Serializable
    data class Difference(val include: PathExpression, val exclude: PathExpression) : PathExpression

    /** `asserted` marker — restricts the result of [expression] to asserted nodes only. */
    @Serializable
    data class Asserted(val expression: PathExpression) : PathExpression
}

object PathExpressions {
    fun toSnepsPath(expression: PathExpression): SnepsPath = when (expression) {
        is PathExpression.Forward -> SnepsPath.Unit(UnitPath.Forward(RelationName(expression.relation)))
        is PathExpression.Converse -> SnepsPath.Unit(UnitPath.Converse(RelationName(expression.relation)))
        is PathExpression.Compose -> SnepsPath.Compose(expression.parts.map(::toSnepsPath))
        is PathExpression.Or -> SnepsPath.Or(expression.parts.map(::toSnepsPath))
        is PathExpression.And -> SnepsPath.And(expression.parts.map(::toSnepsPath))
        is PathExpression.Not -> SnepsPath.Not(toSnepsPath(expression.expression))
        is PathExpression.KStar -> SnepsPath.KStar(toSnepsPath(expression.expression))
        is PathExpression.KPlus -> SnepsPath.KPlus(toSnepsPath(expression.expression))
        is PathExpression.RelativeComplement -> SnepsPath.RelativeComplement(toSnepsPath(expression.include), toSnepsPath(expression.exclude))
        is PathExpression.IrreflexiveRestrict -> SnepsPath.IrreflexiveRestrict(toSnepsPath(expression.expression))
        is PathExpression.Exception -> SnepsPath.RelativeComplement(toSnepsPath(expression.expression), toSnepsPath(expression.except))
        is PathExpression.DomainRestrict -> SnepsPath.DomainRestrict(toSnepsPath(expression.restriction), expression.node, toSnepsPath(expression.expression))
        is PathExpression.RangeRestrict -> SnepsPath.RangeRestrict(toSnepsPath(expression.expression), toSnepsPath(expression.restriction), expression.node)
        is PathExpression.Union -> SnepsPath.Or(expression.parts.map(::toSnepsPath))
        is PathExpression.Intersect -> SnepsPath.And(expression.parts.map(::toSnepsPath))
        is PathExpression.Difference -> SnepsPath.RelativeComplement(toSnepsPath(expression.include), toSnepsPath(expression.exclude))
        is PathExpression.Asserted -> toSnepsPath(expression.expression) // restriction handled at evaluator level
    }
}
