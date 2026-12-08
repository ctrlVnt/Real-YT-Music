package com.ctrlvnt.rytm.ui.fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.ui.TutorialActivity
import com.ctrlvnt.rytm.ui.components.RYTMTopAppBar
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.ui.theme.RedPrimary
import com.ctrlvnt.rytm.utils.setLocale

class Settings : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                RYTMTheme {
                    Scaffold(
                        topBar = {
                            RYTMTopAppBar(title = stringResource(R.string.settings))
                        }
                    ) { padding ->
                        Box(
                            modifier = Modifier
                                .padding(padding)
                                .padding(top = 8.dp)
                        ) {
                            SettingsScreen(
                                onOpenBugReport = {
                                    parentFragmentManager.beginTransaction()
                                        .replace(R.id.main_activity, BugReportFragment())
                                        .addToBackStack(null)
                                        .commit()
                                },
                                onApplyNavBarVisibility = { show ->
                                    val window = requireActivity().window
                                    val insetsController = WindowInsetsControllerCompat(window, window.decorView)
                                    if (show) {
                                        insetsController.show(WindowInsetsCompat.Type.navigationBars())
                                    } else {
                                        insetsController.hide(WindowInsetsCompat.Type.navigationBars())
                                        insetsController.systemBarsBehavior =
                                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onOpenBugReport: () -> Unit,
    onApplyNavBarVisibility: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var saveMinutes by remember { mutableStateOf(prefs.getBoolean("save_minutes_enabled", false)) }
    var pipMode by remember { mutableStateOf(prefs.getBoolean("activate_pip_mode", true)) }
    var captions by remember { mutableStateOf(prefs.getBoolean("captions_option", false)) }
    var showNavBar by remember { mutableStateOf(prefs.getBoolean("show_system_nav_bar", false)) }
    var autoplay by remember { mutableStateOf(prefs.getBoolean("autoplay_enabled", true)) }

    var showFaqDialog by remember { mutableStateOf(false) }

    val packageInfo = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: Exception) {
            null
        }
    }
    val versionName = packageInfo?.versionName ?: "1.0"

    fun updatePref(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            title = { Text(stringResource(R.string.faq_dialog_title)) },
            text = { Text(stringResource(R.string.faq_dialog_message)) },
            confirmButton = {
                TextButton(onClick = { showFaqDialog = false }) {
                    Text(stringResource(R.string.got_it))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp)
    ) {
        // Removed explicit Title Text item
        item {
            SettingsCategoryHeader(title = stringResource(R.string.general))

            SettingsSwitchItem(
                title = stringResource(R.string.save_video_progress),
                summary = stringResource(R.string.videos_bookmark),
                checked = saveMinutes,
                onCheckedChange = {
                    saveMinutes = it
                    updatePref("save_minutes_enabled", it)
                }
            )

            SettingsSwitchItem(
                title = stringResource(R.string.pip_mode),
                summary = stringResource(R.string.pip_mode_summary),
                checked = pipMode,
                onCheckedChange = {
                    pipMode = it
                    updatePref("activate_pip_mode", it)
                }
            )

            SettingsSwitchItem(
                title = stringResource(R.string.video_captions),
                summary = stringResource(R.string.video_captions_summary),
                checked = captions,
                onCheckedChange = {
                    captions = it
                    updatePref("captions_option", it)
                }
            )

            SettingsSwitchItem(
                title = stringResource(R.string.system_nav_bar_title),
                summary = stringResource(R.string.system_nav_bar_summary),
                checked = showNavBar,
                onCheckedChange = {
                    showNavBar = it
                    updatePref("show_system_nav_bar", it)
                    onApplyNavBarVisibility(it)
                }
            )

            SettingsSwitchItem(
                title = "Autoplay",
                summary = "Automatically play the next video after the song ends",
                checked = autoplay,
                onCheckedChange = {
                    autoplay = it
                    updatePref("autoplay_enabled", it)
                }
            )
        }

        item {
            SettingsCategoryHeader(title = stringResource(R.string.something_wrong))

            SettingsClickItem(
                title = stringResource(R.string.shake_sdk_dialog_feedback_type_item_bug),
                summary = stringResource(R.string.send_report_summary),
                onClick = onOpenBugReport
            )

            SettingsClickItem(
                title = stringResource(R.string.faq_title),
                summary = stringResource(R.string.faq_summary),
                onClick = { showFaqDialog = true }
            )
        }

        item {
            SettingsCategoryHeader(title = stringResource(R.string.support_me))

            SettingsClickItem(
                title = stringResource(R.string.valuta_l_app),
                summary = stringResource(R.string.rate_app_summary),
                onClick = { openUrl(context, "https://play.google.com/store/apps/details?id=com.ctrlvnt.rytm") }
            )

            SettingsClickItem(
                title = stringResource(R.string.share_app_title),
                summary = null,
                onClick = {
                    val playStoreLink = "https://play.google.com/store/apps/details?id=com.ctrlvnt.rytm"
                    val shareText = context.getString(R.string.share_app_text, playStoreLink)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_app_subject))
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_app_chooser_title)))
                }
            )

            SettingsClickItem(
                title = stringResource(R.string.visita_il_mio_sito_web),
                summary = "riccardoventurini.dev",
                onClick = { openUrl(context, "https://riccardoventurini.dev/") }
            )
        }

        item {
            SettingsCategoryHeader(title = stringResource(R.string.resources))

            SettingsClickItem(
                title = stringResource(R.string.tutorial),
                summary = stringResource(R.string.tutorial_summary),
                onClick = {
                    val intent = Intent(context, TutorialActivity::class.java)
                    context.startActivity(intent)
                }
            )

            SettingsClickItem(
                title = stringResource(R.string.code_source),
                summary = stringResource(R.string.github_summary),
                onClick = { openUrl(context, "https://github.com/ctrlVnt/Real-YT-Music") }
            )

            SettingsClickItem(
                title = stringResource(R.string.about_title),
                summary = stringResource(R.string.settings_version, versionName),
                onClick = {}
            )
        }
    }
}

@Composable
fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = RedPrimary,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsSwitchItem(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = RedPrimary)
        )
    }
}

@Composable
fun SettingsClickItem(
    title: String,
    summary: String?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!summary.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

private fun openUrl(context: Context, url: String) {
    val browserIntent = Intent(Intent.ACTION_VIEW, url.toUri())
    context.startActivity(browserIntent)
}
