package ru.ratcraft.meshyou.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

// ======================== API DTOs: academic_years ========================

@Serializable
data class AcademicYearItemDTO(
    @SerialName("id") val id: Long = 0L,
    @SerialName("name") val name: String? = null,
    @SerialName("begin_date") val beginDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("current_year") val currentYear: Boolean? = null,
    @SerialName("calendar_id") val calendarId: Long? = null
)

// ======================== API DTOs: /api/soft_skills/v1 ========================

@Serializable
data class SoftSkillsPeriodDTO(
    @SerialName("period_id") val periodId: Long = 0L,
    @SerialName("period_name") val periodName: String? = null,
    @SerialName("exist_teacher_answer") val existTeacherAnswer: Boolean = false,
    @SerialName("exist_student_answer") val existStudentAnswer: Boolean = false,
    @SerialName("is_current") val isCurrent: Boolean = false,
    @SerialName("begin_date") val beginDate: String? = null,
    @SerialName("end_date") val endDate: String? = null
)

@Serializable
data class SoftSkillsPeriodsResponseDTO(
    @SerialName("periods") val periods: List<SoftSkillsPeriodDTO>? = null,
    @SerialName("student_person_id") val studentPersonId: String? = null,
    @SerialName("academic_year_id") val academicYearId: Long? = null,
    @SerialName("academic_year_name") val academicYearName: String? = null
)

@Serializable
data class SoftSkillsSubjectDTO(
    @SerialName("subject_id") val subjectId: Long = 0L,
    @SerialName("subject_name") val subjectName: String? = null
)

@Serializable
data class SoftSkillsTeacherDTO(
    @SerialName("staff_id") val staffId: Long = 0L,
    @SerialName("organization_id") val organizationId: Long = 0L,
    @SerialName("subjects") val subjects: List<SoftSkillsSubjectDTO>? = null,
    @SerialName("teacher_fio") val teacherFio: String? = null
)

@Serializable
data class SoftSkillsTeacherSubjectsResponseDTO(
    @SerialName("teachers") val teachers: List<SoftSkillsTeacherDTO>? = null,
    @SerialName("student_person_id") val studentPersonId: String? = null,
    @SerialName("academic_year_id") val academicYearId: Long? = null,
    @SerialName("academic_year_name") val academicYearName: String? = null
)

@Serializable
data class SoftSkillsResultItemDTO(
    @SerialName("id") val id: Long = 0L,
    @SerialName("question_id") val questionId: Long = 0L,
    @SerialName("question") val question: String? = null,
    @SerialName("question_number") val questionNumber: Int = 0,
    @SerialName("answer_id") val answerId: Long = 0L,
    @SerialName("answer") val answer: String? = null,
    @SerialName("answer_weight") val answerWeight: Int = 0
)

@Serializable
data class SoftSkillsGroupResultDTO(
    @SerialName("question_group_id") val questionGroupId: Long = 0L,
    @SerialName("question_group_number") val questionGroupNumber: Int = 0,
    @SerialName("question_group_name") val questionGroupName: String? = null,
    @SerialName("questions") val questions: List<SoftSkillsResultItemDTO>? = null
)

@Serializable
data class SoftSkillsTeacherSurveyResponseDTO(
    @SerialName("academic_year_id") val academicYearId: Long? = null,
    @SerialName("academic_year_name") val academicYearName: String? = null,
    @SerialName("period_id") val periodId: Long? = null,
    @SerialName("period_name") val periodName: String? = null,
    @SerialName("staff_id") val staffId: Long = 0L,
    @SerialName("organization_id") val organizationId: Long = 0L,
    @SerialName("survey_id") val surveyId: Long? = null,
    @SerialName("teacher_results") val teacherResults: List<SoftSkillsGroupResultDTO>? = null
)

