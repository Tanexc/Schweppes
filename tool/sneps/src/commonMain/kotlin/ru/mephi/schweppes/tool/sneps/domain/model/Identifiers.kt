package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class NodeId(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class RelationName(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class ContextName(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class ConceptName(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class IndividualName(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class FrameName(val value: String) {
    override fun toString(): String = value
}

@Serializable
@JvmInline
value class FrameInstanceName(val value: String) {
    override fun toString(): String = value
}

object SnepsDefaults {
    val DefaultContext = ContextName("default-defaultct")
}
