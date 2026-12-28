package com.rollinkxx.chatgptglass

import android.Manifest
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import com.rollinkxx.chatgptglass.activity.ActivityCategory
import com.rollinkxx.chatgptglass.activity.ActivityHistoryRepository
import com.rollinkxx.chatgptglass.diagnostics.DiagnosticReportFormatter
import com.rollinkxx.chatgptglass.diagnostics.DiagnosticSnapshot
import com.rollinkxx.chatgptglass.diagnostics.InternetStatus
import com.rollinkxx.chatgptglass.diagnostics.WebViewStatus
import com.rollinkxx.chatgptglass.settings.AppPreferences
import com.rollinkxx.chatgptglass.ui.NativeDestination
import com.rollinkxx.chatgptglass.web.ChatEntryPoint
import com.rollinkxx.chatgptglass.web.ChatWebViewCallbacks
import com.rollinkxx.chatgptglass.web.ChatWebViewFactory
import com.rollinkxx.chatgptglass.web.DownloadRequestPolicy
import com.rollinkxx.chatgptglass.web.FileUploadCoordinator
import com.rollinkxx.chatgptglass.web.NavigationDecision
import com.rollinkxx.chatgptglass.web.WebErrorState
import com.rollinkxx.chatgptglass.web.WebNavigationPolicy
import com.rollinkxx.chatgptglass.web.WebPermissionPolicy
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private lateinit var contentHost: FrameLayout
    private lateinit var secondaryHost: FrameLayout
    private lateinit var topTitle: TextView
    private lateinit var refreshButton: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var errorPanel: View
    private lateinit var bottomNavigation: View
    private lateinit var rootContainer: View
    private lateinit var filePickerLauncher: ActivityResultLauncher<Intent>
    private lateinit var microphonePermissionLauncher: ActivityResultLauncher<String>
    private lateinit var legacyStoragePermissionLauncher: ActivityResultLauncher<String>
    private lateinit var appPreferences: AppPreferences
    private lateinit var activityHistory: ActivityHistoryRepository

    internal lateinit var webViewForTesting: WebView
        private set

    internal var currentDestinationForTesting: NativeDestination = NativeDestination.CHAT
        private set

    private val fileUploadCoordinator = FileUploadCoordinator<Array<Uri>>()
    private var pendingPermissionRequest: PermissionRequest? = null
    private var pendingDownload: PendingDownload? = null
    private var keyboardVisible = false
    private var webErrorState = WebErrorState.READY

    private val cyan by lazy { ContextCompat.getColor(this, R.color.cyan) }
    private val muted by lazy { ContextCompat.getColor(this, R.color.text_muted) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appPreferences = AppPreferences(this)
        activityHistory = ActivityHistoryRepository(this)
        restorePendingDownload(savedInstanceState)
        registerActivityResultLaunchers()
        setContentView(R.layout.activity_main)

        window.statusBarColor = ContextCompat.getColor(this, R.color.obsidian)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.obsidian)
        updateScreenCaptureProtection()

        contentHost = findViewById(R.id.content_host)
        secondaryHost = findViewById(R.id.secondary_host)
        topTitle = findViewById(R.id.top_title)
        refreshButton = findViewById(R.id.btn_refresh)
        progressBar = findViewById(R.id.chat_progress)
        errorPanel = findViewById(R.id.error_panel)
        bottomNavigation = findViewById(R.id.bottom_navigation)
        rootContainer = findViewById(R.id.root_container)

        installKeyboardInsetsHandling()
        installBackHandling()

        webViewForTesting = createChatWebView()
        attachWebView(webViewForTesting)

        refreshButton.setOnClickListener { webViewForTesting.reload() }
        findViewById<View>(R.id.btn_retry).setOnClickListener { retryChat() }
        findViewById<View>(R.id.nav_chat).setOnClickListener {
            performNavigationHaptic(it)
            showDestination(NativeDestination.CHAT)
        }
        findViewById<View>(R.id.nav_settings).setOnClickListener {
            performNavigationHaptic(it)
            showDestination(NativeDestination.SETTINGS)
        }
        findViewById<View>(R.id.nav_about).setOnClickListener {
            performNavigationHaptic(it)
            showDestination(NativeDestination.ABOUT)
        }

        val restoredDestination = savedInstanceState
            ?.getString(STATE_DESTINATION)
            ?.let { runCatching { NativeDestination.valueOf(it) }.getOrNull() }
            ?: NativeDestination.CHAT

        val restored = savedInstanceState?.let { webViewForTesting.restoreState(it) != null } ?: false
        if (!restored) {
            webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
        }

        showDestination(restoredDestination)
        ViewCompat.requestApplyInsets(rootContainer)
    }

    private fun restorePendingDownload(savedInstanceState: Bundle?) {
        val state = savedInstanceState ?: return
        val url = state.getString(STATE_DOWNLOAD_URL) ?: return
        val fileName = state.getString(STATE_DOWNLOAD_FILE_NAME) ?: return
        pendingDownload = PendingDownload(
            url = url,
            fileName = fileName,
            userAgent = state.getString(STATE_DOWNLOAD_USER_AGENT),
            mimeType = state.getString(STATE_DOWNLOAD_MIME_TYPE)
        )
    }

    private fun registerActivityResultLaunchers() {
        filePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val selectedUris = if (result.resultCode == RESULT_OK && result.data != null) {
                WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            } else {
                null
            }
            fileUploadCoordinator.complete(selectedUris)
        }

        microphonePermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            finishMicrophonePermissionRequest(granted)
        }

        legacyStoragePermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                val download = pendingDownload
                pendingDownload = null
                if (granted && download != null) {
                    enqueueDownload(download)
                } else if (download != null) {
                    showToast(R.string.download_permission_denied)
                }
            }
    }

    private fun installKeyboardInsetsHandling() {
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            view.setPadding(0, bars.top, 0, bars.bottom)
            bottomNavigation.isVisible = !keyboardVisible
            insets
        }
    }

    private fun installBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (keyboardVisible) {
                    WindowInsetsControllerCompat(window, rootContainer)
                        .hide(WindowInsetsCompat.Type.ime())
                    return
                }

                if (currentDestinationForTesting != NativeDestination.CHAT) {
                    showDestination(NativeDestination.CHAT)
                    return
                }

                if (webViewForTesting.canGoBack()) {
                    webViewForTesting.goBack()
                    return
                }

                // Hand the root-level Back action to Android's normal Activity behavior.
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val launchedFromIcon = intent.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        if (launchedFromIcon && ::webViewForTesting.isInitialized) {
            showDestination(NativeDestination.CHAT)
            errorPanel.isVisible = false
            webErrorState = WebErrorState.LOADING
            webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webViewForTesting.saveState(outState)
        outState.putString(STATE_DESTINATION, currentDestinationForTesting.name)
        pendingDownload?.let { download ->
            outState.putString(STATE_DOWNLOAD_URL, download.url)
            outState.putString(STATE_DOWNLOAD_FILE_NAME, download.fileName)
            outState.putString(STATE_DOWNLOAD_USER_AGENT, download.userAgent)
            outState.putString(STATE_DOWNLOAD_MIME_TYPE, download.mimeType)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onPause() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (::webViewForTesting.isInitialized) webViewForTesting.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::webViewForTesting.isInitialized) webViewForTesting.onResume()
        if (::appPreferences.isInitialized && ::webViewForTesting.isInitialized) {
            updateKeepScreenOn()
            updateScreenCaptureProtection()
        }
    }

    override fun onDestroy() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        pendingPermissionRequest?.deny()
        pendingPermissionRequest = null
        pendingDownload = null
        fileUploadCoordinator.cancel()
        if (::webViewForTesting.isInitialized) {
            (webViewForTesting.parent as? ViewGroup)?.removeView(webViewForTesting)
            webViewForTesting.stopLoading()
            webViewForTesting.destroy()
        }
        super.onDestroy()
    }

    internal fun showDestinationForTesting(destination: NativeDestination) {
        showDestination(destination)
    }

    private fun createChatWebView(): WebView {
        return ChatWebViewFactory.create(this, object : ChatWebViewCallbacks {
            override fun onPageStarted(url: String?) {
                webErrorState = WebErrorState.LOADING
                recordActivity(
                    ActivityCategory.WEB_PAGE_LOADING,
                    R.string.activity_page_started_title,
                    R.string.activity_page_started_detail
                )
                if (currentDestinationForTesting == NativeDestination.CHAT) {
                    errorPanel.isVisible = false
                    progressBar.isVisible = true
                    progressBar.progress = 0
                }
            }

            override fun onPageFinished(url: String?) {
                webErrorState = WebErrorState.READY
                recordActivity(
                    ActivityCategory.WEB_PAGE_LOADED,
                    R.string.activity_page_finished_title,
                    R.string.activity_page_finished_detail
                )
                if (currentDestinationForTesting == NativeDestination.CHAT) {
                    progressBar.isVisible = false
                    errorPanel.isVisible = false
                }
            }

            override fun onProgressChanged(progress: Int) {
                if (currentDestinationForTesting == NativeDestination.CHAT) {
                    progressBar.progress = progress
                    progressBar.isVisible = progress in 1..99
                }
            }

            override fun onMainFrameNetworkError() {
                showWebError(WebErrorState.NETWORK_ERROR)
            }

            override fun onSslError() {
                showWebError(WebErrorState.SSL_ERROR)
            }

            override fun openExternalUrl(url: String) {
                if (WebNavigationPolicy.classify(url) != NavigationDecision.EXTERNAL) return
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (_: ActivityNotFoundException) {
                    showToast(R.string.external_link_unavailable)
                }
            }

            override fun onDownloadStart(
                url: String?,
                userAgent: String?,
                contentDisposition: String?,
                mimeType: String?,
                contentLength: Long
            ) {
                handleDownloadStart(url, userAgent, contentDisposition, mimeType)
            }

            override fun onShowFileChooser(
                callback: ValueCallback<Array<Uri>>,
                params: WebChromeClient.FileChooserParams
            ): Boolean {
                return openFileChooser(callback, params)
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                requestWebPermission(request)
            }

            override fun onRendererGone(view: WebView): Boolean {
                val isCurrentRenderer = view === webViewForTesting
                recoverFromRendererExit(view)
                if (isCurrentRenderer) {
                    recordActivity(
                        ActivityCategory.RENDERER_RECOVERED,
                        R.string.activity_renderer_recovered_title,
                        R.string.activity_renderer_recovered_detail
                    )
                }
                return true
            }
        })
    }

    private fun handleDownloadStart(
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ) {
        if (!DownloadRequestPolicy.isAllowedUrl(url)) {
            showToast(R.string.download_rejected)
            return
        }

        val safeUrl = requireNotNull(url)
        val guessedName = URLUtil.guessFileName(safeUrl, contentDisposition, mimeType)
        val download = PendingDownload(
            url = safeUrl,
            fileName = DownloadRequestPolicy.sanitizeFileName(guessedName),
            userAgent = DownloadRequestPolicy.sanitizeUserAgent(userAgent),
            mimeType = sanitizeMimeType(mimeType)
        )

        if (
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = download
            legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }

        enqueueDownload(download)
    }

    private fun sanitizeMimeType(value: String?): String? {
        if (value.isNullOrBlank() || value.length > 127 || '/' !in value) return null
        val allowedCharacters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789/!#\$&^_.+-"
        return value.takeIf { candidate -> candidate.all { it in allowedCharacters } }
    }

    private fun enqueueDownload(download: PendingDownload) {
        if (!DownloadRequestPolicy.isAllowedUrl(download.url)) {
            showToast(R.string.download_rejected)
            return
        }

        val manager = getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (manager == null) {
            showToast(R.string.download_unavailable)
            return
        }

        try {
            // Request construction can also fail (for example, when public Downloads
            // storage is unavailable), so keep it inside the same recoverable boundary.
            val request = DownloadManager.Request(Uri.parse(download.url)).apply {
                setTitle(download.fileName)
                setDescription(getString(R.string.download_description))
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, download.fileName)
                download.mimeType?.let { setMimeType(it) }
                download.userAgent?.let { addRequestHeader("User-Agent", it) }
            }

            val downloadId = manager.enqueue(request)
            if (downloadId >= 0L) {
                recordActivity(
                    ActivityCategory.DOWNLOAD_ENQUEUED,
                    R.string.activity_download_enqueued_title,
                    R.string.activity_download_enqueued_detail
                )
                showToast(R.string.download_started)
            } else {
                showToast(R.string.download_unavailable)
            }
        } catch (_: SecurityException) {
            showToast(R.string.download_permission_required)
        } catch (_: IllegalArgumentException) {
            showToast(R.string.download_unavailable)
        } catch (_: IllegalStateException) {
            showToast(R.string.download_unavailable)
        }
    }

    private fun openFileChooser(
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ): Boolean {
        fileUploadCoordinator.begin { selectedUris -> callback.onReceiveValue(selectedUris) }
        return try {
            filePickerLauncher.launch(params.createIntent())
            true
        } catch (_: Exception) {
            fileUploadCoordinator.cancel()
            true
        }
    }

    private fun requestWebPermission(request: PermissionRequest) {
        val origin = request.origin?.toString()
        val resources = request.resources?.toList().orEmpty()
        if (
            currentDestinationForTesting != NativeDestination.CHAT ||
            !WebPermissionPolicy.allowsAudioCapture(origin, resources) ||
            !isCurrentTrustedOrigin(request)
        ) {
            request.deny()
            return
        }

        pendingPermissionRequest?.deny()
        pendingPermissionRequest = request

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            finishMicrophonePermissionRequest(granted = true)
        } else {
            microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun finishMicrophonePermissionRequest(granted: Boolean) {
        val request = pendingPermissionRequest
        pendingPermissionRequest = null
        if (
            granted &&
            request != null &&
            currentDestinationForTesting == NativeDestination.CHAT &&
            isCurrentTrustedOrigin(request) &&
            WebPermissionPolicy.allowsAudioCapture(
                request.origin?.toString(),
                request.resources?.toList().orEmpty()
            )
        ) {
            request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
            recordActivity(
                ActivityCategory.MICROPHONE_GRANTED,
                R.string.activity_microphone_granted_title,
                R.string.activity_microphone_granted_detail
            )
        } else {
            request?.deny()
            if (request != null) {
                recordActivity(
                    ActivityCategory.MICROPHONE_DENIED,
                    R.string.activity_microphone_denied_title,
                    R.string.activity_microphone_denied_detail
                )
            }
        }
    }

    private fun isCurrentTrustedOrigin(request: PermissionRequest): Boolean {
        val origin = request.origin ?: return false
        val pageUri = webViewForTesting.url?.toUri() ?: return false
        return "https".equals(origin.scheme, ignoreCase = true) &&
            "https".equals(pageUri.scheme, ignoreCase = true) &&
            origin.host.equals(pageUri.host, ignoreCase = true)
    }

    private fun attachWebView(view: WebView) {
        view.setBackgroundColor(Color.TRANSPARENT)
        contentHost.addView(
            view,
            0,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun recoverFromRendererExit(failedView: WebView) {
        if (failedView !== webViewForTesting) return
        // Read the URL before destroy(); no WebView methods are valid after destruction.
        val recoveryUrl = ChatEntryPoint.rendererRecoveryUrl(failedView.url)
        contentHost.removeView(failedView)
        failedView.destroy()
        webViewForTesting = createChatWebView()
        attachWebView(webViewForTesting)
        webViewForTesting.loadUrl(recoveryUrl)
    }

    private fun showWebError(state: WebErrorState) {
        webErrorState = state
        val title = findViewById<TextView>(R.id.error_title)
        val message = findViewById<TextView>(R.id.error_message)
        when (state) {
            WebErrorState.NETWORK_ERROR -> {
                title.setText(R.string.network_error_title)
                message.setText(R.string.network_error_message)
                recordActivity(
                    ActivityCategory.NETWORK_ERROR,
                    R.string.activity_network_error_title,
                    R.string.activity_network_error_detail
                )
            }
            WebErrorState.SSL_ERROR -> {
                title.setText(R.string.ssl_error_title)
                message.setText(R.string.ssl_error_message)
                recordActivity(
                    ActivityCategory.TLS_ERROR,
                    R.string.activity_ssl_error_title,
                    R.string.activity_ssl_error_detail
                )
            }
            else -> return
        }
        if (currentDestinationForTesting == NativeDestination.CHAT) {
            progressBar.isVisible = false
            errorPanel.isVisible = true
        }
    }

    private fun retryChat() {
        errorPanel.isVisible = false
        webViewForTesting.visibility = View.VISIBLE
        if (webViewForTesting.url.isNullOrBlank()) {
            webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
        } else {
            webViewForTesting.reload()
        }
    }

    private fun showDestination(destination: NativeDestination) {
        currentDestinationForTesting = destination
        val isChat = destination == NativeDestination.CHAT

        webViewForTesting.visibility = if (isChat) View.VISIBLE else View.GONE
        secondaryHost.visibility = if (isChat) View.GONE else View.VISIBLE
        refreshButton.visibility = if (isChat) View.VISIBLE else View.GONE
        progressBar.isVisible = isChat && webErrorState == WebErrorState.LOADING
        errorPanel.isVisible = isChat && webErrorState.canRetry

        if (isChat) {
            webViewForTesting.onResume()
            topTitle.text = getString(R.string.app_name)
        } else {
            webViewForTesting.onPause()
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
        updateKeepScreenOn()
    }

    private fun updateKeepScreenOn() {
        val shouldKeepAwake =
            currentDestinationForTesting == NativeDestination.CHAT && appPreferences.keepScreenOnEnabled
        if (shouldKeepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun performNavigationHaptic(view: View) {
        if (appPreferences.hapticFeedbackEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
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
            "Kontrol aplikasi native. Akun, riwayat, dan preferensi percakapan tetap dikelola oleh situs resmi ChatGPT."
        } else {
            "ChatGPT Glass adalah aplikasi Android independen yang menampilkan situs ChatGPT di dalam WebView dengan navigasi native bergaya Futuristic Glass."
        }

        column.addView(textView(heading, 22, true, textPrimary()))
        column.addView(textView(description, 13, false, textMuted(), dp(9)))

        if (destination == NativeDestination.SETTINGS) {
            column.addView(
                createSettingsSwitch(
                    title = getString(R.string.setting_haptics_title),
                    description = getString(R.string.setting_haptics_description),
                    checked = appPreferences.hapticFeedbackEnabled
                ) { enabled ->
                    appPreferences.hapticFeedbackEnabled = enabled
                }
            )
            column.addView(
                createSettingsSwitch(
                    title = getString(R.string.setting_keep_screen_on_title),
                    description = getString(R.string.setting_keep_screen_on_description),
                    checked = appPreferences.keepScreenOnEnabled
                ) { enabled ->
                    appPreferences.keepScreenOnEnabled = enabled
                    updateKeepScreenOn()
                }
            )
            column.addView(
                createSettingsAction(
                    title = getString(R.string.setting_downloads_title),
                    description = getString(R.string.setting_downloads_description),
                    buttonLabel = getString(R.string.setting_downloads_button)
                ) { openDownloads() }
            )
            column.addView(
                createSettingsAction(
                    title = getString(R.string.setting_cache_title),
                    description = getString(R.string.setting_cache_description),
                    buttonLabel = getString(R.string.setting_cache_button)
                ) { clearWebCacheOnly() }
            )
            column.addView(
                createSettingsSwitch(
                    title = getString(R.string.setting_screen_privacy_title),
                    description = getString(R.string.setting_screen_privacy_description),
                    checked = appPreferences.screenCaptureProtectionEnabled
                ) { enabled ->
                    appPreferences.screenCaptureProtectionEnabled = enabled
                    updateScreenCaptureProtection()
                }
            )
            column.addView(
                createSettingsAction(
                    title = getString(R.string.setting_activity_history_title),
                    description = getString(R.string.setting_activity_history_description),
                    buttonLabel = getString(R.string.setting_activity_history_button)
                ) { showActivityHistory() }
            )
            column.addView(
                createSettingsAction(
                    title = getString(R.string.setting_diagnostic_title),
                    description = getString(R.string.setting_diagnostic_description),
                    buttonLabel = getString(R.string.setting_diagnostic_button)
                ) { shareDiagnosticReport() }
            )
            column.addView(
                createSettingsAction(
                    title = getString(R.string.setting_session_title),
                    description = getString(R.string.setting_session_description),
                    buttonLabel = getString(R.string.setting_session_button),
                    destructive = true
                ) { confirmClearWebsiteSession() }
            )
        } else {
            column.addView(glassCard(
                "Versi aplikasi",
                BuildConfig.VERSION_NAME,
                "Aplikasi shell native untuk chatgpt.com."
            ))
            column.addView(glassCard(
                getString(R.string.about_internet_title),
                currentInternetStatus().label,
                getString(R.string.about_internet_detail)
            ))
            column.addView(glassCard(
                getString(R.string.about_webview_title),
                currentWebViewStatus().label,
                getString(R.string.about_webview_detail)
            ))
            column.addView(glassCard(
                getString(R.string.about_provider_title),
                currentWebViewProvider() ?: getString(R.string.about_provider_missing),
                getString(R.string.about_provider_detail)
            ))
            column.addView(createSettingsAction(
                title = getString(R.string.setting_diagnostic_title),
                description = getString(R.string.setting_diagnostic_description),
                buttonLabel = getString(R.string.setting_diagnostic_button)
            ) { shareDiagnosticReport() })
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

    private fun createSettingsSwitch(
        title: String,
        description: String,
        checked: Boolean,
        onChanged: (Boolean) -> Unit
    ): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_glass_surface)
            setPadding(dp(17), dp(15), dp(12), dp(15))
        }
        val labelColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        labelColumn.addView(textView(title, 14, true, textPrimary()))
        labelColumn.addView(textView(description, 12, false, textMuted(), dp(5)))
        val toggle = Switch(this).apply {
            isChecked = checked
            contentDescription = title
            setOnCheckedChangeListener { _, enabled -> onChanged(enabled) }
        }
        card.addView(labelColumn)
        card.addView(toggle)
        return card.also {
            it.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
    }

    private fun createSettingsAction(
        title: String,
        description: String,
        buttonLabel: String,
        destructive: Boolean = false,
        action: () -> Unit
    ): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_glass_surface)
            setPadding(dp(17), dp(16), dp(17), dp(14))
        }
        card.addView(textView(title, 14, true, if (destructive) 0xFFFF8A8A.toInt() else textPrimary()))
        card.addView(textView(description, 12, false, textMuted(), dp(5)))
        val button = Button(this).apply {
            text = buttonLabel
            isAllCaps = false
            setOnClickListener { action() }
        }
        card.addView(button)
        return card.also {
            it.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
    }

    private fun openDownloads() {
        try {
            startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
        } catch (_: ActivityNotFoundException) {
            showToast(R.string.download_open_unavailable)
        }
    }

    private fun clearWebCacheOnly() {
        // clearCache removes WebView's page/resource cache, not cookies or WebStorage.
        webViewForTesting.clearCache(true)
        activityHistory.record(
            ActivityCategory.CACHE_CLEARED,
            getString(R.string.activity_cache_cleared_title),
            getString(R.string.activity_cache_cleared_detail)
        )
        showToast(R.string.setting_cache_cleared)
    }

    private fun confirmClearWebsiteSession() {
        AlertDialog.Builder(this)
            .setTitle(R.string.setting_session_confirm_title)
            .setMessage(R.string.setting_session_confirm_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.setting_session_confirm_action) { _, _ ->
                clearWebsiteSession()
            }
            .show()
    }

    private fun clearWebsiteSession() {
        pendingPermissionRequest?.deny()
        pendingPermissionRequest = null
        CookieManager.getInstance().removeAllCookies {
            runOnUiThread {
                if (isFinishing || isDestroyed || !::webViewForTesting.isInitialized) return@runOnUiThread
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                activityHistory.record(
                    ActivityCategory.SESSION_CLEARED,
                    getString(R.string.activity_session_cleared_title),
                    getString(R.string.activity_session_cleared_detail)
                )
                webViewForTesting.clearHistory()
                webViewForTesting.clearCache(true)
                webErrorState = WebErrorState.LOADING
                showDestination(NativeDestination.CHAT)
                webViewForTesting.loadUrl(ChatEntryPoint.NEW_CHAT_URL)
                showToast(R.string.setting_session_cleared)
            }
        }
    }

    private fun recordActivity(category: ActivityCategory, titleResource: Int, detailResource: Int) {
        activityHistory.record(category, getString(titleResource), getString(detailResource))
    }

    private fun updateScreenCaptureProtection() {
        if (!::appPreferences.isInitialized) return
        if (appPreferences.screenCaptureProtectionEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    internal fun setScreenCaptureProtectionForTesting(enabled: Boolean) {
        appPreferences.screenCaptureProtectionEnabled = enabled
        updateScreenCaptureProtection()
    }

    private fun currentInternetStatus(): InternetStatus {
        val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return InternetStatus.UNKNOWN
        val activeNetwork = manager.activeNetwork ?: return InternetStatus.NO_ACTIVE_NETWORK
        val capabilities = manager.getNetworkCapabilities(activeNetwork) ?: return InternetStatus.UNKNOWN
        return when {
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ->
                InternetStatus.VALIDATED
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ->
                InternetStatus.INTERNET_UNVALIDATED
            else -> InternetStatus.NO_INTERNET
        }
    }

    private fun currentWebViewStatus(): WebViewStatus = when (webErrorState) {
        WebErrorState.LOADING -> WebViewStatus.LOADING
        WebErrorState.READY -> WebViewStatus.READY
        WebErrorState.NETWORK_ERROR -> WebViewStatus.NETWORK_ERROR
        WebErrorState.SSL_ERROR -> WebViewStatus.SSL_ERROR
    }

    private fun currentWebViewProvider(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val provider = WebView.getCurrentWebViewPackage() ?: return null
        return "${provider.packageName} ${provider.versionName ?: ""}".trim()
    }

    private fun shareDiagnosticReport() {
        val snapshot = DiagnosticSnapshot(
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            androidRelease = Build.VERSION.RELEASE ?: "Tidak diketahui",
            apiLevel = Build.VERSION.SDK_INT,
            internetStatus = currentInternetStatus(),
            webViewProvider = currentWebViewProvider(),
            webViewStatus = currentWebViewStatus(),
            microphonePermissionGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED,
            capturedAt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date())
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.diagnostic_report_subject))
            putExtra(Intent.EXTRA_TEXT, DiagnosticReportFormatter.format(snapshot))
        }
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.diagnostic_report_subject)))
        } catch (_: ActivityNotFoundException) {
            showToast(R.string.diagnostic_share_unavailable)
        }
    }

    private fun showActivityHistory() {
        val entries = activityHistory.recent(50)
        val message = if (entries.isEmpty()) {
            getString(R.string.activity_history_empty)
        } else {
            entries.joinToString("\n\n") { entry ->
                val timestamp = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)
                    .format(Date(entry.timestampMillis))
                "$timestamp\n${entry.title}\n${entry.detail}"
            }
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.activity_history_title)
            .setMessage(message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.activity_history_close, null)
            .setNeutralButton(R.string.activity_history_clear) { _, _ ->
                confirmClearActivityHistory()
            }
            .show()
    }

    private fun confirmClearActivityHistory() {
        AlertDialog.Builder(this)
            .setTitle(R.string.activity_history_clear_title)
            .setMessage(R.string.activity_history_clear_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.activity_history_clear) { _, _ ->
                activityHistory.clear()
                showToast(R.string.activity_history_clear_done)
            }
            .show()
    }

    private fun showToast(messageResource: Int) {
        Toast.makeText(this, messageResource, Toast.LENGTH_SHORT).show()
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun textPrimary(): Int = ContextCompat.getColor(this, R.color.text_primary)
    private fun textMuted(): Int = muted

    private data class PendingDownload(
        val url: String,
        val fileName: String,
        val userAgent: String?,
        val mimeType: String?
    )

    companion object {
        private const val STATE_DESTINATION = "chatgpt_glass.destination"
        private const val STATE_DOWNLOAD_URL = "chatgpt_glass.download.url"
        private const val STATE_DOWNLOAD_FILE_NAME = "chatgpt_glass.download.filename"
        private const val STATE_DOWNLOAD_USER_AGENT = "chatgpt_glass.download.user_agent"
        private const val STATE_DOWNLOAD_MIME_TYPE = "chatgpt_glass.download.mime_type"
    }
}
