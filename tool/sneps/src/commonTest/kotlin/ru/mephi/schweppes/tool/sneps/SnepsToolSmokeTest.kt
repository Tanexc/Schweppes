package ru.mephi.schweppes.tool.sneps

import kotlin.test.Test
import kotlin.test.assertEquals

class SnepsToolSmokeTest {
    @Test
    fun rendersManualReductionExamplesLikeSnepsWithoutPromptAndCpuTime() {
        val output = DefaultSnepsTool().runScript(
            """
            (define member class agent object recipient)
            (describe (assert member (snoopy rover) class (dog animal)))
            (describe (deduce member snoopy class dog))
            (describe (assert agent john act gives object book-1 recipient mary))
            (describe (deduce agent john act gives object book-1))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(MEMBER CLASS AGENT OBJECT RECIPIENT)",
                "(M1! (CLASS ANIMAL DOG) (MEMBER ROVER SNOOPY))",
                "(M1!)",
                "(M2! (CLASS DOG) (MEMBER SNOOPY))",
                "(M2!)",
                "(M3! (ACT GIVES) (AGENT JOHN) (OBJECT BOOK-1) (RECIPIENT MARY))",
                "(M3!)",
                "(M4! (ACT GIVES) (AGENT JOHN) (OBJECT BOOK-1))",
                "(M4!)"
            ),
            output
        )
    }

    @Test
    fun rendersPeopleScriptLikeOriginalMeaningfulOutput() {
        val output = DefaultSnepsTool().runScript(
            """
            (define instance concept)
            (define sub-concept super-concept)
            (assert forall (${'$'}c1 ${'$'}c2 ${'$'}c3)
                &ant ((build sub-concept *c1 super-concept *c2)
                      (build sub-concept *c2 super-concept *c3))
                cq (build sub-concept *c1 super-concept *c3))
            (assert forall (${'$'}x ${'$'}c1 ${'$'}c2)
                &ant ((build instance *x concept *c1)
                      (build sub-concept *c1 super-concept *c2))
                cq (build instance *x concept *c2))
            (assert sub-concept Greek super-concept Human)
            (assert instance Hercules concept Greek)
            (assert instance Aristotle concept Greek)
            (describe (deduce instance Hercules concept Mammal))
            (describe (deduce concept Human))
            (assert sub-concept Human super-concept Mammal)
            (describe (deduce concept Mammal))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(INSTANCE CONCEPT)",
                "(SUB-CONCEPT SUPER-CONCEPT)",
                "(M1!)",
                "(M2!)",
                "(M3!)",
                "(M4!)",
                "(M5!)",
                "(M9! (CONCEPT HUMAN))",
                "(M9!)",
                "(M11!)"
            ),
            output
        )
    }

    @Test
    fun rendersFindAndDescribeFindLikeOriginalMeaningfulOutput() {
        val output = DefaultSnepsTool().runScript(
            """
            (define member class)
            (assert member Clyde class elephant)
            (find class elephant)
            (describe (find class elephant))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(MEMBER CLASS)",
                "(M1!)",
                "(M1!)",
                "(M1! (CLASS ELEPHANT) (MEMBER CLYDE))",
                "(M1!)"
            ),
            output
        )
    }

    @Test
    fun rendersSingleStepRuleDeduceLikeOriginalMeaningfulOutput() {
        val output = DefaultSnepsTool().runScript(
            """
            (define member class)
            (assert forall (${'$'}x)
                ant (build member *x class man)
                cq (build member *x class mortal))
            (assert member Socrates class man)
            (describe (deduce member Socrates class mortal))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(MEMBER CLASS)",
                "(M1!)",
                "(M2!)",
                "(M3! (CLASS MORTAL) (MEMBER SOCRATES))",
                "(M3!)"
            ),
            output
        )
    }

}
