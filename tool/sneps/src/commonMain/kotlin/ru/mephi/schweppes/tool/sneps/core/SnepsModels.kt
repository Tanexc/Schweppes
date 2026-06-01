package ru.mephi.schweppes.tool.sneps.core

internal data class SnepsNode(
    val name: String,
    val wires: List<SnepsWire>,
    var asserted: Boolean,
    var origin: SnepsNodeOrigin = SnepsNodeOrigin.ASSERTED,
) {
    val displayName: String
        get() = name + if (asserted) "!" else ""

    fun describe(): String =
        wires.normalized()
            .joinToString(separator = " ", prefix = "($displayName ", postfix = ")") { wire ->
                wire.values.joinToString(separator = " ", prefix = "(${wire.relation.uppercase()} ", postfix = ")") { it.uppercase() }
            }
}

internal enum class SnepsNodeOrigin {
    ASSERTED,
    BUILT,
    INFERRED,
    QUERY_REDUCTION,
    RULE,
}

internal data class SnepsWire(
    val relation: String,
    val values: List<String>
)

internal data class SnepsSnapshot(
    val relations: List<String>,
    val definedRelations: List<String>,
    val frames: List<SnepsCaseFrame>,
    val nodes: List<SnepsNode>,
)

internal data class SnepsCaseFrame(
    val name: String,
    val relations: List<String>,
    val description: String? = null,
) {
    init {
        require(relations.isNotEmpty()) { "Frame $name must contain at least one relation" }
        require(relations.drop(1).all { !it.equals("nil", ignoreCase = true) }) {
            "Only the first relation in frame $name may be nil"
        }
    }

    val predicateRelation: String? =
        relations.first().takeUnless { it.equals("nil", ignoreCase = true) }

    val argumentRelations: List<String> =
        relations.drop(1)

    val concreteRelations: List<String> =
        relations.filterNot { it.equals("nil", ignoreCase = true) }

    fun instantiate(arguments: List<PatternTerm>): List<PatternWire> {
        require(arguments.size == argumentRelations.size) {
            "Frame $name expects ${argumentRelations.size} arguments, got ${arguments.size}"
        }

        return buildList {
            predicateRelation?.let { relation ->
                add(PatternWire(relation, listOf(PatternTerm.Constant(name))))
            }
            argumentRelations.zip(arguments).forEach { (relation, argument) ->
                add(PatternWire(relation, listOf(argument)))
            }
        }
    }

    fun describe(): String =
        buildString {
            append(name.uppercase())
            append(" ")
            append(relations.joinToString(separator = " ", prefix = "(", postfix = ")") { it.uppercase() })
            if (!description.isNullOrBlank()) {
                append(" ")
                append('"')
                append(description)
                append('"')
            }
        }
}

internal data class PatternWire(
    val relation: String,
    val values: List<PatternTerm>
) {
    fun matches(wires: List<SnepsWire>): Boolean {
        val candidate = wires.firstOrNull { it.relation.equals(relation, ignoreCase = true) } ?: return false
        return matchTerms(values, candidate.values, emptyMap()) != null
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
    val wires: List<SnepsWire>,
    val node: SnepsNode,
    val derived: Boolean
) {
    val signature: String = wires.signature()

    companion object {
        fun from(node: SnepsNode, derived: Boolean): SnepsFact =
            SnepsFact(
                wires = node.wires,
                node = node,
                derived = derived
            )
    }
}

internal data class PatternFact(
    val wires: List<PatternWire>
) {
    fun match(fact: SnepsFact, bindings: Map<String, String>): Map<String, String>? =
        matchWires(wires, fact.wires, bindings)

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
        return SnepsFactDraft(wires = instantiatedWires)
    }

    companion object {
        fun from(wires: List<PatternWire>): PatternFact =
            PatternFact(wires = wires)
    }
}

internal data class SnepsFactDraft(
    val wires: List<SnepsWire>
) {
    val signature: String = wires.signature()
}

internal data class SnepsRule(
    val antecedents: List<PatternFact>,
    val consequents: List<PatternFact>
)

internal fun List<SnepsWire>.signature(): String =
    normalized().joinToString("|") { wire ->
        wire.relation.lowercase() + "=" + wire.values.joinToString(",") { it.lowercase() }
    }

private fun List<SnepsWire>.normalized(): List<SnepsWire> =
    sortedBy { it.relation.uppercase() }
        .map { wire -> wire.copy(values = wire.values.sortedBy(String::uppercase)) }

private fun matchWires(
    patternWires: List<PatternWire>,
    factWires: List<SnepsWire>,
    bindings: Map<String, String>
): Map<String, String>? {
    var result = bindings
    patternWires.forEach { patternWire ->
        val factWire = factWires.firstOrNull { it.relation.equals(patternWire.relation, ignoreCase = true) }
            ?: return null
        result = matchTerms(patternWire.values, factWire.values, result) ?: return null
    }
    return result
}

private fun matchTerms(
    patternTerms: List<PatternTerm>,
    factValues: List<String>,
    bindings: Map<String, String>
): Map<String, String>? {
    fun walk(
        index: Int,
        remainingValues: List<String>,
        currentBindings: Map<String, String>
    ): Map<String, String>? {
        if (index == patternTerms.size) return currentBindings

        remainingValues.forEachIndexed { valueIndex, value ->
            val nextBindings = patternTerms[index].bind(value, currentBindings) ?: return@forEachIndexed
            val nextValues = remainingValues.filterIndexed { indexToKeep, _ -> indexToKeep != valueIndex }
            val result = walk(index + 1, nextValues, nextBindings)
            if (result != null) return result
        }

        return null
    }

    return walk(0, factValues, bindings)
}

private fun PatternTerm.bind(value: String, bindings: Map<String, String>): Map<String, String>? =
    when (this) {
        is PatternTerm.Constant -> bindings.takeIf { this.value.equals(value, ignoreCase = true) }
        is PatternTerm.Variable -> {
            val bound = bindings[name]
            when {
                bound == null -> bindings + (name to value)
                bound.equals(value, ignoreCase = true) -> bindings
                else -> null
            }
        }
    }
