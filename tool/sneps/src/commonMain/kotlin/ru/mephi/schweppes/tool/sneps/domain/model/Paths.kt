package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface UnitPath {
    val relation: RelationName

    @Serializable
    data class Forward(override val relation: RelationName) : UnitPath

    @Serializable
    data class Converse(override val relation: RelationName) : UnitPath
}

@Serializable
sealed interface SnepsPath {
    @Serializable
    data class Unit(val unitPath: UnitPath) : SnepsPath

    @Serializable
    data class Compose(val paths: List<SnepsPath>) : SnepsPath

    @Serializable
    data class Or(val paths: List<SnepsPath>) : SnepsPath

    @Serializable
    data class And(val paths: List<SnepsPath>) : SnepsPath

    @Serializable
    data class Not(val path: SnepsPath) : SnepsPath

    @Serializable
    data class KStar(val path: SnepsPath) : SnepsPath

    @Serializable
    data class KPlus(val path: SnepsPath) : SnepsPath

    @Serializable
    data class RelativeComplement(val include: SnepsPath, val exclude: SnepsPath) : SnepsPath

    @Serializable
    data class IrreflexiveRestrict(val path: SnepsPath) : SnepsPath

    @Serializable
    data class DomainRestrict(val restriction: SnepsPath, val node: NodeId, val path: SnepsPath) : SnepsPath

    @Serializable
    data class RangeRestrict(val path: SnepsPath, val restriction: SnepsPath, val node: NodeId) : SnepsPath
}
