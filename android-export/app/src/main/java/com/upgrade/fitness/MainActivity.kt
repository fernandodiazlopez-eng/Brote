package com.upgrade.fitness

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.CombinedVibration
import android.os.CountDownTimer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.lang.ref.WeakReference
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.sin

import com.upgrade.fitness.audio.AudioRouter
import com.upgrade.fitness.audio.MusicPlaybackDetector
import com.upgrade.fitness.health.HealthConnectManager
import com.upgrade.fitness.service.RoutineReminder
import com.upgrade.fitness.service.TimerForegroundService
import androidx.webkit.WebViewAssetLoader
import android.webkit.WebResourceResponse

class MainActivity : AppCompatActivity() {

    companion object {
        private var instanceRef: WeakReference<MainActivity>? = null

        fun notifyTimerStopped() {
            instanceRef?.get()?.runOnUiThread { instanceRef?.get()?.notifyTimerState() }
        }

        fun notifyTimerFinished() {
            instanceRef?.get()?.runOnUiThread {
                instanceRef?.get()?.webView?.evaluateJavascript(
                    "if (window.onNativeTimerFinished) { window.onNativeTimerFinished(); }",
                    null
                )
            }
        }
    }

    private var pendingBackup: String? = null
    private var fileCallback: android.webkit.ValueCallback<Array<android.net.Uri>>? = null
    private val saveBackupLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = pendingBackup
        pendingBackup = null
        if (uri != null && content != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                try { contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) } }
                catch (_: Exception) { runOnUiThread { Toast.makeText(this@MainActivity, "No se pudo guardar la copia", Toast.LENGTH_LONG).show() } }
            }
        }
    }
    private val chooseFileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        fileCallback?.onReceiveValue(android.webkit.WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data))
        fileCallback = null
    }

    @Volatile private var cachedHealthJson = "{}"
    private lateinit var webView: WebView
    private lateinit var healthConnectManager: HealthConnectManager
    private lateinit var audioRouter: AudioRouter
    private lateinit var musicPlaybackDetector: MusicPlaybackDetector

    // Permisos de Health Connect
    private val healthPermissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        notifyPermissionResult("health", granted.contains(HealthPermission.getReadPermission(StepsRecord::class)))
        healthConnectManager.invalidate()
        syncHealthData()
    }

    // Permiso de notificaciones en Android 13+
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifyPermissionResult("notifications", granted) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instanceRef = WeakReference(this)

        // Crear WebView programáticamente a pantalla completa (sin necesidad de tocar layouts XML)
        val rootLayout = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#090A0C"))
        }

        webView = WebView(this).apply {
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            scrollBarStyle = android.view.View.SCROLLBARS_INSIDE_OVERLAY
            overScrollMode = android.view.View.OVER_SCROLL_NEVER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#090A0C"))
        }
        rootLayout.addView(webView)
        setContentView(rootLayout)
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })

        healthConnectManager = HealthConnectManager(this)
        audioRouter = AudioRouter(this)

        // Detector de música nativo para Bug
        musicPlaybackDetector = MusicPlaybackDetector(this) { isPlaying ->
            notifyMusicPlaybackChanged(isPlaying)
        }

        setupWebView()


        webView.loadUrl("https://appassets.androidplatform.net/assets/dist/index.html")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.mediaPlaybackRequiresUserGesture = false
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView?, callback: android.webkit.ValueCallback<Array<android.net.Uri>>?, params: FileChooserParams?): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return try { chooseFileLauncher.launch(params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).setType("application/json")); true }
                catch (_: Exception) { fileCallback?.onReceiveValue(null); fileCallback = null; false }
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return request?.url?.let {
                    it.scheme != "https" || it.host != "appassets.androidplatform.net"
                } ?: true
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val uri = request?.url ?: return null
                if (uri.host != "appassets.androidplatform.net") return null
                if (uri.path?.startsWith("/assets/dist/") == true) return assetLoader.shouldInterceptRequest(uri)
                // Existing UI assets use root-relative URLs; resolve them within the packaged build.
                val path = uri.path?.removePrefix("/") ?: return null
                if (path.split('/').contains("..")) return null
                return try {
                    val mime = android.webkit.MimeTypeMap.getSingleton()
                        .getMimeTypeFromExtension(path.substringAfterLast('.', "")) ?: "application/octet-stream"
                    WebResourceResponse(mime, "UTF-8", assets.open("dist/$path"))
                } catch (_: Exception) { WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), null) }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                notifyTimerState()
                syncHealthData()
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                notifyMusicPlaybackChanged(musicPlaybackDetector.isPlaying())
            }
        }

        webView.addJavascriptInterface(AndroidNativeBridge(), "AndroidBridge")

    }

    override fun onResume() {
        super.onResume()
        musicPlaybackDetector.start()
        syncHealthData()
        notifyTimerState()
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        notifyMusicPlaybackChanged(musicPlaybackDetector.isPlaying())
    }

    override fun onPause() {
        super.onPause()
        musicPlaybackDetector.stop()
    }

    private fun notifyPermissionResult(kind: String, granted: Boolean) {
        val result = JSONObject().put("kind", kind).put("granted", granted)
        runOnUiThread { if (::webView.isInitialized) webView.evaluateJavascript(
            "window.dispatchEvent(new CustomEvent('nativePermissionResult', {detail: $result}));", null) }
    }

    private fun requestSystemPermissions() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            try { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            catch (_: Exception) { notifyPermissionResult("notifications", false) }
        } else notifyPermissionResult("notifications", true)
    }

    private fun notifyTimerState() {
        if (!::webView.isInitialized) return
        webView.evaluateJavascript("window.dispatchEvent(new Event('nativeTimerState'));", null)
    }

    fun notifyMusicPlaybackChanged(isPlaying: Boolean) {
        runOnUiThread {
            webView.evaluateJavascript(
                """
                if (window.onNativeMusicPlaybackChanged) {
                    window.onNativeMusicPlaybackChanged($isPlaying);
                }
                window.dispatchEvent(new CustomEvent('nativeMusicPlayback', { detail: { isPlaying: $isPlaying } }));
                """.trimIndent(),
                null
            )
        }
    }

    private var healthSyncJob: kotlinx.coroutines.Job? = null
    fun syncHealthData() {
        if (healthSyncJob?.isActive == true) return
        healthSyncJob = lifecycleScope.launch {
            val summary = healthConnectManager.getTodayHealthSummary()
            val json = summary.json

            cachedHealthJson = json.toString()
            runOnUiThread {
                webView.evaluateJavascript(
                    """
                    if (window.onNativeHealthDataUpdated) {
                        window.onNativeHealthDataUpdated($json);
                    }
                    window.dispatchEvent(new CustomEvent('nativeHealthUpdate', { detail: $json }));
                    """.trimIndent(),
                    null
                )
            }
        }
    }

    inner class AndroidNativeBridge {
        @JavascriptInterface
        fun setLightSystemBars(light: Boolean) {
            runOnUiThread {
                if (Build.VERSION.SDK_INT < 35) {
                    window.statusBarColor = Color.parseColor(if (light) "#EEEFEF" else "#090A0C")
                    window.navigationBarColor = Color.parseColor(if (light) "#FFFFFF" else "#090A0C")
                }
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
            }
        }


        @JavascriptInterface
        fun syncRoutineReminders(lastWorkoutMs: Long, plannedDates: String, language: String) {
            runOnUiThread {
                RoutineReminder.sync(applicationContext, lastWorkoutMs, plannedDates, language)
            }
        }

        @JavascriptInterface
        fun startTimer(seconds: Long, label: String) {
            if (seconds !in 1..86400) return
            runOnUiThread {
                val serviceIntent = Intent(this@MainActivity, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_START_TIMER
                    putExtra(TimerForegroundService.EXTRA_DURATION_SECONDS, seconds)
                    putExtra(TimerForegroundService.EXTRA_LABEL, label)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            }
        }

        @JavascriptInterface
        fun stopTimer() {
            runOnUiThread {
                val serviceIntent = Intent(this@MainActivity, TimerForegroundService::class.java).apply {
                    action = TimerForegroundService.ACTION_STOP_TIMER
                }
                startService(serviceIntent)
                webView.postDelayed({ notifyTimerState() }, 100)
            }
        }

        @JavascriptInterface
        fun getHealthSummary(): String = cachedHealthJson

        @JavascriptInterface
        fun getTimerState(): String = TimerForegroundService.snapshot(this@MainActivity)

        @JavascriptInterface
        fun saveBackup(content: String) {
            if (content.length > 10000000) return
            runOnUiThread {
                pendingBackup = content
                saveBackupLauncher.launch("upgrade-backup-${LocalDate.now()}.json")
            }
        }

        @JavascriptInterface
        fun requestTimerPermissions() { runOnUiThread { requestSystemPermissions() } }

        @JavascriptInterface
        fun timerNotificationsGranted(): Boolean = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        @JavascriptInterface
        fun openExactAlarmSettings() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= 31) startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse("package:$packageName")))
            }
        }

        @JavascriptInterface
        fun exactAlarmsAllowed(): Boolean = Build.VERSION.SDK_INT < 31 ||
            getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

        @JavascriptInterface
        fun openHealthSettings() {
            runOnUiThread {
                try { startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)) }
                catch (_: Exception) { startActivity(Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"))) }
            }
        }

        @JavascriptInterface
        fun areHeadphonesConnected(): Boolean {
            return audioRouter.areHeadphonesConnected()
        }

        @JavascriptInterface
        fun isMusicPlaying(): Boolean {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            return musicPlaybackDetector.isPlaying()
        }

        @JavascriptInterface
        fun requestHealthConnectPermissions() {
            runOnUiThread {
                if (healthConnectManager.isAvailable()) {
                    try { healthPermissionLauncher.launch(healthConnectManager.requiredPermissions) }
                    catch (_: Exception) { notifyPermissionResult("health", false); syncHealthData() }
                } else {
                    notifyPermissionResult("health", false)
                    syncHealthData()
                }
            }
        }

        @JavascriptInterface
        fun refreshHealthHistory() {
            healthConnectManager.invalidate()
            syncHealthData()
        }

        @JavascriptInterface
        fun requestHealthSync() {
            syncHealthData()
        }

        @JavascriptInterface
        fun requestPermission(): String {
            requestHealthConnectPermissions()
            return "prompt"
        }
    }

    override fun onDestroy() {
        musicPlaybackDetector.stop()
        webView.removeJavascriptInterface("AndroidBridge")
        fileCallback?.onReceiveValue(null)
        fileCallback = null
        webView.destroy()
        instanceRef = null
        super.onDestroy()
    }

}
