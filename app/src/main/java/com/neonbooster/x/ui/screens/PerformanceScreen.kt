package com.neonbooster.x.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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

@Composable
fun PerformanceScreen(vm: PerformanceViewModel, settings: AppSettings) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val snap = ui.latest
    val refresh = snap?.display?.refreshHz?.valueOrNull()
    val fps by rememberUiFps(!settings.batterySaverUi, refresh)
    LaunchedEffect(fps.fps) { vm.reportFps(fps.fps) }
    val samples = if (mode == 0) ui.samples else history
    val startLabel = samples.firstOrNull()?.let { Formatters.clock(it.t) } ?: ""
    val endLabel = samples.lastOrNull()?.let { Formatters.clock(it.t) } ?: ""
    val p = LocalNeon.current.palette

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.perf_title), color = TextPrimary, style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NeonChip(stringResource(R.string.perf_live), mode == 0, { mode = 0 })
                NeonChip(stringResource(R.string.perf_history), mode == 1, { mode = 1 })
                Spacer(Modifier.weight(1f))
                if (mode == 0) {
                    NeonButton(
                        stringResource(if (ui.paused) R.string.perf_resume else R.string.perf_pause),
                        { vm.togglePause() },
                        icon = if (ui.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        filled = false
                    )
                } else {
                    NeonButton(stringResource(R.string.perf_clear_history), { vm.clearHistory() }, icon = Icons.Rounded.Delete, filled = false)
                }
            }
        }
        item {
            Text(
                stringResource(if (mode == 0) R.string.perf_live_window else R.string.perf_history_window),
                color = TextMuted, style = MaterialTheme.typography.bodySmall
            )
        }
        if (mode == 1 && history.isEmpty()) {
            item {
                EmptyState(Icons.Rounded.Timer, stringResource(R.string.perf_history_empty), stringResource(R.string.perf_collecting))
            }
        }
        if (snap == null) {
            item { HologramLoader(stringResource(R.string.loading_init), Modifier.fillMaxWidth().height(200.dp)) }
        } else {
            item {
                val fpsValue = fps.fps
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArcGauge(
                            fpsValue?.let { it / (refresh ?: 60f) },
                            Modifier.width(96.dp),
                            if (StatusRules.fps(fpsValue, refresh) == Status.WARNING) WarnAmber else p.secondary
                        ) {
                            Text(
                                fpsValue?.let { Formatters.decimal(it, 0) } ?: "—",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.perf_fps_title), Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                StatusChip(StatusRules.fps(fpsValue, refresh))
                            }
                            Text(
                                stringResource(R.string.perf_refresh_fmt, snap.display.refreshHz.display { Formatters.decimal(it, 0) }, snap.display.maxHz.display { Formatters.decimal(it, 0) }),
                                color = TextMuted, style = MaterialTheme.typography.bodySmall
                            )
                            fps.jankPercent?.let {
                                Text(stringResource(R.string.perf_jank_fmt, Formatters.percent(it)), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(if (settings.batterySaverUi) R.string.perf_saver_note else R.string.perf_fps_note),
                        color = TextMuted, style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth(), accent = NeutralGray) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SportsEsports, null, tint = NeutralGray)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.perf_game_fps_title), Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                        StatusChip(Status.UNAVAILABLE)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.perf_game_fps_body), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            val ram = snap.ram.valueOrNull()
            item {
                MetricCard(
                    stringResource(R.string.stat_ram),
                    snap.ram.display { Formatters.percent(it.usedPercent) },
                    StatusRules.ram(ram?.usedPercent),
                    samples.mapNotNull { it.ram }, startLabel, endLabel, 0f, 100f, p.primary,
                    if (ram == null) snap.ram.display { "" } else null
                )
            }
            val level = snap.battery.level.valueOrNull()
            item {
                MetricCard(
                    stringResource(R.string.stat_battery),
                    snap.battery.level.display { "$it%" },
                    StatusRules.battery(level, snap.battery.isCharging),
                    samples.mapNotNull { it.battery }, startLabel, endLabel, 0f, 100f, OkGreen,
                    if (level == null) snap.battery.level.display { "" } else null
                )
            }
            val temp = snap.battery.tempC.valueOrNull()
            item {
                MetricCard(
                    stringResource(R.string.stat_temperature),
                    snap.battery.tempC.display { Formatters.decimal(it) + " °C" },
                    StatusRules.temperature(temp),
                    samples.mapNotNull { it.tempC }, startLabel, endLabel, 20f, 60f, WarnAmber,
                    if (temp == null) snap.battery.tempC.display { "" } else null
                )
            }
            val st = snap.storage.valueOrNull()
            item {
                MetricCard(
                    stringResource(R.string.stat_storage),
                    snap.storage.display { Formatters.percent(it.usedPercent) },
                    StatusRules.storage(st?.freePercent),
                    samples.mapNotNull { it.storageUsed }, startLabel, endLabel, 0f, 100f, p.tertiary,
                    if (st == null) snap.storage.display { "" } else null
                )
            }
            item {
                MetricCard(
                    stringResource(R.string.stat_fps_ui),
                    fps.fps?.let { Formatters.decimal(it, 0) + " FPS" } ?: "—",
                    StatusRules.fps(fps.fps, refresh),
                    samples.mapNotNull { it.fps }, startLabel, endLabel, 0f, maxOf(refresh ?: 60f, 60f), p.secondary, null
                )
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth(), accent = WarnAmber) {
                Text(stringResource(R.string.perf_disclaimer_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.perf_disclaimer_body), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    valueText: String,
    status: Status,
    series: List<Float>,
    startLabel: String,
    endLabel: String,
    minY: Float,
    maxY: Float,
    color: Color,
    unavailable: String?
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            StatusChip(status)
        }
        Text(
            if (unavailable != null) "—" else valueText,
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace)
        )
        Spacer(Modifier.height(6.dp))
        when {
            unavailable != null -> Text(unavailable, color = TextMuted, style = MaterialTheme.typography.bodySmall)
            series.size < 2 -> Text(stringResource(R.string.perf_collecting), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            else -> LineChart(series, Modifier.fillMaxWidth(), color, minY, maxY, startLabel, endLabel)
        }
    }
}
