package ru.ratcraft.meshyou.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Полный слепок сессии для переноса на другое устройство.
 *
 * Одного access-токена недостаточно: он живёт около часа, а после истечения
 * refreshTokens() должен обновить его по `mesh_refresh_token`. Поэтому в бандл
 * попадают все поля, без которых обновление и вход невозможны:
 * - access + refresh МЭШ (`authToken`, `meshRefreshToken`);
 * - mos-цепочка (`mosAccessToken`, `mosRefreshToken`) вместе с её client id/secret —
 *   refresh привязан к клиенту;
 * - клиент OAuth для колледжа (`*Po`);
 * - весь набор `epgu_*` для регионов «Госуслуги Моя школа»;
 * - регион, профиль и ученик, чтобы приложение открыло тот же аккаунт.
 *
 * Куки (`authCookies`) переносятся для входа по QR-сессии.
 */
@Serializable
data class SessionBundle(
    val v: Int = 1,
    val exportedAt: Long = 0,
    val authToken: String? = null,
    val authCookies: String? = null,
    val cookieSessionLogin: Boolean = false,
    val mosIdSession: String? = null,
    val oauthClientId: String? = null,
    val oauthClientSecret: String? = null,
    val oauthClientIdPo: String? = null,
    val oauthClientSecretPo: String? = null,
    val oauthClientRegisteredAt: Long = 0,
    val oauthClientRegisteredAtPo: Long = 0,
    val oauthClientDeviceType: String? = null,
    val oauthClientDeviceTypePo: String? = null,
    val oauthClientScopeIsCollege: Boolean = false,
    val mosAccessToken: String? = null,
    val mosRefreshToken: String? = null,
    val meshRefreshToken: String? = null,
    val epguUserId: String? = null,
    val epguSessionId: String? = null,
    val epguAccessToken: String? = null,
    val epguRefreshToken: String? = null,
    val epguEntToken: String? = null,
    val epguDeviceId: String? = null,
    val epguStudentId: String? = null,
    val epguRefreshState: String? = null,
    val epguTimeMarker: String? = null,
    val epguClientSecret: String? = null,
    val epguRole: String? = null,
    val epguMdmId: String? = null,
    val epguIsCollege: Boolean = false,
    val personId: Long = 0,
    val profileId: String = "",
    val studentId: Long = 0,
    val selectedRegionId: Int = 0,
    val customRegionUrl: String? = null
) {
    /** Есть ли в бандле что восстанавливать. */
    fun hasSession(): Boolean =
        !authToken.isNullOrBlank() ||
            !meshRefreshToken.isNullOrBlank() ||
            !mosRefreshToken.isNullOrBlank() ||
            !epguAccessToken.isNullOrBlank() ||
            !epguRefreshToken.isNullOrBlank()
}

object SessionBundleCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun encode(bundle: SessionBundle): String =
        json.encodeToString(SessionBundle.serializer(), bundle)

    fun decode(raw: String): SessionBundle =
        json.decodeFromString(SessionBundle.serializer(), raw)
}
