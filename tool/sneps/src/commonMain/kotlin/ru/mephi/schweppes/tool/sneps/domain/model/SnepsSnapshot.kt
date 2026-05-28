package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SnepsSnapshot(
    val version: String = "1.0.0",
    val timestamp: Long = System.currentTimeMillis(),
    val nodes: List<SemanticNode>,
    val relations: List<RelationDefinition>,
    val contexts: List<NetworkContext>,
    val facts: List<Atom>,
    val derivedFacts: List<Atom>,
    val rules: List<Rule>,
    val andOrConstraints: List<AndOrConstraint>,
    val concepts: List<Concept>,
    val individuals: List<Individual>,
    val conceptIsa: List<InheritanceEdge>,
    val frames: List<FrameType>,
    val frameIsa: List<InheritanceEdge>,
    val frameInstances: List<FrameInstance>,
    val pathRules: Map<String, String>,
    val plans: List<PlanDefinition>,
    val goalPlans: List<GoalPlanDefinition>,
    val supports: List<SupportSet> = emptyList(),
    val restrictions: List<RestrictionSet> = emptyList(),
    val pathDefinitions: Map<String, SnepsPath> = emptyMap(),
    val snepsLogFrames: Map<String, SnepsLogCommand.DefineFrame> = emptyMap(),
    val uiLayout: UiLayout? = null
)

@Serializable
data class UiLayout(
    val nodePositions: Map<String, NodePosition> = emptyMap(),
    val canvasZoom: Double = 1.0,
    val canvasOffset: CanvasOffset = CanvasOffset(0.0, 0.0),
    val selectedNodes: List<String> = emptyList(),
    val visibleContexts: List<String> = emptyList()
)

@Serializable
data class NodePosition(
    val x: Double,
    val y: Double,
    val width: Double = 100.0,
    val height: Double = 60.0
)

@Serializable
data class CanvasOffset(
    val x: Double,
    val y: Double
)

@Serializable
data class InheritanceEdge(val child: String, val parent: String)

@Serializable
data class ScriptExecutionResult(
    val outputs: List<String>,
    val errors: List<ScriptExecutionError> = emptyList(),
    val snapshot: SnepsSnapshot? = null
)

@Serializable
data class ScriptExecutionError(
    val lineNumber: Int,
    val input: String,
    val message: String
)
