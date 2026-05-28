package ru.mephi.schweppes.tool.sneps.application.service

import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.domain.service.DirectedAcyclicOrder
import ru.mephi.schweppes.tool.sneps.domain.service.PathEvaluator
import ru.mephi.schweppes.tool.sneps.domain.service.Unifier

class SnepsEngine {
    private var nextMolecularId = 1
    private var nextBaseId = 1
    private var nextVariableId = 1

    private val nodes: MutableMap<NodeId, SemanticNode> = linkedMapOf()
    private val structuralIndex: MutableMap<String, NodeId> = linkedMapOf()
    private val relations: MutableMap<RelationName, RelationDefinition> = linkedMapOf()
    private val contexts: MutableMap<ContextName, NetworkContext> = linkedMapOf()
    private var currentContext: ContextName = SnepsDefaults.DefaultContext
    private val pathRules: MutableMap<RelationName, SnepsPath> = linkedMapOf()

    private val assertedFacts: MutableSet<Atom> = linkedSetOf()
    private val derivedFacts: MutableSet<Atom> = linkedSetOf()
    private val rules: MutableList<Rule> = mutableListOf()
    private val andOrConstraints: MutableList<AndOrConstraint> = mutableListOf()

    private val concepts: MutableMap<ConceptName, Concept> = linkedMapOf()
    private val individuals: MutableMap<IndividualName, Individual> = linkedMapOf()
    private val conceptOrder = DirectedAcyclicOrder<ConceptName>()
    private val directInstanceFacts: MutableMap<IndividualName, MutableSet<ConceptName>> = linkedMapOf()

    private val frameTypes: MutableMap<FrameName, FrameType> = linkedMapOf()
    private val frameOrder = DirectedAcyclicOrder<FrameName>()
    private val frameInstances: MutableMap<FrameInstanceName, FrameInstance> = linkedMapOf()

    private val primitiveActions: MutableMap<String, (List<Term>) -> PrimitiveActionResult> = linkedMapOf()
    private val plans: MutableList<PlanDefinition> = mutableListOf()
    private val goalPlans: MutableList<GoalPlanDefinition> = mutableListOf()

    val snapshot: SnepsSnapshot
        get() = SnepsSnapshot(
            nodes = nodes.values.toList(),
            relations = relations.values.toList(),
            contexts = contexts.values.toList(),
            facts = assertedFacts.toList(),
            derivedFacts = materializeDerivedFacts().toList(),
            rules = rules.toList(),
            andOrConstraints = andOrConstraints.toList(),
            concepts = concepts.values.toList(),
            individuals = individuals.values.toList(),
            conceptIsa = conceptOrder.allEdges().map { InheritanceEdge(it.first.value, it.second.value) },
            frames = frameTypes.values.toList(),
            frameIsa = frameOrder.allEdges().map { InheritanceEdge(it.first.value, it.second.value) },
            frameInstances = frameInstances.values.toList(),
            pathRules = pathRules.mapKeys { it.key.value }.mapValues { it.value.toString() },
            plans = plans.toList(),
            goalPlans = goalPlans.toList()
        )

    init {
        reset(resetRelations = true)
    }

    fun reset(resetRelations: Boolean = false) {
        nextMolecularId = 1
        nextBaseId = 1
        nextVariableId = 1
        nodes.clear()
        structuralIndex.clear()
        contexts.clear()
        contexts[SnepsDefaults.DefaultContext] = NetworkContext(SnepsDefaults.DefaultContext)
        currentContext = SnepsDefaults.DefaultContext
        pathRules.clear()
        assertedFacts.clear()
        derivedFacts.clear()
        rules.clear()
        andOrConstraints.clear()
        concepts.clear()
        individuals.clear()
        conceptOrder.clear()
        directInstanceFacts.clear()
        frameTypes.clear()
        frameOrder.clear()
        frameInstances.clear()
        primitiveActions.clear()
        plans.clear()
        goalPlans.clear()
        if (resetRelations) {
            relations.clear()
            defineSystemRelations()
        }
        attachBuiltInActions()
    }

