package com.speedrunmobile.feature.settings

import androidx.compose.ui.text.style.TextOverflow
import android.Manifest
import com.speedrunmobile.core.navigation.PrivacyPolicyRoute
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.speedrunmobile.core.designsystem.component.SectionHeader
import com.speedrunmobile.core.designsystem.component.SrCard
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.core.navigation.AppNavigator
import com.speedrunmobile.core.navigation.SettingsRoute
import com.speedrunmobile.core.ui.BackButton
import com.speedrunmobile.core.ui.message
import kotlinx.coroutines.launch
import com.speedrunmobile.core.ui.R as UiR

private const val API_AUTH_URL = "https://www.speedrun.com/api/auth"
private const val LICENSE_URL = "https://creativecommons.org/licenses/by-nc/4.0/"
private const val API_DOCS_URL = "https://github.com/speedruncomorg/api/tree/master/version1"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navigator: AppNavigator, viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasKey.collectAsStateWithLifecycle()
    val keyState by viewModel.keyState.collectAsStateWithLifecycle()
    val cacheCount by viewModel.cacheCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var keyInput by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }
    var confirmRevoke by remember { mutableStateOf(false) }
    // Never keep the plain key in UI state once it has been stored.
    androidx.compose.runtime.LaunchedEffect(hasKey) { if (hasKey) keyInput = "" }
    val deniedMsg = stringResource(R.string.set_permission_denied)
    val doneMsg = stringResource(R.string.set_cleared)

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
        if (!granted) scope.launch { snackbar.showSnackbar(deniedMsg) }
    }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.set_title), maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { BackButton(navigator::back) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            // ---- Appearance
            item { SectionHeader(stringResource(R.string.set_appearance)) }
            item {
                ChoiceRow(
                    stringResource(R.string.set_theme),
                    listOf(ThemeMode.DARK to R.string.set_theme_dark, ThemeMode.LIGHT to R.string.set_theme_light, ThemeMode.SYSTEM to R.string.set_theme_system),
                    prefs.themeMode, viewModel::setTheme,
                )
            }
            item {
                ChoiceRow(
                    stringResource(R.string.set_language),
                    listOf(AppLanguage.SYSTEM to R.string.set_lang_system, AppLanguage.ENGLISH to R.string.set_lang_en, AppLanguage.SPANISH to R.string.set_lang_es),
                    prefs.language, viewModel::setLanguage,
                )
            }

            // ---- Account / API key
            item { SectionHeader(stringResource(R.string.set_account)) }
            item {
                SrCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(stringResource(R.string.set_api_key_explain), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    if (hasKey) {
                        val linkedName = (keyState as? KeyState.Linked)?.userName ?: prefs.linkedUserName.orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = SpeedrunTheme.colors.verified)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.set_linked, linkedName), style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { confirmRevoke = true }) { Text(stringResource(R.string.set_revoke)) }
                    } else {
                        val formatOk = viewModel.isKeyFormatValid(keyInput)
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it.trim().take(250) },
                            label = { Text(stringResource(R.string.set_api_key)) },
                            placeholder = { Text(stringResource(R.string.set_api_key_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            isError = !formatOk,
                            supportingText = {
                                when {
                                    !formatOk -> Text(stringResource(R.string.set_key_format))
                                    keyState is KeyState.Failed -> Text((keyState as KeyState.Failed).error.message(), color = MaterialTheme.colorScheme.error)
                                }
                            },
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, stringResource(if (showKey) R.string.set_hide_key else R.string.set_show_key))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.saveKey(keyInput) },
                                enabled = keyInput.isNotBlank() && formatOk && keyState != KeyState.Validating,
                            ) { Text(stringResource(if (keyState == KeyState.Validating) R.string.set_validating else R.string.set_validate)) }
                            TextButton(onClick = { navigator.openExternal(API_AUTH_URL) }) { Text(stringResource(R.string.set_get_key)) }
                        }
                    }
                }
            }

            // ---- Notifications
            item { SectionHeader(stringResource(R.string.set_notifications)) }
            item {
                SwitchRow(stringResource(R.string.set_notifications_enable), stringResource(R.string.set_notifications_desc), prefs.notificationsEnabled) { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= 33) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else viewModel.setNotifications(enabled)
                }
            }
            if (prefs.notificationsEnabled) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(stringResource(R.string.set_interval), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(1, 3, 6, 12, 24)) { h ->
                                FilterChip(selected = prefs.checkIntervalHours == h, onClick = { viewModel.setInterval(h) }, label = { Text(stringResource(R.string.set_hours, h)) })
                            }
                        }
                    }
                }
                item { SwitchRow(stringResource(R.string.set_wifi_only), null, prefs.wifiOnlySync, viewModel::setWifiOnly) }
            }

            // ---- Timer
            item { SectionHeader(stringResource(R.string.set_timer)) }
            item { SwitchRow(stringResource(R.string.set_timer_ms), null, prefs.timerShowMillis, viewModel::setTimerMillis) }
            item { SwitchRow(stringResource(R.string.set_timer_screen), null, prefs.timerKeepScreenOn, viewModel::setKeepScreenOn) }
            item { SwitchRow(stringResource(R.string.set_timer_haptics), null, prefs.timerHaptics, viewModel::setHaptics) }
            item { SwitchRow(stringResource(R.string.set_timer_keys), stringResource(R.string.set_timer_keys_desc), prefs.timerHardwareKeys, viewModel::setHardwareKeys) }

            // ---- Videos
            item { SectionHeader(stringResource(R.string.set_videos)) }
            item { SwitchRow(stringResource(R.string.set_in_app_video), stringResource(R.string.set_in_app_video_desc), prefs.inAppVideo, viewModel::setInAppVideo) }

            // ---- Data
            item { SectionHeader(stringResource(R.string.set_data)) }
            item {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.set_cache, cacheCount), Modifier.weight(1f))
                    TextButton(onClick = { viewModel.clearCache(); scope.launch { snackbar.showSnackbar(doneMsg) } }) { Text(stringResource(R.string.set_clear_cache)) }
                }
            }
            item {
                TextButton(onClick = { viewModel.clearHistory(); scope.launch { snackbar.showSnackbar(doneMsg) } }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.set_clear_history))
                }
            }

            // ---- About
            item { SectionHeader(stringResource(R.string.set_about)) }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.set_version, version), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = viewModel::replayIntroduction) { Text(stringResource(R.string.set_show_intro)) }
                    Text(stringResource(R.string.set_attribution), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.set_no_ai), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { navigator.navigate(PrivacyPolicyRoute) }) { Text(stringResource(R.string.set_privacy_policy)) }
                    TextButton(onClick = { navigator.openExternal(LICENSE_URL) }) { Text(stringResource(R.string.set_license_link)) }
                    TextButton(onClick = { navigator.openExternal(API_DOCS_URL) }) { Text(stringResource(R.string.set_api_docs)) }
                }
            }
        }
    }

    if (confirmRevoke) {
        AlertDialog(
            onDismissRequest = { confirmRevoke = false },
            title = { Text(stringResource(R.string.set_revoke_title)) },
            text = { Text(stringResource(R.string.set_revoke_msg)) },
            confirmButton = { TextButton(onClick = { viewModel.revokeKey(); confirmRevoke = false }) { Text(stringResource(UiR.string.ui_delete)) } },
            dismissButton = { TextButton(onClick = { confirmRevoke = false }) { Text(stringResource(UiR.string.ui_cancel)) } },
        )
    }
}

@Composable
private fun <T> ChoiceRow(title: String, options: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        // FlowRow: with long translations or large fonts the chips wrap instead of being squashed.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, label) -> FilterChip(selected = value == selected, onClick = { onSelect(value) }, label = { Text(stringResource(label)) }) }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

fun NavGraphBuilder.settingsGraph(navigator: AppNavigator) {
    composable<SettingsRoute> { SettingsScreen(navigator) }
    composable<PrivacyPolicyRoute> { PrivacyPolicyScreen(navigator) }
}
