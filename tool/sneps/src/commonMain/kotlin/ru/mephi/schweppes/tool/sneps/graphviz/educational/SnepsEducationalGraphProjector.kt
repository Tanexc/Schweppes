package ru.mephi.schweppes.tool.sneps.graphviz.educational

import ru.mephi.schweppes.tool.sneps.core.SnepsCaseFrame
import ru.mephi.schweppes.tool.sneps.core.SnepsNode
import ru.mephi.schweppes.tool.sneps.core.SnepsNodeOrigin
import ru.mephi.schweppes.tool.sneps.core.SnepsSnapshot
import ru.mephi.schweppes.tool.sneps.core.SnepsWire
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode

internal class SnepsEducationalGraphProjector {
    fun project(snapshot: SnepsSnapshot, mode: GraphvizExportMode): EducationalGraph {
        val builder = EducationalGraphBuilder(mode)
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
                        !showRelationTypeHierarchy &&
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
                        kind = EducationalFrameKind.CHARACTERISTIC,
                        conceptNames = conceptNames,
                        conceptDefinitions = conceptDefinitions,
                        instanceNames = instanceNames,
                    )
                    relationInstance != null -> builder.addFrameProjection(
                        sourceNodeName = relationInstance.instanceName,
                        candidate = relationInstance.toEventFrameInfo(),
                        kind = EducationalFrameKind.EVENT,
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

    private fun EducationalGraphBuilder.projectSemanticNode(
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

    private fun EducationalGraphBuilder.projectRelationInstanceSemantic(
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

    private fun EducationalGraphBuilder.projectCharacteristicSemantic(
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

    private fun EducationalGraphBuilder.addSemanticPredicate(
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
                EducationalEdge(
                    source = proposition.id,
                    target = predicateNode.id,
                    type = EducationalEdgeType.PRED,
                    label = "pred",
                )
            )
            proposition.id
        } else {
            predicateNode.id
        }

        var argumentIndex = 0
        arguments.forEach { role ->
            role.values.forEach { value ->
                val label = semanticRoleLabel(predicateName, role.relation, argumentIndex)
                val target = addRoleTarget(
                    value = value,
                    conceptNames = conceptNames,
                    conceptDefinitions = conceptDefinitions,
                    instanceNames = instanceNames,
                    preferConstant = preferConstantTargets,
                )
                addEdge(
                    EducationalEdge(
                        source = argumentEdgesSource,
                        target = target.id,
                        type = EducationalEdgeType.ARGUMENT,
                        label = label,
                        originalTargetKey = value,
                    )
                )
                argumentIndex++
            }
        }
    }

    private fun EducationalGraphBuilder.projectFrameNode(
        node: SnepsNode,
        snapshot: SnepsSnapshot,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
    ) {
        val candidate = node.frameInfo(snapshot) ?: return
        val kind = candidate.kind.takeUnless { it == EducationalFrameKind.UNKNOWN }
            ?: classifyFrame(candidate.roles.map(FrameRole::label))
        if (kind == EducationalFrameKind.UNKNOWN) return

        addFrameProjection(
            sourceNodeName = node.name,
            candidate = candidate,
            kind = kind,
            conceptNames = conceptNames,
            conceptDefinitions = conceptDefinitions,
            instanceNames = instanceNames,
        )
    }

    private fun EducationalGraphBuilder.addFrameProjection(
        sourceNodeName: String,
        candidate: FrameInfo,
        kind: EducationalFrameKind,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        preferConstantTargets: Boolean = false,
    ) {
        val roleLabels = candidate.roles.map(FrameRole::label)
        val frameSlots = candidate.roles.map { role ->
            EducationalFrameSlot(role = role.label, values = role.values)
        }
        val frameNode = addFrame(candidate.name, sourceNodeName, kind, roleLabels, frameSlots)
        candidate.roles.forEach { role ->
            val edgeType = when {
                role.label.equals("ch", ignoreCase = true) -> EducationalEdgeType.CHARACTERISTIC_ROLE
                role.label.equals("v", ignoreCase = true) -> EducationalEdgeType.VALUE_ROLE
                else -> EducationalEdgeType.FRAME_ROLE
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
                    EducationalEdge(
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

    private fun EducationalGraphBuilder.addPredicate(
        name: String,
        instanceName: String? = null,
    ): EducationalNode =
        addNode(
            EducationalNode(
                id = listOfNotNull("predicate", name.stableKey(), instanceName?.stableKey()).joinToString(":"),
                label = name,
                type = EducationalNodeType.PREDICATE,
                originalKey = instanceName ?: name,
                tooltip = instanceName?.let { "$it / $name" },
            )
        )

    private fun EducationalGraphBuilder.addProposition(sourceNodeName: String): EducationalNode {
        val propositionName = nextPropositionName()
        val conjunction = addNode(
            EducationalNode(
                id = "P0",
                label = "∧",
                type = EducationalNodeType.LOGICAL_CONNECTIVE,
                originalKey = "P0",
            )
        )
        val proposition = addNode(
            EducationalNode(
                id = propositionName,
                label = propositionName,
                type = EducationalNodeType.PROPOSITION,
                originalKey = sourceNodeName,
            )
        )
        addEdge(
            EducationalEdge(
                source = conjunction.id,
                target = proposition.id,
                type = EducationalEdgeType.SUPPORT,
                label = "a${propositionName.drop(1)}",
            )
        )
        return proposition
    }

    private fun EducationalGraphBuilder.addFrame(
        frameName: String,
        sourceNodeName: String,
        kind: EducationalFrameKind,
        roles: List<String>,
        frameSlots: List<EducationalFrameSlot>,
    ): EducationalNode {
        val type = when (kind) {
            EducationalFrameKind.CHARACTERISTIC -> EducationalNodeType.CHARACTERISTIC_FRAME
            EducationalFrameKind.EVENT -> EducationalNodeType.EVENT_FRAME
            EducationalFrameKind.FUNCTIONAL -> EducationalNodeType.FUNCTIONAL_FRAME
            EducationalFrameKind.UNKNOWN -> EducationalNodeType.FRAME_INSTANCE
        }

        return addNode(
            EducationalNode(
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

    private fun EducationalGraphBuilder.addRoleTarget(
        value: String,
        conceptNames: Set<String>,
        conceptDefinitions: Map<String, String>,
        instanceNames: Set<String>,
        preferConstant: Boolean = false,
    ): EducationalNode {
        if (value.isVariableName()) {
            return addNode(
                EducationalNode(
                    id = "variable:${value.variableLabel()}",
                    label = value.variableLabel(),
                    type = EducationalNodeType.VARIABLE,
                    originalKey = value,
                )
            )
        }

        val normalized = value.normalized()
        val isConstant = preferConstant ||
            normalized in instanceNames ||
            value.isLiteralValue()
        val nodeType = if (isConstant) EducationalNodeType.CONSTANT else EducationalNodeType.CONCEPT
        val prefix = if (nodeType == EducationalNodeType.CONSTANT) "constant" else "concept"

        return addNode(
            EducationalNode(
                id = "$prefix:${value.stableKey()}",
                label = value,
                type = nodeType,
                originalKey = value,
                tooltip = conceptDefinitions[normalized],
            )
        )
    }

    private fun EducationalGraphBuilder.addIsa(
        subConcept: String,
        superConcept: String,
        conceptDefinitions: Map<String, String>,
    ) {
        val sub = addConcept(subConcept, conceptDefinitions[subConcept.normalized()])
        val sup = addConcept(superConcept, conceptDefinitions[superConcept.normalized()])
        addEdge(
            EducationalEdge(
                source = sub.id,
                target = sup.id,
                type = EducationalEdgeType.ISA,
                label = "ISA",
            )
        )
    }

    private fun EducationalGraphBuilder.addTyping(
        sourceValue: String,
        conceptValue: String,
        conceptDefinitions: Map<String, String>,
    ) {
        val source = if (sourceValue.isVariableName()) {
            addNode(
                EducationalNode(
                    id = "variable:${sourceValue.variableLabel()}",
                    label = sourceValue.variableLabel(),
                    type = EducationalNodeType.VARIABLE,
                    originalKey = sourceValue,
                )
            )
        } else {
            addNode(
                EducationalNode(
                    id = "constant:${sourceValue.stableKey()}",
                    label = sourceValue,
                    type = EducationalNodeType.CONSTANT,
                    originalKey = sourceValue,
                )
            )
        }
        val concept = addConcept(conceptValue, conceptDefinitions[conceptValue.normalized()])
        addEdge(
            EducationalEdge(
                source = source.id,
                target = concept.id,
                type = EducationalEdgeType.TYPING,
                label = "i",
            )
        )
    }

    private fun EducationalGraphBuilder.addConcept(
        name: String,
        definition: String? = null,
    ): EducationalNode =
        addNode(
            EducationalNode(
                id = "concept:${name.stableKey()}",
                label = name,
                type = EducationalNodeType.CONCEPT,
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
        val roles = roleWires.mapIndexed { index, wire ->
            FrameRole(
                label = frameRoleLabel(index, wire.relation),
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
            kind = EducationalFrameKind.CHARACTERISTIC,
            originalAttributeName = attributeWire.relation,
        )
    }

    private fun RelationInstanceInfo.toEventFrameInfo(): FrameInfo =
        FrameInfo(
            name = typeName,
            roles = roles.mapIndexed { index, role ->
                FrameRole(
                    label = semanticRoleLabel(typeName, role.relation, index),
                    values = role.values,
                    originalRelation = role.relation,
                )
            },
            kind = EducationalFrameKind.EVENT,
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

    private fun semanticRoleLabel(predicateName: String, relationName: String, fallbackIndex: Int): String {
        val normalizedRelation = relationName.normalized()
        val argumentNumber = when {
            normalizedRelation.matches(Regex("a\\d+")) -> normalizedRelation.drop(1).toIntOrNull()
            normalizedRelation.matches(Regex("arg\\d+")) -> normalizedRelation.drop(3).toIntOrNull()
            else -> null
        }
        if (argumentNumber != null) return "a$argumentNumber"

        val predicateRoles = semanticRoleMappings[predicateName.normalized()].orEmpty()
        return predicateRoles[normalizedRelation] ?: "a${fallbackIndex + 1}"
    }

    private fun frameRoleLabel(index: Int, relation: String): String {
        val normalized = relation.normalized()
        return when {
            normalized == "ch" -> "ch"
            normalized == "v" -> "v"
            normalized == "r" -> "r"
            normalized.matches(Regex("a\\d+")) -> normalized
            normalized.matches(Regex("arg\\d+")) -> "a${normalized.drop(3)}"
            else -> "role${index + 1}"
        }
    }

    private fun classifyFrame(roles: List<String>): EducationalFrameKind {
        val normalized = roles.map(String::lowercase).toSet()
        return when {
            normalized.containsAll(setOf("ch", "v")) -> EducationalFrameKind.CHARACTERISTIC
            normalized.any { role -> role.matches(Regex("a\\d+")) } -> EducationalFrameKind.EVENT
            normalized.any { role -> role in functionalRoleRelations } -> EducationalFrameKind.FUNCTIONAL
            else -> EducationalFrameKind.UNKNOWN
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
        val kind: EducationalFrameKind = EducationalFrameKind.UNKNOWN,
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

        private val semanticRoleMappings = mapOf(
            "teachescourse" to mapOf("teacher" to "a1", "course" to "a2"),
            "enrolledincourse" to mapOf("student" to "a1", "course" to "a2"),
            "courseownership" to mapOf("organization" to "a1", "course" to "a2"),
            "coursehasgroup" to mapOf("course" to "a1", "group" to "a2"),
            "coursehaslecture" to mapOf("course" to "a1", "lecture" to "a2"),
            "lecturehasmaterial" to mapOf("lecture" to "a1", "material" to "a2"),
            "assignmentforgroup" to mapOf("assignment" to "a1", "group" to "a2", "lecture" to "a3"),
            "submissionforassignment" to mapOf("student" to "a1", "submission" to "a2", "assignment" to "a3"),
            "messageinlecturechat" to mapOf("user" to "a1", "message" to "a2", "lecture" to "a3"),
        )
        private const val showRelationTypeHierarchy = false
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
