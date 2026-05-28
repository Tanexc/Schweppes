# SNePS Workbench User Guide

## Introduction

The SNePS Workbench is a comprehensive environment for knowledge representation and reasoning using Semantic Networks. This guide provides instructions for using the various features of the workbench.

## Getting Started

### Installation

1. **Prerequisites**:
   - Java 11 or higher
   - Kotlin 1.9.0+
   - Gradle 7.0+

2. **Build the application**:
   ```bash
   ./gradlew build
   ```

3. **Run the application**:
   ```bash
   ./gradlew run
   ```

### Basic Usage

1. **Launch the Workbench**: Start the application from the command line or desktop shortcut
2. **Create a New Project**: Use the "New Project" option to start with a clean knowledge base
3. **Load Examples**: Import demo files from the examples directory to see the system in action

## Core Features

### 1. Knowledge Representation

#### Adding Base Nodes
```snepslog
addBaseNode("John")
addBaseNode("Mary")
```

#### Defining Relations
```snepslog
define relation friend "Friendship relationship"
define relation parent "Parent-child relationship"
```

#### Asserting Facts
```snepslog
assert friend(John, Mary)
assert parent(Alice, John)
```

### 2. Querying and Inference

#### Simple Queries
```snepslog
ask friend(John, x)        # Who are John's friends?
ask parent(x, John)        # Who are John's parents?
```

#### Complex Queries with Variables
```snepslog
ask and(friend(John, x), parent(x, y))  # Friends of John who have children
```

#### Inference Modes
- **Mode 1**: Basic forward chaining
- **Mode 2**: Enhanced inference with transitive closure
- **Mode 3**: Full belief revision with contradiction handling

### 3. Frame-Based Knowledge

#### Defining Frames
```snepslog
define frame Person with slots name age occupation
define frame Company with slots name industry employees
```

#### Creating Frame Instances
```snepslog
assert Person(name John, age 30, occupation Engineer)
assert Company(name Acme, industry Technology, employees {John Mary})
```

### 4. Natural Language Processing

The workbench includes a GATN parser for natural language understanding:

```
Input: "John runs quickly"
Output: Semantic representation that can be asserted as facts

Input: "Who are John's friends?"
Output: Query translated to SNePSLOG syntax
```

### 5. Visualization

The graph visualization provides:
- **Interactive Nodes**: Click to inspect properties
- **Draggable Interface**: Reposition nodes for better layout
- **Styled Edges**: Different colors and styles for relation types
- **Zoom and Pan**: Navigate large knowledge bases

## Advanced Features

### Path-Based Reasoning

```snepslog
define path friend-of-friend (compose friend friend)
ask friend-of-friend(John, x)  # Friends of John's friends
```

### Context Management

```snepslog
setCurrentContext("family-context")
addToContext("family-context", {John Mary Alice})
removeFromContext("family-context", {Bob})
```

### Import/Export

#### Supported Formats
- **DOT**: For Graphviz visualization
- **GraphML**: For external graph tools
- **JSON**: For data interchange
- **Session Reports**: For documentation

#### Export Commands
```snepslog
exportDot()           # Export to DOT format
exportGraphMl()       # Export to GraphML format
exportSessionReport() # Generate session documentation
```

## Command Reference

### SNePSLOG Commands

#### Basic Commands
- `assert <wff>` - Assert a well-formed formula
- `ask <wff>` - Query the knowledge base
- `askwh <wff>` - Query with variable binding
- `mode <n>` - Set inference mode (1, 2, or 3)

#### Definition Commands
- `define relation <name> <description>` - Define a new relation
- `define concept <name> <description>` - Define a new concept
- `define frame <name> with slots <slot1> <slot2>...` - Define a frame
- `define path <name> <path-expression>` - Define a path

#### Management Commands
- `reset` - Reset the knowledge base
- `run <script>` - Execute a script
- `import <filename>` - Import a demo file

### UI Commands

#### Graph Interaction
- **Click Node**: Inspect node properties
- **Drag Node**: Reposition node in visualization
- **Right-click**: Context menu with actions
- **Mouse Wheel**: Zoom in/out

#### Menu Options
- **File**: New, Open, Save, Export
- **Edit**: Undo, Redo, Clear
- **View**: Zoom, Layout, Themes
- **Tools**: Import, Export, Settings

## Example Workflows

### Family Relationships

1. Define family relations
2. Assert family facts
3. Query relationships
4. Visualize the family tree

```snepslog
# Step 1: Define relations
define relation parent "Parent relationship"
define relation spouse "Spouse relationship"

# Step 2: Assert facts
assert parent(John, Mary)
assert parent(John, Bob)
assert spouse(John, Susan)

# Step 3: Query
ask parent(John, x)        # John's children
ask spouse(x, Susan)       # Susan's spouse
```

### Logical Reasoning

1. Define logical rules
2. Assert premises
3. Query conclusions

```snepslog
# Define modus ponens
assert implies(and(implies(P, Q), P), Q)

# Assert premises
assert implies(Raining, WetGround)
assert Raining

# Query conclusion
ask WetGround  # Should be true
```

## Troubleshooting

### Common Issues

#### Parser Errors
- **Syntax Error**: Check command syntax and parentheses
- **Unknown Command**: Verify command spelling and availability
- **Mode Restrictions**: Some commands require specific modes

#### Performance Issues
- **Large Knowledge Bases**: Use contexts to focus reasoning
- **Complex Queries**: Break down into simpler queries
- **Memory Usage**: Clear inference cache when needed

#### Visualization Problems
- **Overlapping Nodes**: Use automatic layout or manual repositioning
- **Missing Edges**: Check relation definitions and assertions
- **Rendering Issues**: Update graphics drivers or reduce complexity

### Debugging Tips

1. **Use Session Reports**: Generate reports to see command history
2. **Export to External Tools**: Use DOT/GraphML for external analysis
3. **Test with Examples**: Verify functionality with provided demos
4. **Check Logs**: Review application logs for error details

## Best Practices

### Knowledge Organization
1. **Use Meaningful Names**: Clear, descriptive node and relation names
2. **Group Related Facts**: Use contexts for logical grouping
3. **Document Assumptions**: Use comments and descriptions
4. **Version Control**: Export and save important states

### Performance Optimization
1. **Use Appropriate Modes**: Match mode to reasoning needs
2. **Limit Query Complexity**: Break complex queries into steps
3. **Manage Contexts**: Use focused contexts for large knowledge bases
4. **Clear Caches**: Regularly clear inference caches

### Maintenance
1. **Regular Backups**: Export knowledge bases regularly
2. **Documentation**: Maintain session reports and documentation
3. **Testing**: Use the test suite to verify functionality
4. **Updates**: Keep the application updated with latest versions

## Support and Resources

### Documentation
- Implementation Guide: Detailed technical documentation
- Examples Directory: Working examples and demos
- API Reference: Complete API documentation

### Community
- Issue Tracker: Report bugs and request features
- Discussion Forum: Community support and discussions
- Contribution Guidelines: How to contribute to the project

### Training Resources
- Tutorial Videos: Step-by-step video guides
- Workshop Materials: Training materials and exercises
- Research Papers: Academic background and research

---

This user guide provides comprehensive instructions for using the SNePS Workbench. For more detailed technical information, refer to the Implementation Guide and API Reference documentation.