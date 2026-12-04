package com.kyzerhadoc.localdrop

import java.nio.charset.StandardCharsets
import java.util.Base64

internal data class JoinInfo(
    val ssid: String,
    val password: String,
    val security: String,
    val token: String,
    val hostIp: String? = null
)

/**
 * Parses the versioned QR payloads used by phone-to-phone LocalDrop pairing.
 * Kept independent of Android framework APIs so protocol cases can be unit-tested.
 */
internal object LocalDropQr {
    private const val PREFIX = "HADOC_LOCALDROP"
    private const val MIN_TOKEN_LENGTH = 20

    fun parse(payload: String): JoinInfo? {
        return try {
            val text = payload.trim()
            val parts = text.split("|")
            if (parts.size < 2 || parts[0] != PREFIX) return null

            when (parts[1]) {
                // v2: phones already share a Wi-Fi LAN.
                "2" -> {
                    if (parts.size != 4) return null
                    val ip = parts[2]
                    val token = parts[3]
                    if (!isValidIpv4(ip) || token.length < MIN_TOKEN_LENGTH) null
                    else JoinInfo("", "", "OPEN", token, ip)
                }

                // v1: receiver joins the host phone's temporary local-only hotspot.
                "1" -> {
                    if (parts.size != 6) return null
                    val ssid = decode(parts[2])
                    val password = decode(parts[3])
                    val security = parts[4]
                    val token = parts[5]
                    if (ssid.isBlank() || token.length < MIN_TOKEN_LENGTH ||
                        security !in setOf("OPEN", "WPA2", "WPA3") ||
                        (security != "OPEN" && password.isNotEmpty() && password.length !in 8..63)
                    ) null else JoinInfo(ssid, password, security, token)
                }

                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decode(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    private fun isValidIpv4(value: String): Boolean {
        val octets = value.split(".")
        if (octets.size != 4) return false
        val numbers = octets.map { it.toIntOrNull() ?: return false }
        if (numbers.any { it !in 0..255 }) return false
        if (numbers[0] == 0 || numbers[0] == 127 || numbers[0] >= 224) return false
        return true
    }
}
