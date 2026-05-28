package ru.mephi.schweppes.tool.sneps.domain.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface Term {
    fun render(): String

    @Serializable
    data class Constant(val name: String) : Term {
        override fun render(): String = name
    }

    @Serializable
    data class Variable(val name: String) : Term {
        override fun render(): String = "?$name"
    }

    @Serializable
    data class Compound(val functor: String, val arguments: List<Term>) : Term {
        override fun render(): String = "$functor(${arguments.joinToString(", ") { it.render() }})"
    }
}

fun String.asConstant(): Term.Constant = Term.Constant(this)

@Serializable
data class Atom(
    val predicate: String,
    val arguments: List<Term>,
    val positive: Boolean = true
) {
    fun substitute(substitution: Substitution): Atom = copy(arguments = arguments.map(substitution::apply))

    fun render(): String {
        val prefix = if (positive) "" else "not "
        return prefix + predicate + arguments.joinToString(prefix = "(", postfix = ")") { it.render() }
    }
}

@Serializable
data class Substitution(
    val bindings: Map<String, Term> = emptyMap()
) {
    fun bind(variable: Term.Variable, term: Term): Substitution? {
        if (term == variable) return this
        val existing = bindings[variable.name]
        if (existing != null) return if (existing == term) this else null
        if (occurs(variable, term)) return null
        return copy(bindings = bindings + (variable.name to term))
    }

    fun apply(term: Term): Term = when (term) {
        is Term.Constant -> term
        is Term.Variable -> bindings[term.name]?.let(::apply) ?: term
        is Term.Compound -> term.copy(arguments = term.arguments.map(::apply))
    }

    fun apply(atom: Atom): Atom = atom.substitute(this)

    private fun occurs(variable: Term.Variable, term: Term): Boolean = when (term) {
        is Term.Constant -> false
        is Term.Variable -> term.name == variable.name || bindings[term.name]?.let { occurs(variable, it) } == true
        is Term.Compound -> term.arguments.any { occurs(variable, it) }
    }
}

@Serializable
data class Rule(
    val name: String,
    val antecedents: List<Atom>,
    val consequents: List<Atom>,
    val kind: RuleKind = RuleKind.AndEntailment,
    val threshold: Int? = null
)

@Serializable
enum class RuleKind {
    AndEntailment,
    OrEntailment,
    NumericalEntailment,
    AndOrEntailment,
    ThresholdEntailment
}

@Serializable
data class AndOrConstraint(
    val id: String,
    val min: Int,
    val max: Int,
    val arguments: List<Atom>
)
