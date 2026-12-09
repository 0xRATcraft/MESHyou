package ru.ratcraft.meshyou.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileNameFormatterTest {

    @Test
    fun fullNameOmitsPunctuationOnlyAndBlankParts() {
        assertEquals("Иван Петров", ProfileNameFormatter.fullName(" Иван ", "Петров"))
        assertEquals("Иван", ProfileNameFormatter.fullName("Иван", "."))
        assertEquals("Петров", ProfileNameFormatter.fullName("", "Петров"))
        assertEquals("", ProfileNameFormatter.fullName("", "…"))
    }

    @Test
    fun initialsIgnorePunctuationAndUseOnlyLetters() {
        assertEquals("ИП", ProfileNameFormatter.initials("иван", "петров"))
        assertEquals("И", ProfileNameFormatter.initials("Иван", "."))
        assertEquals("", ProfileNameFormatter.initials(".", "…"))
        assertEquals("", ProfileNameFormatter.initials("", ""))
        assertEquals("А", ProfileNameFormatter.initials("-Анна-", " "))
    }

    @Test
    fun validNameIsShownWithoutStatus() {
        val display = ProfileNameFormatter.resolve("Иван", "Петров", hasIdentity = true)

        assertEquals("Иван Петров", display.name)
        assertEquals("ИП", display.initials)
        assertFalse(display.isLoading)
        assertFalse(display.isError)
    }

    @Test
    fun emptyProfileWithoutIdentityIsLoading() {
        val display = ProfileNameFormatter.resolve("", ".", hasIdentity = false)

        assertEquals(ProfileNameFormatter.LOADING_NAME, display.name)
        assertEquals("", display.initials)
        assertTrue(display.isLoading)
        assertFalse(display.isError)
    }

    @Test
    fun garbageNameWithLoadedProfileIsAnError() {
        val display = ProfileNameFormatter.resolve(".", "…", hasIdentity = true)

        assertEquals(ProfileNameFormatter.ERROR_NAME, display.name)
        assertEquals("", display.initials)
        assertFalse(display.isLoading)
        assertTrue(display.isError)
    }
}
