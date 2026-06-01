package ru.mephi.schweppes.tool.sneps.core

internal class SnepsNetwork {
    private val relations = linkedSetOf<String>()
    private val definedRelations = linkedSetOf<String>()
    private val framesByName = linkedMapOf<String, SnepsCaseFrame>()
    private val nodesBySignature = linkedMapOf<String, SnepsNode>()
    private val factsBySignature = linkedMapOf<String, SnepsFact>()
    private val rules = mutableListOf<SnepsRule>()
    private var nextMolecularIndex = 1

    fun reset(resetRelations: Boolean) {
        nodesBySignature.clear()
        factsBySignature.clear()
        rules.clear()
        nextMolecularIndex = 1
        if (resetRelations) {
            relations.clear()
            definedRelations.clear()
            framesByName.clear()
        }
    }

    fun defineRelations(names: List<String>) {
        relations += names
        definedRelations += names
    }

    fun undefineRelations(names: List<String>) {
        relations.removeAll(names.toSet())
        definedRelations.removeAll(names.toSet())
    }

    fun relations(): List<String> = relations.toList()

    fun defineFrame(frame: SnepsCaseFrame) {
        val existing = frame(frame.name)
        if (existing != null && existing.concreteRelations.normalizedRelations() != frame.concreteRelations.normalizedRelations()) {
            error("Frame ${frame.name} is already defined as (${existing.relations.joinToString(" ")})")
        }

        framesByName[frame.name.lowercase()] = frame
        defineRelations(frame.concreteRelations)
    }

    fun undefineFrame(name: String) {
        framesByName.remove(name.lowercase())
    }

    fun frame(name: String): SnepsCaseFrame? =
        framesByName[name.lowercase()]

    fun frames(): List<SnepsCaseFrame> =
        framesByName.values.toList()

    fun nodes(): List<SnepsNode> = nodesBySignature.values.toList()

    fun snapshot(): SnepsSnapshot =
        SnepsSnapshot(
            relations = relations.toList(),
            definedRelations = definedRelations.toList(),
            frames = frames(),
            nodes = nodes(),
        )

    fun node(name: String): SnepsNode? =
        nodesBySignature.values.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun build(
        wires: List<SnepsWire>,
        asserted: Boolean,
        origin: SnepsNodeOrigin = if (asserted) SnepsNodeOrigin.ASSERTED else SnepsNodeOrigin.BUILT,
    ): SnepsNode {
        relations += wires.map(SnepsWire::relation)

        val signature = wires.signature()
        val existing = nodesBySignature[signature]
        if (existing != null) {
            if (asserted) {
                existing.asserted = true
                if (origin == SnepsNodeOrigin.ASSERTED) {
                    existing.origin = SnepsNodeOrigin.ASSERTED
                }
                registerFact(existing, derived = origin != SnepsNodeOrigin.ASSERTED)
            }
            return existing
        }

        val node = SnepsNode(
            name = "M${nextMolecularIndex++}",
            wires = wires,
            asserted = asserted,
            origin = origin,
        )
        nodesBySignature[signature] = node
        if (asserted) registerFact(node, derived = origin != SnepsNodeOrigin.ASSERTED)
        return node
    }

    fun assertRule(rule: SnepsRule, wires: List<SnepsWire>): SnepsNode {
        val node = buildRuleNode(wires)
        rules += rule
        return node
    }

    fun infer() {
        var changed: Boolean
        do {
            changed = false
            for (rule in rules) {
                for (bindings in matchAll(rule.antecedents, factsBySignature.values.toList())) {
                    for (consequent in rule.consequents) {
                        val fact = consequent.instantiate(bindings)
                        if (fact.signature !in factsBySignature) {
                            val node = build(
                                wires = fact.wires,
                                asserted = true,
                                origin = SnepsNodeOrigin.INFERRED,
                            )
                            factsBySignature[fact.signature] = SnepsFact(
                                wires = fact.wires,
                                node = node,
                                derived = true
                            )
                            changed = true
                        }
                    }
                }
            }
        } while (changed)
    }

    fun deduce(pattern: List<PatternWire>): List<SnepsNode> {
        val existing = deduceFromExisting(pattern)
        if (existing.isNotEmpty()) return existing

        val inferred = inferFor(pattern)
        if (inferred.isNotEmpty()) return inferred

        if (pattern.isConcrete()) reserveNodeId()
        return emptyList()
    }

    fun find(pattern: List<PatternWire>, assertedOnly: Boolean): List<SnepsNode> {
        val source = if (pattern.isEmpty()) {
            nodesBySignature.values
        } else {
            nodesBySignature.values.filter { node ->
                (!assertedOnly || node.asserted) && pattern.all { it.matches(node.wires) }
            }
        }
        return source.toList()
    }

