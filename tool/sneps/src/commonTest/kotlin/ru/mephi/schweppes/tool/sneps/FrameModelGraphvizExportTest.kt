package ru.mephi.schweppes.tool.sneps

import ru.mephi.schweppes.tool.sneps.domain.SnepsDotExportResult
import ru.mephi.schweppes.tool.sneps.domain.SnepsPreviewResult
import ru.mephi.schweppes.tool.sneps.graphviz.GraphvizExportMode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FrameModelGraphvizExportTest {
    @Test
    fun exportsFrameModelWithCharacteristicAndEventFrames() {
        val export = DefaultSnepsTool().exportDot(
            script = """
                (define-frame SubscriptionOwner (nil ch v))
                (define-frame Payment (nil a1 a2 a3))
                (define sub-concept super-concept)
                (assert SubscriptionOwner Subscription User)
                (assert Payment User Subscription PaymentEntity)
                (assert sub-concept Subscriber super-concept User)
            """.trimIndent(),
            mode = GraphvizExportMode.FRAME_MODEL,
        )

        val dot = assertIs<SnepsDotExportResult.Success>(export).dot

        assertFalse(dot.contains("label=\"PRED\""))
        assertFalse(dot.contains("shape=\"point\""))
        assertTrue(dot.contains("shape=\"record\""))
        assertTrue(dot.contains("<ch>"))
        assertTrue(dot.contains("<v>"))
        assertTrue(dot.contains("<a1>"))
        assertTrue(dot.contains("<a2>"))
        assertTrue(dot.contains("<a3>"))
        assertTrue(dot.contains("shape=\"circle\""))
        assertTrue(dot.contains("style=\"dashed\""))
        assertTrue(dot.contains("label=\"i\""))
        assertTrue(dot.contains("label=\"ISA\""))
        assertFalse(dot.contains("-> \"concept:user\" [label=\"a1\""))
        assertFalse(dot.contains("-> \"concept:subscription\" [label=\"ch\""))
    }

    @Test
    fun exportsLmsFrameModelWithCharacteristicAndRelationInstanceFrames() {
        val export = DefaultSnepsTool().exportDot(
            script = LmsSnepsScript,
            mode = GraphvizExportMode.FRAME_MODEL,
        )

        val result = assertIs<SnepsDotExportResult.Success>(export)
        val dot = result.dot

        assertFalse(dot.contains("label=\"PRED\""))
        assertFalse(dot.contains("shape=\"point\""))
        assertTrue(dot.contains("rankdir=\"TB\""))
        assertTrue(dot.contains("shape=\"record\""))
        listOf(
            "KotlinBackend.Value",
            "LectureIntro.Value",
            "AssignmentOne.Deadline",
            "AnnaSubmissionOne.Score",
            "ChatMessageOne.Text",
            "TeachesCourse",
            "EnrolledInCourse",
            "CourseOwnership",
            "CourseHasGroup",
            "CourseHasLecture",
            "LectureHasMaterial",
            "AssignmentForGroup",
            "SubmissionForAssignment",
            "MessageInLectureChat",
        ).forEach { label -> assertTrue(dot.contains(label), "DOT must contain $label") }
        listOf("ch", "v", "a1", "a2", "a3").forEach { port ->
            assertTrue(dot.contains("<$port>"), "DOT must contain port $port")
        }
        assertTrue(dot.contains("\"frame:r1:teachescourse\""))
        assertTrue(dot.contains("\"frame:r1:teachescourse\":a1 -> \"constant:petrov\""))
        assertTrue(dot.contains("\"frame:r1:teachescourse\":a2 -> \"constant:kotlinbackend\""))
        assertNoServiceLabels(dot)
        assertFalse(result.diagnostics.any { it.contains("Frame M4 was not classified") })
        assertFalse(result.diagnostics.any { it.contains("was not rendered as a frame") })
    }

    @Test
    fun rendersLmsFrameModelPreviewPng() {
        val preview = DefaultSnepsTool().generatePreview(
            script = LmsSnepsScript,
            mode = GraphvizExportMode.FRAME_MODEL,
        )

        if (preview is SnepsPreviewResult.Error) {
            error(preview.message)
        }
        val success = assertIs<SnepsPreviewResult.Success>(preview)
        assertTrue(success.pngBytes.size > 8)
        assertTrue(success.diagnostics.none { it.contains("was not rendered as a frame") })
    }
}