    private fun defineSystemRelations() {
        listOf(
            "forall", "exists", "min", "max", "thresh", "threshmax", "emin", "emax", "etot", "pevb",
            "ant", "&ant", "cq", "dcq", "arg", "default", "if", "when", "whenever", "vars", "suchthat", "do",
            "condition", "then", "else", "action", "act", "plan", "goal", "precondition", "effect", "object1", "object2",
            "instance", "concept", "sub-concept", "super-concept", "rel-instance", "rel-type", "member", "class", "object", "ability"
        ).forEach { defineRelation(it, system = true) }
    }

    fun defineRelation(name: String, description: String = "", system: Boolean = false) {
        val relation = RelationName(name)
        relations[relation] = RelationDefinition(relation, description, system)
    }

    fun undefineRelation(name: String) {
        relations.remove(RelationName(name))
    }

    fun listRelations(): List<RelationDefinition> = relations.values.toList()

    fun setContext(name: String, hypotheses: Set<NodeId> = emptySet()) {
        val context = ContextName(name)
        contexts[context] = NetworkContext(context, hypotheses)
        currentContext = context
    }

    fun setDefaultContext(name: String) {
        val context = ContextName(name)
        require(context in contexts) { "Unknown context: $name" }
        currentContext = context
    }

    fun setCurrentContext(name: String) {
        val context = ContextName(name)
        if (context !in contexts) {
            contexts[context] = NetworkContext(context)
        }
        currentContext = context
    }

    fun addToContext(name: String, nodes: Set<NodeId>) {
        val context = ContextName(name)
        val old = contexts[context] ?: NetworkContext(context)
        contexts[context] = old.copy(hypotheses = old.hypotheses + nodes)
    }

    fun addToContext(name: String, atom: Atom) {
        val context = ContextName(name)
        val nodeId = findOrCreateNodeForAtom(atom)
        val old = contexts[context] ?: NetworkContext(context)
        contexts[context] = old.copy(hypotheses = old.hypotheses + nodeId)
    }

    fun removeFromContext(name: String, nodes: Set<NodeId>) {
        val context = ContextName(name)
        val old = contexts[context] ?: return
        contexts[context] = old.copy(hypotheses = old.hypotheses - nodes)
    }

    fun removeFromContext(name: String, atom: Atom) {
        val context = ContextName(name)
        val nodeId = findNodeForAtom(atom)
        if (nodeId != null) {
            val old = contexts[context] ?: return
            contexts[context] = old.copy(hypotheses = old.hypotheses - nodeId)
        }
    }

    fun clearInferenceCache() {
        // Clear derived facts cache
        derivedFacts.clear()
    }

    fun baseNode(name: String): SemanticNode = nodes.getOrPut(NodeId(name)) {
        SemanticNode(NodeId(name), NodeKind.Base, name)
    }

    fun variableNode(name: String? = null): SemanticNode {
        val actual = name ?: "V${nextVariableId++}"
        return nodes.getOrPut(NodeId(actual)) { SemanticNode(NodeId(actual), NodeKind.Variable, actual) }
    }

    fun anonymousBaseNode(prefix: String = "B"): SemanticNode {
        var id: NodeId
        do {
            id = NodeId("$prefix${nextBaseId++}")
        } while (id in nodes)
        return SemanticNode(id, NodeKind.Base, id.value).also { nodes[id] = it }
    }

    fun build(wires: Map<String, Set<String>>, kind: NodeKind = NodeKind.Molecular): SemanticNode {
        wires.keys.forEach { defineRelationIfMissing(it) }
        val outgoing = wires.mapKeys { RelationName(it.key) }.mapValues { (_, values) -> values.map { baseNode(it).id }.toSet() }
        val candidate = SemanticNode(NodeId("M$nextMolecularId"), kind, "M$nextMolecularId", outgoing)
        val key = candidate.structuralKey()
        val existing = structuralIndex[key]
        if (existing != null) return nodes.getValue(existing)
        val id = NodeId("M${nextMolecularId++}")
        val node = candidate.copy(id = id, displayName = id.value)
        nodes[id] = node
        structuralIndex[key] = id
        return node
    }

    fun assertNode(node: SemanticNode, context: ContextName = currentContext): SemanticNode {
        val updated = node.copy(assertedIn = node.assertedIn + context)
        nodes[node.id] = updated
        val oldContext = contexts[context] ?: NetworkContext(context)
        contexts[context] = oldContext.copy(hypotheses = oldContext.hypotheses + node.id)
        return updated
    }

    fun assertWires(wires: Map<String, Set<String>>, context: ContextName = currentContext): SemanticNode {
        val node = assertNode(build(wires), context)
        wiresToAtoms(wires).forEach { assertFact(it) }
        return node
    }

