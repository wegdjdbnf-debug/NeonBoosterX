package com.neonbooster.x.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neonbooster.x.R
import com.neonbooster.x.core.Formatters
import com.neonbooster.x.core.Status
import com.neonbooster.x.core.StatusRules
import com.neonbooster.x.core.valueOrNull
import com.neonbooster.x.data.DeviceSnapshot
import com.neonbooster.x.domain.ActiveSession
import com.neonbooster.x.domain.AppSettings
import com.neonbooster.x.domain.PlayerProgress
import com.neonbooster.x.domain.XpEngine
import com.neonbooster.x.ui.Routes
import com.neonbooster.x.ui.components.ArcGauge
import com.neonbooster.x.ui.components.GamerAvatar
import com.neonbooster.x.ui.components.GlassCard
import com.neonbooster.x.ui.components.GlowText
import com.neonbooster.x.ui.components.HologramLoader
import com.neonbooster.x.ui.components.NeonButton
import com.neonbooster.x.ui.components.NeonLogo
import com.neonbooster.x.ui.components.NeonProgressBar
import com.neonbooster.x.ui.components.RadarScan
import com.neonbooster.x.ui.components.SectionTitle
import com.neonbooster.x.ui.components.StatusChip
import com.neonbooster.x.ui.components.display
import com.neonbooster.x.ui.components.rememberUiFps
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.NeutralGray
import com.neonbooster.x.ui.theme.OkGreen
import com.neonbooster.x.ui.theme.TextMuted
import com.neonbooster.x.ui.theme.TextPrimary
import com.neonbooster.x.ui.theme.WarnAmber
import com.neonbooster.x.ui.theme.statusColor
import com.neonbooster.x.ui.vm.DeviceViewModel
import com.neonbooster.x.ui.vm.ScanState
import com.neonbooster.x.ui.vm.ScanStep
import com.neonbooster.x.ui.vm.ScanStepResult

