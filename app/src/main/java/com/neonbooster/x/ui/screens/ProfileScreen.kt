package com.neonbooster.x.ui.screens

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
import com.neonbooster.x.domain.Badge
import com.neonbooster.x.ui.Routes
import com.neonbooster.x.ui.components.*
import com.neonbooster.x.ui.theme.*
import com.neonbooster.x.ui.vm.*
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(main: MainViewModel, settings: AppSettings, progress: PlayerProgress, onNavigate: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val level = XpEngine.level(progress.xp)
    val ringProgress = XpEngine.progressInLevel(progress.xp)
    val c = progress.counters
    val p = LocalNeon.current.palette
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GamerAvatar(settings.avatar, 88.dp, ringProgress = ringProgress)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(settings.nickname, color = TextPrimary, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        Text(stringResource(R.string.profile_level_fmt, level), color = p.secondary, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.profile_xp_fmt, progress.xp), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    IconPill(Icons.Rounded.Edit, stringResource(R.string.profile_edit), { editing = true })
                }
                Spacer(Modifier.height(12.dp))
                NeonProgressBar(ringProgress, Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.profile_next_fmt, XpEngine.xpAtLevel(level + 1) - progress.xp),
                    color = TextMuted, style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.profile_xp_note), color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
        item { SectionTitle(stringResource(R.string.stats_title)) }
        item {
            val stats = listOf(
                R.string.stat_label_scans to c.scans, R.string.stat_label_launches to c.launches,
                R.string.stat_label_sessions to c.sessions, R.string.stat_label_minutes to c.sessionMinutes,
                R.string.stat_label_breaks to c.breaksTaken, R.string.stat_label_added to c.gamesAdded
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (label, value) ->
                            GlassCard(Modifier.weight(1f), padding = PaddingValues(14.dp)) {
                                Text("$value", color = Color.White, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace))
                                Text(stringResource(label), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.profile_badges)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Badge.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { b ->
                            val unlocked = b.name in progress.badges
                            GlassCard(Modifier.weight(1f), accent = if (unlocked) p.secondary else NeutralGray, padding = PaddingValues(14.dp)) {
                                Icon(
                                    if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock, null,
                                    Modifier.size(28.dp), tint = if (unlocked) WarnAmber else NeutralGray
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(badgeName(b), color = if (unlocked) TextPrimary else TextMuted, style = MaterialTheme.typography.titleMedium)
                                Text(badgeDescription(b), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                if (!unlocked) Text(stringResource(R.string.badge_locked), color = NeutralGray, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle(stringResource(R.string.profile_links_title))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(stringResource(R.string.link_settings), { onNavigate(Routes.SETTINGS) }, Modifier.weight(1f), Icons.Rounded.Settings, filled = false)
                    NeonButton(stringResource(R.string.link_help), { onNavigate(Routes.HELP) }, Modifier.weight(1f), Icons.Rounded.Info, filled = false)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(stringResource(R.string.link_privacy), { onNavigate(Routes.PRIVACY) }, Modifier.weight(1f), Icons.Rounded.Security, filled = false)
                    NeonButton(stringResource(R.string.link_about), { onNavigate(Routes.ABOUT) }, Modifier.weight(1f), Icons.Rounded.Info, filled = false)
                }
            }
        }
    }
    if (editing) {
        var nick by remember { mutableStateOf(settings.nickname) }
        var avatar by remember { mutableIntStateOf(settings.avatar) }
        NeonDialog(
            stringResource(R.string.profile_edit), { editing = false },
            actions = {
                TextButton(onClick = { editing = false }) { Text(stringResource(R.string.action_cancel), color = TextMuted) }
                NeonButton(stringResource(R.string.action_save), {
                    main.update { it.copy(nickname = nick.trim().take(20).ifBlank { "Player" }, avatar = avatar) }
                    editing = false
                })
            }
        ) {
            NeonTextField(nick, { nick = it.take(20) }, stringResource(R.string.profile_nickname))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.profile_avatar), color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            AvatarIcons.indices.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { i ->
                        Box(Modifier.clip(CircleShape).clickable { avatar = i }) {
                            GamerAvatar(i, 56.dp, ringProgress = if (avatar == i) 1f else 0f)
                        }
                    }
                }
            }
        }
    }
}