    fun erase(nodeId: NodeId): Boolean {
        val node = nodes[nodeId] ?: return false
        if (nodes.values.any { candidate -> candidate.outgoing.values.any { nodeId in it } }) return false
        nodes.remove(node.id)
        structuralIndex.filterValues { it == node.id }.keys.toList().forEach { structuralIndex.remove(it) }
        contexts.keys.toList().forEach { key -> contexts[key] = contexts.getValue(key).copy(hypotheses = contexts.getValue(key).hypotheses - node.id) }
        return true
    }

    fun definePath(relation: String, path: SnepsPath) {
        defineRelationIfMissing(relation)
        pathRules[RelationName(relation)] = path
    }

    fun followPath(start: Set<NodeId>, path: SnepsPath): Set<NodeId> = PathEvaluator { nodes.values }.follow(start, path)

    fun findByPath(path: SnepsPath, target: NodeId): Set<NodeId> {
        val evaluator = PathEvaluator { nodes.values }
        return nodes.keys.filterTo(linkedSetOf()) { target in evaluator.follow(setOf(it), path) }
    }

    fun assertFact(atom: Atom) {
        atom.arguments.filterIsInstance<Term.Constant>().forEach { baseNode(it.name) }
        assertedFacts.add(atom)
    }

    private fun findOrCreateNodeForAtom(atom: Atom): NodeId {
        // For now, create a simple molecular node representing the atom
        val node = build(mapOf(atom.predicate to atom.arguments.map { it.render() }.toSet()))
        return node.id
    }

    private fun findNodeForAtom(atom: Atom): NodeId? {
        // Try to find an existing node that represents this atom
        // This is a simplified implementation - in a real system, we'd need proper indexing
        return nodes.values.firstOrNull { node ->
            node.outgoing.any { (relation, targets) ->
                relation.value == atom.predicate && targets.size == atom.arguments.size
            }
        }?.id
    }

    fun addRule(rule: Rule) {
        rules.add(rule)
    }

    fun addAndOrConstraint(constraint: AndOrConstraint) {
        andOrConstraints.add(constraint)
    }

    fun deduce(query: Atom, limit: Int? = null): List<Atom> {
        val closure = materializeDerivedFacts()
        val results = closure.mapNotNull { fact -> Unifier.unify(query, fact)?.apply(query) }
            .distinct()
        return limit?.let { results.take(it) } ?: results
    }

    fun ask(query: Atom): Boolean = deduce(query, limit = 1).isNotEmpty()

    fun askIfNot(query: Atom): Boolean = deduce(query.copy(positive = false), limit = 1).isNotEmpty()

    fun askWh(query: Atom): List<Substitution> = materializeDerivedFacts().mapNotNull { fact -> Unifier.unify(query, fact) }

    fun assertNegation(atom: Atom) {
        assertFact(atom.copy(positive = false))
        repairContradictions()
    }

    private fun materializeDerivedFacts(): Set<Atom> {
        val all = linkedSetOf<Atom>()
        all.addAll(assertedFacts)
        all.addAll(domainFacts())
        var changed = true
        var iterations = 0
        while (changed && iterations < 256) {
            changed = false
            iterations++
            for (rule in rules) {
                val substitutions = matchAntecedents(rule, all)
                for (substitution in substitutions) {
                    val consequents = when (rule.kind) {
                        RuleKind.AndEntailment -> rule.consequents
                        RuleKind.OrEntailment -> rule.consequents
                        RuleKind.NumericalEntailment -> if ((rule.threshold ?: rule.antecedents.size) <= rule.antecedents.size) rule.consequents else emptyList()
                        RuleKind.AndOrEntailment -> {
                            val min = rule.threshold ?: 1
                            val max = rule.threshold ?: rule.antecedents.size
                            val satisfiedCount = rule.antecedents.count { antecedent ->
                                facts.any { fact -> Unifier.unify(substitution.apply(antecedent), fact) != null }
                            }
                            if (satisfiedCount in min..max) rule.consequents else emptyList()
                        }
                        RuleKind.ThresholdEntailment -> {
                            val threshold = rule.threshold ?: rule.antecedents.size
                            val satisfiedCount = rule.antecedents.count { antecedent ->
                                facts.any { fact -> Unifier.unify(substitution.apply(antecedent), fact) != null }
                            }
                            if (satisfiedCount >= threshold) rule.consequents else emptyList()
                        }
                    }
                    for (consequent in consequents.map(substitution::apply)) {
                        if (all.add(consequent)) changed = true
                    }
                }
            }
        }
        derivedFacts.clear()
        derivedFacts.addAll(all - assertedFacts)
        return all
    }

