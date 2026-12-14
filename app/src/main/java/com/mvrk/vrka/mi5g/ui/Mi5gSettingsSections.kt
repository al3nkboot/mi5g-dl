package com.mvrk.vrka.mi5g.ui

import com.mvrk.vrka.R
import androidx.compose.ui.res.stringResource
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mvrk.vrka.AppSettings
import com.mvrk.vrka.SettingsRepository
import com.mvrk.vrka.VrkaChip
import com.mvrk.vrka.VrkaDivider
import com.mvrk.vrka.VrkaMonoFamily
import com.mvrk.vrka.VrkaOutlinedButton
import com.mvrk.vrka.VrkaSectionContainer
import com.mvrk.vrka.VrkaSettingRow
import com.mvrk.vrka.VrkaTextButton
import com.mvrk.vrka.VrkaTokens
import com.mvrk.vrka.mi5g.sync.SyncConfig
import com.mvrk.vrka.mi5g.sync.SyncManager
import com.mvrk.vrka.mi5g.update.Mi5gUpdateManager
import com.mvrk.vrka.mi5g.update.UpdateDownload
import com.mvrk.vrka.mi5g.update.UpdateRules
import com.mvrk.vrka.mi5g.update.UpdateUiState
import kotlinx.coroutines.launch

@Composable
private fun Mi5gSwitch(checked: Boolean, onChange: (Boolean) -> Unit) = Switch(
    checked = checked,
    onCheckedChange = onChange,
    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VrkaTokens.Accent),
)

@Composable
private fun Small(text: String, color: Color = VrkaTokens.TextSecondary, mono: Boolean = false, modifier: Modifier = Modifier) = Text(
    text,
    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontFamily = if (mono) VrkaMonoFamily else MaterialTheme.typography.bodySmall.fontFamily),
    color = color,
    modifier = modifier,
)

@Composable
private fun ago(t: Long): String = if (t <= 0) stringResource(R.string.mi5g_never) else DateUtils.getRelativeTimeSpanString(t).toString()

// ------------------------------------------------------------------------------------------ share

@Composable
fun ShareSettingsSection(settings: AppSettings, repository: SettingsRepository) {
    val scope = rememberCoroutineScope()
    VrkaSectionContainer(shape = RoundedCornerShape(16.dp)) {
        VrkaSettingRow(
            title = stringResource(R.string.mi5g_skip_share_sheet),
            subtitle = stringResource(R.string.mi5g_skip_share_sheet_desc),
        ) { Mi5gSwitch(settings.shareSkipSheet) { scope.launch { repository.setShareSkipSheet(it) } } }
        VrkaDivider()
        VrkaSettingRow(
            title = stringResource(R.string.mi5g_precise_trim_default),
            subtitle = stringResource(R.string.mi5g_precise_trim_default_desc),
        ) { Mi5gSwitch(settings.trimPreciseDefault) { scope.launch { repository.setTrimPreciseDefault(it) } } }
    }
}

// ------------------------------------------------------------------------------------------ updates

@Composable
fun UpdateSection(settings: AppSettings, repository: SettingsRepository) {
    val context = LocalContext.current
    val manager = remember { Mi5gUpdateManager.get(context) }
    val state by manager.state.collectAsState()
    val scope = rememberCoroutineScope()
    var installMessage by remember { mutableStateOf<String?>(null) }
    UpdateSectionContent(
        state = state,
        dailyCheck = settings.updateDailyCheck,
        installMessage = installMessage,
        onCheck = manager::checkNow,
        onDownload = manager::startDownload,
        onCancel = manager::cancelDownload,
        onInstall = { file -> installMessage = manager.install(file) },
        onSaveToken = manager::saveToken,
        onClearToken = manager::clearToken,
        onDailyCheck = { enabled ->
            scope.launch { repository.setUpdateDailyCheck(enabled) }
            manager.setDailyCheck(enabled)
        },
    )
}

