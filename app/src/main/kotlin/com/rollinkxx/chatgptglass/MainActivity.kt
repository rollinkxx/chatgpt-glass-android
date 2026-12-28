package com.rollinkxx.chatgptglass

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import com.rollinkxx.chatgptglass.ui.NativeDestination
import com.rollinkxx.chatgptglass.web.ChatEntryPoint

class MainActivity : ComponentActivity() {
    private lateinit var contentHost: FrameLayout
    private lateinit var secondaryHost: FrameLayout
    private lateinit var topTitle: TextView
    private lateinit var refreshButton: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var errorPanel: View
    private lateinit var bottomNavigation: View

    internal lateinit var webViewForTesting: WebView
        private set

    internal var currentDestinationForTesting: NativeDestination = NativeDestination.CHAT
        private set

    private val cyan by lazy { ContextCompat.getColor(this, R.color.cyan) }
    private val muted by lazy { ContextCompat.getColor(this, R.color.text_muted) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        window.statusBarColor = ContextCompat.getColor(this, R.color.obsidian)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.obsidian)

        contentHost = findViewById(R.id.content_host)
        secondaryHost = findViewById(R.id.secondary_host)
        topTitle = findViewById(R.id.top_title)
        refreshButton = findViewById(R.id.btn_refresh)
        progressBar = findViewById(R.id.chat_progress)
        errorPanel = findViewById(R.id.error_panel)
        bottomNavigation = findViewById(R.id.bottom_navigation)

