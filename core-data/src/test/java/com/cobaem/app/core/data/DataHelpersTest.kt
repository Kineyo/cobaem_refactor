package com.cobaem.app.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataHelpersTest {

    @Test
    fun validateBirthDate_acceptsValidAndLeapDay() {
        assertNull(DateInputValidator.validateBirthDate("05", "11", "2008"))
        assertNull(DateInputValidator.validateBirthDate("29", "02", "2008"))
    }

    @Test
    fun validateBirthDate_rejectsInvalidRanges() {
        assertNotNull(DateInputValidator.validateBirthDate("31", "02", "2008"))
        assertNotNull(DateInputValidator.validateBirthDate("29", "02", "2009"))
        assertNotNull(DateInputValidator.validateBirthDate("99", "01", "2008"))
        assertNotNull(DateInputValidator.validateBirthDate("01", "13", "2008"))
        assertNotNull(DateInputValidator.validateBirthDate("01", "01", "08"))
        assertNotNull(DateInputValidator.validateBirthDate("01", "01", "2035"))
    }

    @Test
    fun cookieSerializer_roundTripsSpecialCharsAndFiltersExpired() {
        val now = 1_700_000_000_000L
        val raw = CookieSerializer.encode(
            listOf(
                StoredCookieRecord(
                    name = "ci_session",
                    value = "abc;def=123\nxyz",
                    domain = "saesc.cobaemex.edu.mx",
                    path = "/",
                    expiresAt = now + 60_000L,
                    secure = true,
                    httpOnly = true,
                    hostOnly = true
                ),
                StoredCookieRecord(
                    name = "expired",
                    value = "old",
                    domain = "saesc.cobaemex.edu.mx",
                    path = "/",
                    expiresAt = now - 1_000L,
                    secure = false,
                    httpOnly = false,
                    hostOnly = false
                )
            )
        )
        val decoded = CookieSerializer.decode(raw, "saesc.cobaemex.edu.mx", nowMs = now)
        assertEquals(1, decoded.size)
        assertEquals("ci_session", decoded[0].name)
        assertEquals("abc;def=123\nxyz", decoded[0].value)
        assertTrue(decoded[0].secure)
        assertTrue(decoded[0].httpOnly)
    }

    @Test
    fun cookieSerializer_readsLegacyFormat() {
        val decoded = CookieSerializer.decode(
            "sid=token123;saesc.cobaemex.edu.mx;/siades",
            "saesc.cobaemex.edu.mx"
        )
        assertEquals(1, decoded.size)
        assertEquals("sid", decoded[0].name)
        assertEquals("token123", decoded[0].value)
        assertEquals("/siades", decoded[0].path)
    }
}
