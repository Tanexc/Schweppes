package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface SnepsUlCommand {
    @Serializable
    data class DefineRelations(val names: List<String>) : SnepsUlCommand

    @Serializable
    data class UndefineRelations(val names: List<String>) : SnepsUlCommand

    @Serializable
    data class ResetNet(val resetRelations: Boolean = false) : SnepsUlCommand

    @Serializable
    data class Build(val wires: List<SnepsWireSpec>) : SnepsUlCommand

    @Serializable
    data class Assert(val wires: List<SnepsWireSpec>, val context: String? = null, val forward: Boolean = false) : SnepsUlCommand

    @Serializable
    data class Erase(val nodes: List<String>, val silent: Boolean = false) : SnepsUlCommand

    @Serializable
    data class Find(val constraints: List<SnepsPathConstraint>, val assertedOnly: Boolean = false) : SnepsUlCommand

    @Serializable
    data class Deduce(val query: SnepsAtomSpec, val mode: DeduceMode = DeduceMode.Both, val limit: DeduceLimit? = null) : SnepsUlCommand

    @Serializable
    data class Describe(val targets: List<SnepsUlExpression> = emptyList(), val full: Boolean = false) : SnepsUlCommand

    @Serializable
    data class Dump(val targets: List<SnepsUlExpression> = emptyList()) : SnepsUlCommand

    @Serializable
    data class DefinePath(val relation: String, val path: SnepsPath) : SnepsUlCommand

    @Serializable
    data class UndefinePath(val relation: String) : SnepsUlCommand

    @Serializable
    data class SetContext(val name: String, val hypotheses: List<String> = emptyList()) : SnepsUlCommand

    @Serializable
    data class SetDefaultContext(val name: String) : SnepsUlCommand

    @Serializable
    data class AddToContext(val name: String, val nodes: List<String>) : SnepsUlCommand

    @Serializable
    data class RemoveFromContext(val name: String, val nodes: List<String>) : SnepsUlCommand

    @Serializable
    data class Demo(val file: String?, val pause: DemoPauseMode = DemoPauseMode.None) : SnepsUlCommand

    @Serializable
    data class InText(val file: String) : SnepsUlCommand

    @Serializable
    data class OutNet(val file: String) : SnepsUlCommand

    @Serializable
    data class InNet(val file: String) : SnepsUlCommand

    @Serializable
    data class Show(val targets: List<SnepsUlExpression> = emptyList(), val file: String? = null, val format: String? = null) : SnepsUlCommand

    @Serializable
    data class Perform(val act: SnepsAtomSpec) : SnepsUlCommand

    @Serializable
    data class Activate(val targets: List<SnepsUlExpression>) : SnepsUlCommand

    @Serializable
    data object ClearInfer : SnepsUlCommand

    @Serializable
    data object ListContexts : SnepsUlCommand

    @Serializable
    data object ListNodes : SnepsUlCommand

    @Serializable
    data class Raw(val command: String, val arguments: List<SnepsUlExpression>) : SnepsUlCommand
}

@Serializable
data class SnepsWireSpec(
    val relation: String,
    val targets: List<SnepsUlExpression>
)

@Serializable
data class SnepsPathConstraint(
    val path: SnepsPath,
    val target: SnepsUlExpression
)

@Serializable
data class SnepsAtomSpec(
    val predicate: String,
    val arguments: List<SnepsUlExpression>,
    val positive: Boolean = true
)

@Serializable
sealed interface SnepsUlExpression {
    @Serializable
    data class Symbol(val value: String) : SnepsUlExpression

    @Serializable
    data class Text(val value: String) : SnepsUlExpression

    @Serializable
    data class NodeSet(val values: List<SnepsUlExpression>) : SnepsUlExpression

    @Serializable
    data class Variable(val name: String, val kind: SnepsVariableKind) : SnepsUlExpression

    @Serializable
    data class CommandCall(val name: String, val arguments: List<SnepsUlExpression>) : SnepsUlExpression
}

@Serializable
enum class SnepsVariableKind {
    Query,
    Pattern,
    Base,
    Dereference
}

@Serializable
enum class DeduceMode {
    TrueOnly,
    FalseOnly,
    Wh,
    WhNot,
    Both
}

@Serializable
data class DeduceLimit(
    val positive: Int? = null,
    val negative: Int? = null
)

@Serializable
enum class DemoPauseMode {
    None,
    Before,
    BeforeVerbose,
    After,
    AfterVerbose,
    TopLevel
}

@Serializable
data class SnepsUlExecutionResult(
    val command: SnepsUlCommand,
    val output: List<String>,
    val errors: List<String> = emptyList(),
    val snapshot: SnepsSnapshot? = null
)
