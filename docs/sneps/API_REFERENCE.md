# SNePS Workbench API Reference

## Overview

This document provides detailed API reference for the SNePS Workbench implementation, covering all major classes, methods, and data structures.

## Core Engine API

### SnepsEngine Class

**Package**: `ru.mephi.schweppes.tool.sneps.application.service`

#### Constructor
```kotlin
SnepsEngine()
```

#### Key Methods

##### Knowledge Management
- `fun reset(resetRelations: Boolean = false)` - Reset the knowledge base
- `fun defineRelation(name: String, description: String = "", system: Boolean = false)` - Define a new relation
- `fun assertFact(atom: Atom): NodeId` - Assert a fact and return node ID
- `fun assertNegation(atom: Atom)` - Assert a negation
- `fun erase(nodeId: NodeId): Boolean` - Remove a node

##### Context Management
- `fun setContext(name: String, hypotheses: Set<NodeId> = emptySet())` - Set a context
- `fun setDefaultContext(name: String)` - Set default context
- `fun setCurrentContext(name: String)` - Set current context
- `fun addToContext(name: String, nodes: Set<NodeId>)` - Add nodes to context
- `fun addToContext(name: String, atom: Atom)` - Add atom to context
- `fun removeFromContext(name: String, nodes: Set<NodeId>)` - Remove nodes from context
- `fun removeFromContext(name: String, atom: Atom)` - Remove atom from context
- `fun clearInferenceCache()` - Clear inference cache

##### Inference and Querying
- `fun deduce(query: Atom, limit: Int? = null): List<Atom>` - Deduce conclusions from query
- `fun findByPath(path: SnepsPath, target: NodeId): Set<NodeId>` - Find nodes by path
- `fun findMolecular(wires: Map<String, Set<String>>, assertedOnly: Boolean = false): List<SemanticNode>` - Find molecular nodes

##### Node Creation
- `fun variableNode(name: String? = null): SemanticNode` - Create variable node
- `fun anonymousBaseNode(prefix: String = "B"): SemanticNode` - Create anonymous base node
- `fun build(wires: Map<String, Set<String>>, kind: NodeKind = NodeKind.Molecular): SemanticNode` - Build molecular node
- `fun assertNode(node: SemanticNode, context: ContextName = currentContext): SemanticNode` - Assert node
- `fun assertWires(wires: Map<String, Set<String>>, context: ContextName = currentContext): SemanticNode` - Assert wires

##### Path Operations
- `fun definePath(relation: String, path: SnepsPath)` - Define a path

##### Concept and Frame Operations
- `fun registerConcept(name: String, definition: String, essentialFeatures: Set<String> = emptySet(), gloss: String = definition)` - Register concept
- `fun addConceptIsa(child: String, parent: String)` - Add concept inheritance
- `fun assertInstance(individual: String, concept: String)` - Assert instance
- `fun isInstanceOf(individual: String, concept: String): Boolean` - Check instance
- `fun defineFrame(name: String, definition: String, slots: List<FrameSlot>, gloss: String = definition)` - Define frame
- `fun addFrameIsa(child: String, parent: String)` - Add frame inheritance
- `fun assertFrameInstance(name: String, frame: String, arguments: Map<String, Set<String>>)` - Assert frame instance
- `fun isFrameInstanceOf(instance: String, frame: String): Boolean` - Check frame instance

##### Action and Plan Operations
- `fun addPlan(act: Atom, plan: Atom)` - Add plan
- `fun perform(action: Atom): PrimitiveActionResult` - Perform action

##### Export and Description
- `fun exportGraph(): KnowledgeGraph` - Export graph
- `fun describe(nodeIds: Collection<NodeId> = nodes.keys): List<String>` - Describe nodes

## SNePSLOG Parser API

### SnepsLogParser Class

**Package**: `ru.mephi.schweppes.tool.sneps.application.service`

#### Constructor
```kotlin
SnepsLogParser(private val source: String)
```