    private fun matchAntecedents(rule: Rule, facts: Set<Atom>): List<Substitution> {
        var substitutions = listOf(Substitution())
        for (antecedent in rule.antecedents) {
            val next = mutableListOf<Substitution>()
            for (substitution in substitutions) {
                val pattern = substitution.apply(antecedent)
                facts.forEach { fact -> Unifier.unify(pattern, fact, substitution)?.let(next::add) }
            }
            substitutions = next.distinctBy { it.bindings }
            if (substitutions.isEmpty()) break
        }
        return substitutions
    }

    private fun domainFacts(): Set<Atom> {
        val result = linkedSetOf<Atom>()
        directInstanceFacts.forEach { (individual, concepts) ->
            concepts.forEach { concept -> result.add(Atom("instance-of", listOf(Term.Constant(individual.value), Term.Constant(concept.value)))) }
        }
        conceptOrder.allEdges().forEach { (child, parent) -> result.add(Atom("ISA", listOf(Term.Constant(child.value), Term.Constant(parent.value)))) }
        frameInstances.forEach { (name, instance) -> result.add(Atom("frame-instance-of", listOf(Term.Constant(name.value), Term.Constant(instance.frame.value)))) }
        frameOrder.allEdges().forEach { (child, parent) -> result.add(Atom("frame-ISA", listOf(Term.Constant(child.value), Term.Constant(parent.value)))) }
        return result
    }

    private fun wiresToAtoms(wires: Map<String, Set<String>>): List<Atom> {
        val entries = wires.entries.toList()
        if (entries.size == 2 && entries.all { it.value.size == 1 }) {
            val p = entries[0]
            val q = entries[1]
            return listOf(Atom("${p.key}/${q.key}", listOf(Term.Constant(p.value.first()), Term.Constant(q.value.first()))))
        }
        return entries.flatMap { (relation, values) -> values.map { Atom(relation, listOf(Term.Constant(it))) } }
    }

    fun registerConcept(name: String, definition: String, essentialFeatures: Set<String> = emptySet(), gloss: String = definition) {
        val conceptName = ConceptName(name)
        concepts[conceptName] = Concept(conceptName, Intensional(definition, essentialFeatures, gloss))
        conceptOrder.add(conceptName)
        baseNode(name)
    }

    fun addConceptIsa(child: String, parent: String) {
        val childName = ConceptName(child)
        val parentName = ConceptName(parent)
        if (childName !in concepts) registerConcept(child, "concept $child")
        if (parentName !in concepts) registerConcept(parent, "concept $parent")
        conceptOrder.addEdge(childName, parentName)
        assertFact(Atom("ISA", listOf(Term.Constant(child), Term.Constant(parent))))
    }

    fun assertInstance(individual: String, concept: String) {
        val individualName = IndividualName(individual)
        val conceptName = ConceptName(concept)
        if (individualName !in individuals) individuals[individualName] = Individual(individualName)
        if (conceptName !in concepts) registerConcept(concept, "concept $concept")
        directInstanceFacts.getOrPut(individualName) { linkedSetOf() }.add(conceptName)
        assertFact(Atom("instance-of", listOf(Term.Constant(individual), Term.Constant(concept))))
    }

    fun isInstanceOf(individual: String, concept: String): Boolean {
        val individualName = IndividualName(individual)
        val target = ConceptName(concept)
        return directInstanceFacts[individualName].orEmpty().any { conceptOrder.isSubtypeOf(it, target) } ||
            ask(Atom("instance-of", listOf(Term.Constant(individual), Term.Constant(concept))))
    }

    fun extensionOf(concept: String): Set<IndividualName> = individuals.keys.filterTo(linkedSetOf()) { isInstanceOf(it.value, concept) }

    fun defineFrame(name: String, definition: String, slots: List<FrameSlot>, gloss: String = definition) {
        val frameName = FrameName(name)
        frameTypes[frameName] = FrameType(frameName, definition, slots, gloss)
        frameOrder.add(frameName)
        baseNode(name)
    }

