package com.shourov.cipherpad.cloud

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

object CloudAccount {
    private var prefs: SharedPreferences? = null

    var session by mutableStateOf<AuthSession?>(null)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("cipherpad_cloud", Context.MODE_PRIVATE)
        prefs = p
        val access = p.getString("access", null)
        val refresh = p.getString("refresh", null)
        val uid = p.getString("uid", null)
        val email = p.getString("email", null)
        if (access != null && refresh != null && uid != null && email != null) {
            session = AuthSession(access, refresh, uid, email)
        }
    }

    private fun store(s: AuthSession?) {
        session = s
        val editor = prefs?.edit() ?: return
        if (s == null) {
            editor.clear()
        } else {
            editor.putString("access", s.accessToken)
            editor.putString("refresh", s.refreshToken)
            editor.putString("uid", s.userId)
            editor.putString("email", s.email)
        }
        editor.apply()
    }

    suspend fun signIn(email: String, password: String) {
        val s = withContext(Dispatchers.IO) { SupabaseApi.signIn(email, password) }
        store(s)
    }

    suspend fun signUp(email: String, password: String) {
        val s = withContext(Dispatchers.IO) { SupabaseApi.signUp(email, password) }
        store(s)
    }

    fun signOut() {
        store(null)
    }

    private suspend fun fresh(): AuthSession {
        val current = session ?: throw CloudException("Please sign in first.")
        try {
            val s = withContext(Dispatchers.IO) {
                SupabaseApi.refresh(current.refreshToken, current.email)
            }
            store(s)
            return s
        } catch (e: CloudException) {
            if (e.message == SupabaseApi.SESSION_EXPIRED) {
                store(null)
                throw CloudException("Session expired. Please sign in again.")
            }
            throw e
        }
    }

    suspend fun uploadVault(context: Context) {
        val s = fresh()
        withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "vault.json")
            if (!file.exists()) throw CloudException("No local vault to upload.")
            SupabaseApi.upsertVault(s, JSONObject(file.readText()))
        }
    }

    suspend fun restoreVault(context: Context): Boolean {
        val s = fresh()
        return withContext(Dispatchers.IO) {
            val vault = SupabaseApi.fetchVault(s) ?: return@withContext false
            val iterations = vault.getInt("iterations")
            if (iterations !in 100_000..2_000_000) {
                throw CloudException("Cloud vault has unsafe settings.")
            }
            val dir = context.filesDir
            val file = File(dir, "vault.json")
            if (file.exists()) {
                file.copyTo(File(dir, "vault.backup.json"), overwrite = true)
            }
            val tmp = File(dir, "vault.json.tmp")
            val text = vault.toString()
            tmp.writeText(text)
            if (!tmp.renameTo(file)) {
                file.writeText(text)
                tmp.delete()
            }
            true
        }
    }
}