        webViewForTesting = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }
        contentHost.addView(
            webViewForTesting,
            0,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        refreshButton.setOnClickListener { webViewForTesting.reload() }
        findViewById<View>(R.id.btn_retry).setOnClickListener { retryChat() }
        findViewById<View>(R.id.nav_chat).setOnClickListener { showDestination(NativeDestination.CHAT) }
        findViewById<View>(R.id.nav_settings).setOnClickListener { showDestination(NativeDestination.SETTINGS) }
        findViewById<View>(R.id.nav_about).setOnClickListener { showDestination(NativeDestination.ABOUT) }

        val restoredDestination = savedInstanceState
            ?.getString(STATE_DESTINATION)
            ?.let { runCatching { NativeDestination.valueOf(it) }.getOrNull() }
            ?: NativeDestination.CHAT

        val restored = savedInstanceState?.let { webViewForTesting.restoreState(it) != null } ?: false
        if (!restored) {
            webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
        }

        showDestination(restoredDestination)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webViewForTesting.saveState(outState)
        outState.putString(STATE_DESTINATION, currentDestinationForTesting.name)
        super.onSaveInstanceState(outState)
    }

    internal fun showDestinationForTesting(destination: NativeDestination) {
        showDestination(destination)
    }

    private fun showDestination(destination: NativeDestination) {
        currentDestinationForTesting = destination
        val isChat = destination == NativeDestination.CHAT

        webViewForTesting.visibility = if (isChat) View.VISIBLE else View.GONE
        secondaryHost.visibility = if (isChat) View.GONE else View.VISIBLE
        refreshButton.visibility = if (isChat) View.VISIBLE else View.GONE

        if (isChat) {
            topTitle.text = getString(R.string.app_name)
        } else {
            secondaryHost.removeAllViews()
            secondaryHost.addView(
                createSecondaryScreen(destination),
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            topTitle.text = if (destination == NativeDestination.SETTINGS) {
                getString(R.string.nav_settings)
            } else {
                getString(R.string.nav_about)
            }
        }

        updateNavigationSelection(destination)
    }

    private fun updateNavigationSelection(selected: NativeDestination) {
        val items = listOf(
            Triple(R.id.nav_chat, R.id.nav_chat_icon, R.id.nav_chat_label) to NativeDestination.CHAT,
            Triple(R.id.nav_settings, R.id.nav_settings_icon, R.id.nav_settings_label) to NativeDestination.SETTINGS,
            Triple(R.id.nav_about, R.id.nav_about_icon, R.id.nav_about_label) to NativeDestination.ABOUT
        )

        items.forEach { (ids, destination) ->
            val isCurrent = destination == selected
            findViewById<View>(ids.first).setBackgroundResource(
                if (isCurrent) R.drawable.bg_nav_selected else android.R.color.transparent
            )
            findViewById<android.widget.ImageView>(ids.second).setColorFilter(if (isCurrent) cyan else muted)
            findViewById<TextView>(ids.third).apply {
                setTextColor(if (isCurrent) cyan else muted)
                isSelected = isCurrent
            }
        }
    }

    private fun createSecondaryScreen(destination: NativeDestination): View {
        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.obsidian))
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(32))
        }
        scroll.addView(column)

        val heading = if (destination == NativeDestination.SETTINGS) "Pengaturan aplikasi" else "Tentang ChatGPT Glass"
        val description = if (destination == NativeDestination.SETTINGS) {
            "Pengaturan native aplikasi. Tampilan, akun, riwayat, dan preferensi percakapan tetap dikelola oleh situs resmi ChatGPT."
        } else {
            "ChatGPT Glass adalah aplikasi Android independen yang menampilkan situs ChatGPT di dalam WebView dengan navigasi native bergaya Futuristic Glass."
        }

        column.addView(textView(heading, 22, true, textPrimary()))
        column.addView(textView(description, 13, false, textMuted(), dp(9)))

        if (destination == NativeDestination.SETTINGS) {
            column.addView(glassCard(
                "Tampilan",
                "Obsidian • Cyan • Violet",
                "Tema gelap dan elemen kaca menjadi gaya visual utama aplikasi."
            ))
            column.addView(glassCard(
                "Sesi dan privasi",
                "Sesi login dikelola oleh WebView",
                "Aplikasi tidak menyimpan kata sandi, token, atau salinan cookie akun. Riwayat percakapan tetap berada di ChatGPT."
            ))
            column.addView(glassCard(
                "Percakapan baru",
                "Saat aplikasi dimulai",
                "Peluncuran baru membuka halaman awal ChatGPT. Rotasi layar memulihkan halaman yang sedang dibuka."
            ))
        } else {
            column.addView(glassCard(
                "Versi aplikasi",
                BuildConfig.VERSION_NAME,
                "Aplikasi shell native untuk chatgpt.com."
            ))
            column.addView(glassCard(
                "Keterbatasan",
                "Antarmuka ChatGPT tetap resmi",
                "Area percakapan, komposer pesan, sidebar riwayat, dan pencarian menggunakan UI yang disediakan oleh chatgpt.com."
            ))
            column.addView(glassCard(
                "Keterangan",
                "Bukan aplikasi resmi OpenAI",
                "ChatGPT dan OpenAI merupakan merek dagang pemiliknya. Aplikasi ini tidak berafiliasi dengan atau didukung oleh OpenAI."
            ))
        }
        return scroll
    }

    private fun glassCard(title: String, value: String, detail: String): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_glass_surface)
            setPadding(dp(17), dp(16), dp(17), dp(16))
        }
        card.addView(textView(title, 12, true, cyan))
        card.addView(textView(value, 16, true, textPrimary(), dp(7)))
        card.addView(textView(detail, 12, false, textMuted(), dp(6)))
        return card.also {
            it.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(15) }
        }
    }

    private fun textView(
        text: String,
        sizeSp: Int,
        bold: Boolean,
        color: Int,
        topMargin: Int = 0
    ): TextView = TextView(this).apply {
        this.text = text
        textSize = sizeSp.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            if (topMargin > 0) this.topMargin = topMargin
        }
    }

    private fun retryChat() {
        errorPanel.visibility = View.GONE
        webViewForTesting.visibility = View.VISIBLE
        webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun textPrimary(): Int = ContextCompat.getColor(this, R.color.text_primary)
    private fun textMuted(): Int = muted

    companion object {
        private const val STATE_DESTINATION = "chatgpt_glass.destination"
    }
}
