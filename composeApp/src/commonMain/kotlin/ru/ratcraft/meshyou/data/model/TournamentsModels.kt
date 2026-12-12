@file:OptIn(ExperimentalSerializationApi::class)

package ru.ratcraft.meshyou.data.model

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class TournamentsPaginationRequest(
    @SerialName("pageNumber")
    val pageNumber: Int = 1,
    @SerialName("pageSize")
    val pageSize: Int = 20
)

@Serializable
data class TournamentsSortingRequest(
    @SerialName("orderBy")
    val orderBy: String = "publishedAt",
    @SerialName("direction")
    val direction: String = "Desc"
)

@Serializable
data class TournamentsFiltersRequest(
    @SerialName("workTypeIds")
    val workTypeIds: List<Int> = listOf(WORK_TYPE_TOURNAMENTS),
    @SerialName("parallelIds")
    val parallelIds: List<Int>? = null
) {
    companion object {
        const val WORK_TYPE_TOURNAMENTS = 3
    }
}

@Serializable
data class TournamentsSearchRequest(
    @SerialName("pagination")
    val pagination: TournamentsPaginationRequest = TournamentsPaginationRequest(),
    @SerialName("sorting")
    val sorting: TournamentsSortingRequest = TournamentsSortingRequest(),
    @SerialName("filters")
    val filters: TournamentsFiltersRequest = TournamentsFiltersRequest()
)

@Serializable
data class TournamentsSearchResponse(
    @SerialName("content")
    val content: List<TournamentDto>? = null,
    @SerialName("items")
    val items: List<TournamentDto>? = null,
    @SerialName("totalItems")
    val totalItems: Int = 0,
    @SerialName("pageNumber")
    val pageNumber: Int = 1,
    @SerialName("pageSize")
    val pageSize: Int = 20
) {
    val resolvedItems: List<TournamentDto>
        get() = content ?: items ?: emptyList()
}

@Serializable
data class TournamentSubjectDto(
    @SerialName("id")
    val id: Long? = null,
    @SerialName("name")
    val name: String? = null
)

@Serializable
data class TournamentMaterialDto(
    @SerialName("id")
    val id: String? = null,
    @SerialName("workId")
    val workId: String? = null,
    @SerialName("externalId")
    val externalId: String? = null,
    @SerialName("name")
    @JsonNames("title")
    val name: String? = null,
    @SerialName("subsequence")
    val subsequence: Int? = null,
    @SerialName("executionResult")
    val executionResult: String? = null,
    @SerialName("imageUrl")
    val imageUrl: String? = null
)

@Serializable
data class TournamentDto(
    @SerialName("id")
    val id: String = "",
    @SerialName("name")
    @JsonNames("title")
    val name: String = "",
    @SerialName("description")
    val description: String? = null,
    @SerialName("imageUrl")
    val imageUrl: String? = null,
    @SerialName("points")
    val points: Int? = null,
    @SerialName("pointsForSecond")
    val pointsForSecond: Int? = null,
    @SerialName("pointsForThird")
    val pointsForThird: Int? = null,
    @SerialName("executionStatus")
    val executionStatus: String? = null,
    @SerialName("executionResult")
    val executionResult: String? = null,
    @SerialName("executionScore")
    val executionScore: Int? = null,
    @SerialName("executionStartedAt")
    val executionStartedAt: String? = null,
    @SerialName("executionEndedAt")
    val executionEndedAt: String? = null,
    @SerialName("isPointsAvailable")
    val isPointsAvailable: Boolean? = null,
    @SerialName("state")
    val state: String? = null,
    @SerialName("subjects")
    val subjects: List<TournamentSubjectDto>? = null,
    @SerialName("materials")
    val materials: List<TournamentMaterialDto>? = null
)

@Serializable
data class LeagueMembersRequest(
    @SerialName("pagination")
    val pagination: TournamentsPaginationRequest = TournamentsPaginationRequest(pageNumber = 1, pageSize = 100)
)

@Serializable
data class LeagueMemberDto(
    @SerialName("profileId")
    val profileId: Long = 0L,
    @SerialName("firstName")
    val firstName: String? = null,
    @SerialName("lastName")
    val lastName: String? = null,
    @SerialName("rating")
    val rating: Int? = null,
    @SerialName("executionScore")
    val executionScore: Int? = null
)

