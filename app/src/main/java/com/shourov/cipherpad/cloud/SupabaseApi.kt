package com.shourov.cipherpad.cloud

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class CloudException(message: String) : Exception(message)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

object SupabaseApi {
    const val SESSION_EXPIRED = "SESSION_EXPIRED"

    private data class Response(val code: Int, val text: String)

    private fun call(
        method: String,
        path: String,
        body: String?,
        extra: Map<String, String> = emptyMap()
    ): Response {
        val conn = URL(SupabaseConfig.URL + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            for ((k, v) in extra) {
                conn.setRequestProperty(k, v)
            }
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return Response(code, text)
        } catch (e: IOException) {
            throw CloudException("Network error. Check your internet connection.")
        } finally {
            conn.disconnect()
        }
    }

    private fun errorMessage(r: Response): String {
        return try {
            val o = JSONObject(r.text)
            val msg = o.optString("msg")
                .ifBlank { o.optString("error_description") }
                .ifBlank { o.optString("message") }
            msg.ifBlank { "Request failed (${r.code})." }
        } catch (e: Exception) {
            "Request failed (${r.code})."
        }
    }

    private fun parseSession(text: String, fallbackEmail: String): AuthSession {
        val o = JSONObject(text)
        val user = o.getJSONObject("user")
        return AuthSession(
            accessToken = o.getString("access_token"),
            refreshToken = o.getString("refresh_token"),
            userId = user.getString("id"),
            email = user.optString("email", fallbackEmail).ifBlank { fallbackEmail }
        )
    }

    fun signUp(email: String, password: String): AuthSession {
        val body = JSONObject().put("email", email).put("password", password).toString()
        val r = call("POST", "/auth/v1/signup", body)
        if (r.code !in 200..299) throw CloudException(errorMessage(r))
        if (!JSONObject(r.text).has("access_token")) {
            throw CloudException("Account created. Confirm your email, then sign in.")
        }
        return parseSession(r.text, email)
    }

    fun signIn(email: String, password: String): AuthSession {
        val body = JSONObject().put("email", email).put("password", password).toString()
        val r = call("POST", "/auth/v1/token?grant_type=password", body)
        if (r.code !in 200..299) throw CloudException(errorMessage(r))
        return parseSession(r.text, email)
    }

    fun refresh(refreshToken: String, email: String): AuthSession {
        val body = JSONObject().put("refresh_token", refreshToken).toString()
        val r = call("POST", "/auth/v1/token?grant_type=refresh_token", body)
        if (r.code == 400 || r.code == 401 || r.code == 403) {
            throw CloudException(SESSION_EXPIRED)
        }
        if (r.code !in 200..299) throw CloudException(errorMessage(r))
        return parseSession(r.text, email)
    }

    fun upsertVault(session: AuthSession, vault: JSONObject) {
        val row = JSONObject()
            .put("user_id", session.userId)
            .put("ciphertext", vault.getString("ciphertext"))
            .put("iv", vault.getString("iv"))
            .put("salt", vault.getString("salt"))
            .put("kdf", vault.optString("kdf", "PBKDF2WithHmacSHA256"))
            .put("iterations", vault.getInt("iterations"))
            .put("version", vault.optInt("version", 1))
            .put("updated_at", java.time.Instant.now().toString())
        val r = call(
            "POST",
            "/rest/v1/vaults?on_conflict=user_id",
            row.toString(),
            mapOf(
                "Authorization" to "Bearer ${session.accessToken}",
                "Prefer" to "resolution=merge-duplicates,return=minimal"
            )
        )
        if (r.code !in 200..299) throw CloudException(errorMessage(r))
    }

    fun fetchVault(session: AuthSession): JSONObject? {
        val r = call(
            "GET",
            "/rest/v1/vaults?select=*&user_id=eq.${session.userId}",
            null,
            mapOf("Authorization" to "Bearer ${session.accessToken}")
        )
        if (r.code !in 200..299) throw CloudException(errorMessage(r))
        val arr = JSONArray(r.text)
        if (arr.length() == 0) return null
        val row = arr.getJSONObject(0)
        return JSONObject()
            .put("version", row.getInt("version"))
            .put("kdf", row.getString("kdf"))
            .put("iterations", row.getInt("iterations"))
            .put("salt", row.getString("salt"))
            .put("iv", row.getString("iv"))
            .put("ciphertext", row.getString("ciphertext"))
    }
}