@Serializable
data class SoftSkillsStudentSurveyResponseDTO(
    @SerialName("academic_year_id") val academicYearId: Long? = null,
    @SerialName("academic_year_name") val academicYearName: String? = null,
    @SerialName("period_id") val periodId: Long? = null,
    @SerialName("period_name") val periodName: String? = null,
    @SerialName("organization_id") val organizationId: Long = 0L,
    @SerialName("survey_id") val surveyId: Long? = null,
    @SerialName("student_results") val studentResults: List<SoftSkillsGroupResultDTO>? = null
)

@Serializable
data class SoftSkillsQuestionTemplateDTO(
    @SerialName("question_id") val questionId: Long = 0L,
    @SerialName("question") val question: String? = null,
    @SerialName("question_number") val questionNumber: Int = 0
)

@Serializable
data class SoftSkillsQuestionGroupTemplateDTO(
    @SerialName("question_group_id") val questionGroupId: Long = 0L,
    @SerialName("question_group_number") val questionGroupNumber: Int = 0,
    @SerialName("question_group_name") val questionGroupName: String? = null,
    @SerialName("questions") val questions: List<SoftSkillsQuestionTemplateDTO>? = null
)

@Serializable
data class SoftSkillsAnswerOptionDTO(
    @SerialName("answer_id") val answerId: Long = 0L,
    @SerialName("answer") val answer: String? = null,
    @SerialName("answer_weight") val answerWeight: Int = 0
)

@Serializable
data class SoftSkillsQuestionsAnswersResponseDTO(
    @SerialName("question_groups") val questionGroups: List<SoftSkillsQuestionGroupTemplateDTO>? = null,
    @SerialName("total_questions_count") val totalQuestionsCount: Int = 0,
    @SerialName("answers") val answers: List<SoftSkillsAnswerOptionDTO>? = null
)

@Serializable
data class SoftSkillsAnswerInputDTO(
    @SerialName("question_id") val questionId: Long,
    @SerialName("answer_id") val answerId: Long
)

@Serializable
data class SoftSkillsSaveSurveyRequestDTO(
    @SerialName("student_person_id") val studentPersonId: String,
    @SerialName("period_id") val periodId: Long,
    @SerialName("answers") val answers: List<SoftSkillsAnswerInputDTO>
)

@Serializable
data class SoftSkillsSaveSurveyResponseDTO(
    @SerialName("survey_id") val surveyId: Long? = null,
    @SerialName("answers") val answers: List<SoftSkillsAnswerInputDTO>? = null
)

// ======================== UI / Domain Models ========================

@Serializable
data class SoftSkillsAcademicYear(
    val id: Long,
    val name: String,
    val beginDate: String = "",
    val endDate: String = "",
    val isCurrent: Boolean = false,
    val calendarId: Long? = null
)

@Serializable
data class SoftSkillsPeriod(
    val periodId: Long,
    val periodName: String,
    val existTeacherAnswer: Boolean,
    val existStudentAnswer: Boolean,
    val isCurrent: Boolean,
    val beginDate: String,
    val endDate: String
)

@Serializable
data class SoftSkillsPeriodsCache(
    val studentPersonId: String,
    val academicYearId: Long?,
    val academicYearName: String,
    val periods: List<SoftSkillsPeriod>
)

@Serializable
data class SoftSkillsSubject(
    val subjectId: Long,
    val subjectName: String
)

@Serializable
data class SoftSkillsTeacherInfo(
    val staffId: Long,
    val organizationId: Long,
    val teacherFio: String,
    val subjects: List<SoftSkillsSubject>,
    val surveyId: Long? = null,
    val results: List<SoftSkillsGroupResultDTO> = emptyList(),
    val averageWeight: Double? = null,
    val answeredCount: Int = 0,
    val error: String? = null
) {
    val subjectsLabel: String
        get() = subjects.joinToString(", ") { it.subjectName }.ifBlank { "Предмет не указан" }
}

@Serializable
data class SoftSkillsTeacherAnswerEntry(
    val staffId: Long,
    val organizationId: Long,
    val surveyId: Long?,
    val teacherFio: String,
    val subjectsLabel: String,
    val answerRecordId: Long,
    val answerId: Long,
    val answerText: String,
    val answerWeight: Int
)

