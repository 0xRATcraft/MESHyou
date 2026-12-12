package ru.ratcraft.meshyou.data.remote

import io.ktor.client.HttpClient
import io.ktor.http.HttpMethod
import ru.ratcraft.meshyou.data.model.LeagueMembersRequest
import ru.ratcraft.meshyou.data.model.LeagueMembersResponse
import ru.ratcraft.meshyou.data.model.TournamentDto
import ru.ratcraft.meshyou.data.model.TournamentsSearchRequest
import ru.ratcraft.meshyou.data.model.TournamentsSearchResponse

class TournamentsApi(private val client: HttpClient) {
    private val base = "https://school.mos.ru/api/gamification/v1/"

    suspend fun searchTournaments(
        token: String,
        profileId: Long,
        subsystem: String = "familymp",
        clientType: String = "diary-mobile",
        gamificationProfileId: String,
        request: TournamentsSearchRequest = TournamentsSearchRequest()
    ): ApiResponse<TournamentsSearchResponse> = executeMeshRequest(
        client = client,
        method = HttpMethod.Post,
        rawUrl = "${base}profiles/$gamificationProfileId/works/search",
        headersMap = mapOf(
            "Authorization" to token,
            "Profile-id" to profileId.toString(),
            "X-Mes-Subsystem" to subsystem,
            "client-type" to clientType
        ),
        bodyObj = request
    )

    suspend fun getTournamentDetails(
        token: String,
        profileId: Long,
        subsystem: String = "familymp",
        clientType: String = "diary-mobile",
        gamificationProfileId: String,
        workId: String
    ): ApiResponse<TournamentDto> = executeMeshRequest(
        client = client,
        method = HttpMethod.Get,
        rawUrl = "${base}profiles/$gamificationProfileId/works/$workId",
        headersMap = mapOf(
            "Authorization" to token,
            "Profile-id" to profileId.toString(),
            "X-Mes-Subsystem" to subsystem,
            "client-type" to clientType
        )
    )

    suspend fun signUpTournament(
        token: String,
        profileId: Long,
        subsystem: String = "familymp",
        clientType: String = "diary-mobile",
        gamificationProfileId: String,
        workId: String
    ): ApiResponse<Unit> = executeMeshRequest(
        client = client,
        method = HttpMethod.Post,
        rawUrl = "${base}profiles/$gamificationProfileId/works/$workId",
        headersMap = mapOf(
            "Authorization" to token,
            "Profile-id" to profileId.toString(),
            "X-Mes-Subsystem" to subsystem,
            "client-type" to clientType
        )
    )

    suspend fun getTournamentParticipants(
        token: String,
        profileId: Long,
        subsystem: String = "familymp",
        clientType: String = "diary-mobile",
        gamificationProfileId: String,
        workId: String,
        request: LeagueMembersRequest = LeagueMembersRequest()
    ): ApiResponse<LeagueMembersResponse> = executeMeshRequest(
        client = client,
        method = HttpMethod.Post,
        rawUrl = "${base}profiles/$gamificationProfileId/works/$workId/leagueMembers",
        headersMap = mapOf(
            "Authorization" to token,
            "Profile-id" to profileId.toString(),
            "X-Mes-Subsystem" to subsystem,
            "client-type" to clientType
        ),
        bodyObj = request
    )

    suspend fun claimTournamentPoints(
        token: String,
        profileId: Long,
        subsystem: String = "familymp",
        clientType: String = "diary-mobile",
        gamificationProfileId: String,
        workId: String
    ): ApiResponse<Unit> = executeMeshRequest(
        client = client,
        method = HttpMethod.Patch,
        rawUrl = "${base}profiles/$gamificationProfileId/works/$workId/points",
        headersMap = mapOf(
            "Authorization" to token,
            "Profile-id" to profileId.toString(),
            "X-Mes-Subsystem" to subsystem,
            "client-type" to clientType
        )
    )
}

object TournamentsNetworkProvider {
    val api: TournamentsApi by lazy { TournamentsApi(MeshNetworkClient.httpClient) }
}
