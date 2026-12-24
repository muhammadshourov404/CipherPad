package com.shourov.cipherpad.tools

import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant
import java.util.Base64

object ToolFunctions {

    fun base64Encode(text: String): String =
        Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

    fun base64Decode(text: String): String {
        val clean = text.trim()
        val bytes = try {
            Base64.getDecoder().decode(clean)
        } catch (e: IllegalArgumentException) {
            Base64.getUrlDecoder().decode(clean)
        }
        return String(bytes, Charsets.UTF_8)
    }

    fun hexEncode(text: String): String =
        text.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }

    fun hexDecode(text: String): String {
        val clean = text.filter { !it.isWhitespace() }.removePrefix("0x")
        require(clean.length % 2 == 0)
        val bytes = ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return String(bytes, Charsets.UTF_8)
    }

    fun urlEncode(text: String): String = URLEncoder.encode(text, "UTF-8")

    fun urlDecode(text: String): String = URLDecoder.decode(text, "UTF-8")

    private fun digest(algorithm: String, text: String): String =
        MessageDigest.getInstance(algorithm)
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun hashes(text: String): String = buildString {
        appendLine("SHA-256:")
        appendLine(digest("SHA-256", text))
        appendLine()
        appendLine("SHA-512:")
        appendLine(digest("SHA-512", text))
        appendLine()
        appendLine("SHA-1 (legacy, not collision-safe):")
        appendLine(digest("SHA-1", text))
        appendLine()
        appendLine("MD5 (legacy, broken, checksums only):")
        append(digest("MD5", text))
    }

    private fun decodeJwtPart(part: String): String =
        String(Base64.getUrlDecoder().decode(part), Charsets.UTF_8)

    fun jwtDecode(token: String): String {
        val parts = token.trim().split(".")
        require(parts.size >= 2)
        val header = JSONObject(decodeJwtPart(parts[0]))
        val payload = JSONObject(decodeJwtPart(parts[1]))
        return buildString {
            appendLine("HEADER")
            appendLine(header.toString(2))
            appendLine()
            appendLine("PAYLOAD")
            appendLine(payload.toString(2))
            for (claim in listOf("iat", "nbf", "exp")) {
                if (payload.has(claim)) {
                    appendLine()
                    appendLine(claim + ": " + Instant.ofEpochSecond(payload.optLong(claim)))
                }
            }
            if (header.optString("alg").equals("none", ignoreCase = true)) {
                appendLine()
                appendLine("WARNING: alg is none. This token has no signature.")
            }
            appendLine()
            append("Signature is NOT verified. Decoding does not prove the token is valid.")
        }
    }
}
