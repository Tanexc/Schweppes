package ru.mephi.schweppes.tool.sneps

internal data class SnepsNode(
    val name: String,
    val wires: List<SnepsWire>,
    var asserted: Boolean
) {
    val displayName: String
        get() = name + if (asserted) "!" else ""

    fun describe(): String =
        wires.normalized()
            .joinToString(separator = " ", prefix = "($displayName ", postfix = ")") { wire ->
                wire.values.joinToString(separator = " ", prefix = "(${wire.relation.snepsCase()} ", postfix = ")") { it.snepsCase() }
            }
}

internal data class SnepsWire(
    val relation: String,
    val values: List<String>
)

internal data class PatternWire(
    val relation: String,
    val values: List<PatternTerm>
) {
    fun matches(wires: List<SnepsWire>): Boolean {
        val candidate = wires.firstOrNull { it.relation.equals(relation, ignoreCase = true) } ?: return false
        return values.all { expected ->
            candidate.values.any { actual -> expected.matches(actual) }
        }
    }
}

internal sealed interface PatternTerm {
    data class Constant(val value: String) : PatternTerm
    data class Variable(val name: String) : PatternTerm

    fun matches(actual: String): Boolean =
        when (this) {
            is Constant -> value.equals(actual, ignoreCase = true)
            is Variable -> true
        }

    fun asNodeName(): String =
        when (this) {
            is Constant -> value
            is Variable -> "*$name"
        }
}

internal data class SnepsFact(
    val predicate: String,
    val arguments: List<String>,
    val wires: List<SnepsWire>,
    val node: SnepsNode,
    val derived: Boolean
) {
    val signature: String =
        predicate.lowercase() + arguments.joinToString(prefix = "(", postfix = ")") { it.lowercase() }

    companion object {
        fun from(node: SnepsNode, derived: Boolean): SnepsFact {
            val normalized = NormalizedFact.from(node.wires)
            return SnepsFact(
                predicate = normalized.predicate,
                arguments = normalized.arguments,
                wires = node.wires,
                node = node,
                derived = derived
            )
        }
    }
}

internal data class PatternFact(
    val predicate: String,
    val arguments: List<PatternTerm>,
    val wires: List<PatternWire>
) {
    fun match(fact: SnepsFact, bindings: Map<String, String>): Map<String, String>? {
        if (!predicate.equals(fact.predicate, ignoreCase = true)) return null
        if (arguments.size != fact.arguments.size) return null

        val result = bindings.toMutableMap()
        arguments.zip(fact.arguments).forEach { (expected, actual) ->
            when (expected) {
                is PatternTerm.Constant -> if (!expected.value.equals(actual, ignoreCase = true)) return null
                is PatternTerm.Variable -> {
                    val bound = result[expected.name]
                    if (bound == null) result[expected.name] = actual
                    else if (!bound.equals(actual, ignoreCase = true)) return null
                }
            }
        }
        return result
    }

    fun matchQuery(query: List<PatternWire>): Map<String, String>? {
        val result = mutableMapOf<String, String>()

        for (queryWire in query) {
            val consequentWire = wires.firstOrNull { it.relation.equals(queryWire.relation, ignoreCase = true) }
                ?: return null

            for (queryValue in queryWire.values) {
                val matched = consequentWire.values.any { consequentValue ->
                    when {
                        queryValue is PatternTerm.Variable -> true
                        consequentValue is PatternTerm.Constant && queryValue is PatternTerm.Constant ->
                            consequentValue.value.equals(queryValue.value, ignoreCase = true)
                        consequentValue is PatternTerm.Variable && queryValue is PatternTerm.Constant -> {
                            val bound = result[consequentValue.name]
                            if (bound == null) {
                                result[consequentValue.name] = queryValue.value
                                true
                            } else {
                                bound.equals(queryValue.value, ignoreCase = true)
                            }
                        }
                        consequentValue is PatternTerm.Variable && queryValue is PatternTerm.Variable -> true
                        else -> false
                    }
                }
                if (!matched) return null
            }
        }

        return result
    }

    fun instantiate(bindings: Map<String, String>): SnepsFactDraft {
        val instantiatedWires = wires.map { wire ->
            SnepsWire(
                relation = wire.relation,
                values = wire.values.map { term ->
                    when (term) {
                        is PatternTerm.Constant -> term.value
                        is PatternTerm.Variable -> bindings[term.name] ?: term.asNodeName()
                    }
                }
            )
        }
        val normalized = NormalizedFact.from(instantiatedWires)
        return SnepsFactDraft(
            predicate = normalized.predicate,
            arguments = normalized.arguments,
            wires = instantiatedWires
        )
    }

    companion object {
        fun from(wires: List<PatternWire>): PatternFact {
            val normalized = NormalizedPatternFact.from(wires)
            return PatternFact(
                predicate = normalized.predicate,
                arguments = normalized.arguments,
                wires = wires
            )
        }
    }
}