#### Key Methods
- `fun parseCommands(): List<SnepsLogCommand>` - Parse SNePSLOG commands

### SnepsLogCommand Sealed Interface

#### Command Types
- `Assert(wff: SnepsLogWff)` - Assert command
- `Ask(wff: SnepsLogWff, limit: Int? = null)` - Ask command
- `AskWh(wff: SnepsLogWff, askNot: Boolean)` - Ask-wh command
- `DefineFrame(name: String, slots: List<String>)` - Define frame
- `DefinePath(name: String, path: SnepsPath)` - Define path
- `Mode(mode: Int)` - Set mode
- `Reset` - Reset command
- `Run(script: String)` - Run script

### SnepsLogWff Sealed Interface

#### WFF Types
- `Atomic(predicate: String, arguments: List<String>)` - Atomic formula
- `AndOr(operator: String, operands: List<SnepsLogWff>)` - And/Or operation
- `Threshold(threshold: Int, operands: List<SnepsLogWff>)` - Threshold
- `Universal(variable: String, body: SnepsLogWff)` - Universal quantifier
- `NumericalExists(variable: String, number: Int, body: SnepsLogWff)` - Numerical exists

## GATN Parser API

### GatnParser Class

**Package**: `ru.mephi.schweppes.tool.sneps.application.service`

#### Constructor
```kotlin
GatnParser(private val grammar: GatnGrammar)
```

#### Key Methods
- `fun parse(tokens: List<String>): ParseResult` - Parse tokens
- `fun analyze(token: String): MorphologicalAnalysis` - Analyze token
- `fun generateSurface(node: ParseTreeNode): String` - Generate surface form

#### Companion Object Methods
- `fun defaultMiniGrammar(): GatnGrammar` - Get default grammar
- `fun createSimpleSemanticActionHandler(engine: SnepsEngine): (String, List<ParseTreeNode>) -> Atom?` - Create action handler

## Import/Export API

### SnepsImportExportCompatibilityAdapter Class

**Package**: `ru.mephi.schweppes.tool.sneps.infrastructure.adapter`

#### Key Methods
- `fun exportOutNet(snapshot: SnepsSnapshot): String` - Export to OutNet format
- `fun importDemo(source: String, engine: SnepsEngine): DemoImportResult` - Import demo
- `fun exportSessionReport(snapshot: SnepsSnapshot, journal: List<InferenceJournalEventV2Dto>): String` - Export session report

### SnepsNetSerializer Class

**Package**: `ru.mephi.schweppes.tool.sneps.infrastructure.adapter`

#### Constructor
```kotlin
SnepsNetSerializer()
```

#### Key Methods
- `fun exportOutNet(snapshot: SnepsSnapshot): String` - Export to OutNet format
- `fun exportDot(snapshot: SnepsSnapshot, options: DotExportOptions = DotExportOptions()): String` - Export to DOT format
- `fun exportGraphMl(snapshot: SnepsSnapshot): String` - Export to GraphML format
- `private fun String.xmlEscape(): String` - XML escape utility

## UI Facade API

### SnepsUiFacadeV4 Class

**Package**: `ru.mephi.schweppes.tool.sneps.application.service`

#### Constructor
```kotlin
SnepsUiFacadeV4(private val engine: SnepsEngine)
```

#### Key Methods

##### Inspection and Querying
- `fun inspectNode(id: String): NodeInspectorDto` - Inspect node
- `fun frameEditor(name: String): FrameEditorDto?` - Get frame editor
- `fun getContexts(): List<ContextDto>` - Get contexts
- `fun getFrameDefinitions(): List<FrameDefinitionDto>` - Get frame definitions
- `fun getBeliefRevisionState(): BeliefRevisionStateDto` - Get belief revision state

