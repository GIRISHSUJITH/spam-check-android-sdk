package com.spamcheck.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.spamcheck.sdk.SpamCheckCallback
import com.spamcheck.sdk.LinkFinder
import com.spamcheck.sdk.SpamCheckClient
import com.spamcheck.sdk.SpamResult

class MainActivity : Activity() {

    private inner class Feed(val isWebsite: Boolean) {
        val cards = mutableListOf<MessageCard>()
        val view = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
    }

    private class Tile(val view: LinearLayout, val number: TextView, val label: TextView)

    private lateinit var resultStore: ResultStore
    private lateinit var history: HistoryStore
    private val checker = SpamCheckClient()

    private lateinit var messages: Feed
    private lateinit var urls: Feed
    private var showingUrls = false

    private lateinit var messagesTab: TextView
    private lateinit var urlsTab: TextView
    private lateinit var messageInput: EditText
    private lateinit var urlInput: EditText
    private lateinit var loadButton: Button
    private lateinit var spamTile: Tile
    private lateinit var safeTile: Tile
    private lateinit var sectionTitle: TextView
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resultStore = ResultStore(this)
        history = HistoryStore(this)
        messages = Feed(isWebsite = false)
        urls = Feed(isWebsite = true)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Palette.PAGE)
        }
        page.addView(buildHeader())

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(24))
        }
        content.addView(buildTabs(), spaced(12))
        content.addView(buildInputCard(), spaced(12))
        content.addView(buildStats(), spaced(16))
        content.addView(buildSectionHeader(), spaced(8))

        emptyText = TextView(this).apply {
            textSize = 14f
            setTextColor(Palette.MUTED)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(28), dp(16), dp(28))
        }
        content.addView(emptyText)
        content.addView(messages.view)
        content.addView(urls.view)

        page.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(page)

        history.load(isWebsite = true).forEach { addToFeed(urls, it, atTop = false) }
        loadMessages(askPermission = false)
        handleShare(intent)
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    override fun onDestroy() {
        checker.close()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != SMS_REQUEST) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) loadMessages(askPermission = false)
        else toast("Allow SMS access to check your messages, or paste a message instead.")
    }

    private fun handleShare(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isEmpty()) return
        intent.action = null
        if (!LinkFinder.containsLink(text)) {
            toast("This message has no link, so it can't be checked.")
            return
        }
        addManual(Message("Shared message", text, System.currentTimeMillis()))
    }

    private fun canReadSms(): Boolean = try {
        @Suppress("DEPRECATION")
        val info = packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        info.requestedPermissions?.contains(Manifest.permission.READ_SMS) == true
    } catch (e: Exception) {
        false
    }

    private fun hasSmsPermission(): Boolean =
        Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    private fun buildHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Palette.INK)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_shield)
            background = rounded(Palette.LOGO_BG, 12)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(12) })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(TextView(this).apply {
            text = "Spam Check"
            textSize = 21f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Palette.WHITE)
        })
        titles.addView(TextView(this).apply {
            text = "Check messages and links for spam"
            textSize = 12f
            setTextColor(Palette.HEADER_SUB)
        })
        header.addView(titles)
        return header
    }

    private fun buildTabs(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(Palette.CARD, 14, Palette.LINE, 1)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        messagesTab = tab { showTab(showUrls = false) }
        urlsTab = tab { showTab(showUrls = true) }
        row.addView(messagesTab, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(urlsTab, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun tab(onClick: () -> Unit): TextView = TextView(this).apply {
        textSize = 14f
        gravity = Gravity.CENTER
        setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(8), dp(11), dp(8), dp(11))
        setOnClickListener { onClick() }
    }

    private fun buildInputCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Palette.CARD, 16, Palette.LINE, 1)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        messageInput = EditText(this).apply {
            hint = "Paste an SMS or chat message with a link…"
            setHintTextColor(Palette.HINT)
            textSize = 14f
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
            background = rounded(Palette.PAGE, 12, Palette.LINE, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        urlInput = EditText(this).apply {
            hint = "Type a link, e.g. example.com"
            setHintTextColor(Palette.HINT)
            textSize = 14f
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            background = rounded(Palette.PAGE, 12, Palette.LINE, 1)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        card.addView(messageInput, spaced(10))
        card.addView(urlInput, spaced(10))

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        loadButton = button("↻  Load my SMS", filled = false) { loadMessages(askPermission = true) }
        buttons.addView(loadButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(10) })
        buttons.addView(button("Check", filled = true) { checkInput() },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        card.addView(buttons)
        return card
    }

    private fun buildStats(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        spamTile = tile(Palette.SPAM, Palette.SPAM_BG, null)
        safeTile = tile(Palette.SAFE, Palette.SAFE_BG, null)
        row.addView(spamTile.view, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(10) })
        row.addView(safeTile.view, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun tile(color: Int, fill: Int, stroke: Int?): Tile {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(fill, 14, stroke, 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val number = TextView(this).apply {
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(color)
        }
        val label = TextView(this).apply {
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(color)
        }
        box.addView(number)
        box.addView(label)
        return Tile(box, number, label)
    }

    private fun buildSectionHeader(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), 0)
        }
        sectionTitle = TextView(this).apply {
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Palette.MUTED)
        }
        row.addView(sectionTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(TextView(this).apply {
            text = "Clear"
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Palette.INK)
            setPadding(dp(10), dp(6), dp(4), dp(6))
            setOnClickListener { clearCurrent() }
        })
        return row
    }

    private fun button(label: String, filled: Boolean, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(if (filled) Palette.WHITE else Palette.INK)
        background = if (filled) rounded(Palette.INK, 12) else rounded(Palette.CARD, 12, Palette.LINE, 1)
        setPadding(dp(10), dp(13), dp(10), dp(13))
        maxLines = 1
        setOnClickListener { onClick() }
    }

    private fun spaced(bottomDp: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(bottomDp) }

    private fun checkInput() {
        if (showingUrls) {
            val url = urlInput.text.toString().trim()
            if (url.isEmpty()) {
                toast("Type a link first.")
                return
            }
            addManual(Message("Link", url, System.currentTimeMillis(), isWebsite = true))
            urlInput.setText("")
        } else {
            val text = messageInput.text.toString().trim()
            if (text.isEmpty()) {
                toast("Paste a message first.")
                return
            }
            if (!LinkFinder.containsLink(text)) {
                toast("This message has no link, so it can't be checked.")
                return
            }
            addManual(Message("Pasted message", text, System.currentTimeMillis()))
            messageInput.setText("")
        }
    }

    private fun loadMessages(askPermission: Boolean) {
        val sms: List<Message> = when {
            !canReadSms() -> emptyList()
            hasSmsPermission() -> SmsInbox.read(this, 0, SMS_SCAN).orEmpty()
            else -> {
                if (askPermission) requestPermissions(arrayOf(Manifest.permission.READ_SMS), SMS_REQUEST)
                emptyList()
            }
        }
        val all = (sms + history.load(isWebsite = false))
            .filter { LinkFinder.containsLink(it.body) }
            .sortedByDescending { it.time }
            .take(LIMIT)
        clearFeed(messages)
        all.forEach { addToFeed(messages, it, atTop = false) }
        refresh()
    }

    private fun addManual(message: Message) {
        val feed = if (message.isWebsite) urls else messages
        history.add(message)
        feed.cards.filter { it.message.body == message.body }.forEach { removeCard(feed, it) }
        addToFeed(feed, message, atTop = true)
        showTab(showUrls = message.isWebsite)
    }

    private fun addToFeed(feed: Feed, message: Message, atTop: Boolean) {
        lateinit var card: MessageCard
        card = MessageCard(this, message) { retry(card) }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) }
        if (atTop) {
            feed.view.addView(card.view, 0, params)
            feed.cards.add(0, card)
        } else {
            feed.view.addView(card.view, params)
            feed.cards.add(card)
        }
        while (feed.cards.size > LIMIT) removeCard(feed, feed.cards.last())
        check(card)
        refresh()
    }

    private fun removeCard(feed: Feed, card: MessageCard) {
        feed.view.removeView(card.view)
        feed.cards.remove(card)
    }

    private fun clearFeed(feed: Feed) {
        feed.cards.clear()
        feed.view.removeAllViews()
    }

    private fun clearCurrent() {
        val feed = if (showingUrls) urls else messages
        history.clear(feed.isWebsite)
        clearFeed(feed)
        refresh()
    }

    private fun check(card: MessageCard) {
        val message = card.message
        val saved = resultStore.get(message.body, message.isWebsite)
        if (saved != null) {
            message.result = saved
            card.render()
            return
        }
        message.result = null
        card.render()
        val callback = SpamCheckCallback { result ->
            resultStore.put(message.body, result, message.isWebsite)
            message.result = result
            card.render()
            refresh()
        }
        if (message.isWebsite) checker.checkUrlAsync(message.body, callback)
        else checker.checkMessageAsync(message.body, callback)
    }

    private fun retry(card: MessageCard) {
        if (card.message.result !is SpamResult.Error) return
        check(card)
        refresh()
    }

    private fun showTab(showUrls: Boolean) {
        showingUrls = showUrls
        refresh()
    }

    private fun refresh() {
        paintTab(messagesTab, "💬  Messages", !showingUrls)
        paintTab(urlsTab, "🔗  Links", showingUrls)
        messageInput.visibility = if (showingUrls) View.GONE else View.VISIBLE
        urlInput.visibility = if (showingUrls) View.VISIBLE else View.GONE
        loadButton.visibility = if (!showingUrls && canReadSms()) View.VISIBLE else View.GONE
        messages.view.visibility = if (showingUrls) View.GONE else View.VISIBLE
        urls.view.visibility = if (showingUrls) View.VISIBLE else View.GONE

        val cards = if (showingUrls) urls.cards else messages.cards
        val results = cards.map { it.message.result }
        paintTile(spamTile, results.count { it is SpamResult.Spam }, "Spam")
        paintTile(safeTile, results.count { it is SpamResult.Safe }, "Not spam")

        val checking = results.count { it == null }
        sectionTitle.text = "RECENT · ${cards.size}" + if (checking > 0) "   ·   checking $checking…" else ""

        emptyText.text = when {
            showingUrls -> "No links checked yet.\nType one above and tap Check."
            canReadSms() -> "No messages with links yet.\nTap Load my SMS, or paste a message above."
            else -> "No messages with links yet.\nPaste a message above, or share one from your SMS app."
        }
        emptyText.visibility = if (cards.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun paintTile(tile: Tile, count: Int, label: String) {
        tile.number.text = count.toString()
        tile.label.text = label
    }

    private fun paintTab(view: TextView, label: String, selected: Boolean) {
        view.text = label
        view.setTextColor(if (selected) Palette.WHITE else Palette.INK)
        view.background = if (selected) rounded(Palette.INK, 10) else null
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private companion object {
        const val SMS_REQUEST = 7
        const val LIMIT = 100
        const val SMS_SCAN = 500
    }
}