@Serializable
data class LeagueMembersResponse(
    @SerialName("content")
    val content: List<LeagueMemberDto>? = null,
    @SerialName("items")
    val items: List<LeagueMemberDto>? = null
) {
    val resolvedMembers: List<LeagueMemberDto>
        get() = content ?: items ?: emptyList()
}

enum class TournamentTaskStatus {
    PENDING,
    COMPLETED,
    INCOMPLETE
}

data class TournamentTaskUiItem(
    val id: String,
    val title: String,
    val description: String,
    val materialId: String?,
    val workId: String?,
    val status: TournamentTaskStatus,
    val subsequence: Int
)

data class TournamentParticipantUiItem(
    val profileId: Long,
    val name: String,
    val initials: String,
    val place: Int,
    val score: Int,
    val scoreText: String,
    val isCurrentUser: Boolean
)

data class TournamentUiItem(
    val id: String,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val statusLabel: String,
    val executionStatus: String,
    val executionResult: String,
    val datesText: String,
    val subjectsText: String,
    val tasksQuantityText: String,
    val pointsForFirstPlace: Int,
    val pointsForSecondPlace: Int,
    val pointsForThirdPlace: Int,
    val receivedPoints: Int,
    val score: Int,
    val place: Int,
    val isPrizePlace: Boolean,
    val hasStarted: Boolean,
    val hasEndedByDate: Boolean,
    val hasEndedByStatus: Boolean,
    val hasSignedUp: Boolean,
    val hasSuccessByResult: Boolean,
    val canClaimCoins: Boolean,
    val buttonText: String,
    val rewardBannerTitle: String,
    val rewardBannerText: String,
    val ratingTitle: String,
    val ratingDescription: String,
    val tasks: List<TournamentTaskUiItem>
) {
    val isCompleted: Boolean
        get() = hasEndedByStatus || hasEndedByDate
}

fun TournamentDto.toUiModel(
    currentUserPlace: Int? = null,
    isFemale: Boolean = false
): TournamentUiItem {
    val statusCode = executionStatus ?: "NEW"
    val resultCode = executionResult ?: "FAILED"
    val effectivePlace = currentUserPlace ?: -1

    val points1 = points ?: 0
    val points2 = pointsForSecond ?: 0
    val points3 = pointsForThird ?: 0

    val pointsForPlace = when (effectivePlace) {
        1 -> points1
        2 -> points2
        3 -> points3
        else -> 0
    }

    val canClaim = isPointsAvailable == true
    val buttonText = if (canClaim && pointsForPlace > 0) {
        "Получить $pointsForPlace"
    } else if (canClaim) {
        "Получить награду"
    } else {
        "Принять участие"
    }

    val (rewardTitle, rewardText) = when {
        statusCode == "COMPLETED" && resultCode == "SUCCESS" -> {
            "Твоя награда" to "$pointsForPlace ${pluralizeStars(pointsForPlace)}"
        }
        statusCode == "COMPLETED" -> {
            "Можно было получить" to "от $points3 ${pluralizeStars(points3)}"
        }
        else -> {
            "Лидеры рейтинга получат" to "от $points3 ${pluralizeStars(points3)}"
        }
    }

    val suffix = if (isFemale) "а" else ""
    val (ratingTitle, ratingDesc) = if (resultCode == "SUCCESS") {
        "Поздравляем!" to "Ты занял$suffix призовое место"
    } else {
        "Турнир завершен!" to "Ты принял$suffix участие в турнире"
    }

    val statusLabel = when (statusCode) {
        "COMPLETED" -> "Завершен"
        "READY" -> "Участвую"
        "NEW" -> "Новый"
        else -> statusCode
    }

    val subjectsText = subjects
        ?.mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }
        ?.joinToString(", ")
        .orEmpty()

    val mappedTasks = materials.orEmpty()
        .sortedBy { it.subsequence ?: 0 }
        .mapIndexed { index, mat ->
            val seq = mat.subsequence ?: (index + 1)
            val taskStatus = when (mat.executionResult) {
                "SUCCESS" -> TournamentTaskStatus.COMPLETED
                "FAILED" -> TournamentTaskStatus.INCOMPLETE
                else -> TournamentTaskStatus.PENDING
            }
            TournamentTaskUiItem(
                id = mat.id ?: index.toString(),
                title = "Задание $seq",
                description = mat.name.orEmpty(),
                materialId = mat.externalId?.takeIf { it.isNotBlank() },
                workId = mat.workId ?: id,
                status = taskStatus,
                subsequence = seq
            )
        }

    val taskCount = mappedTasks.size
    val tasksQtyText = if (taskCount > 0) {
        "$taskCount ${pluralizeRussian(taskCount, "задание", "задания", "заданий")}"
    } else {
        ""
    }

    return TournamentUiItem(
        id = id,
        name = name,
        description = description.orEmpty(),
        imageUrl = imageUrl,
        statusLabel = statusLabel,
        executionStatus = statusCode,
        executionResult = resultCode,
        datesText = formatDateRangeRu(executionStartedAt, executionEndedAt),
        subjectsText = subjectsText,
        tasksQuantityText = tasksQtyText,
        pointsForFirstPlace = points1,
        pointsForSecondPlace = points2,
        pointsForThirdPlace = points3,
        receivedPoints = pointsForPlace,
        score = executionScore ?: 0,
        place = if (effectivePlace > 0) effectivePlace else 0,
        isPrizePlace = effectivePlace in 1..3,
        hasStarted = isDateInPast(executionStartedAt),
        hasEndedByDate = isDateInPast(executionEndedAt),
        hasEndedByStatus = statusCode == "COMPLETED",
        hasSignedUp = statusCode != "NEW",
        hasSuccessByResult = resultCode == "SUCCESS",
        canClaimCoins = canClaim,
        buttonText = buttonText,
        rewardBannerTitle = rewardTitle,
        rewardBannerText = rewardText,
        ratingTitle = ratingTitle,
        ratingDescription = ratingDesc,
        tasks = mappedTasks
    )
}

