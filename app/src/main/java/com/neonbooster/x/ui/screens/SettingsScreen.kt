package com.neonbooster.x.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neonbooster.x.R
import com.neonbooster.x.core.*
import com.neonbooster.x.data.*
import com.neonbooster.x.domain.*
import com.neonbooster.x.ui.Routes
import com.neonbooster.x.ui.components.*
import com.neonbooster.x.ui.theme.*
import com.neonbooster.x.ui.vm.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(main: MainViewModel, settings: AppSettings, snackbar: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var denied by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            denied = false
            main.update { it.copy(notificationsEnabled = true) }
        } else {
            denied = true
        }
    }
    fun enableNotifications() {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else main.update { it.copy(notificationsEnabled = true) }
    }
    val systemOff = settings.notificationsEnabled && !NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    ToolPage(stringResource(R.string.settings_title), onBack) {
        GlassCard(Modifier.fillMaxWidth()) {
            SectionTitle(stringResource(R.string.set_theme))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeId.entries.forEach { t ->
                    NeonChip(themeName(t), settings.theme == t, { main.setTheme(t) })
                }
            }
            Spacer(Modifier.height(12.dp))
            SectionTitle(stringResource(R.string.set_language))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonChip(stringResource(R.string.lang_system), settings.language == AppLanguage.SYSTEM, { main.update { it.copy(language = AppLanguage.SYSTEM) } })
                NeonChip(stringResource(R.string.lang_id), settings.language == AppLanguage.ID, { main.update { it.copy(language = AppLanguage.ID) } })
                NeonChip(stringResource(R.string.lang_en), settings.language == AppLanguage.EN, { main.update { it.copy(language = AppLanguage.EN) } })
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            SectionTitle(stringResource(R.string.set_anim_section))
            SwitchRow(stringResource(R.string.set_reduce_anim), settings.reduceAnimations, { v -> main.update { it.copy(reduceAnimations = v) } }, subtitle = stringResource(R.string.set_reduce_anim_desc))
            SwitchRow(stringResource(R.string.set_saver), settings.batterySaverUi, { v -> main.update { it.copy(batterySaverUi = v) } }, subtitle = stringResource(R.string.set_saver_desc))
        }
        GlassCard(Modifier.fillMaxWidth()) {
            SectionTitle(stringResource(R.string.set_notif_section))
            SwitchRow(
                stringResource(R.string.set_notif_master), settings.notificationsEnabled,
                { v -> if (v) enableNotifications() else main.update { it.copy(notificationsEnabled = false) } },
                subtitle = stringResource(R.string.set_notif_master_desc)
            )
            if (denied || systemOff) {
                Text(stringResource(if (denied) R.string.notif_denied else R.string.notif_system_off), color = WarnAmber, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                NeonButton(stringResource(R.string.action_open_settings), {
                    if (!SystemIntents.openAppNotificationSettings(ctx)) scope.launch { snackbar.showSnackbar(ctx.getString(R.string.graphics_open_failed)) }
                }, filled = false)
            }
            SwitchRow(stringResource(R.string.set_notif_break), settings.breakReminders, { v -> main.update { it.copy(breakReminders = v) } }, enabled = settings.notificationsEnabled)
            SwitchRow(stringResource(R.string.set_notif_achievement), settings.achievementAlerts, { v -> main.update { it.copy(achievementAlerts = v) } })
            SwitchRow(stringResource(R.string.set_notif_health), settings.healthAlerts, { v -> main.update { it.copy(healthAlerts = v) } })
        }
        GlassCard(Modifier.fillMaxWidth(), accent = Color(0xFFFF5470)) {
            SectionTitle(stringResource(R.string.set_data_section))
            Text(stringResource(R.string.set_wipe_desc), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            NeonButton(stringResource(R.string.set_wipe), { confirmWipe = true }, Modifier.fillMaxWidth(), Icons.Rounded.Delete, accent = Color(0xFFFF5470), filled = false)
        }
        Spacer(Modifier.height(16.dp))
    }
    if (confirmWipe) {
        ConfirmDialog(
            stringResource(R.string.set_wipe_title), stringResource(R.string.set_wipe_body), stringResource(R.string.action_delete),
            onConfirm = {
                confirmWipe = false
                main.wipeAll { scope.launch { snackbar.showSnackbar(ctx.getString(R.string.set_wipe_done)) } }
            },
            onDismiss = { confirmWipe = false }
        )
    }
}