@Composable
fun HomeScreen(
    vm: DeviceViewModel,
    settings: AppSettings,
    progress: PlayerProgress,
    activeSession: ActiveSession?,
    onNavigate: (String) -> Unit
) {
    val snap by vm.snapshot.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    val env = LocalNeon.current
    val s = snap
    val fps by rememberUiFps(settings.fancyAnimations, s?.display?.refreshHz?.valueOrNull())

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HomeHeader(settings, progress) { onNavigate(Routes.PROFILE) } }
        item { HeroCard(s, scan) { vm.startScan(env.animate) } }
        if (activeSession != null) {
            item {
                GlassCard(Modifier.fillMaxWidth(), onClick = { onNavigate(Routes.TOOLS) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, null, tint = OkGreen)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.home_active_session_fmt, activeSession.gameName),
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
        if (s == null) {
            item { HologramLoader(stringResource(R.string.loading_init), Modifier.fillMaxWidth().height(200.dp)) }
        } else {
            val temp = s.battery.tempC.valueOrNull()
            val hot = StatusRules.temperature(temp) == Status.WARNING ||
                StatusRules.thermal(s.thermal.valueOrNull()) == Status.WARNING
            val lowBattery = StatusRules.battery(s.battery.level.valueOrNull(), s.battery.isCharging) == Status.WARNING
            if (settings.healthAlerts && (hot || lowBattery)) {
                item {
                    GlassCard(Modifier.fillMaxWidth(), accent = WarnAmber) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, null, tint = WarnAmber)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                stringResource(if (hot) R.string.home_alert_hot else R.string.home_alert_battery),
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.home_device_status)) }
            item { RamStorageRow(s, onNavigate) }
            item { BatteryTempRow(s, onNavigate) }
            item {
                GlassCard(Modifier.fillMaxWidth(), onClick = { onNavigate(Routes.PERFORMANCE) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, null, tint = LocalNeon.current.palette.secondary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.stat_fps_ui), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(if (settings.fancyAnimations) R.string.perf_fps_note else R.string.perf_saver_note),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            fps.fps?.let { Formatters.decimal(it, 0) } ?: "—",
                            color = TextPrimary,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.stat_refresh) + ": " + s.display.refreshHz.display { Formatters.decimal(it, 0) + " Hz" },
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth(), accent = NeutralGray) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SportsEsports, null, tint = NeutralGray)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.home_game_perf_title),
                            Modifier.weight(1f),
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        StatusChip(Status.UNAVAILABLE)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.home_game_perf_body), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { SectionTitle(stringResource(R.string.home_quick_title)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton(stringResource(R.string.quick_scan), { vm.startScan(env.animate) }, Modifier.weight(1f), Icons.Rounded.Search)
                    NeonButton(stringResource(R.string.quick_library), { onNavigate(Routes.GAMES) }, Modifier.weight(1f), Icons.Rounded.SportsEsports, filled = false)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton(stringResource(R.string.quick_monitor), { onNavigate(Routes.PERFORMANCE) }, Modifier.weight(1f), Icons.Rounded.Speed, filled = false)
                    NeonButton(stringResource(R.string.quick_tools), { onNavigate(Routes.TOOLS) }, Modifier.weight(1f), Icons.Rounded.Build, filled = false)
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(settings: AppSettings, progress: PlayerProgress, onProfile: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NeonLogo(Modifier.size(46.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            GlowText(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp))
            Text(stringResource(R.string.home_subtitle), color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onProfile)) {
            GamerAvatar(settings.avatar, 46.dp, ringProgress = XpEngine.progressInLevel(progress.xp))
        }
    }
}

@Composable
private fun HeroCard(snap: DeviceSnapshot?, scan: ScanState, onScan: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(snap?.model ?: "—", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
        if (snap != null) {
            Text(
                stringResource(R.string.home_android_fmt, snap.androidRelease, snap.sdk),
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(14.dp))
        if (scan.running) {
            RadarScan(true, scan.done.map { it.status }, Modifier.fillMaxWidth(0.62f).align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(14.dp))
            NeonProgressBar(scan.done.size / ScanStep.entries.size.toFloat(), Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            val current = ScanStep.entries.getOrNull(scan.done.size)
            Text(
                stringResource(R.string.home_scanning) + (if (current != null) " " + stringResource(current.label) else ""),
                color = LocalNeon.current.palette.secondary,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            val finished = scan.finishedAt
            if (finished != null) {
                scan.done.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        pair.forEach { r -> ScanResultItem(r, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.home_scan_done_fmt, Formatters.clock(finished)),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(stringResource(R.string.home_scan_hint), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            NeonButton(
                stringResource(if (finished != null) R.string.home_scan_again else R.string.home_scan_device),
                onScan,
                Modifier.fillMaxWidth(),
                if (finished != null) Icons.Rounded.Refresh else Icons.Rounded.Search
            )
        }
    }
}

@Composable
private fun ScanResultItem(r: ScanStepResult, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor(r.status)))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(r.step.label), color = TextPrimary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

@Composable
private fun RamStorageRow(s: DeviceSnapshot, onNavigate: (String) -> Unit) {
    val ram = s.ram.valueOrNull()
    val st = s.storage.valueOrNull()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard(
            Modifier.weight(1f),
            stringResource(R.string.stat_ram),
            Icons.Rounded.Memory,
            ram?.let { it.usedPercent / 100f },
            ram?.let { Formatters.percent(it.usedPercent) } ?: "—",
            s.ram.display { stringResource(R.string.stat_ram_sub_fmt, Formatters.bytes(it.usedBytes), Formatters.bytes(it.totalBytes)) },
            StatusRules.ram(ram?.usedPercent)
        ) { onNavigate(Routes.PERFORMANCE) }
        StatCard(
            Modifier.weight(1f),
            stringResource(R.string.stat_storage),
            Icons.Rounded.Storage,
            st?.let { it.usedPercent / 100f },
            st?.let { Formatters.percent(it.usedPercent) } ?: "—",
            s.storage.display { stringResource(R.string.stat_storage_sub_fmt, Formatters.bytes(it.freeBytes), Formatters.bytes(it.totalBytes)) },
            StatusRules.storage(st?.freePercent)
        ) { onNavigate(Routes.STORAGE) }
    }
}

@Composable
private fun BatteryTempRow(s: DeviceSnapshot, onNavigate: (String) -> Unit) {
    val level = s.battery.level.valueOrNull()
    val temp = s.battery.tempC.valueOrNull()
    val thermal = s.thermal.valueOrNull()
    val tempStatus = when {
        temp == null && thermal == null -> Status.UNAVAILABLE
        StatusRules.temperature(temp) == Status.WARNING || StatusRules.thermal(thermal) == Status.WARNING -> Status.WARNING
        else -> Status.NORMAL
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard(
            Modifier.weight(1f),
            stringResource(R.string.stat_battery),
            Icons.Rounded.BatteryFull,
            level?.let { it / 100f },
            level?.let { "$it%" } ?: "—",
            chargeLabel(s.battery.charge),
            StatusRules.battery(level, s.battery.isCharging)
        ) { onNavigate(Routes.BATTERY) }
        StatCard(
            Modifier.weight(1f),
            stringResource(R.string.stat_temperature),
            Icons.Rounded.Thermostat,
            temp?.let { ((it - 20f) / 40f).coerceIn(0f, 1f) },
            temp?.let { Formatters.decimal(it) + "°" } ?: "—",
            stringResource(R.string.stat_thermal_sub_fmt, s.thermal.display { thermalLabel(it) }),
            tempStatus
        ) { onNavigate(Routes.BATTERY) }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    title: String,
    icon: ImageVector,
    progress: Float?,
    center: String,
    sub: String,
    status: Status,
    onClick: () -> Unit
) {
    val p = LocalNeon.current.palette
    val gaugeColor = when (status) {
        Status.NORMAL -> p.primary
        Status.WARNING -> WarnAmber
        Status.UNAVAILABLE -> NeutralGray
    }
    GlassCard(modifier, onClick = onClick, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = p.secondary)
            Spacer(Modifier.width(6.dp))
            Text(title, color = TextMuted, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        ArcGauge(progress, Modifier.fillMaxWidth(0.72f).align(Alignment.CenterHorizontally), gaugeColor) {
            Text(
                center,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            sub,
            Modifier.fillMaxWidth(),
            color = TextMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(8.dp))
        StatusChip(status, Modifier.align(Alignment.CenterHorizontally))
    }
}
