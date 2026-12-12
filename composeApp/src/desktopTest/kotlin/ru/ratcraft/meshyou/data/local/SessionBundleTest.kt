package ru.ratcraft.meshyou.data.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionBundleTest {

    private val sample = SessionBundle(
        v = 1,
        exportedAt = 1_700_000_000_000L,
        authToken = "access.jwt.value",
        authCookies = "aupd_token=1; session=2",
        cookieSessionLogin = true,
        mosIdSession = "mos-session",
        oauthClientId = "client-1",
        oauthClientSecret = "secret-1",
        oauthClientIdPo = "client-po",
        oauthClientSecretPo = "secret-po",
        mosAccessToken = "mos-access",
        mosRefreshToken = "mos-refresh",
        meshRefreshToken = "mesh-refresh",
        epguUserId = "1246536288",
        epguSessionId = "sess",
        epguAccessToken = "epgu-access",
        epguRefreshToken = "epgu-refresh",
        epguStudentId = "dea05e34",
        epguIsCollege = false,
        profileId = "profile",
        studentId = 42L,
        selectedRegionId = 39,
        customRegionUrl = null
    )

    @Test
    fun bundleRoundTripsEverySessionField() {
        val decoded = SessionBundleCodec.decode(SessionBundleCodec.encode(sample))

        assertEquals(sample.authToken, decoded.authToken)
        assertEquals(sample.meshRefreshToken, decoded.meshRefreshToken, "без refresh перенос бессмысленен")
        assertEquals(sample.mosRefreshToken, decoded.mosRefreshToken)
        assertEquals(sample.oauthClientId, decoded.oauthClientId)
        assertEquals(sample.oauthClientSecret, decoded.oauthClientSecret)
        assertEquals(sample.epguAccessToken, decoded.epguAccessToken)
        assertEquals(sample.epguRefreshToken, decoded.epguRefreshToken)
        assertEquals(sample.epguStudentId, decoded.epguStudentId)
        assertEquals(sample.selectedRegionId, decoded.selectedRegionId)
        assertEquals(sample.profileId, decoded.profileId)
        assertEquals(sample.studentId, decoded.studentId)
        assertTrue(decoded.hasSession())
    }

    @Test
    fun emptyBundleIsRejected() {
        val empty = SessionBundle()
        assertFalse(empty.hasSession(), "пустой бандл не должен считаться сессией")
    }

    @Test
    fun refreshOnlyBundleIsEnough() {
        val refreshOnly = SessionBundle(meshRefreshToken = "mesh-refresh")
        assertTrue(refreshOnly.hasSession())
    }
}
