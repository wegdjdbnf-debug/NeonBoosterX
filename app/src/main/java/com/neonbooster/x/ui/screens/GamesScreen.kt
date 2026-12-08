package com.neonbooster.x.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neonbooster.x.R
import com.neonbooster.x.core.Formatters
import com.neonbooster.x.core.valueOrNull
import com.neonbooster.x.data.SystemIntents
import com.neonbooster.x.domain.AddResult
import com.neonbooster.x.domain.GameCategory
import com.neonbooster.x.domain.GameEntry
import com.neonbooster.x.domain.GameProfile
import com.neonbooster.x.domain.GameSort
import com.neonbooster.x.domain.GraphicsPreset
import com.neonbooster.x.domain.InstallFilter
import com.neonbooster.x.domain.MAX_GAMES
import com.neonbooster.x.ui.components.ConfirmDialog
import com.neonbooster.x.ui.components.EmptyState
import com.neonbooster.x.ui.components.GlassCard
import com.neonbooster.x.ui.components.HologramLoader
import com.neonbooster.x.ui.components.IconPill
import com.neonbooster.x.ui.components.NeonButton
import com.neonbooster.x.ui.components.NeonChip
import com.neonbooster.x.ui.components.NeonDialog
import com.neonbooster.x.ui.components.NeonTextField
import com.neonbooster.x.ui.components.SwitchRow
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.NeutralGray
import com.neonbooster.x.ui.theme.OkGreen
import com.neonbooster.x.ui.theme.TextMuted
import com.neonbooster.x.ui.theme.TextPrimary
import com.neonbooster.x.ui.theme.WarnAmber
import com.neonbooster.x.ui.vm.AppsUi
import com.neonbooster.x.ui.vm.GamesViewModel
import com.neonbooster.x.ui.vm.LocalContainer
import com.neonbooster.x.ui.vm.OpenResult
import kotlinx.coroutines.launch