##### Command Execution
- `fun submitCommand(source: String, language: CommandLanguage = CommandLanguage.SNePSUL): List<String>` - Submit command
- `fun executeSnepsUl(source: String): CommandResultDto` - Execute SNePSUL
- `fun executeSnepsLog(source: String): CommandResultDto` - Execute SNePSLOG
- `fun importDemo(source: String): CommandResultDto` - Import demo
- `fun importJson(json: String): CommandResultDto` - Import JSON

##### Node Operations
- `fun selectCulprit(nodeId: String): CommandResultDto` - Select culprit
- `fun addBaseNode(name: String): CommandResultDto` - Add base node
- `fun addRelation(name: String, description: String = ""): CommandResultDto` - Add relation
- `fun addMolecularNode(wires: Map<String, Set<String>>): CommandResultDto` - Add molecular node
- `fun addRule(rule: Rule): CommandResultDto` - Add rule

##### Natural Language
- `fun parseNaturalLanguage(input: String): ParseResult` - Parse natural language
- `fun generateSurface(nodeId: String): String` - Generate surface form

##### Demo Replay
- `fun replayDemoStep(script: String, stepIndex: Int): DemoReplayStepDto?` - Replay demo step

## Data Models

### Core Domain Models

#### Atom
```kotlin
data class Atom(val predicate: String, val arguments: List<Term>)
```

#### Term
```kotlin
sealed interface Term {
    data class Constant(val text: String) : Term
    data class Variable(val name: String) : Term
}
```

#### Node
```kotlin
data class SemanticNode(
    val id: NodeId,
    val kind: NodeKind,
    val outgoing: Map<String, Set<String>>,
    val incoming: Map<String, Set<String>>
)
```

#### SnepsPath
```kotlin
sealed interface SnepsPath {
    data class Relation(val name: String) : SnepsPath
    data class Compose(val first: SnepsPath, val second: SnepsPath) : SnepsPath
    data class Inverse(val path: SnepsPath) : SnepsPath
    data class KStar(val path: SnepsPath) : SnepsPath
}
```

### DTO Models

#### CommandResultDto
```kotlin
@Serializable
data class CommandResultDto(
    val success: Boolean,
    val outputs: List<String>,
    val errors: List<String>,
    val nodesAdded: Set<String>,
    val nodesRemoved: Set<String>
)
```

#### ParseResult
```kotlin
@Serializable
data class ParseResult(
    val success: Boolean,
    val output: String,
    val parseTree: ParseTreeDto?
)
```

#### Graph DTOs
```kotlin
@Serializable
data class CanvasGraphDto(
    val nodes: List<CanvasNodeDto>,
    val edges: List<CanvasEdgeDto>
)

@Serializable
data class CanvasNodeDto(
    val id: String,
    val label: String,
    val type: String,
    val position: CanvasOffset
)

@Serializable
data class CanvasEdgeDto(
    val from: String,
    val to: String,
    val label: String,
    val type: String
)
```

## Configuration and Constants

### CommandLanguage Enum
```kotlin
enum class CommandLanguage {
    SNePSUL,
    SNePSLOG
}
```

### DotExportOptions
```kotlin
@Serializable
data class DotExportOptions(
    val includeLabels: Boolean = true,
    val includeTypes: Boolean = true,
    val clusterByType: Boolean = false
)
```

## Error Handling

### Exception Types
- `ParseException` - Parsing errors
- `ExecutionException` - Command execution errors
- `ImportException` - Import/export errors
- `ValidationException` - Data validation errors

### Error Response Format
```kotlin
data class ErrorResponse(
    val message: String,
    val code: String,
    val details: Map<String, Any>?
)
```

## Utility Functions

### String Utilities
- `String.xmlEscape()` - XML escaping
- Various string manipulation functions for parsing

### Collection Utilities
- Set operations for node management
- Map operations for relation handling

### Serialization Utilities
- JSON serialization/deserialization
- Custom serializers for complex types

---

This API reference provides comprehensive documentation for all major components of the SNePS Workbench. For usage examples and implementation details, refer to the Implementation Guide and User Guide.