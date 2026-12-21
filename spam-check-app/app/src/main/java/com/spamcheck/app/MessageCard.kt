package com.spamcheck.app

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.text.format.DateUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal class MessageCard(private val context: Context, val message: Message, onTap: () -> Unit) {

    val view: LinearLayout = LinearLayout(context)
    private val stripe = View(context)
    private val icon = TextView(context)
    private val status = TextView(context)

    init {
        view.orientation = LinearLayout.HORIZONTAL
        view.setOnClickListener { onTap() }
        view.addView(stripe, LinearLayout.LayoutParams(context.dp(5), LinearLayout.LayoutParams.MATCH_PARENT))

        val inner = LinearLayout(context)
        inner.orientation = LinearLayout.HORIZONTAL
        inner.setPadding(context.dp(12), context.dp(12), context.dp(12), context.dp(12))

        icon.gravity = Gravity.CENTER
        icon.textSize = 16f
        icon.setTypeface(icon.typeface, Typeface.BOLD)
        val size = context.dp(36)
        inner.addView(icon, LinearLayout.LayoutParams(size, size).apply { rightMargin = context.dp(12) })

        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL

        val header = LinearLayout(context)
        header.orientation = LinearLayout.HORIZONTAL
        val sender = TextView(context)
        sender.text = message.sender
        sender.textSize = 14f
        sender.setTypeface(sender.typeface, Typeface.BOLD)
        sender.setTextColor(Palette.INK)
        sender.maxLines = 1
        sender.ellipsize = TextUtils.TruncateAt.END
        header.addView(sender, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val time = TextView(context)
        time.text = whenText(message.time)
        time.textSize = 11f
        time.setTextColor(Palette.HINT)
        header.addView(time)
        column.addView(header)

        val body = TextView(context)
        body.text = message.body
        body.textSize = 13f
        body.setTextColor(Palette.BODY)
        body.maxLines = 2
        body.ellipsize = TextUtils.TruncateAt.END
        body.setLineSpacing(0f, 1.1f)
        body.setPadding(0, context.dp(3), 0, context.dp(7))
        column.addView(body)

        status.textSize = 11f
        status.setTypeface(status.typeface, Typeface.BOLD)
        status.setPadding(context.dp(9), context.dp(3), context.dp(9), context.dp(3))
        column.addView(status, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        inner.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        view.addView(inner, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        render()
    }

    fun render() {
        val look = lookFor(message.result)
        status.text = look.label
        status.setTextColor(look.textColor)
        status.background = context.rounded(look.pillColor, 20)
        icon.text = look.icon
        icon.setTextColor(look.iconColor)
        icon.background = circle(look.iconBackground)
        val radius = context.dp(14).toFloat()
        stripe.visibility = if (look.highlight) View.VISIBLE else View.INVISIBLE
        stripe.background = GradientDrawable().apply {
            setColor(Palette.SPAM)
            cornerRadii = floatArrayOf(radius, radius, 0f, 0f, 0f, 0f, radius, radius)
        }
        view.background = if (look.highlight) {
            context.rounded(Palette.SPAM_CARD, 14, Palette.SPAM_LINE, 1)
        } else {
            context.rounded(Palette.CARD, 14, Palette.LINE, 1)
        }
    }

    private fun whenText(time: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - time
        if (diff in 0 until DateUtils.MINUTE_IN_MILLIS) return "Just now"
        if (diff in 0 until DateUtils.HOUR_IN_MILLIS) return "${diff / DateUtils.MINUTE_IN_MILLIS} min ago"
        val then = Calendar.getInstance().apply { timeInMillis = time }
        val today = Calendar.getInstance()
        if (sameDay(then, today)) return CLOCK.format(Date(time))
        today.add(Calendar.DAY_OF_YEAR, -1)
        if (sameDay(then, today)) return "Yesterday"
        return DAY.format(Date(time))
    }

    private fun sameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private companion object {
        val CLOCK = SimpleDateFormat("HH:mm", Locale.getDefault())
        val DAY = SimpleDateFormat("dd MMM", Locale.getDefault())
    }
}