/** Ikon aplikasi terpasang (dari PackageManager) atau huruf awal bila tidak tersedia. */
@Composable
fun PackageIcon(packageName: String?, fallback: String, size: Dp) {
    val container = LocalContainer.current
    val bmp by produceState<Bitmap?>(null, packageName) {
        value = packageName?.let { container.installed.icon(it) }
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        val b = bmp
        if (b != null) {
            val image = remember(b) { b.asImageBitmap() }
            Image(image, null, Modifier.fillMaxSize())
        } else {
            Text(fallback.take(1).uppercase(), color = LocalNeon.current.palette.primary, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun GamesScreen(vm: GamesViewModel, snackbar: SnackbarHostState, onSessionStarted: () -> Unit = {}) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val p = LocalNeon.current.palette
    val ctx = LocalContext.current
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    var search by rememberSaveable { mutableStateOf("") }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<GameEntry?>(null) }
    var profileTarget by remember { mutableStateOf<GameEntry?>(null) }
    var dndPrompt by remember { mutableStateOf<GameEntry?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshInstalled() }

    fun say(text: String) {
        scope.launch { snackbar.showSnackbar(text) }
    }

    fun launch(game: GameEntry) {
        vm.open(game) { result, sessionStarted ->
            when (result) {
                OpenResult.NOT_INSTALLED -> say(ctx.getString(R.string.game_status_missing))
                OpenResult.FAILED -> say(ctx.getString(R.string.open_failed))
                OpenResult.OPENED -> if (sessionStarted) say(ctx.getString(R.string.open_session_started_fmt, game.name))
            }
        }
    }

    fun onOpen(game: GameEntry) {
        val dnd = container.device.dnd().valueOrNull()
        if (game.profile.suggestDnd && dnd == false) dndPrompt = game else launch(game)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.games_title), color = TextPrimary, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(R.string.games_slots_fmt, ui.all.size, MAX_GAMES),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                NeonButton(
                    stringResource(R.string.games_add),
                    { if (ui.all.size >= MAX_GAMES) say(ctx.getString(R.string.add_result_full)) else showAdd = true },
                    icon = Icons.Rounded.Add
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(MAX_GAMES) { i ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i < ui.all.size) p.primary else Color.White.copy(alpha = 0.1f))
                    )
                }
            }
        }
        item {
            NeonTextField(search, { search = it; vm.setText(it) }, stringResource(R.string.games_search_hint))
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonChip(stringResource(R.string.filter_all), ui.query.install == InstallFilter.ALL && ui.query.category == null, {
                    vm.setInstall(InstallFilter.ALL)
                    vm.setCategory(null)
                })
                NeonChip(stringResource(R.string.filter_installed), ui.query.install == InstallFilter.INSTALLED, { vm.setInstall(InstallFilter.INSTALLED) })
                NeonChip(stringResource(R.string.filter_not_installed), ui.query.install == InstallFilter.NOT_INSTALLED, { vm.setInstall(InstallFilter.NOT_INSTALLED) })
                GameCategory.entries.forEach { cat ->
                    NeonChip(categoryLabel(cat), ui.query.category == cat, { vm.setCategory(if (ui.query.category == cat) null else cat) })
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.sort_label), color = TextMuted, style = MaterialTheme.typography.labelLarge)
                NeonChip(stringResource(R.string.sort_popularity), ui.query.sort == GameSort.POPULARITY, { vm.setSort(GameSort.POPULARITY) })
                NeonChip(stringResource(R.string.sort_name), ui.query.sort == GameSort.NAME, { vm.setSort(GameSort.NAME) })
                NeonChip(stringResource(R.string.sort_last_played), ui.query.sort == GameSort.LAST_PLAYED, { vm.setSort(GameSort.LAST_PLAYED) })
            }
        }
        if (ui.query.sort == GameSort.POPULARITY) {
            item { Text(stringResource(R.string.sort_note), color = TextMuted, style = MaterialTheme.typography.bodySmall) }
        }
        when {
            ui.loading -> item { HologramLoader(stringResource(R.string.loading_init), Modifier.fillMaxWidth().height(180.dp)) }
            ui.all.isEmpty() -> item {
                EmptyState(
                    Icons.Rounded.SportsEsports,
                    stringResource(R.string.games_empty_title),
                    stringResource(R.string.games_empty_body),
                    action = { NeonButton(stringResource(R.string.games_add), { showAdd = true }, icon = Icons.Rounded.Add) }
                )
            }
            ui.shown.isEmpty() -> item {
                EmptyState(
                    Icons.Rounded.SportsEsports,
                    stringResource(R.string.games_empty_filtered_title),
                    stringResource(R.string.games_empty_filtered_body)
                )
            }
            else -> items(ui.shown, key = { it.id }) { game ->
                GameCard(
                    game = game,
                    installed = game.id in ui.installedIds,
                    onOpen = { onOpen(game) },
                    onProfile = { profileTarget = game },
                    onDelete = { deleteTarget = game }
                )
            }
        }
    }

    if (showAdd) {
        AddGameDialog(vm, onDismiss = { showAdd = false }) { result ->
            when (result) {
                AddResult.ADDED -> {
                    showAdd = false
                    say(ctx.getString(R.string.add_result_added))
                }
                AddResult.FULL -> say(ctx.getString(R.string.add_result_full))
                AddResult.DUPLICATE -> say(ctx.getString(R.string.add_result_duplicate))
                AddResult.INVALID -> say(ctx.getString(R.string.add_result_invalid))
            }
        }
    }
    deleteTarget?.let { g ->
        ConfirmDialog(
            stringResource(R.string.delete_title),
            stringResource(R.string.delete_body_fmt, g.name),
            stringResource(R.string.action_delete),
            onConfirm = {
                vm.remove(g.id)
                deleteTarget = null
                say(ctx.getString(R.string.delete_done))
            },
            onDismiss = { deleteTarget = null }
        )
    }
    profileTarget?.let { g ->
        ProfileDialog(g, onDismiss = { profileTarget = null }) { updated ->
            vm.update(updated)
            profileTarget = null
            say(ctx.getString(R.string.profile_saved))
        }
    }
    dndPrompt?.let { g ->
        AlertDialog(
            onDismissRequest = { dndPrompt = null },
            containerColor = Color(0xFF100E22),
            title = { Text(stringResource(R.string.dnd_prompt_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.dnd_prompt_body), color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    dndPrompt = null
                    launch(g)
                }) { Text(stringResource(R.string.dnd_launch_anyway), color = p.secondary) }
            },
            dismissButton = {
                TextButton(onClick = {
                    dndPrompt = null
                    SystemIntents.openDnd(ctx)
                }) { Text(stringResource(R.string.dnd_open_settings), color = TextMuted) }
            }
        )
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Text(
        text,
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = color,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1
    )
}