    fun toDot(): String = buildString {
        appendLine("digraph sneps {")
        appendLine("  graph [rankdir=LR];")
        appendLine("  node [shape=box, style=\"rounded,filled\", fillcolor=\"#F5F5F5\", color=\"#9E9E9E\"];")
        appendLine("  edge [color=\"#546E7A\", fontname=\"Arial\"];")
        nodesBySignature.values.forEach { node ->
            val visibleWires = node.wires.filter { wire -> wire.relation.isDefinedRelation() }
            if (visibleWires.isEmpty()) return@forEach

            appendLine("  ${node.name.dotId()} [label=${node.displayName.dotId()}, fillcolor=\"#E3F2FD\"];")
            visibleWires.forEach { wire ->
                wire.values.forEach { value ->
                    val target = value.uppercase()
                    appendLine("  ${target.dotId()} [label=${target.dotId()}, shape=ellipse, fillcolor=\"#FFFFFF\"];")
                    appendLine("  ${node.name.dotId()} -> ${target.dotId()} [label=${wire.relation.uppercase().dotId()}];")
                }
            }
        }
        appendLine("}")
    }

    private fun String.isDefinedRelation(): Boolean =
        definedRelations.any { relation -> relation.equals(this, ignoreCase = true) }

    private fun registerFact(node: SnepsNode, derived: Boolean) {
        val fact = SnepsFact.from(node, derived)
        factsBySignature[fact.signature] = fact
    }

    private fun buildRuleNode(wires: List<SnepsWire>): SnepsNode {
        relations += wires.map(SnepsWire::relation)

        val signature = wires.signature()
        val existing = nodesBySignature[signature]
        if (existing != null) {
            existing.asserted = true
            existing.origin = SnepsNodeOrigin.RULE
            registerFact(existing, derived = false)
            return existing
        }

        val node = SnepsNode(
            name = "M${nextMolecularIndex++}",
            wires = wires,
            asserted = true,
            origin = SnepsNodeOrigin.RULE,
        )
        nodesBySignature[signature] = node
        registerFact(node, derived = false)
        return node
    }

    private fun deduceFromExisting(pattern: List<PatternWire>): List<SnepsNode> {
        if (pattern.isEmpty()) return emptyList()

        val exact = nodesBySignature.values.filter { node ->
            node.asserted && node.wires.signature() == pattern.toConcreteWiresOrNull()?.signature()
        }
        if (exact.isNotEmpty()) return exact

        if (!pattern.isConcrete()) return emptyList()

        val hasAssertedSuperset = nodesBySignature.values.any { node ->
            node.asserted && pattern.all { it.matches(node.wires) }
        }
        return if (hasAssertedSuperset) {
            listOf(
                build(
                    wires = pattern.toConcreteWires(),
                    asserted = true,
                    origin = SnepsNodeOrigin.QUERY_REDUCTION,
                )
            )
        } else {
            emptyList()
        }
    }

    private fun inferFor(pattern: List<PatternWire>): List<SnepsNode> {
        val concreteQuery = pattern.toConcreteWiresOrNull()
        val inferredFullNodes = mutableListOf<SnepsNode>()

        for (rule in rules) {
            for (consequent in rule.consequents) {
                val queryBindings = consequent.matchQuery(pattern) ?: continue
                for (bindings in matchAll(rule.antecedents, factsBySignature.values.filterNot(SnepsFact::derived), queryBindings)) {
                    val fact = consequent.instantiate(bindings)
                    val node = build(
                        wires = fact.wires,
                        asserted = true,
                        origin = SnepsNodeOrigin.INFERRED,
                    )
                    factsBySignature[fact.signature] = SnepsFact(
                        wires = fact.wires,
                        node = node,
                        derived = true
                    )
                    inferredFullNodes += node
                }
            }
        }

        if (inferredFullNodes.isEmpty()) return emptyList()
        if (concreteQuery == null) return inferredFullNodes.distinctBy(SnepsNode::name)

        val exact = inferredFullNodes.filter { it.wires.signature() == concreteQuery.signature() }
        if (exact.isNotEmpty()) return exact.distinctBy(SnepsNode::name)

        val reduction = build(
            wires = concreteQuery,
            asserted = true,
            origin = SnepsNodeOrigin.QUERY_REDUCTION,
        )
        reserveNodeId()
        return listOf(reduction)
    }

    private fun reserveNodeId() {
        nextMolecularIndex++
    }

    private fun matchAll(
        patterns: List<PatternFact>,
        facts: List<SnepsFact>,
        initialBindings: Map<String, String> = emptyMap()
    ): List<Map<String, String>> {
        fun walk(index: Int, bindings: Map<String, String>): List<Map<String, String>> {
            if (index == patterns.size) return listOf(bindings)
            return facts.flatMap { fact ->
                patterns[index].match(fact, bindings)?.let { walk(index + 1, it) }.orEmpty()
            }
        }

        return walk(index = 0, bindings = initialBindings)
    }
}

private fun List<PatternWire>.toConcreteWires(): List<SnepsWire> =
    map { wire ->
        SnepsWire(
            relation = wire.relation,
            values = wire.values.map { (it as PatternTerm.Constant).value }
        )
    }

private fun List<PatternWire>.toConcreteWiresOrNull(): List<SnepsWire>? =
    takeIf { isConcrete() }?.toConcreteWires()

private fun List<PatternWire>.isConcrete(): Boolean =
    all { wire -> wire.values.all { it is PatternTerm.Constant } }

private fun String.dotId(): String =
    "\"${replace("\\", "\\\\").replace("\"", "\\\"")}\""

private fun List<String>.normalizedRelations(): List<String> =
    map(String::lowercase).sorted()
