package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.domain.SnepsPreviewResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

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

    @Test
    fun deducesWithArbitraryRelationNamesWithoutHardcodedFacts() {
        val output = DefaultSnepsTool().runScript(
            """
            (define likes object target result)
            (assert forall (${'$'}x ${'$'}y)
                ant (build likes *x object *y)
                cq (build target *x result *y))
            (assert likes Alice object tea)
            (describe (deduce target Alice result tea))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(LIKES OBJECT TARGET RESULT)",
                "(M1!)",
                "(M2!)",
                "(M3! (RESULT TEA) (TARGET ALICE))",
                "(M3!)"
            ),
            output
        )
    }

    @Test
    fun buildsNodesFromDefinedFrameApplications() {
        val output = DefaultSnepsTool().runScript(
            """
            (define-frame Person (class member) "[member] is a [class]")
            (describe (assert Person Socrates))
            (list-frames)
            (describe-frame Person)
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(FRAME PERSON (CLASS MEMBER) \"[member] is a [class]\")",
                "(M1! (CLASS PERSON) (MEMBER SOCRATES))",
                "(M1!)",
                "(PERSON)",
                "(FRAME PERSON (CLASS MEMBER) \"[member] is a [class]\")",
            ),
            output
        )
    }

    @Test
    fun supportsFramesWithoutPredicateRelation() {
        val output = DefaultSnepsTool().runScript(
            """
            (define-frame Mother (nil motherof))
            (describe (assert Mother Betty))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(FRAME MOTHER (NIL MOTHEROF))",
                "(M1! (MOTHEROF BETTY))",
                "(M1!)",
            ),
            output
        )
    }

    @Test
    fun supportsUserDrivesFrameExample() {
        val output = DefaultSnepsTool().runScript(
            """
            (define-frame Drives (ability driver car))

            (assert Drives Arthur Maybach)
            (assert Drives Igor Lada)
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(FRAME DRIVES (ABILITY DRIVER CAR))",
                "(M1!)",
                "(M2!)",
            ),
            output
        )
    }

    @Test
    fun allowsLowLevelRelationSyntaxWhenFramesAreDefined() {
        val output = DefaultSnepsTool().runScript(
            """
            (define-frame Person (class member))
            (describe (assert member Socrates))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(FRAME PERSON (CLASS MEMBER))",
                "(M1! (MEMBER SOCRATES))",
                "(M1!)",
            ),
            output
        )
    }

    @Test
    fun deducesUserSubclassExampleWithLowLevelRelations() {
        val output = DefaultSnepsTool().runScript(
            """
            (define object concept)
            (define sub-concept super-concept)

            (assert forall (${'$'}x ${'$'}c1 ${'$'}c2)
                &ant ((build object *x concept *c1)
                      (build sub-concept *c1 super-concept *c2))
                cq (build object *x concept *c2))

            (assert object Ivanov concept Student)
            (assert object Sidorov concept Reader)
            (assert sub-concept Student super-concept Reader)

            (describe (deduce object Ivanov concept Student))
            (describe (deduce object Ivanov concept Reader))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(OBJECT CONCEPT)",
                "(SUB-CONCEPT SUPER-CONCEPT)",
                "(M1!)",
                "(M2!)",
                "(M3!)",
                "(M4!)",
                "(M2! (CONCEPT STUDENT) (OBJECT IVANOV))",
                "(M2!)",
                "(M5! (CONCEPT READER) (OBJECT IVANOV))",
                "(M5!)",
            ),
            output
        )
    }

    @Test
    fun deducesThroughFrameApplications() {
        val output = DefaultSnepsTool().runScript(
            """
            (define-frame Man (class member))
            (define-frame Mortal (class member))
            (assert forall (${'$'}x)
                ant (build Man *x)
                cq (build Mortal *x))
            (assert Man Socrates)
            (describe (deduce Mortal Socrates))
            """.trimIndent()
        )

        assertEquals(
            listOf(
                "(FRAME MAN (CLASS MEMBER))",
                "(FRAME MORTAL (CLASS MEMBER))",
                "(M1!)",
                "(M2!)",
                "(M3! (CLASS MORTAL) (MEMBER SOCRATES))",
                "(M3!)",
            ),
            output
        )
    }

    @Test
    fun generatesGraphPreviewPng() {
        val preview = DefaultSnepsTool().generatePreview(
            """
            (define member class)
            (assert member Clyde class elephant)
            """.trimIndent()
        )

        if (preview is SnepsPreviewResult.Error) {
            error(preview.message)
        }
        val success = assertIs<SnepsPreviewResult.Success>(preview)
        assertTrue(success.pngBytes.size > 8)
        assertEquals(0x89.toByte(), success.pngBytes[0])
        assertEquals('P'.code.toByte(), success.pngBytes[1])
        assertEquals('N'.code.toByte(), success.pngBytes[2])
        assertEquals('G'.code.toByte(), success.pngBytes[3])
    }

    @Test
    fun graphPreviewUsesOnlyExplicitlyDefinedRelations() {
        val output = DefaultSnepsTool().runScript(
            """
            (define member class)
            (assert forall (${'$'}x)
                ant (build member *x class man)
                cq (build member *x class mortal))
            (assert member Socrates class man)
            (show)
            """.trimIndent()
        )

        val dot = output.last()
        assertTrue(dot.contains("MEMBER"))
        assertTrue(dot.contains("CLASS"))
        assertFalse(dot.contains("FORALL"))
        assertFalse(dot.contains("ANT"))
        assertFalse(dot.contains("CQ"))
    }

}