@Serializable
data class SoftSkillsQuestionComparison(
    val questionId: Long,
    val questionNumber: Int,
    val questionText: String,
    val studentRecordId: Long? = null,
    val studentAnswerId: Long? = null,
    val studentAnswerText: String? = null,
    val studentWeight: Int? = null,
    val teacherEntries: List<SoftSkillsTeacherAnswerEntry> = emptyList()
) {
    fun teacherWeightFor(selectedStaffId: Long?): Int? {
        val graded = teacherEntries.filter { it.answerWeight > 0 }
        return if (selectedStaffId != null) {
            graded.firstOrNull { it.staffId == selectedStaffId }?.answerWeight
        } else {
            val weights = graded.map { it.answerWeight }
            if (weights.isEmpty()) null else weights.average().roundToInt()
        }
    }

    fun teacherAnswerTextFor(selectedStaffId: Long?): String? {
        return if (selectedStaffId != null) {
            teacherEntries.firstOrNull { it.staffId == selectedStaffId }?.answerText
        } else {
            val graded = teacherEntries.filter { it.answerWeight > 0 }
            if (graded.isEmpty()) {
                teacherEntries.firstOrNull()?.answerText
            } else if (graded.size == 1) {
                graded.first().answerText
            } else {
                val avg = graded.map { it.answerWeight }.average()
                "Среднее по ${graded.size} учит. (${avg.roundToInt()}%)"
            }
        }
    }
}

@Serializable
data class SoftSkillsGroupComparison(
    val groupId: Long,
    val groupNumber: Int,
    val groupName: String,
    val questions: List<SoftSkillsQuestionComparison>
) {
    fun averageStudentWeight(): Double? {
        val vals = questions.mapNotNull { it.studentWeight }
        return if (vals.isEmpty()) null else vals.average()
    }

    fun averageTeacherWeight(selectedStaffId: Long?): Double? {
        val vals = questions.mapNotNull { it.teacherWeightFor(selectedStaffId) }
        return if (vals.isEmpty()) null else vals.average()
    }
}

@Serializable
data class SoftSkillsUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val actionMessage: String? = null,
    val studentPersonId: String = "",
    val organizationId: Long = 0L,
    val parallel: Int? = null,
    val academicYears: List<SoftSkillsAcademicYear> = emptyList(),
    val selectedAcademicYearId: Long? = null,
    val academicYearName: String = "",
    val periods: List<SoftSkillsPeriod> = emptyList(),
    val selectedPeriodId: Long? = null,
    val teachers: List<SoftSkillsTeacherInfo> = emptyList(),
    val selectedStaffId: Long? = null, // null = Сводка по всем учителям
    val studentSurveyId: Long? = null,
    val studentSurveyOrgId: Long? = null,
    val groups: List<SoftSkillsGroupComparison> = emptyList(),
    val questionTemplateGroups: List<SoftSkillsQuestionGroupTemplateDTO> = emptyList(),
    val answerOptions: List<SoftSkillsAnswerOptionDTO> = emptyList(),
    val totalQuestionsCount: Int = 0
) {
    val selectedPeriod: SoftSkillsPeriod?
        get() = periods.firstOrNull { it.periodId == selectedPeriodId }

    val selectedTeacher: SoftSkillsTeacherInfo?
        get() = selectedStaffId?.let { id -> teachers.firstOrNull { it.staffId == id } }

    val overallTeacherAverage: Double?
        get() {
            val weights = groups.flatMap { it.questions }.mapNotNull { it.teacherWeightFor(selectedStaffId) }
            return if (weights.isEmpty()) null else weights.average()
        }

    val overallStudentAverage: Double?
        get() {
            val weights = groups.flatMap { it.questions }.mapNotNull { it.studentWeight }
            return if (weights.isEmpty()) null else weights.average()
        }
}
