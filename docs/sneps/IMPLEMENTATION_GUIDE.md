# SNePS Workbench Documentation

## Overview

The SNePS Workbench is a Kotlin Multiplatform/Compose Desktop implementation of the Semantic Network Processing System (SNePS), providing a comprehensive environment for knowledge representation, reasoning, and natural language processing.

## Architecture

### Core Components

#### 1. SNePS Engine (`SnepsEngine.kt`)
- **Purpose**: Core knowledge representation and reasoning engine
- **Key Features**:
  - Semantic network management
  - Inference and deduction
  - Context management
  - Belief revision
  - Path-based reasoning

#### 2. SNePSLOG Parser/Runner (`SnepsLogParser.kt`, `SnepsLogRunner.kt`)
- **Purpose**: Parse and execute SNePSLOG commands
- **Key Features**:
  - Full SNePSLOG grammar support
  - Three operational modes (1, 2, 3)
  - WFF (Well-Formed Formula) parsing
  - Command execution pipeline

#### 3. GATN Parser (`GatnParser.kt`)
- **Purpose**: Generalized Augmented Transition Network for natural language processing
- **Key Features**:
  - Natural language parsing
  - Semantic action handling
  - Morphological analysis
  - Surface generation

#### 4. Import/Export System (`SnepsImportExportCompatibilityAdapter.kt`, `SnepsNetSerializer.kt`)
- **Purpose**: Data interchange and visualization export
- **Key Features**:
  - Multiple format support (DOT, GraphML, JSON)
  - Demo import functionality
  - Session reporting
  - XML escaping for GraphML

#### 5. UI Facade (`SnepsUiFacadeV4.kt`)
- **Purpose**: Unified interface for UI components
- **Key Features**:
  - Command execution orchestration
  - Context management
  - Frame editing
  - Natural language processing

## Implementation Details

### Kotlin Multiplatform Architecture

The project follows a clean architecture pattern with clear separation between:
- **Domain Layer**: Core business logic and models
- **Application Layer**: Use cases and services
- **Infrastructure Layer**: Adapters and external interfaces
- **Presentation Layer**: UI components and screens

### Key Design Patterns

1. **Facade Pattern**: `SnepsUiFacadeV4` provides a simplified interface to complex subsystems
2. **Strategy Pattern**: Different parsers (SNePSLOG, GATN) implement common interfaces
3. **Adapter Pattern**: Import/export adapters handle format conversions
4. **Observer Pattern**: UI components observe engine state changes

### Data Models

#### Semantic Network Structure
- **Nodes**: Base, molecular, and rule nodes with unique identifiers
- **Edges**: Directed relations between nodes
- **Contexts**: Named sets of nodes for focused reasoning
- **Frames**: Structured data with slots and values

#### Serialization
- **JSON**: For data interchange and snapshots
- **DOT**: For graph visualization with Graphviz
- **GraphML**: For external graph analysis tools

## API Reference

### Core Engine API

```kotlin
class SnepsEngine {
    fun assertFact(atom: Atom): NodeId
    fun deduce(query: Atom, limit: Int? = null): List<Atom>
    fun defineRelation(name: String, description: String = "")
    fun setCurrentContext(name: String)
    fun exportGraph(): KnowledgeGraph
}
```

### SNePSLOG API

```kotlin
class SnepsLogParser(private val source: String) {
    fun parseCommands(): List<SnepsLogCommand>
}

class SnepsLogRunner(private val engine: SnepsEngine) {
    fun run(source: String): List<SnepsLogExecutionResult>
    fun execute(command: SnepsLogCommand): List<String>
}
```

### Import/Export API

```kotlin
class SnepsImportExportCompatibilityAdapter {
    fun exportOutNet(snapshot: SnepsSnapshot): String
    fun importDemo(source: String, engine: SnepsEngine): DemoImportResult
    fun exportSessionReport(snapshot: SnepsSnapshot, journal: List<InferenceJournalEventV2Dto>): String
}

class SnepsNetSerializer {
    fun exportDot(snapshot: SnepsSnapshot, options: DotExportOptions = DotExportOptions()): String
    fun exportGraphMl(snapshot: SnepsSnapshot): String
}
```

## Usage Examples

### Basic Knowledge Representation

```kotlin
val engine = SnepsEngine()

// Define relations
engine.defineRelation("friend", "Friendship relation")

// Assert facts
engine.assertFact(Atom("friend", listOf(Term.Constant("John"), Term.Constant("Mary"))))

// Query knowledge
val results = engine.deduce(Atom("friend", listOf(Term.Constant("John"), Term.Variable("x"))))
```

### SNePSLOG Script Execution

```kotlin
val runner = SnepsLogRunner(engine)
val script = """
    mode 1
    define relation parent "Parent relationship"
    assert parent(John, Mary)
    ask parent(John, x)
""".trimIndent()

val results = runner.run(script)
```

### Natural Language Processing

```kotlin
val gatnParser = GatnParser.defaultMiniGrammar()
val service = SnalpsGatnCompatibilityService(gatnParser, semanticActionHandler)

val result = service.executeNaturalLanguageCommand("John runs quickly", engine)
```

## Testing Strategy

The project includes comprehensive test coverage:

### Unit Tests
- **Engine Tests**: Core functionality testing
- **Parser Tests**: Grammar and command parsing
- **Service Tests**: Integration and compatibility
- **Export Tests**: Format validation

### Test Files Created
1. `SnepsLogParserRunnerTest.kt` - SNePSLOG parsing and execution
2. `GatnParserSnalpsTest.kt` - GATN parser and natural language
3. `ImportExportTest.kt` - Import/export functionality
4. `SnepsEngineUiFacadeTest.kt` - Engine and UI integration
5. `SnepsLogCompatibilityServiceTest.kt` - Compatibility layer

## Configuration

### Build Configuration
- **Gradle**: Multiplatform build system
- **Kotlin**: 1.9.0+ for multiplatform support
- **Compose**: Desktop UI framework

### Runtime Configuration
- **Modes**: Three operational modes for different reasoning strategies
- **Contexts**: Multiple named contexts for focused reasoning
- **Export Options**: Customizable graph visualization settings

## Performance Considerations

### Memory Management
- Efficient node storage with unique identifiers
- Lazy evaluation for inference results
- Context-based memory isolation

### Inference Optimization
- Caching of deduction results
- Incremental belief revision
- Path-based query optimization

## Extensibility

The architecture supports extension through:
- **Custom Relations**: Define new relation types
- **Plugin System**: Add new parsers and exporters
- **UI Components**: Custom visualization widgets
- **Action Handlers**: Extend semantic actions

## Troubleshooting

### Common Issues

1. **Parser Errors**: Check SNePSLOG syntax and mode settings
2. **Memory Issues**: Monitor context usage and clear caches
3. **Export Failures**: Verify file permissions and format compatibility
4. **UI Rendering**: Check Compose version and graphics drivers

### Debugging Tips
- Use session reports for command history
- Enable detailed logging for parser debugging
- Export to DOT/GraphML for visual inspection
- Test with provided example files

## Future Enhancements

Planned improvements include:
- Enhanced natural language understanding
- Advanced visualization features
- Distributed reasoning capabilities
- Machine learning integration
- Web-based interface

## Contributing

See the project's contribution guidelines for details on:
- Code style and standards
- Testing requirements
- Documentation expectations
- Pull request process