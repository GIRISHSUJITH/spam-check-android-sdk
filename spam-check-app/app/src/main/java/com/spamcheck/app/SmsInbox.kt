package com.spamcheck.app

import android.content.Context
import android.provider.Telephony

internal object SmsInbox {

    fun read(context: Context, offset: Int, limit: Int): List<Message>? {
        val cursor = (try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                null,
                null,
                Telephony.Sms.DEFAULT_SORT_ORDER
            )
        } catch (e: Exception) {
            null
        }) ?: return null
        val messages = ArrayList<Message>()
        cursor.use {
            if (offset > 0 && !it.moveToPosition(offset - 1)) return messages
            while (it.moveToNext() && messages.size < limit) {
                messages.add(Message(it.getString(0) ?: "Unknown", it.getString(1).orEmpty(), it.getLong(2)))
            }
        }
        return messages
    }
}