@Composable
fun UpdateSectionContent(
    state: UpdateUiState,
    dailyCheck: Boolean,
    installMessage: String?,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: (java.io.File) -> Unit,
    onSaveToken: (String) -> Unit,
    onClearToken: () -> Unit,
    onDailyCheck: (Boolean) -> Unit,
    initialShowHelp: Boolean = false,
    initialShowAdvanced: Boolean = false,
) {
    var showTokenDialog by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(initialShowHelp) }
    var showAdvanced by remember { mutableStateOf(initialShowAdvanced || state.hasToken) }
    VrkaSectionContainer(shape = RoundedCornerShape(16.dp)) {
        VrkaSettingRow(
            title = stringResource(R.string.mi5g_check_updates),
            subtitle = stringResource(R.string.mi5g_update_source, UpdateRules.REPO, state.installedVersionName.ifBlank { "?" }, state.installedVersionCode, ago(state.lastCheckAt)),
            isSubtitleMono = true,
        ) {
            VrkaOutlinedButton(
                text = if (state.checking) stringResource(R.string.mi5g_checking) else stringResource(R.string.mi5g_check),
                onClick = onCheck,
                enabled = !state.checking && state.rateLimitedUntil <= System.currentTimeMillis(),
                height = 32.dp,
            )
        }
        state.message?.let {
            Small(it, color = if (state.isError) VrkaTokens.Error else VrkaTokens.AccentLight, modifier = Modifier.padding(bottom = 8.dp))
        }
        val release = state.release
        if (state.updateAvailable && release != null) {
            Column(Modifier.padding(bottom = 10.dp)) {
                Text(
                    "${release.name} · ${UpdateRules.formatSize(release.apk.size)}" + (state.remoteVersionCode?.let { " · code $it" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = VrkaTokens.TextPrimary,
                )
                if (release.notes.isNotBlank()) {
                    Small(release.notes.take(1500), color = VrkaTokens.TextSecondary, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(8.dp))
                when (val d = state.download) {
                    UpdateDownload.Idle -> VrkaOutlinedButton(text = stringResource(R.string.mi5g_download_install), onClick = onDownload, height = 34.dp, borderColor = VrkaTokens.Accent)
                    is UpdateDownload.Running -> {
                        val p = if (d.total > 0) d.downloaded.toFloat() / d.total else 0f
                        LinearProgressIndicator(progress = { p }, color = VrkaTokens.Accent, trackColor = VrkaTokens.SurfaceInset, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Small("${UpdateRules.formatSize(d.downloaded)} / ${UpdateRules.formatSize(d.total)}", mono = true)
                            VrkaTextButton(text = stringResource(R.string.mi5g_cancel), onClick = onCancel)
                        }
                    }
                    is UpdateDownload.Ready -> {
                        Small(stringResource(R.string.mi5g_downloaded_verified), color = VrkaTokens.AccentLight)
                        Spacer(Modifier.height(6.dp))
                        VrkaOutlinedButton(text = stringResource(R.string.mi5g_install), onClick = { onInstall(d.file) }, height = 34.dp, borderColor = VrkaTokens.Accent)
                    }
                    is UpdateDownload.Failed -> {
                        Small(d.message, color = VrkaTokens.Error)
                        Spacer(Modifier.height(6.dp))
                        VrkaOutlinedButton(text = stringResource(R.string.mi5g_retry_download), onClick = onDownload, height = 34.dp)
                    }
                }
                installMessage?.let { Small(it, color = VrkaTokens.AccentLight, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
        VrkaDivider()
        VrkaSettingRow(
            title = stringResource(R.string.mi5g_daily_check),
            subtitle = stringResource(R.string.mi5g_daily_check_desc),
        ) { Mi5gSwitch(dailyCheck, onDailyCheck) }
        VrkaDivider()
        VrkaTextButton(
            text = stringResource(R.string.mi5g_advanced_token) + if (showAdvanced) " ▲" else " ▼",
            onClick = { showAdvanced = !showAdvanced },
            color = VrkaTokens.TextSecondary,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        if (showAdvanced) {
            Small(stringResource(R.string.mi5g_token_why, UpdateRules.REPO, UpdateRules.UNAUTHENTICATED_LIMIT_PER_HOUR), modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            VrkaSettingRow(
                title = stringResource(R.string.mi5g_github_token),
                subtitle = if (state.hasToken) stringResource(R.string.mi5g_token_saved, state.tokenHint ?: "…")
                else stringResource(R.string.mi5g_token_not_set),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (state.hasToken) VrkaTextButton(text = stringResource(R.string.mi5g_remove), onClick = onClearToken)
                    VrkaOutlinedButton(text = if (state.hasToken) stringResource(R.string.mi5g_replace) else stringResource(R.string.mi5g_add_token), onClick = { showTokenDialog = true }, height = 32.dp)
                }
            }
            VrkaTextButton(
                text = (if (showHelp) stringResource(R.string.mi5g_token_how_hide) else stringResource(R.string.mi5g_token_how)) + if (showHelp) " ▲" else " ▼",
                onClick = { showHelp = !showHelp },
                color = VrkaTokens.AccentLight,
            )
            if (showHelp) {
                Small(stringResource(R.string.mi5g_token_help), modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
            }
        }
    }
    if (showTokenDialog) {
        var token by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text(stringResource(R.string.mi5g_github_token)) },
            text = {
                Column {
                    Small(stringResource(R.string.mi5g_token_dialog_desc, UpdateRules.REPO))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it.trim() },
                        label = { Text("github_pat_…") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                }
            },
            confirmButton = {
                VrkaTextButton(text = stringResource(R.string.mi5g_save), enabled = token.length >= 20, color = VrkaTokens.Accent, onClick = {
                    onSaveToken(token); showTokenDialog = false
                })
            },
            dismissButton = { VrkaTextButton(text = stringResource(R.string.mi5g_cancel), onClick = { showTokenDialog = false }) },
        )
    }
}



// ------------------------------------------------------------------------------------------ sync

@Composable
fun SyncSection() {
    val context = LocalContext.current
    val manager = remember { SyncManager.get(context) }
    val config by manager.config.collectAsState()
    val running by manager.running.collectAsState()
    val scope = rememberCoroutineScope()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) { manager.setFile(uri); scope.launch { manager.syncNow("first") } }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { manager.setFile(uri); scope.launch { manager.syncNow("first") } }
    }
    SyncSectionContent(
        config = config,
        running = running,
        onCreate = { create.launch("mi5g-dl-sync.json") },
        onPick = { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) },
        onSyncNow = { scope.launch { manager.syncNow("manual") } },
        onAutoOnOpen = manager::setAutoOnOpen,
        onInterval = manager::setIntervalHours,
        onDisconnect = manager::disconnect,
    )
}

@Composable
fun SyncSectionContent(
    config: SyncConfig,
    running: Boolean,
    onCreate: () -> Unit,
    onPick: () -> Unit,
    onSyncNow: () -> Unit,
    onAutoOnOpen: (Boolean) -> Unit,
    onInterval: (Int) -> Unit,
    onDisconnect: () -> Unit,
) {
    VrkaSectionContainer(shape = RoundedCornerShape(16.dp)) {
        Small(
            stringResource(R.string.mi5g_sync_desc),
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )
        if (config.fileUri == null) {
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VrkaOutlinedButton(text = stringResource(R.string.mi5g_sync_create_drive), onClick = onCreate, height = 34.dp, borderColor = VrkaTokens.Accent)
                VrkaOutlinedButton(text = stringResource(R.string.mi5g_sync_pick_file), onClick = onPick, height = 34.dp)
            }
            Small(stringResource(R.string.mi5g_sync_tip), color = VrkaTokens.TextTertiary, modifier = Modifier.padding(bottom = 8.dp))
        } else {
            VrkaSettingRow(
                title = config.fileLabel ?: stringResource(R.string.mi5g_sync_file),
                subtitle = stringResource(R.string.mi5g_sync_file_info, config.fileId ?: stringResource(R.string.mi5g_sync_assigned_first), config.deviceName) +
                    (if (config.otherDevices.isNotEmpty()) stringResource(R.string.mi5g_sync_also, config.otherDevices.joinToString()) else ""),
                isSubtitleMono = true,
            ) {
                VrkaOutlinedButton(text = if (running) stringResource(R.string.mi5g_syncing) else stringResource(R.string.mi5g_sync_now), onClick = onSyncNow, enabled = !running, height = 32.dp)
            }
            Small(
                stringResource(R.string.mi5g_last_sync, ago(config.lastSyncAt)) + (config.lastMessage?.let { " · $it" } ?: ""),
                color = if (config.lastOk) VrkaTokens.TextSecondary else VrkaTokens.Error,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            VrkaDivider()
            VrkaSettingRow(title = stringResource(R.string.mi5g_sync_on_open), subtitle = null) { Mi5gSwitch(config.autoOnOpen, onAutoOnOpen) }
            Text(stringResource(R.string.mi5g_background_sync), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = VrkaTokens.TextPrimary)
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to stringResource(R.string.mi5g_off), 6 to "6 h", 12 to "12 h", 24 to "24 h").forEach { (h, label) ->
                    VrkaChip(selected = config.intervalHours == h, onClick = { onInterval(h) }, label = label)
                }
            }
            VrkaDivider()
            Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VrkaTextButton(text = stringResource(R.string.mi5g_change_file), onClick = onPick)
                VrkaTextButton(text = stringResource(R.string.mi5g_disconnect), onClick = onDisconnect, color = VrkaTokens.Error)
            }
        }
    }
}