    fun addFrameIsa(child: String, parent: String) {
        val childName = FrameName(child)
        val parentName = FrameName(parent)
        require(childName in frameTypes) { "Unknown child frame: $child" }
        require(parentName in frameTypes) { "Unknown parent frame: $parent" }
        validateFrameSpecialization(frameTypes.getValue(childName), frameTypes.getValue(parentName))
        frameOrder.addEdge(childName, parentName)
        assertFact(Atom("frame-ISA", listOf(Term.Constant(child), Term.Constant(parent))))
    }

    private fun validateFrameSpecialization(child: FrameType, parent: FrameType) {
        parent.slots.forEach { parentSlot ->
            val childSlot = child.slot(parentSlot.name)
                ?: error("Frame ${child.name} does not have slot ${parentSlot.name} from parent ${parent.name}")
            require(conceptOrder.isSubtypeOf(childSlot.domain, parentSlot.domain)) {
                "Slot ${childSlot.name} domain ${childSlot.domain} must be subtype of ${parentSlot.domain}"
            }
        }
    }

    fun assertFrameInstance(name: String, frame: String, arguments: Map<String, Set<String>>) {
        val frameName = FrameName(frame)
        val definition = frameTypes[frameName] ?: error("Unknown frame: $frame")
        val normalizedArguments = arguments.mapValues { entry -> entry.value.map { IndividualName(it) }.toSet() }
        validateFrameArguments(definition, normalizedArguments)
        val instanceName = FrameInstanceName(name)
        val instance = FrameInstance(instanceName, frameName, normalizedArguments)
        frameInstances[instanceName] = instance
        assertFact(Atom("frame-instance-of", listOf(Term.Constant(name), Term.Constant(frame))))
        normalizedArguments.forEach { (slot, values) -> values.forEach { assertFact(Atom("frame-slot", listOf(Term.Constant(name), Term.Constant(slot), Term.Constant(it.value)))) } }
    }

    private fun validateFrameArguments(frame: FrameType, arguments: Map<String, Set<IndividualName>>) {
        frame.slots.forEach { slot ->
            val values = arguments[slot.name].orEmpty()
            require(values.isNotEmpty() || !slot.required) { "Required slot ${slot.name} is empty for frame ${frame.name}" }
            require(slot.many || values.size <= 1) { "Slot ${slot.name} expects one value" }
            values.forEach { value ->
                require(isInstanceOf(value.value, slot.domain.value)) {
                    "Individual ${value.value} is not instance of ${slot.domain.value} required by slot ${slot.name}"
                }
            }
        }
    }

    fun isFrameInstanceOf(instance: String, frame: String): Boolean {
        val frameInstance = frameInstances[FrameInstanceName(instance)] ?: return false
        return frameOrder.isSubtypeOf(frameInstance.frame, FrameName(frame)) ||
            ask(Atom("frame-instance-of", listOf(Term.Constant(instance), Term.Constant(frame))))
    }

    fun addPlan(act: Atom, plan: Atom) {
        plans.add(PlanDefinition(act, plan))
        assertFact(Atom("plan", listOf(Term.Compound(act.predicate, act.arguments), Term.Compound(plan.predicate, plan.arguments))))
    }

    fun addGoalPlan(goal: Atom, plan: Atom) {
        goalPlans.add(GoalPlanDefinition(goal, plan))
    }

    fun attachPrimitiveAction(name: String, action: (List<Term>) -> PrimitiveActionResult) {
        primitiveActions[name] = action
    }

    fun perform(action: Atom): PrimitiveActionResult {
        primitiveActions[action.predicate]?.let { primitive ->
            val result = primitive(action.arguments)
            result.asserted.forEach(::assertFact)
            return result
        }
        val plan = plans.firstNotNullOfOrNull { definition -> Unifier.unify(definition.act, action)?.apply(definition.plan) }
        if (plan != null) return perform(plan)
        return PrimitiveActionResult(output = listOf("No primitive action or plan for ${action.render()}"), success = false)
    }

