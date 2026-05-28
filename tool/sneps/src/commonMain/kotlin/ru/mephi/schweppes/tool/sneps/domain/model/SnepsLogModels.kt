package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class SnepsLogMode {
    Mode1,
    Mode2,
    Mode3
}

@Serializable
sealed interface SnepsLogCommand {
    @Serializable
    data class AssertWff(val wff: SnepsLogWff, val activate: Boolean = false) : SnepsLogCommand

    @Serializable
    data class Ask(val wff: SnepsLogWff, val positiveLimit: Int? = null, val negativeLimit: Int? = null) : SnepsLogCommand

    @Serializable
    data class AskIfNot(val wff: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data class AskWh(val wff: SnepsLogWff, val askNot: Boolean = false) : SnepsLogCommand

    @Serializable
    data class AskWhNot(val wff: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data class Activate(val wff: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data class ActivateBang(val wff: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data object ClearInfer : SnepsLogCommand

    @Serializable
    data object ClearKb : SnepsLogCommand

    @Serializable
    data class DefineFrame(val name: String, val relations: List<String>, val gloss: String? = null) : SnepsLogCommand

    @Serializable
    data class DefinePath(val relation: String, val path: SnepsPath) : SnepsLogCommand

    @Serializable
    data class DescribeTerms(val patterns: List<String> = emptyList()) : SnepsLogCommand

    @Serializable
    data object ListTerms : SnepsLogCommand

    @Serializable
    data object ListWffs : SnepsLogCommand

    @Serializable
    data class SetContext(val contextName: String) : SnepsLogCommand

    @Serializable
    data class AddToContext(val contextName: String, val wff: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data class RemoveFromContext(val contextName: String, val wff: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data class SetDefaultContext(val contextName: String) : SnepsLogCommand

    @Serializable
    data class SetMode(val mode: SnepsLogMode, val preserveRelations: Boolean = false) : SnepsLogCommand

    @Serializable
    data object SetMode1 : SnepsLogCommand

    @Serializable
    data object SetMode2 : SnepsLogCommand

    @Serializable
    data object SetMode3 : SnepsLogCommand

    @Serializable
    data class Show(val patterns: List<SnepsLogWff> = emptyList()) : SnepsLogCommand

    @Serializable
    data class Perform(val act: SnepsLogWff) : SnepsLogCommand

    @Serializable
    data object Normal : SnepsLogCommand

    @Serializable
    data object Expert : SnepsLogCommand

    @Serializable
    data object Unlabeled : SnepsLogCommand

    @Serializable
    data class Load(val filePath: String) : SnepsLogCommand

    @Serializable
    data class RawSnepsUl(val source: String) : SnepsLogCommand
}

@Serializable
sealed interface SnepsLogWff {
    @Serializable
    data class Atomic(val functor: String, val arguments: List<SnepsLogWff> = emptyList()) : SnepsLogWff

    @Serializable
    data class Variable(val name: String) : SnepsLogWff

    @Serializable
    data class Negated(val value: SnepsLogWff) : SnepsLogWff

    @Serializable
    data class Infix(val operator: SnepsLogInfixOperator, val terms: List<SnepsLogWff>) : SnepsLogWff

    @Serializable
    data class Entailment(val kind: SnepsLogEntailmentKind, val antecedents: List<SnepsLogWff>, val consequents: List<SnepsLogWff>) : SnepsLogWff

    @Serializable
    data class AndOr(val min: Int, val max: Int, val arguments: List<SnepsLogWff>) : SnepsLogWff

    @Serializable
    data class Threshold(val min: Int, val max: Int?, val arguments: List<SnepsLogWff>) : SnepsLogWff

    @Serializable
    data class Universal(val variables: List<String>, val body: SnepsLogWff) : SnepsLogWff

    @Serializable
    data class NumericalExists(
        val min: Int?,
        val max: Int?,
        val total: Int?,
        val variables: List<String>,
        val restrictions: List<SnepsLogWff>,
        val body: List<SnepsLogWff>
    ) : SnepsLogWff
}

@Serializable
enum class SnepsLogInfixOperator {
    And,
    Or,
    Equivalent
}

@Serializable
enum class SnepsLogEntailmentKind {
    AndEntailment,
    OrEntailment,
    BiConditional,
    NumericalEntailment
}

@Serializable
data class SnepsLogExecutionResult(
    val command: SnepsLogCommand,
    val output: List<String>,
    val snapshot: SnepsSnapshot
)