@Composable
private fun GameCard(game: GameEntry, installed: Boolean, onOpen: () -> Unit, onProfile: () -> Unit, onDelete: () -> Unit) {
    val p = LocalNeon.current.palette
    GlassCard(Modifier.fillMaxWidth(), accent = if (installed) p.primary else NeutralGray) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PackageIcon(game.packageName, game.name, 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(game.name, color = TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(categoryLabel(game.category), p.secondary)
                    Tag(
                        stringResource(if (installed) R.string.game_status_installed else R.string.game_status_missing),
                        if (installed) OkGreen else WarnAmber
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (game.lastPlayedAt > 0) stringResource(R.string.game_last_played_fmt, Formatters.dateTime(game.lastPlayedAt))
                    else stringResource(R.string.game_never_played),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                if (game.launchCount > 0) {
                    Text(stringResource(R.string.game_opened_fmt, game.launchCount), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeonButton(
                stringResource(if (installed) R.string.game_open else R.string.game_not_installed_btn),
                onOpen,
                Modifier.weight(1f),
                Icons.Rounded.PlayArrow,
                enabled = installed
            )
            IconPill(Icons.Rounded.Tune, stringResource(R.string.game_profile), onProfile)
            IconPill(Icons.Rounded.Delete, stringResource(R.string.action_delete), onDelete, tint = Color(0xFFFF5470))
        }
    }
}

@Composable
private fun AddGameDialog(vm: GamesViewModel, onDismiss: () -> Unit, onResult: (AddResult) -> Unit) {
    val appsUi by vm.apps.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.loadApps() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var pkg by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(GameCategory.OTHER) }
    var search by rememberSaveable { mutableStateOf("") }
    var onlyGames by rememberSaveable { mutableStateOf(true) }

    NeonDialog(
        title = stringResource(R.string.add_title),
        onDismiss = onDismiss,
        scroll = tab == 1,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextMuted) }
            if (tab == 1) {
                NeonButton(
                    stringResource(R.string.add_confirm),
                    { vm.add(name, pkg.ifBlank { null }, category, onResult) },
                    enabled = name.isNotBlank()
                )
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeonChip(stringResource(R.string.add_tab_installed), tab == 0, { tab = 0 })
            NeonChip(stringResource(R.string.add_tab_manual), tab == 1, { tab = 1 })
        }
        Spacer(Modifier.height(10.dp))
        if (tab == 0) {
            NeonTextField(search, { search = it }, stringResource(R.string.add_search_apps))
            when (val s = appsUi) {
                AppsUi.Loading -> HologramLoader(stringResource(R.string.add_loading_apps), Modifier.fillMaxWidth().height(160.dp))
                AppsUi.Failed -> EmptyState(Icons.Rounded.Warning, stringResource(R.string.add_failed_apps), stringResource(R.string.add_pick_hint))
                is AppsUi.Ready -> {
                    val gameFilter = onlyGames && s.apps.any { it.isGame }
                    SwitchRow(stringResource(R.string.add_only_games), gameFilter, { onlyGames = it }, enabled = s.apps.any { it.isGame })
                    val filtered = s.apps.filter {
                        (!gameFilter || it.isGame) &&
                            (search.isBlank() || it.label.contains(search, true) || it.packageName.contains(search, true))
                    }
                    if (filtered.isEmpty()) {
                        Text(stringResource(R.string.add_no_apps), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 320.dp)) {
                            items(filtered, key = { it.packageName }) { app ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            name = app.label
                                            pkg = app.packageName
                                            tab = 1
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PackageIcon(app.packageName, app.label, 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(app.label, color = TextPrimary, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(app.packageName, color = TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            NeonTextField(name, { name = it }, stringResource(R.string.add_field_name))
            Spacer(Modifier.height(8.dp))
            NeonTextField(pkg, { pkg = it }, stringResource(R.string.add_field_package))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.add_field_category), color = TextMuted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameCategory.entries.forEach { cat -> NeonChip(categoryLabel(cat), category == cat, { category = cat }) }
            }
        }
    }
}

@Composable
private fun ProfileDialog(game: GameEntry, onDismiss: () -> Unit, onSave: (GameEntry) -> Unit) {
    var breakMin by remember { mutableIntStateOf(game.profile.breakMinutes) }
    var dnd by remember { mutableStateOf(game.profile.suggestDnd) }
    var gfx by remember { mutableStateOf(game.profile.graphics) }
    var note by remember { mutableStateOf(game.profile.note) }
    var category by remember { mutableStateOf(game.category) }
    NeonDialog(
        title = stringResource(R.string.profile_title_fmt, game.name),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextMuted) }
            NeonButton(
                stringResource(R.string.action_save),
                { onSave(game.copy(category = category, profile = GameProfile(breakMin, dnd, gfx, note.trim()))) }
            )
        }
    ) {
        Text(stringResource(R.string.profile_break), color = TextMuted, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 30, 45, 60, 90).forEach { m ->
                NeonChip(
                    if (m == 0) stringResource(R.string.profile_break_off) else stringResource(R.string.profile_break_fmt, m),
                    breakMin == m, { breakMin = m }
                )
            }
        }
        SwitchRow(stringResource(R.string.profile_dnd), dnd, { dnd = it })
        Text(stringResource(R.string.profile_graphics), color = TextMuted, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GraphicsPreset.entries.forEach { g -> NeonChip(graphicsLabel(g), gfx == g, { gfx = g }) }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.add_field_category), color = TextMuted, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameCategory.entries.forEach { cat -> NeonChip(categoryLabel(cat), category == cat, { category = cat }) }
        }
        Spacer(Modifier.height(10.dp))
        NeonTextField(note, { note = it }, stringResource(R.string.profile_note), singleLine = false)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.profile_disclaimer), color = TextMuted, style = MaterialTheme.typography.bodySmall)
    }
}
