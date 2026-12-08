package com.ctrlvnt.rytm.ui

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.preference.PreferenceManager
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.database.LocalDataBase
import com.ctrlvnt.rytm.ui.components.TermsAndPrivacyDialog
import com.ctrlvnt.rytm.ui.fragment.HomeActivity
import com.ctrlvnt.rytm.ui.fragment.PlaylistsScreen
import com.ctrlvnt.rytm.ui.fragment.Settings
import com.ctrlvnt.rytm.ui.fragment.YouTubePlayerSupport
import com.ctrlvnt.rytm.ui.services.GithubUpdateChecker
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.ui.theme.RedPrimary
import com.ctrlvnt.rytm.utils.extractYoutubeId
import com.ctrlvnt.rytm.utils.fetchYoutubeVideoAsync
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        lateinit var database: LocalDataBase
            private set
    }

    private var isNavBarVisibleState by mutableStateOf(true)
    private var selectedTabState by mutableStateOf(0)

    @RequiresApi(Build.VERSION_CODES.P)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // TRUE if is for GitHub
        val isGitHubRelease = false
        if (isGitHubRelease) {
            GithubUpdateChecker.check(this)
        }

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val showNavBar = prefs.getBoolean("show_system_nav_bar", false)

        window.decorView.apply {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)

            if (showNavBar) {
                insetsController.show(WindowInsetsCompat.Type.navigationBars())
            } else {
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.navigationBars())
            }
        }

        val sharedPrefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        window.decorView.setBackgroundColor(resources.getColor(R.color.background))

        conditionandprivacyaccept(sharedPrefs)
        request_notification_api13_permission()

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        database = LocalDataBase.getDatabase(this)

        val composeBottomNav = findViewById<ComposeView>(R.id.compose_bottom_nav)
        composeBottomNav.setContent {
            RYTMTheme {
                var showTermsDialog by remember { mutableStateOf(!sharedPrefs.getBoolean("terms_accepted", false)) }

                if (showTermsDialog) {
                    TermsAndPrivacyDialog(
                        onAccept = {
                            sharedPrefs.edit { putBoolean("terms_accepted", true) }
                            showTermsDialog = false
                        }
                    )
                }

                if (isNavBarVisibleState) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = selectedTabState == 0,
                            onClick = {
                                selectedTabState = 0
                                supportFragmentManager.beginTransaction()
                                    .replace(R.id.main_activity, HomeActivity())
                                    .commitNow()
                            },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home") },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = RedPrimary)
                        )
                        NavigationBarItem(
                            selected = selectedTabState == 1,
                            onClick = {
                                selectedTabState = 1
                                supportFragmentManager.beginTransaction()
                                    .replace(R.id.main_activity, PlaylistsScreen())
                                    .commitNow()
                            },
                            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Playlists") },
                            label = { Text("Playlists") },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = RedPrimary)
                        )
                        NavigationBarItem(
                            selected = selectedTabState == 2,
                            onClick = {
                                selectedTabState = 2
                                supportFragmentManager.beginTransaction()
                                    .replace(R.id.main_activity, Settings())
                                    .commitNow()
                            },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                            label = { Text("Settings") },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = RedPrimary)
                        )
                    }
                }
            }
        }

        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrEmpty()) {
                val videoId = extractYoutubeId(sharedText)
                if (videoId != null) {
                    openVideoFragment(videoId)
                    return
                }
            }
        } else if (intent?.action == Intent.ACTION_VIEW) {
            val sharedText = intent.dataString
            if (sharedText != null) {
                val urlRegex = "(https?://[\\s\\S]*)".toRegex()
                val match = urlRegex.find(sharedText)
                val cleanUri = match?.value?.trim()?.toUri()
                val videoId = extractVideoIdFromUrl(cleanUri)
                if (videoId != null) {
                    openVideoFragment(videoId)
                    return
                }
            }
        }

        val uri = intent?.data
        val videoId = uri?.getQueryParameter("v")
        if (videoId != null) {
            fetchYoutubeVideoAsync(videoId) { video ->
                if (video != null) {
                    video.timestamp = System.currentTimeMillis()
                    database.videoDao().insert(video)
                }
            }
            val fragment = YouTubePlayerSupport.newInstance(videoId, "fromoutside")
            supportFragmentManager.beginTransaction()
                .replace(R.id.main_activity, HomeActivity())
                .commitNow()

            supportFragmentManager.beginTransaction()
                .replace(R.id.main_activity, fragment)
                .addToBackStack(null)
                .commit()
        } else if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.main_activity, HomeActivity())
                .commit()
        }
        checkAndShowUpdatePopup(this)
    }

    private fun openVideoFragment(videoId: String) {
        fetchYoutubeVideoAsync(videoId) { video ->
            if (video != null) {
                video.timestamp = System.currentTimeMillis()
                database.videoDao().insert(video)
            }
        }

        val fragment = YouTubePlayerSupport.newInstance(videoId, "fromoutside")

        supportFragmentManager.beginTransaction()
            .replace(R.id.main_activity, HomeActivity())
            .commitNow()

        supportFragmentManager.beginTransaction()
            .replace(R.id.main_activity, fragment)
            .addToBackStack(null)
            .commit()
    }

    fun setBottomNavVisibility(isVisible: Boolean) {
        isNavBarVisibleState = isVisible
        val composeBottomNav = findViewById<ComposeView>(R.id.compose_bottom_nav)
        composeBottomNav?.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    private fun conditionandprivacyaccept(sharedPrefs: SharedPreferences) {
        // Handled in Compose dialog
    }

    private fun request_notification_api13_permission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf<String>(Manifest.permission.POST_NOTIFICATIONS),
                    22
                )
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val pipMode = prefs.getBoolean("activate_pip_mode", true)
        val currentFragment = supportFragmentManager.findFragmentById(R.id.main_activity)
        val isPlayerVisible = currentFragment is YouTubePlayerSupport
        val isPlaying = (currentFragment as? YouTubePlayerSupport)?.isVideoPlaying == true
        if (pipMode && isPlayerVisible && isPlaying) {
            val layoutParams = window.attributes
            layoutParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = layoutParams

            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val lang = prefs.getString("app_lang", "en") ?: "en"
        val locale = Locale(lang)
        Locale.setDefault(locale)

        val config = Configuration()
        config.setLocale(locale)

        val context = newBase.createConfigurationContext(config)
        super.attachBaseContext(context)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    fun getAppVersionCode(context: Context): Long {
        return context.packageManager
            .getPackageInfo(context.packageName, 0).longVersionCode
    }

    @RequiresApi(Build.VERSION_CODES.P)
    fun checkAndShowUpdatePopup(context: Context) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val savedVersion = prefs.getLong("last_seen_version", -1)
        val currentVersion = getAppVersionCode(context)

        if (currentVersion > savedVersion) {
            showUpdateDialog(context)
            prefs.edit { putLong("last_seen_version", currentVersion) }
        }
    }

    private fun extractVideoIdFromUrl(uri: Uri?): String? {
        if (uri == null) return null

        return when (uri.host) {
            "youtu.be" -> {
                uri.pathSegments.firstOrNull()
            }

            "www.youtube.com", "m.youtube.com", "youtube.com" -> {
                if (uri.pathSegments.contains("shorts")) {
                    uri.pathSegments.getOrNull(1)
                } else {
                    uri.getQueryParameter("v")
                }
            }

            else -> null
        }
    }

    fun showUpdateDialog(context: Context) {
        AlertDialog.Builder(context)
            .setTitle("What's New in This Update")
            .setMessage(
                """
            You’ve just installed a new version! Here’s what’s new:
            
            • fix: Autoplay doesn't turn off
            • fix: Playlist videos not looping correctly
            • fix: Improved battery usage
            • fix: Improved control notification
           
            """.trimIndent()
            )
            .setPositiveButton("OK", null)
            .show()
    }
}