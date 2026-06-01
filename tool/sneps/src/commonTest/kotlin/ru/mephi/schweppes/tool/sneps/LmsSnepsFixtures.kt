package ru.mephi.schweppes.tool.sneps

internal val LmsSnepsScript = """
    (define concept-name definition sub-concept super-concept instance concept)
    (define rel-instance rel-type teacher course student organization group lecture material assignment submission user message)
    (define ch value deadline score text)

    (assert concept-name Person definition "human participant of the educational domain")
    (assert concept-name User definition "registered LMS user with an account")
    (assert concept-name Student definition "student enrolled in courses")
    (assert concept-name Teacher definition "teacher who runs courses")
    (assert concept-name Course definition "educational course")
    (assert concept-name LearningContent definition "learning content item")
    (assert concept-name Lecture definition "course lecture")
    (assert concept-name LearningMaterial definition "lecture material")
    (assert concept-name Assignment definition "course assignment")
    (assert concept-name Submission definition "student submission")
    (assert concept-name Organization definition "course owner organization")
    (assert concept-name Group definition "student group")
    (assert concept-name Message definition "lecture chat message")

    (assert sub-concept Student super-concept User)
    (assert sub-concept Teacher super-concept User)
    (assert sub-concept User super-concept Person)
    (assert sub-concept Course super-concept LearningContent)
    (assert sub-concept Lecture super-concept LearningContent)
    (assert sub-concept LearningMaterial super-concept LearningContent)
    (assert sub-concept Assignment super-concept LearningContent)
    (assert sub-concept TeachesCourse super-concept CourseParticipation)
    (assert sub-concept EnrolledInCourse super-concept CourseParticipation)
    (assert sub-concept CourseParticipation super-concept EducationalRelation)
    (assert sub-concept CourseOwnership super-concept StructuralRelation)
    (assert sub-concept CourseHasGroup super-concept StructuralRelation)
    (assert sub-concept CourseHasLecture super-concept StructuralRelation)
    (assert sub-concept LectureHasMaterial super-concept StructuralRelation)
    (assert sub-concept AssignmentForGroup super-concept ActivityRelation)
    (assert sub-concept SubmissionForAssignment super-concept ActivityRelation)
    (assert sub-concept MessageInLectureChat super-concept ActivityRelation)
    (assert sub-concept StructuralRelation super-concept EducationalRelation)
    (assert sub-concept ActivityRelation super-concept EducationalRelation)

    (assert instance Anna concept Student)
    (assert instance Gregory concept Student)
    (assert instance Petrov concept Teacher)
    (assert instance Mephi concept Organization)
    (assert instance KotlinBackend concept Course)
    (assert instance GroupB23514 concept Group)
    (assert instance LectureIntro concept Lecture)
    (assert instance SlidesIntro concept LearningMaterial)
    (assert instance AssignmentOne concept Assignment)
    (assert instance AnnaSubmissionOne concept Submission)
    (assert instance ChatMessageOne concept Message)

    (assert rel-instance R1 rel-type TeachesCourse teacher Petrov course KotlinBackend)
    (assert rel-instance R2 rel-type EnrolledInCourse student Anna course KotlinBackend)
    (assert rel-instance R3 rel-type EnrolledInCourse student Gregory course KotlinBackend)
    (assert rel-instance R4 rel-type CourseOwnership organization Mephi course KotlinBackend)
    (assert rel-instance R5 rel-type CourseHasGroup course KotlinBackend group GroupB23514)
    (assert rel-instance R6 rel-type CourseHasLecture course KotlinBackend lecture LectureIntro)
    (assert rel-instance R7 rel-type LectureHasMaterial lecture LectureIntro material SlidesIntro)
    (assert rel-instance R8 rel-type AssignmentForGroup assignment AssignmentOne group GroupB23514 lecture LectureIntro)
    (assert rel-instance R9 rel-type SubmissionForAssignment student Anna submission AnnaSubmissionOne assignment AssignmentOne)
    (assert rel-instance R10 rel-type MessageInLectureChat user Anna message ChatMessageOne lecture LectureIntro)

    (assert ch KotlinBackend value "Kotlin Backend Course")
    (assert ch LectureIntro value "Introduction to Kotlin")
    (assert ch AssignmentOne deadline "2026-06-01")
    (assert ch AnnaSubmissionOne score "95")
    (assert ch ChatMessageOne text "I have submitted the assignment")

    (assert forall (${'$'}x)
        ant (build instance *x concept Student)
        cq (build instance *x concept User))
    (describe (deduce instance Anna concept User))
    (describe (deduce sub-concept Student super-concept Person))
""".trimIndent()

internal fun assertNoServiceLabels(dot: String) {
    val serviceLabels = listOf(
        "concept-name",
        "definition",
        "sub-concept",
        "super-concept",
        "rel-instance",
        "rel-type",
        "instance",
        "concept",
    )
    serviceLabels.forEach { label ->
        kotlin.test.assertFalse(
            dot.contains("label=\"$label\"", ignoreCase = true),
            "DOT must not contain visible service label $label",
        )
    }
    listOf("CourseParticipation", "StructuralRelation", "ActivityRelation", "EducationalRelation").forEach { label ->
        kotlin.test.assertFalse(
            dot.contains("label=\"$label\""),
            "DOT must not contain relation type hierarchy label $label",
        )
    }
}