// ------------------------------------------------------------------------------------------ YouTube account

@Composable
fun YouTubeAccountSection() {
    val context = LocalContext.current
    val manager = remember { com.mvrk.vrka.mi5g.youtube.YouTubeAccountManager.get(context) }
    val state by manager.state.collectAsState()
    val scope = rememberCoroutineScope()
    val signIn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { manager.refresh() }
    YouTubeAccountSectionContent(
        state = state,
        onSignIn = { signIn.launch(android.content.Intent(context, com.mvrk.vrka.mi5g.youtube.YouTubeSignInActivity::class.java)) },
        onSignOut = { scope.launch { manager.signOut() } },
    )
}

@Composable
fun YouTubeAccountSectionContent(
    state: com.mvrk.vrka.mi5g.youtube.YouTubeAccountState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    VrkaSectionContainer(shape = RoundedCornerShape(16.dp)) {
        VrkaSettingRow(
            title = if (state.signedIn) stringResource(R.string.mi5g_youtube_signed_in) else stringResource(R.string.mi5g_youtube_not_signed_in),
            subtitle = if (state.signedIn) stringResource(R.string.mi5g_youtube_cookies_saved, state.cookieCount, ago(state.savedAt))
            else stringResource(R.string.mi5g_youtube_optional),
        ) {
            if (state.signedIn) VrkaTextButton(text = stringResource(R.string.mi5g_sign_out), onClick = onSignOut, color = VrkaTokens.Error)
            else VrkaOutlinedButton(text = stringResource(R.string.mi5g_sign_in), onClick = onSignIn, height = 32.dp, borderColor = VrkaTokens.Accent)
        }
        state.message?.let { Small(it, color = if (state.isError) VrkaTokens.Error else VrkaTokens.AccentLight, modifier = Modifier.padding(bottom = 6.dp)) }
        if (state.signedIn) {
            VrkaTextButton(text = stringResource(R.string.mi5g_sign_in_again), onClick = onSignIn, color = VrkaTokens.AccentLight)
        }
        Small(stringResource(R.string.mi5g_youtube_help), color = VrkaTokens.TextTertiary, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
    }
}