    private fun attachBuiltInActions() {
        primitiveActions.clear()
        attachPrimitiveAction("say") { args -> PrimitiveActionResult(output = listOf(args.joinToString(" ") { it.render() })) }
        attachPrimitiveAction("believe") { args ->
            val atom = termToAtom(args.firstOrNull())
            if (atom != null) PrimitiveActionResult(asserted = listOf(atom)) else PrimitiveActionResult(success = false)
        }
        attachPrimitiveAction("disbelieve") { args ->
            val atom = termToAtom(args.firstOrNull())
            if (atom != null) assertedFacts.remove(atom)
            PrimitiveActionResult()
        }
        attachPrimitiveAction("snsequence") { args ->
            val outputs = args.mapNotNull(::termToAtom).flatMap { perform(it).output }
            PrimitiveActionResult(output = outputs)
        }
        attachPrimitiveAction("do-all") { args ->
            val outputs = args.mapNotNull(::termToAtom).flatMap { perform(it).output }
            PrimitiveActionResult(output = outputs)
        }
        attachPrimitiveAction("do-one") { args ->
            args.mapNotNull(::termToAtom).firstOrNull()?.let(::perform) ?: PrimitiveActionResult(success = false)
        }
    }

    private fun termToAtom(term: Term?): Atom? = when (term) {
        is Term.Compound -> Atom(term.functor, term.arguments)
        else -> null
    }

    private fun repairContradictions() {
        val negatives = assertedFacts.filter { !it.positive }.map { it.copy(positive = true) }.toSet()
        assertedFacts.removeAll(negatives)
    }

    fun exportGraph(): KnowledgeGraph {
        val graphNodes = linkedMapOf<String, KnowledgeGraphNode>()
        val edges = mutableListOf<KnowledgeGraphEdge>()
        concepts.values.forEach { graphNodes[it.name.value] = KnowledgeGraphNode(it.name.value, it.name.value, "concept") }
        individuals.values.forEach { graphNodes[it.name.value] = KnowledgeGraphNode(it.name.value, it.label, "individual") }
        frameTypes.values.forEach { graphNodes[it.name.value] = KnowledgeGraphNode(it.name.value, it.name.value, "frame") }
        frameInstances.values.forEach { graphNodes[it.name.value] = KnowledgeGraphNode(it.name.value, it.name.value, "frame-instance") }
        nodes.values.forEach { graphNodes[it.id.value] = KnowledgeGraphNode(it.id.value, it.displayName, it.kind.name.lowercase()) }

        conceptOrder.allEdges().forEach { (child, parent) -> edges += KnowledgeGraphEdge(child.value, parent.value, "ISA") }
        directInstanceFacts.forEach { (individual, concepts) -> concepts.forEach { edges += KnowledgeGraphEdge(individual.value, it.value, "instance-of") } }
        frameOrder.allEdges().forEach { (child, parent) -> edges += KnowledgeGraphEdge(child.value, parent.value, "frame-ISA") }
        frameInstances.values.forEach { instance ->
            edges += KnowledgeGraphEdge(instance.name.value, instance.frame.value, "instance-of")
            instance.arguments.forEach { (slot, values) -> values.forEach { edges += KnowledgeGraphEdge(instance.name.value, it.value, slot) } }
        }
        nodes.values.forEach { node ->
            node.outgoing.forEach { (relation, targets) -> targets.forEach { edges += KnowledgeGraphEdge(node.id.value, it.value, relation.value) } }
        }
        return KnowledgeGraph(graphNodes.values.toList(), edges.distinct())
    }

    fun describe(nodeIds: Collection<NodeId> = nodes.keys): List<String> = nodeIds.mapNotNull { id ->
        nodes[id]?.let { node ->
            val bang = if (node.asserted) "!" else ""
            val wires = node.outgoing.entries.joinToString(" ") { (relation, values) -> "(${relation.value} ${values.joinToString(" ") { it.value }})" }
            "${node.id.value}$bang $wires".trim()
        }
    }

    fun dump(nodeIds: Collection<NodeId> = nodes.keys): List<String> = describe(nodeIds)

    fun findMolecular(wires: Map<String, Set<String>>, assertedOnly: Boolean = false): List<SemanticNode> = nodes.values.filter { node ->
        (!assertedOnly || node.asserted) && wires.all { (relation, targets) ->
            node.outgoing[RelationName(relation)].orEmpty().map { it.value }.containsAll(targets)
        }
    }

    private fun defineRelationIfMissing(name: String) {
        if (RelationName(name) !in relations) relations[RelationName(name)] = RelationDefinition(RelationName(name))
    }
}
