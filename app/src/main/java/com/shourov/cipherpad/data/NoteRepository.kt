package com.shourov.cipherpad.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class NoteRepository(context: Context) {
    private val dir = context.filesDir
    private val file = File(dir, "notes.json")
    private val tmp = File(dir, "notes.json.tmp")

    fun load(): List<Note> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Note(
                    id = o.getString("id"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    tag = o.optString("tag"),
                    updatedAt = o.optLong("updatedAt")
                )
            }.sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            try {
                file.copyTo(File(dir, "notes.corrupt.json"), overwrite = true)
            } catch (_: Exception) {
            }
            emptyList()
        }
    }

    fun save(notes: List<Note>) {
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
        val text = arr.toString()
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }
}
