# SNePS Workbench Examples

This directory contains example files demonstrating various capabilities of the SNePS Workbench.

## Example Files

### 1. Family Relations Demo (`family_relations.snepslog`)
- Demonstrates basic family relationships and inheritance
- Shows path-based reasoning (grandparent relationships)
- Includes frame-based structured data

### 2. Animal Kingdom Demo (`animal_kingdom.snepslog`)
- Demonstrates concept hierarchies and inheritance
- Shows instance relationships and property frames
- Includes querying across hierarchies

### 3. Logical Reasoning Demo (`logical_reasoning.snepslog`)
- Demonstrates inference rules and logical reasoning
- Shows modus ponens and transitivity
- Includes belief revision with contradictions

### 4. Natural Language Demo (`natural_language.demo`)
- Demonstrates GATN parser capabilities
- Shows natural language understanding
- Includes semantic representation generation

### 5. Comprehensive Demo (`comprehensive_demo.snepslog`)
- Complete demonstration of all SNePS capabilities
- Combines relations, hierarchies, frames, inference, and more
- Shows the full range of system functionality

## How to Use

1. **Load a demo file**: Use the import functionality in the SNePS Workbench UI
2. **Run commands**: Execute the SNePSLOG commands sequentially
3. **Observe results**: Watch the knowledge base build and queries execute
4. **Visualize**: Use the graph visualization to see the semantic network

## File Formats

- **`.snepslog`**: SNePSLOG command files
- **`.demo`**: Demo description files
- **`.snepsul`**: SNePSUL command files (alternative syntax)

## Running Examples

### Command Line (if available)
```bash
# Load and run a demo
./gradlew run --args="--demo docs/sneps/examples/family_relations.snepslog"
```

### UI Interface
1. Open the SNePS Workbench application
2. Use the "Import Demo" functionality
3. Select the desired example file
4. Execute the commands step by step or all at once

## Expected Outcomes

Each demo should demonstrate:
- Successful parsing of commands
- Proper knowledge base construction
- Correct inference results
- Meaningful query responses
- Visual graph representation

## Troubleshooting

If examples don't work as expected:
1. Check that all required dependencies are installed
2. Verify the SNePS engine is properly initialized
3. Ensure the file format matches the expected syntax
4. Check for any error messages in the console/logs