package com.kyzerhadoc.localdrop

import java.nio.charset.StandardCharsets
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalDropQrTest {
    private val token = "123456789012345678901234"

    @Test
    fun parsesSameWifiV2Qr() {
        val parsed = LocalDropQr.parse("HADOC_LOCALDROP|2|192.168.1.24|" + token)
        assertNotNull(parsed)
        assertEquals("192.168.1.24", parsed?.hostIp)
        assertEquals(token, parsed?.token)
        assertEquals("OPEN", parsed?.security)
    }

    @Test
    fun rejectsMalformedOrNonIpv4V2Qr() {
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|2|999.1.1.1|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|2|127.0.0.1|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|2|192.168.1.2|short"))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|2|192.168.1.2|" + token + "|extra"))
    }

    @Test
    fun parsesTemporaryHotspotV1Qr() {
        val ssid = encode("LocalDrop-ABCD")
        val password = encode("localdrop123")
        val parsed = LocalDropQr.parse("HADOC_LOCALDROP|1|" + ssid + "|" + password + "|WPA2|" + token)
        assertNotNull(parsed)
        assertEquals("LocalDrop-ABCD", parsed?.ssid)
        assertEquals("localdrop123", parsed?.password)
        assertEquals("WPA2", parsed?.security)
        assertNull(parsed?.hostIp)
    }

    @Test
    fun parsesOpenHotspotWithoutPassword() {
        val ssid = encode("LocalDrop-Open")
        val password = encode("")
        val parsed = LocalDropQr.parse("HADOC_LOCALDROP|1|" + ssid + "|" + password + "|OPEN|" + token)
        assertNotNull(parsed)
        assertEquals("", parsed?.password)
        assertEquals("OPEN", parsed?.security)
    }

    @Test
    fun rejectsInvalidHotspotPayloads() {
        val ssid = encode("LocalDrop-ABCD")
        assertNull(LocalDropQr.parse("WRONG_PREFIX|1|" + ssid + "||OPEN|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|1||" + encode("password123") + "|WPA2|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|1|" + ssid + "||INVALID|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|1|" + ssid + "||WPA2|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|1|" + ssid + "|" + encode("tiny") + "|WPA2|" + token))
        assertNull(LocalDropQr.parse("HADOC_LOCALDROP|3|" + ssid + "||OPEN|" + token))
    }

    private fun encode(value: String): String =
        Base64.getUrlEncoder().encodeToString(value.toByteArray(StandardCharsets.UTF_8))
}
