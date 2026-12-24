package com.shourov.cipherpad.data

import android.content.Context
import com.shourov.cipherpad.crypto.VaultCrypto
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.GeneralSecurityException
import javax.crypto.SecretKey

class NoteRepository(context: Context) {
    private val dir = context.filesDir
    private val vaultFile = File(dir, "vault.json")
    private val tmpFile = File(dir, "vault.json.tmp")
    private val legacyFile = File(dir, "notes.json")

    fun vaultExists(): Boolean = vaultFile.exists()

    fun createVault(password: CharArray): SecretKey {
        val salt = VaultCrypto.randomSalt()
        val iterations = VaultCrypto.ITERATIONS
        val key = VaultCrypto.deriveKey(password, salt, iterations)
        val legacy = try {
            if (legacyFile.exists()) parse(legacyFile.readText()) else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        write(key, salt, iterations, legacy)
        if (legacyFile.exists()) legacyFile.delete()
        return key
    }

    fun unlock(password: CharArray): SecretKey? {
        val meta = JSONObject(vaultFile.readText())
        val salt = VaultCrypto.fromB64(meta.getString("salt"))
        val iterations = meta.getInt("iterations")
        val key = VaultCrypto.deriveKey(password, salt, iterations)
        return try {
            decryptNotes(key, meta)
            key
        } catch (e: GeneralSecurityException) {
            null
        }
    }

    fun load(key: SecretKey): List<Note> {
        val meta = JSONObject(vaultFile.readText())
        return decryptNotes(key, meta)
    }

    fun save(key: SecretKey, notes: List<Note>) {
        val meta = JSONObject(vaultFile.readText())
        val salt = VaultCrypto.fromB64(meta.getString("salt"))
        write(key, salt, meta.getInt("iterations"), notes)
    }

    private fun decryptNotes(key: SecretKey, meta: JSONObject): List<Note> {
        val iv = VaultCrypto.fromB64(meta.getString("iv"))
        val data = VaultCrypto.fromB64(meta.getString("ciphertext"))
        val plain = VaultCrypto.decrypt(key, iv, data)
        return parse(String(plain, Charsets.UTF_8))
    }

    private fun write(key: SecretKey, salt: ByteArray, iterations: Int, notes: List<Note>) {
        val arr = JSONArray()
        notes.forEach { n ->
            val o = JSONObject()
            o.put("id", n.id)
            o.put("title", n.title)
            o.put("body", n.body)
            o.put("tag", n.tag)
            o.put("updatedAt", n.updatedAt)
            arr.put(o)
        }
        val (iv, data) = VaultCrypto.encrypt(key, arr.toString().toByteArray(Charsets.UTF_8))
        val meta = JSONObject()
        meta.put("version", 1)
        meta.put("kdf", "PBKDF2WithHmacSHA256")
        meta.put("iterations", iterations)
        meta.put("salt", VaultCrypto.b64(salt))
        meta.put("iv", VaultCrypto.b64(iv))
        meta.put("ciphertext", VaultCrypto.b64(data))
        val text = meta.toString()
        tmpFile.writeText(text)
        if (!tmpFile.renameTo(vaultFile)) {
            vaultFile.writeText(text)
            tmpFile.delete()
        }
    }

    private fun parse(text: String): List<Note> {
        val arr = JSONArray(text)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Note(
                id = o.getString("id"),
                title = o.optString("title"),
                body = o.optString("body"),
                tag = o.optString("tag"),
                updatedAt = o.optLong("updatedAt")
            )
        }.sortedByDescending { it.updatedAt }
    }
}
