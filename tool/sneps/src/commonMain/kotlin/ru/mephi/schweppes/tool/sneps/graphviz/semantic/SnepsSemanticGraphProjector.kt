package ru.mephi.schweppes.tool.sneps.graphviz.semantic

import ru.mephi.schweppes.tool.sneps.core.SnepsCaseFrame
import ru.mephi.schweppes.tool.sneps.core.SnepsNode
import ru.mephi.schweppes.tool.sneps.core.SnepsNodeOrigin
import ru.mephi.schweppes.tool.sneps.core.SnepsSnapshot
import ru.mephi.schweppes.tool.sneps.core.SnepsWire
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal class SnepsSemanticGraphProjector {
    fun project(snapshot: SnepsSnapshot, mode: GraphvizExportMode): SemanticGraph {
        val builder = SemanticGraphBuilder(mode)
        val conceptDefinitions = inferConceptDefinitions(snapshot)
        val conceptNames = inferConceptNames(snapshot, conceptDefinitions.keys)
        val instanceNames = inferInstanceNames(snapshot)
        val hiddenIsaConcepts = inferRelationTypeHierarchyConcepts(snapshot)

        snapshot.nodes.forEach { node ->
            if (!node.isReportableFact()) return@forEach

            node.conceptDefinitionPair()?.let { (conceptName, definition) ->
                if (conceptName.normalized() in hiddenIsaConcepts) return@forEach
                builder.addConcept(conceptName, definition)
                return@forEach
            }

            val isaPairs = node.isaPairs()
            if (isaPairs.isNotEmpty()) {
                isaPairs
                    .filterNot { pair ->
                            (pair.first.normalized() in hiddenIsaConcepts || pair.second.normalized() in hiddenIsaConcepts)
                    }
                    .forEach { pair -> builder.addIsa(pair.first, pair.second, conceptDefinitions) }
                return@forEach
            }

            val typingPairs = node.typingPairs()
            if (typingPairs.isNotEmpty() && node.isPureTypingNode()) {
                typingPairs.forEach { pair -> builder.addTyping(pair.first, pair.second, conceptDefinitions) }
                return@forEach
            }

            val relationInstance = node.relationInstanceInfo()
            val characteristic = node.characteristicFrameInfo()

            when (mode) {
                GraphvizExportMode.SEMANTIC_FULL,
                GraphvizExportMode.SEMANTIC_SHORT -> when {
                    relationInstance != null -> builder.projectRelationInstanceSemantic(
                        sourceNodeName = node.name,
                        relation = relationInstance,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                        mode = mode,
                    )
                    characteristic != null -> builder.projectCharacteristicSemantic(
                        sourceNodeName = node.name,
                        characteristic = characteristic,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                        mode = mode,
                    )
                    else -> builder.projectSemanticNode(
                        node = node,
                        snapshot = snapshot,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                        mode = mode,
                    )
                }
                GraphvizExportMode.FRAME_MODEL -> when {
                    characteristic != null -> builder.addFrameProjection(
                        sourceNodeName = node.name,
                        candidate = characteristic,
                        kind = SemanticFrameKind.CHARACTERISTIC,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                    )
                    relationInstance != null -> builder.addFrameProjection(
                        sourceNodeName = relationInstance.instanceName,
                        candidate = relationInstance.toEventFrameInfo(),
                        kind = SemanticFrameKind.EVENT,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                        preferConstantTargets = true,
                    )
                    else -> builder.projectFrameNode(
                        node = node,
                        snapshot = snapshot,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                    )
                }
                GraphvizExportMode.RAW_INTERNAL -> Unit
            }
        }

        return builder.build()
    }

    private fun SemanticGraphBuilder.projectSemanticNode(
        node: SnepsNode,
        snapshot: SnepsSnapshot,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        mode: GraphvizExportMode,
    ) {
        val predicate = node.predicateInfo(snapshot) ?: return
        addSemanticPredicate(
            sourceNodeName = node.name,
            propositionName = node.name,
            predicateName = predicate.name,
            arguments = predicate.arguments,
            conceptNames = conceptNames,
            conceptDefinitions = conceptDefinitions,
            instanceNames = instanceNames,
            mode = mode,
        )
    }

    private fun SemanticGraphBuilder.projectRelationInstanceSemantic(
        sourceNodeName: String,
        relation: RelationInstanceInfo,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        mode: GraphvizExportMode,
    ) {
        addSemanticPredicate(
            sourceNodeName = sourceNodeName,
            propositionName = relation.instanceName,
            predicateName = relation.typeName,
            predicateInstanceName = relation.instanceName.takeIf { mode == GraphvizExportMode.SEMANTIC_SHORT },
            arguments = relation.roles,
            conceptNames = conceptNames,
            conceptDefinitions = conceptDefinitions,
            instanceNames = instanceNames,
            mode = mode,
            preferConstantTargets = true,
        )
    }

    private fun SemanticGraphBuilder.projectCharacteristicSemantic(
        sourceNodeName: String,
        characteristic: FrameInfo,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        mode: GraphvizExportMode,
    ) {
        addSemanticPredicate(
            sourceNodeName = sourceNodeName,
            propositionName = sourceNodeName,
            predicateName = characteristic.originalAttributeName?.attributeLabel() ?: characteristic.name,
            arguments = characteristic.roles.map { role ->
                SemanticRole(
                    relation = role.originalRelation ?: role.label,
                    values = role.values,
                )
            },
            conceptNames = conceptNames,
            conceptDefinitions = conceptDefinitions,
            instanceNames = instanceNames,
            mode = mode,
        )
    }

    private fun SemanticGraphBuilder.addSemanticPredicate(
        sourceNodeName: String,
        propositionName: String,
        predicateName: String,
        predicateInstanceName: String? = null,
        arguments: List<SemanticRole>,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        mode: GraphvizExportMode,
        preferConstantTargets: Boolean = false,
    ) {
        if (arguments.all { role -> role.values.isEmpty() }) return

        val predicateNode = addPredicate(predicateName, predicateInstanceName)
        val argumentEdgesSource = if (mode == GraphvizExportMode.SEMANTIC_FULL) {
            val proposition = addProposition(propositionName.ifBlank { sourceNodeName })
            addEdge(
                SemanticEdge(
                    source = proposition.id,
                    target = predicateNode.id,
                    type = SemanticEdgeType.PRED,
                    label = "pred",
                )
            )
            proposition.id
        } else {
            predicateNode.id
        }

        arguments.forEach { role ->
            role.values.forEach { value ->
                val target = addRoleTarget(
                    value = value,
                    conceptNames = conceptNames,
                    conceptDefinitions = conceptDefinitions,
                    instanceNames = instanceNames,
                    preferConstant = preferConstantTargets,
                )
                addEdge(
                    SemanticEdge(
                        source = argumentEdgesSource,
                        target = target.id,
                        type = SemanticEdgeType.ARGUMENT,
                        label = role.relation,
                        originalTargetKey = value,
                    )
                )
            }
        }
    }

    private fun SemanticGraphBuilder.projectFrameNode(
        node: SnepsNode,
        snapshot: SnepsSnapshot,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
    ) {
        val candidate = node.frameInfo(snapshot) ?: return
        val kind = candidate.kind.takeUnless { it == SemanticFrameKind.UNKNOWN }
            ?: classifyFrame(candidate.roles.map(FrameRole::label))
        if (kind == SemanticFrameKind.UNKNOWN) return

        addFrameProjection(
            sourceNodeName = node.name,
            candidate = candidate,
            kind = kind,
            conceptNames = conceptNames,
            conceptDefinitions = conceptDefinitions,
            instanceNames = instanceNames,
        )
    }

    private fun SemanticGraphBuilder.addFrameProjection(
        sourceNodeName: String,
        candidate: FrameInfo,
        kind: SemanticFrameKind,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        preferConstantTargets: Boolean = false,
    ) {
        val roleLabels = candidate.roles.map(FrameRole::label)
        val frameSlots = candidate.roles.map { role ->
            SemanticFrameSlot(role = role.label, values = role.values)
        }
        val frameNode = addFrame(candidate.name, sourceNodeName, kind, roleLabels, frameSlots)
        candidate.roles.forEach { role ->
            val edgeType = when {
                role.label.equals("ch", ignoreCase = true) -> SemanticEdgeType.CHARACTERISTIC_ROLE
                role.label.equals("v", ignoreCase = true) -> SemanticEdgeType.VALUE_ROLE
                else -> SemanticEdgeType.FRAME_ROLE
            }

            role.values.forEach { value ->
                val target = addRoleTarget(
                    value = value,
                    conceptNames = conceptNames,
                    conceptDefinitions = conceptDefinitions,
                    instanceNames = instanceNames,
                    preferConstant = preferConstantTargets,
                )
                addEdge(
                    SemanticEdge(
                        source = frameNode.id,
                        target = target.id,
                        type = edgeType,
                        label = role.label,
                        sourcePort = role.label,
                        originalTargetKey = value,
                    )
                )
            }
        }
    }

    private fun SemanticGraphBuilder.addPredicate(
        name: String,
        instanceName: String? = null,
    ): SemanticNode =
        addNode(
            SemanticNode(
                id = listOfNotNull("predicate", name.stableKey(), instanceName?.stableKey()).joinToString(":"),
                label = name,
                type = SemanticNodeType.PREDICATE,
                originalKey = instanceName ?: name,
                tooltip = instanceName?.let { "$it / $name" },
            )
        )

    private fun SemanticGraphBuilder.addProposition(sourceNodeName: String): SemanticNode {
        val propositionName = nextPropositionName()
        val conjunction = addNode(
            SemanticNode(
                id = "P0",
                label = "∧",
                type = SemanticNodeType.LOGICAL_CONNECTIVE,
                originalKey = "P0",
            )
        )
        val proposition = addNode(
            SemanticNode(
                id = propositionName,
                label = propositionName,
                type = SemanticNodeType.PROPOSITION,
                originalKey = sourceNodeName,
            )
        )
        addEdge(
            SemanticEdge(
                source = conjunction.id,
                target = proposition.id,
                type = SemanticEdgeType.SUPPORT,
                label = "a${propositionName.drop(1)}",
            )
        )
        return proposition
    }

    private fun SemanticGraphBuilder.addFrame(
        frameName: String,
        sourceNodeName: String,
        kind: SemanticFrameKind,
        roles: List<String>,
        frameSlots: List<SemanticFrameSlot>,
    ): SemanticNode {
        val type = when (kind) {
            SemanticFrameKind.CHARACTERISTIC -> SemanticNodeType.CHARACTERISTIC_FRAME
            SemanticFrameKind.EVENT -> SemanticNodeType.EVENT_FRAME
            SemanticFrameKind.FUNCTIONAL -> SemanticNodeType.FUNCTIONAL_FRAME
            SemanticFrameKind.UNKNOWN -> SemanticNodeType.FRAME_INSTANCE
        }

        return addNode(
            SemanticNode(
                id = "frame:${sourceNodeName.stableKey()}:${frameName.stableKey()}",
                label = frameName,
                type = type,
                roles = roles.distinct(),
                frameSlots = frameSlots,
                frameKind = kind,
                originalKey = sourceNodeName,
            )
        )
    }

    private fun SemanticGraphBuilder.addRoleTarget(
        value: String,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        preferConstant: Boolean = false,
    ): SemanticNode {
        if (value.isVariableName()) {
            return addNode(
                SemanticNode(
                    id = "variable:${value.variableLabel()}",
                    label = value.variableLabel(),
                    type = SemanticNodeType.VARIABLE,
                    originalKey = value,
                )
            )
        }

        val normalized = value.normalized()
        val isConstant = preferConstant ||
            normalized in instanceNames ||
            value.isLiteralValue()
        val nodeType = if (isConstant) SemanticNodeType.CONSTANT else SemanticNodeType.CONCEPT
        val prefix = if (nodeType == SemanticNodeType.CONSTANT) "constant" else "concept"

        return addNode(
            SemanticNode(
                id = "$prefix:${value.stableKey()}",
                label = value,
                type = nodeType,
                originalKey = value,
                tooltip = conceptDefinitions[normalized],
            )
        )
    }

    private fun SemanticGraphBuilder.addIsa(
        subConcept: String,
        superConcept: String,
        conceptDefinitions: Map<String, String>,
    ) {
        val sub = addConcept(subConcept, conceptDefinitions[subConcept.normalized()])
        val sup = addConcept(superConcept, conceptDefinitions[superConcept.normalized()])
        addEdge(
            SemanticEdge(
                source = sub.id,
                target = sup.id,
                type = SemanticEdgeType.ISA,
                label = "ISA",
            )
        )
    }

    private fun SemanticGraphBuilder.addTyping(
        sourceValue: String,
        conceptValue: String,
        conceptDefinitions: Map<String, String>,
    ) {
        val source = if (sourceValue.isVariableName()) {
            addNode(
                SemanticNode(
                    id = "variable:${sourceValue.variableLabel()}",
                    label = sourceValue.variableLabel(),
                    type = SemanticNodeType.VARIABLE,
                    originalKey = sourceValue,
                )
            )
        } else {
            addNode(
                SemanticNode(
                    id = "constant:${sourceValue.stableKey()}",
                    label = sourceValue,
                    type = SemanticNodeType.CONSTANT,
                    originalKey = sourceValue,
                )
            )
        }
        val concept = addConcept(conceptValue, conceptDefinitions[conceptValue.normalized()])
        addEdge(
            SemanticEdge(
                source = source.id,
                target = concept.id,
                type = SemanticEdgeType.TYPING,
                label = "i",
            )
        )
    }

    private fun SemanticGraphBuilder.addConcept(
        name: String,
        definition: String? = null,
    ): SemanticNode =
        addNode(
            SemanticNode(
                id = "concept:${name.stableKey()}",
                label = name,
                type = SemanticNodeType.CONCEPT,
                originalKey = name,
                tooltip = definition,
            )
        )

    private fun inferConceptDefinitions(snapshot: SnepsSnapshot): Map<String, String> =
        snapshot.nodes
            .filter { node -> node.isReportableFact() }
            .mapNotNull { node -> node.conceptDefinitionPair() }
            .associate { (concept, definition) -> concept.normalized() to definition }

    private fun inferConceptNames(snapshot: SnepsSnapshot, metadataConcepts: Set<String>): Set<String> =
        buildSet {
            metadataConcepts.forEach { add(it.normalized()) }
            snapshot.nodes.filter { node -> node.isReportableFact() }.forEach { node ->
                node.isaPairs().forEach { pair ->
                    add(pair.first.normalized())
                    add(pair.second.normalized())
                }
                node.typingPairs().forEach { pair ->
                    add(pair.second.normalized())
                }
            }
        }

    private fun inferInstanceNames(snapshot: SnepsSnapshot): Set<String> =
        buildSet {
            snapshot.nodes.filter { node -> node.isReportableFact() }.forEach { node ->
                val typingPairs = node.typingPairs()
                if (typingPairs.isNotEmpty() && node.isPureTypingNode()) {
                    typingPairs.forEach { pair -> add(pair.first.normalized()) }
                }
            }
        }

    private fun inferRelationTypeHierarchyConcepts(snapshot: SnepsSnapshot): Set<String> {
        val relationTypes = snapshot.nodes
            .filter { node -> node.isReportableFact() }
            .mapNotNull { node -> node.relationInstanceInfo()?.typeName?.normalized() }
            .toMutableSet()
        val isaPairs = snapshot.nodes
            .filter { node -> node.isReportableFact() }
            .flatMap { node -> node.isaPairs() }
            .map { (sub, sup) -> sub.normalized() to sup.normalized() }

        var changed: Boolean
        do {
            changed = false
            isaPairs.forEach { (sub, sup) ->
                if (sub in relationTypes && relationTypes.add(sup)) changed = true
                if (sup in relationTypes && relationTypes.add(sub)) changed = true
            }
        } while (changed)

        return relationTypes
    }

    private fun SnepsNode.predicateInfo(snapshot: SnepsSnapshot): PredicateInfo? {
        val frame = matchingFrame(snapshot.frames)
        val predicateWire = wires.firstOrNull { wire -> wire.relation.isPredicateRelation(snapshot.frames) }
        val predicateName = predicateWire?.values?.firstOrNull()
            ?: frame?.name
            ?: wires.firstOrNull()?.relation
            ?: return null

        val arguments = when {
            predicateWire != null -> wires
                .filterNot { wire -> wire.relation.equals(predicateWire.relation, ignoreCase = true) }
                .map { wire -> SemanticRole(wire.relation, wire.values) }
            frame != null -> frame.argumentRelations.mapNotNull { relation ->
                wire(relation)?.let { wire -> SemanticRole(relation, wire.values) }
            }
            else -> wires.map { wire -> SemanticRole(wire.relation, wire.values) }
        }

        if (arguments.isEmpty()) return null
        return PredicateInfo(predicateName, arguments)
    }

    private fun SnepsNode.frameInfo(snapshot: SnepsSnapshot): FrameInfo? {
        val frame = matchingFrame(snapshot.frames)
        val predicateWire = wires.firstOrNull { wire -> wire.relation.isPredicateRelation(snapshot.frames) }
        val frameName = frame?.name ?: predicateWire?.values?.firstOrNull() ?: name
        val roleWires = when {
            frame != null -> frame.argumentRelations.mapNotNull { relation -> wire(relation) }
            predicateWire != null -> wires.filterNot { wire -> wire.relation.equals(predicateWire.relation, ignoreCase = true) }
            else -> wires
        }
        val roles = roleWires.map { wire ->
            FrameRole(
                label = wire.relation,
                values = wire.values,
                originalRelation = wire.relation,
            )
        }.filter { role -> role.values.isNotEmpty() }

        if (roles.isEmpty()) return null
        return FrameInfo(frameName, roles)
    }

    private fun SnepsNode.conceptDefinitionPair(): Pair<String, String>? {
        val conceptName = valuesFor(conceptNameRelations).firstOrNull()?.takeIf(String::isNotBlank)
        val definition = valuesFor(definitionRelations).firstOrNull()?.takeIf(String::isNotBlank)
        return if (conceptName != null && definition != null) conceptName to definition else null
    }

    private fun SnepsNode.relationInstanceInfo(): RelationInstanceInfo? {
        val instanceName = valuesFor(relInstanceRelations).firstOrNull()?.takeIf(String::isNotBlank) ?: return null
        val typeName = valuesFor(relTypeRelations).firstOrNull()?.takeIf(String::isNotBlank) ?: return null
        val roles = wires
            .filterNot { wire -> wire.relation.normalized() in relInstanceRelations || wire.relation.normalized() in relTypeRelations }
            .filter { wire -> wire.values.isNotEmpty() }
            .map { wire -> SemanticRole(wire.relation, wire.values) }

        if (roles.isEmpty()) return null
        return RelationInstanceInfo(instanceName, typeName, roles)
    }

    private fun SnepsNode.characteristicFrameInfo(): FrameInfo? {
        val ownerWire = wire("ch") ?: return null
        val owner = ownerWire.values.firstOrNull()?.takeIf(String::isNotBlank) ?: return null
        val attributeWire = wires.firstOrNull { wire ->
            !wire.relation.equals("ch", ignoreCase = true) && wire.values.isNotEmpty()
        } ?: return null

        val attributeName = attributeWire.relation.attributeLabel()
        return FrameInfo(
            name = "$owner.$attributeName",
            roles = listOf(
                FrameRole(
                    label = "ch",
                    values = ownerWire.values,
                    originalRelation = ownerWire.relation,
                ),
                FrameRole(
                    label = "v",
                    values = attributeWire.values,
                    originalRelation = attributeWire.relation,
                ),
            ),
            kind = SemanticFrameKind.CHARACTERISTIC,
            originalAttributeName = attributeWire.relation,
        )
    }

    private fun RelationInstanceInfo.toEventFrameInfo(): FrameInfo =
        FrameInfo(
            name = typeName,
            roles = roles.map { role ->
                FrameRole(
                    label = role.relation,
                    values = role.values,
                    originalRelation = role.relation,
                )
            },
            kind = SemanticFrameKind.EVENT,
        )

    private fun SnepsNode.matchingFrame(frames: List<SnepsCaseFrame>): SnepsCaseFrame? =
        frames.firstOrNull { frame ->
            frame.concreteRelations.all { relation -> wire(relation) != null } &&
                (frame.predicateRelation?.let { predicateRelation ->
                    wire(predicateRelation)?.values?.any { value -> value.equals(frame.name, ignoreCase = true) } == true
                } ?: true)
        }

    private fun SnepsNode.isaPairs(): List<Pair<String, String>> {
        val direct = wires
            .filter { wire -> wire.relation.normalized() in directIsaRelations }
            .flatMap { wire -> wire.values.zipWithNext() }

        val subConcepts = valuesFor(subConceptRelations)
        val superConcepts = valuesFor(superConceptRelations)
        val paired = subConcepts.flatMap { sub -> superConcepts.map { sup -> sub to sup } }

        return direct + paired
    }

    private fun SnepsNode.typingPairs(): List<Pair<String, String>> {
        val direct = wires
            .filter { wire -> wire.relation.normalized() in directTypingRelations }
            .flatMap { wire -> wire.values.zipWithNext() }

        val concepts = valuesFor(conceptTypeRelations)
        val participants = wires
            .filter { wire -> wire.relation.normalized() in participantTypeRelations }
            .flatMap(SnepsWire::values)

        return direct + participants.flatMap { participant -> concepts.map { concept -> participant to concept } }
    }

    private fun SnepsNode.isPureTypingNode(): Boolean {
        val relations = wires.map { wire -> wire.relation.normalized() }.toSet()
        if (relations.isEmpty()) return false
        if (relations.all { relation -> relation in directTypingRelations }) return true
        return relations.any { it in conceptTypeRelations } &&
            relations.all { relation -> relation in conceptTypeRelations || relation in participantTypeRelations }
    }

    private fun SnepsNode.isReportableFact(): Boolean =
        origin == SnepsNodeOrigin.ASSERTED && !isInternalRuleNode()

    private fun SnepsNode.isInternalRuleNode(): Boolean =
        wires.any { wire -> wire.relation.normalized() in internalRuleRelations }

    private fun SnepsNode.valuesFor(relations: Set<String>): List<String> =
        wires
            .filter { wire -> wire.relation.normalized() in relations }
            .flatMap(SnepsWire::values)

    private fun SnepsNode.wire(relation: String): SnepsWire? =
        wires.firstOrNull { wire -> wire.relation.equals(relation, ignoreCase = true) }

    private fun String.isPredicateRelation(frames: List<SnepsCaseFrame>): Boolean {
        val normalized = normalized()
        return normalized in predicateRelations ||
            frames.any { frame -> frame.predicateRelation?.normalized() == normalized }
    }

    private fun classifyFrame(roles: List<String>): SemanticFrameKind {
        val normalized = roles.map(String::lowercase).toSet()
        return when {
            normalized.containsAll(setOf("ch", "v")) -> SemanticFrameKind.CHARACTERISTIC
            normalized.any { role -> role.matches(Regex("a\\d+")) } -> SemanticFrameKind.EVENT
            normalized.any { role -> role in functionalRoleRelations } -> SemanticFrameKind.FUNCTIONAL
            else -> SemanticFrameKind.UNKNOWN
        }
    }

    private data class PredicateInfo(
        val name: String,
        val arguments: List<SemanticRole>,
    )

    private data class RelationInstanceInfo(
        val instanceName: String,
        val typeName: String,
        val roles: List<SemanticRole>,
    )

    private data class SemanticRole(
        val relation: String,
        val values: List<String>,
    )

    private data class FrameInfo(
        val name: String,
        val roles: List<FrameRole>,
        val kind: SemanticFrameKind = SemanticFrameKind.UNKNOWN,
        val originalAttributeName: String? = null,
    )

    private data class FrameRole(
        val label: String,
        val values: List<String>,
        val originalRelation: String? = null,
    )

    companion object {
        private val predicateRelations = setOf("pred", "predicate", "rel", "relation", "act")
        private val directIsaRelations = setOf("isa", "is-a")
        private val subConceptRelations = setOf("sub-concept", "subconcept", "sub-class", "subclass", "sub", "child")
        private val superConceptRelations = setOf("super-concept", "superconcept", "super-class", "superclass", "super", "parent")
        private val directTypingRelations = setOf("i", "type-of")
        private val conceptTypeRelations = setOf("concept", "class", "type", "kind", "category")
        private val participantTypeRelations = setOf("instance", "member", "object", "individual", "entity", "element")
        private val conceptNameRelations = setOf("concept-name", "conceptname")
        private val definitionRelations = setOf("definition", "def")
        private val relInstanceRelations = setOf("rel-instance", "relinstance")
        private val relTypeRelations = setOf("rel-type", "reltype")
        private val functionalRoleRelations = setOf("arg1", "arg2", "arg3", "r")
        private val internalRuleRelations = setOf("forall", "ant", "&ant", "cq")
    }
}

private fun String.normalized(): String =
    trim().lowercase().replace('_', '-')

private fun String.stableKey(): String =
    normalized()

private fun String.isVariableName(): Boolean =
    startsWith("*") || startsWith("$") || startsWith("?")

private fun String.variableLabel(): String =
    trimStart('*', '$', '?')

private fun String.isLiteralValue(): Boolean {
    val value = trim()
    return value.any(Char::isWhitespace) ||
        value.any { char -> char.isDigit() } ||
        value.any { char -> char in setOf('.', ',', ':', ';', '/', '\\', '-') }
}

private fun String.attributeLabel(): String =
    normalized()
        .split('-')
        .filter(String::isNotBlank)
        .joinToString("") { part -> part.replaceFirstChar { char -> char.uppercase() } }
        .ifBlank { trim() }