internal data class SnepsFactDraft(
    val predicate: String,
    val arguments: List<String>,
    val wires: List<SnepsWire>
) {
    val signature: String =
        predicate.lowercase() + arguments.joinToString(prefix = "(", postfix = ")") { it.lowercase() }
}

internal data class SnepsRule(
    val antecedents: List<PatternFact>,
    val consequents: List<PatternFact>
)

private data class NormalizedFact(
    val predicate: String,
    val arguments: List<String>
) {
    companion object {
        fun from(wires: List<SnepsWire>): NormalizedFact {
            fun value(relation: String): String? =
                wires.firstOrNull { it.relation.equals(relation, ignoreCase = true) }?.values?.firstOrNull()

            return when {
                value("instance") != null && value("concept") != null ->
                    NormalizedFact("instance/concept", listOf(value("instance").orEmpty(), value("concept").orEmpty()))
                value("sub-concept") != null && value("super-concept") != null ->
                    NormalizedFact("sub-concept/super-concept", listOf(value("sub-concept").orEmpty(), value("super-concept").orEmpty()))
                value("member") != null && value("class") != null ->
                    NormalizedFact("member/class", listOf(value("member").orEmpty(), value("class").orEmpty()))
                value("rel") != null && value("a1") != null && value("a2") != null ->
                    NormalizedFact(value("rel").orEmpty(), listOf(value("a1").orEmpty(), value("a2").orEmpty()))
                else -> NormalizedFact(
                    predicate = wires.joinToString("/") { it.relation },
                    arguments = wires.flatMap { it.values }
                )
            }
        }
    }
}

private data class NormalizedPatternFact(
    val predicate: String,
    val arguments: List<PatternTerm>
) {
    companion object {
        fun from(wires: List<PatternWire>): NormalizedPatternFact {
            fun value(relation: String): PatternTerm? =
                wires.firstOrNull { it.relation.equals(relation, ignoreCase = true) }?.values?.firstOrNull()

            return when {
                value("instance") != null && value("concept") != null ->
                    NormalizedPatternFact("instance/concept", listOf(value("instance")!!, value("concept")!!))
                value("sub-concept") != null && value("super-concept") != null ->
                    NormalizedPatternFact("sub-concept/super-concept", listOf(value("sub-concept")!!, value("super-concept")!!))
                value("member") != null && value("class") != null ->
                    NormalizedPatternFact("member/class", listOf(value("member")!!, value("class")!!))
                value("rel") != null && value("a1") != null && value("a2") != null ->
                    NormalizedPatternFact(value("rel")!!.asNodeName(), listOf(value("a1")!!, value("a2")!!))
                else -> NormalizedPatternFact(
                    predicate = wires.joinToString("/") { it.relation },
                    arguments = wires.flatMap { it.values }
                )
            }
        }
    }
}

internal fun List<SnepsWire>.signature(): String =
    normalized().joinToString("|") { wire ->
        wire.relation.lowercase() + "=" + wire.values.joinToString(",") { it.lowercase() }
    }

internal fun String.snepsCase(): String = uppercase()

private fun List<SnepsWire>.normalized(): List<SnepsWire> =
    sortedBy { it.relation.snepsCase() }
        .map { wire -> wire.copy(values = wire.values.sortedBy(String::snepsCase)) }