fun List<LeagueMemberDto>.toParticipantUiItems(currentGamificationProfileId: Long?): List<TournamentParticipantUiItem> {
    return map { member ->
        val first = member.firstName.orEmpty().trim()
        val last = member.lastName.orEmpty().trim()
        val displayName = when {
            first.isNotEmpty() && last.isNotEmpty() -> "$first ${last.first()}."
            last.isNotEmpty() -> "${last.first()}."
            else -> first
        }.ifBlank { "Участник" }

        val initials = buildString {
            if (first.isNotEmpty()) append(first.first().uppercaseChar())
            if (last.isNotEmpty()) append(last.first().uppercaseChar())
        }.ifBlank { "?" }

        val score = member.executionScore ?: 0
        val place = member.rating ?: 0
        TournamentParticipantUiItem(
            profileId = member.profileId,
            name = displayName,
            initials = initials,
            place = place,
            score = score,
            scoreText = "$score ${pluralizeRussian(score, "балл", "балла", "баллов")}",
            isCurrentUser = currentGamificationProfileId != null && member.profileId == currentGamificationProfileId
        )
    }
}

private fun pluralizeStars(count: Int): String =
    pluralizeRussian(count, "звезда", "звезды", "звёзд")

private fun pluralizeRussian(count: Int, one: String, few: String, many: String): String {
    val mod100 = kotlin.math.abs(count) % 100
    val mod10 = mod100 % 10
    return when {
        mod100 in 11..19 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

private val ruMonthsGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

private fun parseIsoLocalDateTime(raw: String?): LocalDateTime? {
    val trimmed = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val tz = TimeZone.currentSystemDefault()
    return runCatching {
        Instant.parse(trimmed).toLocalDateTime(tz)
    }.recoverCatching {
        val noTz = trimmed.substringBefore("+").substringBefore("Z").substringBefore(".")
        LocalDateTime.parse(noTz)
    }.recoverCatching {
        LocalDate.parse(trimmed.take(10)).atTime(0, 0)
    }.getOrNull()
}

private fun isDateInPast(raw: String?): Boolean {
    val dt = parseIsoLocalDateTime(raw) ?: return false
    val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    return dt < now
}

private fun formatDateRangeRu(startRaw: String?, endRaw: String?): String {
    val start = parseIsoLocalDateTime(startRaw)
    val end = parseIsoLocalDateTime(endRaw)
    if (start == null && end == null) return ""
    fun formatDayMonth(dt: LocalDateTime): String =
        "${dt.dayOfMonth} ${ruMonthsGenitive[dt.monthNumber - 1]}"
    return when {
        start != null && end != null -> {
            if (start.monthNumber == end.monthNumber && start.year == end.year) {
                "${start.dayOfMonth} - ${formatDayMonth(end)}"
            } else {
                "${formatDayMonth(start)} - ${formatDayMonth(end)}"
            }
        }
        start != null -> "с ${formatDayMonth(start)}"
        end != null -> "до ${formatDayMonth(end)}"
        else -> ""
    }
}
