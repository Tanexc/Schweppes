package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.application.service.SnepsUiFacadeV4
import ru.mephi.schweppes.tool.sneps.domain.model.Atom
import ru.mephi.schweppes.tool.sneps.domain.model.Term

class SnepsEngineEnhancedTest {
    private val engine = SnepsEngine()

    @Test
    fun contextManagement() {
        // Test setCurrentContext
        engine.setCurrentContext("test-context")
        assertEquals("test-context", engine.currentContext)

        // Test addToContext with nodes
        val node = engine.assertFact(Atom("P", listOf(Term.Constant("a"))))
        engine.addToContext("test-context", setOf(node.id))
        
        // Test addToContext with atom
        engine.addToContext("test-context", Atom("Q", listOf(Term.Constant("b"))))

        // Test removeFromContext with nodes
        engine.removeFromContext("test-context", setOf(node.id))

        // Test removeFromContext with atom
        engine.removeFromContext("test-context", Atom("Q", listOf(Term.Constant("b"))))

        // Test clearInferenceCache
        engine.clearInferenceCache()
    }

    @Test
    fun findOrCreateNodeForAtom() {
        val atom = Atom("test-relation", listOf(Term.Constant("test-arg")))
        
        // First call should create a node
        val nodeId1 = engine.findOrCreateNodeForAtom(atom)
        assertTrue(nodeId1.value.isNotEmpty())

        // Second call should find the same node
        val nodeId2 = engine.findOrCreateNodeForAtom(atom)
        assertEquals(nodeId1, nodeId2)
    }

    @Test
    fun findNodeForAtom() {
        val atom = Atom("test-relation", listOf(Term.Constant("test-arg")))
        
        // Should return null for non-existent atom
        val nodeId1 = engine.findNodeForAtom(atom)
        assertEquals(null, nodeId1)

        // After asserting, should find the node
        engine.assertFact(atom)
        val nodeId2 = engine.findNodeForAtom(atom)
        assertTrue(nodeId2 != null)
    }

    @Test
    fun enhancedExportCapabilities() {
        // Add some content
        engine.defineRelation("friend", "Friendship relation")
        engine.assertFact(Atom("friend", 
            listOf(Term.Constant("John"), Term.Constant("Mary"))
        ))

        // Test graph export
        val graph = engine.exportGraph()
        assertTrue(graph.nodes.isNotEmpty())
        assertTrue(graph.edges.isNotEmpty())

        // Test describe functionality
        val descriptions = engine.describe()
        assertTrue(descriptions.isNotEmpty())
    }

    @Test
    fun pathFinding() {
        // Define a path
        engine.definePath("friend-path", 
            ru.mephi.schweppes.tool.sneps.domain.model.SnepsPath.Relation("friend")
        )

        // Add some facts
        val john = engine.assertFact(Atom("friend", 
            listOf(Term.Constant("John"), Term.Constant("Mary"))
        ))
        
        val mary = engine.assertFact(Atom("friend", 
            listOf(Term.Constant("Mary"), Term.Constant("Bob"))
        ))

        // Test path finding
        val path = ru.mephi.schweppes.tool.sneps.domain.model.SnepsPath.Relation("friend")
        val results = engine.findByPath(path, john.id)
        assertTrue(results.isNotEmpty())
    }

    @Test
    fun molecularNodeOperations() {
        // Create molecular node
        val wires = mapOf(
            "arg1" to setOf("value1"),
            "arg2" to setOf("value2")
        )
        
        val molecularNode = engine.build(wires)
        assertTrue(molecularNode.id.value.isNotEmpty())

        // Test findMolecular
        val foundNodes = engine.findMolecular(wires)
        assertTrue(foundNodes.isNotEmpty())
    }
}

class SnepsUiFacadeV4Test {
    private val engine = SnepsEngine()
    private val facade = SnepsUiFacadeV4(engine)

    @Test
    fun submitCommandSnepsUl() {
        val result = facade.submitCommand("(define relation test "test relation")", 
            ru.mephi.schweppes.tool.sneps.application.service.CommandLanguage.SNePSUL)
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("relation") || it.contains("defined") })
    }

    @Test
    fun submitCommandSnepsLog() {
        val result = facade.submitCommand("define relation test "test relation"", 
            ru.mephi.schweppes.tool.sneps.application.service.CommandLanguage.SNePSLOG)
        
        assertTrue(result.isNotEmpty())
        assertTrue(result.any { it.contains("relation") || it.contains("defined") })
    }

    @Test
    fun executeSnepsUl() {
        val result = facade.executeSnepsUl("(define relation test "test relation")")
        
        assertTrue(result.success)
        assertTrue(result.outputs.isNotEmpty())
    }

    @Test
    fun executeSnepsLog() {
        val result = facade.executeSnepsLog("define relation test "test relation"")
        
        assertTrue(result.success)
        assertTrue(result.outputs.isNotEmpty())
    }

    @Test
    fun getContexts() {
        engine.setContext("test-context")
        val contexts = facade.getContexts()
        
        assertTrue(contexts.isNotEmpty())
        assertTrue(contexts.any { it.name == "test-context" })
    }

    @Test
    fun getFrameDefinitions() {
        engine.defineFrame("Person", "A person frame", 
            listOf(
                ru.mephi.schweppes.tool.sneps.domain.model.FrameSlot("name", "string"),
                ru.mephi.schweppes.tool.sneps.domain.model.FrameSlot("age", "number")
            )
        )
        
        val frames = facade.getFrameDefinitions()
        assertTrue(frames.isNotEmpty())
        assertTrue(frames.any { it.name == "Person" })
    }

    @Test
    fun addBaseNode() {
        val result = facade.addBaseNode("test-node")
        
        assertTrue(result.success)
        assertTrue(result.outputs.isNotEmpty())
    }

    @Test
    fun addRelation() {
        val result = facade.addRelation("test-relation", "Test relation description")
        
        assertTrue(result.success)
        assertTrue(result.outputs.isNotEmpty())
    }

    @Test
    fun addMolecularNode() {
        val wires = mapOf(
            "arg1" to setOf("value1"),
            "arg2" to setOf("value2")
        )
        
        val result = facade.addMolecularNode(wires)
        
        assertTrue(result.success)
        assertTrue(result.outputs.isNotEmpty())
    }

    @Test
    fun parseNaturalLanguage() {
        val result = facade.parseNaturalLanguage("John runs")
        
        assertTrue(result.success)
        assertTrue(result.parseTree != null)
    }

    @Test
    fun generateSurface() {
        // First create a node
        val node = engine.assertFact(Atom("runs", listOf(Term.Constant("John"))))
        
        val surface = facade.generateSurface(node.id.value)
        
        assertTrue(surface.isNotEmpty())
        assertTrue(surface.contains("John") || surface.contains("runs"))
    }
}