package com.neonbooster.x.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neonbooster.x.R
import com.neonbooster.x.core.*
import com.neonbooster.x.data.*
import com.neonbooster.x.domain.*
import com.neonbooster.x.ui.Routes
import com.neonbooster.x.ui.components.*
import com.neonbooster.x.ui.theme.*
import com.neonbooster.x.ui.vm.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Tile(val icon: ImageVector, val title: Int, val sub: Int, val route: String)

@Composable
fun ToolsScreen(
    vm: ToolsViewModel,
    device: DeviceViewModel,
    settings: AppSettings,
    snackbar: SnackbarHostState,
    onNavigate: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snap by device.snapshot.collectAsStateWithLifecycle()
    val p = LocalNeon.current.palette
    fun say(t: String) {
        scope.launch { snackbar.showSnackbar(t) }
    }
    val tiles = listOf(
        Tile(Icons.Rounded.PlayArrow, R.string.tool_launcher, R.string.tool_launcher_sub, Routes.LAUNCHER),
        Tile(Icons.Rounded.BatteryFull, R.string.tool_battery, R.string.tool_battery_sub, Routes.BATTERY),
        Tile(Icons.Rounded.Wifi, R.string.tool_network, R.string.tool_network_sub, Routes.NETWORK),
        Tile(Icons.Rounded.Storage, R.string.tool_storage, R.string.tool_storage_sub, Routes.STORAGE),
        Tile(Icons.Rounded.Tune, R.string.tool_graphics, R.string.tool_graphics_sub, Routes.GRAPHICS),
        Tile(Icons.Rounded.Timer, R.string.tool_sessions, R.string.tool_sessions_sub, Routes.SESSIONS),
        Tile(Icons.Rounded.Palette, R.string.tool_settings, R.string.tool_settings_sub, Routes.SETTINGS)
    )
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text(stringResource(R.string.tools_title), color = TextPrimary, style = MaterialTheme.typography.headlineSmall) }
        item { SessionCard(vm, settings) { say(it) } }
        item {
            val dnd = snap?.dnd?.valueOrNull()
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DoNotDisturbOn, null, tint = p.secondary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.dnd_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(
                                when (dnd) {
                                    true -> R.string.dnd_on
                                    false -> R.string.dnd_off
                                    null -> R.string.dnd_unknown
                                }
                            ),
                            color = TextMuted, style = MaterialTheme.typography.bodySmall
                        )
                    }
                    NeonButton(stringResource(R.string.dnd_open), { if (!SystemIntents.openDnd(ctx)) say(ctx.getString(R.string.graphics_open_failed)) }, filled = false)
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.dnd_note), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        items(tiles.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { t ->
                    GlassCard(Modifier.weight(1f), onClick = { onNavigate(t.route) }, padding = PaddingValues(14.dp)) {
                        Icon(t.icon, null, Modifier.size(26.dp), tint = p.secondary)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(t.title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(t.sub), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth(), accent = WarnAmber) {
                Text(stringResource(R.string.tools_limits_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.tools_limits_body), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SessionCard(vm: ToolsViewModel, settings: AppSettings, say: (String) -> Unit) {
    val active by vm.activeSession.collectAsStateWithLifecycle()
    val games by vm.games.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val a = active
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer, null, tint = LocalNeon.current.palette.secondary)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.session_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        if (a != null) {
            val now by produceState(System.currentTimeMillis()) {
                while (true) {
                    value = System.currentTimeMillis()
                    delay(1000)
                }
            }
            val elapsed = (now - a.startMillis).coerceAtLeast(0L)
            val due = a.breakMinutes > 0 && elapsed >= a.breakMinutes * 60_000L
            Text(Formatters.duration(elapsed), color = Color.White, style = MaterialTheme.typography.displayMedium.copy(fontFamily = FontFamily.Monospace))
            Text(stringResource(R.string.session_playing_fmt, a.gameName), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            if (due) {
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.session_break_due_fmt, (elapsed / 60_000L).toInt()), color = WarnAmber, style = MaterialTheme.typography.bodyMedium)
            }
            if (a.breakMinutes > 0 && !(settings.notificationsEnabled && settings.breakReminders)) {
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.session_notif_hint), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (due) {
                    NeonButton(stringResource(R.string.session_took_break), { vm.tookBreak(); say(ctx.getString(R.string.session_took_break)) }, Modifier.weight(1f), filled = false)
                }
                NeonButton(
                    stringResource(R.string.session_stop),
                    { vm.stopSession { s -> if (s != null) say(ctx.getString(R.string.session_saved_fmt, Formatters.duration(s.durationMs))) } },
                    Modifier.weight(1f), Icons.Rounded.Stop
                )
            }
        } else {
            var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
            var custom by rememberSaveable { mutableStateOf("") }
            var breakMin by rememberSaveable { mutableIntStateOf(45) }
            Text(stringResource(R.string.session_idle_hint), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                games.forEach { g -> NeonChip(g.name, selectedId == g.id, { selectedId = g.id }) }
                NeonChip(stringResource(R.string.session_other), selectedId == null, { selectedId = null })
            }
            if (selectedId == null) {
                Spacer(Modifier.height(8.dp))
                NeonTextField(custom, { custom = it }, stringResource(R.string.session_name_hint))
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.session_break_label), color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 30, 45, 60, 90).forEach { m ->
                    NeonChip(
                        if (m == 0) stringResource(R.string.profile_break_off) else stringResource(R.string.profile_break_fmt, m),
                        breakMin == m, { breakMin = m }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            NeonButton(
                stringResource(R.string.session_start),
                {
                    val g = games.firstOrNull { it.id == selectedId }
                    vm.startSession(g?.name ?: custom.trim(), g?.id, breakMin)
                },
                Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow,
                enabled = selectedId != null || custom.isNotBlank()
            )
        }
    }
}

// ------------------------------------------------------------------ Sub-layar alat
@Composable
fun ToolPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun BatteryScreen(device: DeviceViewModel, onBack: () -> Unit) {
    val snap by device.snapshot.collectAsStateWithLifecycle()
    ToolPage(stringResource(R.string.battery_title), onBack) {
        val s = snap
        if (s == null) {
            HologramLoader(stringResource(R.string.loading_init), Modifier.fillMaxWidth().height(200.dp))
        } else {
            val b = s.battery
            val level = b.level.valueOrNull()
            GlassCard(Modifier.fillMaxWidth()) {
                ArcGauge(level?.let { it / 100f }, Modifier.fillMaxWidth(0.5f).align(Alignment.CenterHorizontally), OkGreen) {
                    Text(level?.let { "$it%" } ?: "—", color = Color.White, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace))
                }
                Spacer(Modifier.height(8.dp))
                StatusChip(StatusRules.battery(level, b.isCharging), Modifier.align(Alignment.CenterHorizontally))
            }
            GlassCard(Modifier.fillMaxWidth()) {
                InfoRow(stringResource(R.string.battery_status), chargeLabel(b.charge))
                InfoRow(stringResource(R.string.battery_source), plugLabel(b.plug))
                InfoRow(stringResource(R.string.battery_health), healthLabel(b.health))
                InfoRow(stringResource(R.string.battery_temp), b.tempC.display { Formatters.decimal(it) + " °C" })
                InfoRow(stringResource(R.string.battery_voltage), b.voltageMv.display { "$it mV" })
                InfoRow(stringResource(R.string.battery_tech), b.technology ?: stringResource(R.string.unsupported_device))
                InfoRow(stringResource(R.string.battery_cycles), b.cycles.display { "$it" })
                InfoRow(stringResource(R.string.stat_thermal), s.thermal.display { thermalLabel(it) })
            }
            Text(stringResource(R.string.battery_note), color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun NetworkScreen(device: DeviceViewModel, onBack: () -> Unit) {
    val snap by device.snapshot.collectAsStateWithLifecycle()
    ToolPage(stringResource(R.string.net_title), onBack) {
        val n = snap?.network
        if (n == null) {
            HologramLoader(stringResource(R.string.loading_init), Modifier.fillMaxWidth().height(200.dp))
        } else {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, null, tint = if (n.connected) OkGreen else WarnAmber)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(if (n.connected) R.string.net_connected else R.string.net_disconnected),
                        Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.titleMedium
                    )
                    StatusChip(if (n.connected && n.validated) Status.NORMAL else Status.WARNING)
                }
                InfoRow(stringResource(R.string.net_type), transportLabel(n.transport))
                InfoRow(stringResource(R.string.net_validated), yesNo(n.validated))
                InfoRow(stringResource(R.string.net_metered), yesNo(n.metered))
                InfoRow(stringResource(R.string.net_down), n.downKbps.display { Formatters.decimal(it / 1000f) + " Mbps" })
                InfoRow(stringResource(R.string.net_up), n.upKbps.display { Formatters.decimal(it / 1000f) + " Mbps" })
                InfoRow(stringResource(R.string.net_signal), n.signalDbm.display { "$it dBm" })
            }
            Text(stringResource(R.string.net_note), color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun StorageScreen(device: DeviceViewModel, vm: ToolsViewModel, snackbar: SnackbarHostState, onBack: () -> Unit) {
    val snap by device.snapshot.collectAsStateWithLifecycle()
    val cleaner by vm.cleaner.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.refreshCleaner() }
    ToolPage(stringResource(R.string.storage_title), onBack) {
        val st = snap?.storage?.valueOrNull()
        GlassCard(Modifier.fillMaxWidth()) {
            ArcGauge(st?.let { it.usedPercent / 100f }, Modifier.fillMaxWidth(0.5f).align(Alignment.CenterHorizontally), LocalNeon.current.palette.tertiary) {
                Text(st?.let { Formatters.percent(it.usedPercent) } ?: "—", color = Color.White, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace))
            }
            Spacer(Modifier.height(8.dp))
            StatusChip(StatusRules.storage(st?.freePercent), Modifier.align(Alignment.CenterHorizontally))
            InfoRow(stringResource(R.string.storage_total), snap?.storage?.display { Formatters.bytes(it.totalBytes) } ?: "—")
            InfoRow(stringResource(R.string.storage_used), snap?.storage?.display { Formatters.bytes(it.usedBytes) } ?: "—")
            InfoRow(stringResource(R.string.storage_free), snap?.storage?.display { Formatters.bytes(it.freeBytes) } ?: "—")
        }
        GlassCard(Modifier.fillMaxWidth()) {
            InfoRow(stringResource(R.string.storage_app_data), Formatters.bytes(cleaner.appDataBytes))
            InfoRow(stringResource(R.string.storage_cache), Formatters.bytes(cleaner.cacheBytes))
            Spacer(Modifier.height(8.dp))
            NeonButton(stringResource(R.string.storage_clean), { confirm = true }, Modifier.fillMaxWidth(), Icons.Rounded.Delete, enabled = !cleaner.busy)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.storage_note), color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (confirm) {
        ConfirmDialog(
            stringResource(R.string.storage_clean_title),
            stringResource(R.string.storage_clean_body),
            stringResource(R.string.storage_clean),
            onConfirm = {
                confirm = false
                vm.clean()
                scope.launch {
                    val msg = if (cleaner.cacheBytes == 0L) ctx.getString(R.string.storage_clean_nothing)
                    else ctx.getString(R.string.storage_cleaned_fmt, Formatters.bytes(cleaner.cacheBytes))
                    snackbar.showSnackbar(msg)
                }
            },
            onDismiss = { confirm = false }
        )
    }
}

@Composable
fun GraphicsGuideScreen(snackbar: SnackbarHostState, onBack: () -> Unit) {
    val titles = stringArrayResource(R.array.graphics_tip_titles)
    val bodies = stringArrayResource(R.array.graphics_tip_bodies)
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableIntStateOf(-1) }
    ToolPage(stringResource(R.string.graphics_title), onBack) {
        Text(stringResource(R.string.graphics_intro), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        titles.forEachIndexed { i, title ->
            GlassCard(Modifier.fillMaxWidth().animateContentSize(), onClick = { open = if (open == i) -1 else i }) {
                Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                if (open == i) {
                    Spacer(Modifier.height(6.dp))
                    Text(bodies[i], color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonButton(stringResource(R.string.graphics_open_display), {
                if (!SystemIntents.openDisplay(ctx)) scope.launch { snackbar.showSnackbar(ctx.getString(R.string.graphics_open_failed)) }
            }, Modifier.weight(1f), filled = false)
            NeonButton(stringResource(R.string.graphics_open_saver), {
                if (!SystemIntents.openBatterySaver(ctx)) scope.launch { snackbar.showSnackbar(ctx.getString(R.string.graphics_open_failed)) }
            }, Modifier.weight(1f), filled = false)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SessionsScreen(vm: ToolsViewModel, onBack: () -> Unit) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    ToolPage(stringResource(R.string.sessions_title), onBack) {
        if (sessions.isEmpty()) {
            EmptyState(Icons.Rounded.Timer, stringResource(R.string.sessions_empty_title), stringResource(R.string.sessions_empty_body))
        } else {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.sessions_total_fmt, sessions.size, Formatters.duration(sessions.sumOf { it.durationMs })),
                    color = TextPrimary, style = MaterialTheme.typography.titleMedium
                )
                Text(stringResource(R.string.sessions_manual_note), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            sessions.forEach { s ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.gameName, color = TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(Formatters.dateTime(s.startMillis), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(Formatters.duration(s.durationMs), color = LocalNeon.current.palette.secondary, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace))
                    }
                }
            }
            NeonButton(stringResource(R.string.sessions_clear), { confirm = true }, Modifier.fillMaxWidth(), Icons.Rounded.Delete, filled = false)
            Spacer(Modifier.height(16.dp))
        }
    }
    if (confirm) {
        ConfirmDialog(
            stringResource(R.string.sessions_clear_title), stringResource(R.string.sessions_clear_body), stringResource(R.string.action_delete),
            onConfirm = { vm.clearSessions(); confirm = false }, onDismiss = { confirm = false }
        )
    }
}

@Composable
fun LauncherScreen(games: GamesViewModel, snackbar: SnackbarHostState, onBack: () -> Unit) {
    val ui by games.ui.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { games.refreshInstalled() }
    ToolPage(stringResource(R.string.launcher_title), onBack) {
        Text(stringResource(R.string.launcher_body), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        if (ui.all.isEmpty()) {
            EmptyState(Icons.Rounded.SportsEsports, stringResource(R.string.launcher_empty_title), stringResource(R.string.launcher_empty_body))
        }
        ui.all.forEach { g ->
            val installed = g.id in ui.installedIds
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PackageIcon(g.packageName, g.name, 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(g.name, Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    NeonButton(
                        stringResource(if (installed) R.string.game_open else R.string.game_not_installed_btn),
                        {
                            games.open(g) { r, started ->
                                val msg = when (r) {
                                    OpenResult.NOT_INSTALLED -> ctx.getString(R.string.game_status_missing)
                                    OpenResult.FAILED -> ctx.getString(R.string.open_failed)
                                    OpenResult.OPENED -> if (started) ctx.getString(R.string.open_session_started_fmt, g.name) else null
                                }
                                if (msg != null) scope.launch { snackbar.showSnackbar(msg) }
                            }
                        },
                        icon = Icons.Rounded.PlayArrow, enabled = installed
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
