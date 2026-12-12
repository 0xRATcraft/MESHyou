package ru.ratcraft.meshyou.data.local

import kotlinx.datetime.Clock

/**
 * Перенос сессии целиком между устройствами.
 *
 * В отличие от копирования одного `auth_token`, бандл содержит refresh-токены,
 * OAuth-клиент и epgu-набор, поэтому после вставки приложение остаётся в
 * аккаунте и может обновить access-токен, когда он истечёт.
 */
fun SessionManager.exportSessionBundle(): String {
    val bundle = SessionBundle(
        v = 1,
        exportedAt = Clock.System.now().toEpochMilliseconds(),
        authToken = authToken,
        authCookies = authCookies,
        cookieSessionLogin = cookieSessionLogin,
        mosIdSession = mosIdSession,
        oauthClientId = oauthClientId,
        oauthClientSecret = oauthClientSecret,
        oauthClientIdPo = oauthClientIdPo,
        oauthClientSecretPo = oauthClientSecretPo,
        oauthClientRegisteredAt = oauthClientRegisteredAt,
        oauthClientRegisteredAtPo = oauthClientRegisteredAtPo,
        oauthClientDeviceType = oauthClientDeviceType,
        oauthClientDeviceTypePo = oauthClientDeviceTypePo,
        oauthClientScopeIsCollege = oauthClientScopeIsCollege,
        mosAccessToken = mosAccessToken,
        mosRefreshToken = mosRefreshToken,
        meshRefreshToken = meshRefreshToken,
        epguUserId = epguUserId,
        epguSessionId = epguSessionId,
        epguAccessToken = epguAccessToken,
        epguRefreshToken = epguRefreshToken,
        epguEntToken = epguEntToken,
        epguDeviceId = epguDeviceId,
        epguStudentId = epguStudentId,
        epguRefreshState = epguRefreshState,
        epguTimeMarker = epguTimeMarker,
        epguClientSecret = epguClientSecret,
        epguRole = epguRole,
        epguMdmId = epguMdmId,
        epguIsCollege = epguIsCollege,
        personId = personId,
        profileId = profileId,
        studentId = studentId,
        selectedRegionId = selectedRegionId,
        customRegionUrl = customRegionUrl
    )
    return SessionBundleCodec.encode(bundle)
}

/**
 * Восстанавливает сессию из бандла. Данные пишутся только после успешного
 * разбора, чтобы битая строка не сломала текущий вход.
 */
fun SessionManager.importSessionBundle(raw: String): Result<Unit> = runCatching {
    val bundle = SessionBundleCodec.decode(raw.trim())
    if (!bundle.hasSession()) {
        error("В данных нет ни access, ни refresh токена")
    }

    authToken = bundle.authToken
    authCookies = bundle.authCookies
    cookieSessionLogin = bundle.cookieSessionLogin
    mosIdSession = bundle.mosIdSession

    oauthClientId = bundle.oauthClientId
    oauthClientSecret = bundle.oauthClientSecret
    oauthClientIdPo = bundle.oauthClientIdPo
    oauthClientSecretPo = bundle.oauthClientSecretPo
    oauthClientRegisteredAt = bundle.oauthClientRegisteredAt
    oauthClientRegisteredAtPo = bundle.oauthClientRegisteredAtPo
    oauthClientDeviceType = bundle.oauthClientDeviceType
    oauthClientDeviceTypePo = bundle.oauthClientDeviceTypePo
    oauthClientScopeIsCollege = bundle.oauthClientScopeIsCollege

    mosAccessToken = bundle.mosAccessToken
    mosRefreshToken = bundle.mosRefreshToken
    meshRefreshToken = bundle.meshRefreshToken

    epguUserId = bundle.epguUserId
    epguSessionId = bundle.epguSessionId
    epguAccessToken = bundle.epguAccessToken
    epguRefreshToken = bundle.epguRefreshToken
    epguEntToken = bundle.epguEntToken
    epguDeviceId = bundle.epguDeviceId
    epguStudentId = bundle.epguStudentId
    epguRefreshState = bundle.epguRefreshState
    epguTimeMarker = bundle.epguTimeMarker
    epguClientSecret = bundle.epguClientSecret
    epguRole = bundle.epguRole
    epguMdmId = bundle.epguMdmId
    epguIsCollege = bundle.epguIsCollege

    personId = bundle.personId
    profileId = bundle.profileId
    studentId = bundle.studentId

    if (bundle.selectedRegionId > 0) {
        selectedRegionId = bundle.selectedRegionId
    }
    customRegionUrl = bundle.customRegionUrl

    // Применяем регион к реестру: иначе запросы уйдут на прежний адрес.
    getActiveRegion()
}
