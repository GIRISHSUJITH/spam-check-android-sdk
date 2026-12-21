package com.spamcheck.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal class HistoryStore(context: Context) {

    private val prefs = context.getSharedPreferences("spamcheck-history", Context.MODE_PRIVATE)

    fun load(isWebsite: Boolean): List<Message> {
        val raw = prefs.getString(key(isWebsite), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                Message(item.optString("s"), item.optString("b"), item.optLong("t"), isWebsite)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(message: Message) {
        val items = listOf(message) + load(message.isWebsite).filterNot { it.body == message.body }
        val array = JSONArray()
        items.take(LIMIT).forEach {
            array.put(JSONObject().put("s", it.sender).put("b", it.body).put("t", it.time))
        }
        prefs.edit().putString(key(message.isWebsite), array.toString()).apply()
    }

    fun clear(isWebsite: Boolean) {
        prefs.edit().remove(key(isWebsite)).apply()
    }

    private fun key(isWebsite: Boolean) = if (isWebsite) "urls" else "messages"

    companion object {
        const val LIMIT = 100
    }
}
