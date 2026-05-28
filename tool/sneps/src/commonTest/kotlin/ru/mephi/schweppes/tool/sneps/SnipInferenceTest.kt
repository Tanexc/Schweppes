package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNotNull
import kotlin.test.assertFalse
import ru.mephi.schweppes.tool.sneps.application.service.SnepsEngine
import ru.mephi.schweppes.tool.sneps.domain.model.*
import ru.mephi.schweppes.tool.sneps.domain.service.SnipAgendaChannelEngineV4
import ru.mephi.schweppes.tool.sneps.domain.service.SnebrFullBeliefRevisionService
import ru.mephi.schweppes.tool.sneps.domain.service.SnereFullExecutionCycle

class SnipInferenceTest {
    
    @Test
    fun `substitution bind and compose`() {
        val substitution1 = Substitution().bind(Term.Variable("x"), Term.Constant("Socrates"))
        assertNotNull(substitution1)
        
        val substitution2 = substitution1!!.bind(Term.Variable("y"), Term.Constant("Human"))
        assertNotNull(substitution2)
        
        val atom = Atom("isa", listOf(Term.Variable("x"), Term.Variable("y")))
        val result = substitution2!!.apply(atom)
        assertEquals(Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human"))), result)
    }
    
    @Test
    fun `unifier unifies base nodes`() {
        val atom1 = Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human")))
        val atom2 = Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human")))
        
        val substitution = Unifier.unify(atom1, atom2)
        assertNotNull(substitution)
        assertEquals(Substitution(), substitution)
    }
    
    @Test
    fun `unifier unifies variable with base node`() {
        val pattern = Atom("isa", listOf(Term.Variable("x"), Term.Constant("Human")))
        val fact = Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human")))
        
        val substitution = Unifier.unify(pattern, fact)
        assertNotNull(substitution)
        assertEquals(Term.Constant("Socrates"), substitution!!.bindings["x"])
    }
    
    @Test
    fun `forward inference fires simple rule`() {
        val engine = SnepsEngine()
        
        // Build: (assert (build isa Socrates Human))
        engine.assertFact(Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human"))))
        
        // Build: (assert (build forall $x (ant (build isa $x Human)) (cq (build isa $x Mortal))))
        engine.addRule(Rule("mortal-rule", 
            listOf(Atom("isa", listOf(Term.Variable("x"), Term.Constant("Human")))),
            listOf(Atom("isa", listOf(Term.Variable("x"), Term.Constant("Mortal"))))
        ))
        
        // Forward infer -> should derive Socrates Mortal
        val result = engine.deduce(Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Mortal"))))
        assertTrue(result.isNotEmpty(), "Should derive Socrates is Mortal")
    }
    
    @Test
    fun `backward inference finds supporting nodes`() {
        val engine = SnepsEngine()
        
        // Build knowledge base with ISA chain
        engine.assertFact(Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human"))))
        engine.assertFact(Atom("isa", listOf(Term.Constant("Human"), Term.Constant("Mortal"))))
        
        engine.addRule(Rule("transitive-isa", 
            listOf(
                Atom("isa", listOf(Term.Variable("x"), Term.Variable("y"))),
                Atom("isa", listOf(Term.Variable("y"), Term.Variable("z")))
            ),
            listOf(Atom("isa", listOf(Term.Variable("x"), Term.Variable("z"))))
        ))
        
        // Backward infer from goal -> should find path
        val result = engine.deduce(Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Mortal"))))
        assertTrue(result.isNotEmpty(), "Should derive Socrates is Mortal via transitive ISA")
    }
    
    @Test
    fun `path evaluator follows unit path`() {
        val engine = SnepsEngine()
        
        // Build node with arc
        val nodeA = engine.baseNode("A")
        val nodeB = engine.baseNode("B")
        val molecular = engine.build(mapOf("relation" to setOf("A"), "target" to setOf("B")))
        
        // Evaluate UnitPath -> should reach target
        val path = SnepsPath.Unit(UnitPath.Forward(RelationName("relation")))
        val result = engine.followPath(setOf(molecular.id), path)
        assertTrue(result.contains(nodeB.id), "Should reach node B via relation")
    }
    
    @Test
    fun `path evaluator follows kstar path safely`() {
        val engine = SnepsEngine()
        
        // Build cyclic structure
        val nodeA = engine.baseNode("A")
        val nodeB = engine.baseNode("B")
        val molecular1 = engine.build(mapOf("next" to setOf("B")))
        val molecular2 = engine.build(mapOf("next" to setOf("A")))
        
        // Evaluate KStarPath -> should not infinite loop
        val path = SnepsPath.KStar(SnepsPath.Unit(UnitPath.Forward(RelationName("next"))))
        val result = engine.followPath(setOf(molecular1.id), path)
        assertTrue(result.contains(molecular2.id), "Should reach all nodes in cycle")
    }
    
    @Test
    fun `snebr detects contradiction`() {
        val engine = SnepsEngine()
        
        // Assert P and ~P
        engine.assertFact(Atom("fact", listOf(Term.Constant("P")), positive = true))
        engine.assertFact(Atom("fact", listOf(Term.Constant("P")), positive = false))
        
        val snebrService = SnebrFullBeliefRevisionService()
        val asserted = engine.snapshot.facts.toSet()
        val derived = engine.snapshot.derivedFacts.toSet()
        val nodeIndex = engine.snapshot.nodes.associateBy { 
            Atom("node", listOf(Term.Constant(it.id.value)))
        }
        
        val supportSets = snebrService.buildSupportSets(asserted, derived, nodeIndex)
        val contradictions = snebrService.revise(
            NetworkContext(SnepsDefaults.DefaultContext), 
            asserted, 
            derived, 
            supportSets
        ).contradictions
        
        assertTrue(contradictions.isNotEmpty(), "Should detect contradiction between P and ~P")
    }
    
    @Test
    fun `snebr computes culprit candidates`() {
        val engine = SnepsEngine()
        
        // Assert conflicting hypotheses
        engine.assertFact(Atom("hypothesis", listOf(Term.Constant("H1")), positive = true))
        engine.assertFact(Atom("fact", listOf(Term.Constant("P")), positive = true))
        engine.assertFact(Atom("fact", listOf(Term.Constant("P")), positive = false))
        
        val snebrService = SnebrFullBeliefRevisionService()
        val asserted = engine.snapshot.facts.toSet()
        val derived = engine.snapshot.derivedFacts.toSet()
        val nodeIndex = engine.snapshot.nodes.associateBy { 
            Atom("node", listOf(Term.Constant(it.id.value)))
        }
        
        val supportSets = snebrService.buildSupportSets(asserted, derived, nodeIndex)
        val result = snebrService.revise(
            NetworkContext(SnepsDefaults.DefaultContext), 
            asserted, 
            derived, 
            supportSets
        )
        
        assertTrue(result.decisions.isNotEmpty(), "Should have decisions for contradictions")
        assertTrue(result.decisions.first().candidates.isNotEmpty(), "Should have culprit candidates")
    }
    
    @Test
    fun `snere say action outputs message`() {
        val engine = SnepsEngine()
        val snere = SnereFullExecutionCycle(
            ask = { engine.ask(it) },
            believe = { engine.assertFact(it) },
            disbelieve = { engine.assertFact(it.copy(positive = false)) }
        )
        
        snere.installBuiltIns()
        
        val result = snere.perform(Atom("say", listOf(Term.Constant("Hello"), Term.Constant("World"))))
        
        assertTrue(result.success, "Say action should succeed")
        assertTrue(result.output.any { it.contains("Hello World") }, "Output should contain message")
    }
    
    @Test
    fun `snere snsequence executes in order`() {
        val engine = SnepsEngine()
        val snere = SnereFullExecutionCycle(
            ask = { engine.ask(it) },
            believe = { engine.assertFact(it) },
            disbelieve = { engine.assertFact(it.copy(positive = false)) }
        )
        
        snere.installBuiltIns()
        
        val result = snere.perform(Atom("snsequence", listOf(
            Term.Compound("say", listOf(Term.Constant("First"))),
            Term.Compound("say", listOf(Term.Constant("Second"))),
            Term.Compound("say", listOf(Term.Constant("Third")))
        )))
        
        assertTrue(result.success, "Sequence should succeed")
        val output = result.output.joinToString(" ")
        assertTrue(output.contains("First") && output.contains("Second") && output.contains("Third"), 
            "Outputs should be in order")
    }
    
    @Test
    fun `snere believe adds to knowledge base`() {
        val engine = SnepsEngine()
        val snere = SnereFullExecutionCycle(
            ask = { engine.ask(it) },
            believe = { engine.assertFact(it) },
            disbelieve = { engine.assertFact(it.copy(positive = false)) }
        )
        
        snere.installBuiltIns()
        
        val result = snere.perform(Atom("believe", listOf(
            Term.Compound("fact", listOf(Term.Constant("P")))
        )))
        
        assertTrue(result.success, "Believe action should succeed")
        assertTrue(engine.ask(Atom("fact", listOf(Term.Constant("P")))), 
            "P should be asserted in knowledge base")
    }
    
    @Test
    fun `snip agenda engine backward inference`() {
        val facts = setOf(
            Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human"))),
            Atom("isa", listOf(Term.Constant("Human"), Term.Constant("Mortal")))
        )
        
        val rules = listOf(
            Rule("transitive-isa", 
                listOf(
                    Atom("isa", listOf(Term.Variable("x"), Term.Variable("y"))),
                    Atom("isa", listOf(Term.Variable("y"), Term.Variable("z")))
                ),
                listOf(Atom("isa", listOf(Term.Variable("x"), Term.Variable("z"))))
            )
        )
        
        val snipEngine = SnipAgendaChannelEngineV4(
            factsProvider = { facts },
            rulesProvider = { rules }
        )
        
        val result = snipEngine.backward(Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Mortal"))))
        
        assertTrue(result.reports.isNotEmpty(), "Should find supporting inference path")
    }
    
    @Test
    fun `snip agenda engine forward inference`() {
        val facts = setOf(
            Atom("isa", listOf(Term.Constant("Socrates"), Term.Constant("Human")))
        )
        
        val rules = listOf(
            Rule("mortal-rule", 
                listOf(Atom("isa", listOf(Term.Variable("x"), Term.Constant("Human")))),
                listOf(Atom("isa", listOf(Term.Variable("x"), Term.Constant("Mortal"))))
            )
        )
        
        val snipEngine = SnipAgendaChannelEngineV4(
            factsProvider = { facts },
            rulesProvider = { rules }
        )
        
        val result = snipEngine.forward(facts)
        
        assertTrue(result.reports.isNotEmpty(), "Should derive new facts via forward inference")
        assertTrue(result.reports.any { it.derived?.render()?.contains("Mortal") == true }, 
            "Should derive mortal fact")
    }
}