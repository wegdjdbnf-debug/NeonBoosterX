package com.neonbooster.x.ui.vm

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.neonbooster.x.R
import com.neonbooster.x.core.Status
import com.neonbooster.x.core.StatusRules
import com.neonbooster.x.core.valueOrNull
import com.neonbooster.x.data.AppContainer
import com.neonbooster.x.data.DeviceSnapshot
import com.neonbooster.x.data.InstalledApp
import com.neonbooster.x.domain.ActiveSession
import com.neonbooster.x.domain.ActivityEvent
import com.neonbooster.x.domain.AddResult
import com.neonbooster.x.domain.AppSettings
import com.neonbooster.x.domain.GameCategory
import com.neonbooster.x.domain.GameEntry
import com.neonbooster.x.domain.GameQuery
import com.neonbooster.x.domain.GameRules
import com.neonbooster.x.domain.GameSession
import com.neonbooster.x.domain.GameSort
import com.neonbooster.x.domain.InstallFilter
import com.neonbooster.x.domain.PlayerProgress
import com.neonbooster.x.domain.Sample
import com.neonbooster.x.domain.ThemeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer belum disediakan") }

@Composable
inline fun <reified VM : ViewModel> containerViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = LocalContainer.current
    return viewModel(factory = viewModelFactory { initializer { create(container) } })
}

private const val STOP_TIMEOUT_MS = 5_000L

// ---------------------------------------------------------------- Main (pengaturan global + progres)
class MainViewModel(private val c: AppContainer) : ViewModel() {
    /** null = DataStore belum selesai dibaca (splash sistem tetap tampil agar tema/bahasa tidak berkedip). */
    val settings: StateFlow<AppSettings?> =
        c.prefs.settings.map<AppSettings, AppSettings?> { it }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val progress: StateFlow<PlayerProgress> =
        c.prefs.progress.stateIn(viewModelScope, SharingStarted.Eagerly, PlayerProgress())
    val newBadges = c.progress.newBadges

    init {
        viewModelScope.launch { c.progress.record(ActivityEvent.AppOpened) }
    }

    fun update(block: (AppSettings) -> AppSettings) {
        viewModelScope.launch { c.prefs.updateSettings(block) }
    }

    fun setTheme(id: ThemeId) {
        viewModelScope.launch {
            c.prefs.updateSettings { it.copy(theme = id) }
            c.progress.record(ActivityEvent.ThemeTried(id.name))
        }
    }

    fun wipeAll(onDone: () -> Unit) {
        viewModelScope.launch {
            c.reminders.cancel()
            c.prefs.wipeAll()
            onDone()
        }
    }
}

// ---------------------------------------------------------------- Perangkat + pemindaian
enum class ScanStep(@StringRes val label: Int) {
    DEVICE(R.string.scan_step_device),
    MEMORY(R.string.scan_step_memory),
    STORAGE(R.string.scan_step_storage),
    BATTERY(R.string.scan_step_battery),
    THERMAL(R.string.scan_step_thermal),
    NETWORK(R.string.scan_step_network),
    DISPLAY(R.string.scan_step_display),
    GAMES(R.string.scan_step_games)
}

data class ScanStepResult(val step: ScanStep, val status: Status)

data class ScanState(
    val running: Boolean = false,
    val done: List<ScanStepResult> = emptyList(),
    val finishedAt: Long? = null
)

class DeviceViewModel(private val c: AppContainer) : ViewModel() {
    val snapshot: StateFlow<DeviceSnapshot?> = c.device.snapshots(2_500)
        .map<DeviceSnapshot, DeviceSnapshot?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _scan = MutableStateFlow(ScanState())
    val scan: StateFlow<ScanState> = _scan.asStateFlow()

    /** Setiap langkah membaca data NYATA. Jeda 420 ms hanya agar animasi radar/progres terlihat. */
    fun startScan(animate: Boolean) {
        if (_scan.value.running) return
        viewModelScope.launch {
            _scan.value = ScanState(running = true)
            val results = mutableListOf<ScanStepResult>()
            for (step in ScanStep.entries) {
                val status = withContext(Dispatchers.Default) { probe(step) }
                results += ScanStepResult(step, status)
                _scan.value = ScanState(running = true, done = results.toList())
                if (animate) delay(420)
            }
            _scan.value = ScanState(running = false, done = results.toList(), finishedAt = System.currentTimeMillis())
            c.progress.record(ActivityEvent.Scan)
        }
    }

    private suspend fun probe(step: ScanStep): Status = when (step) {
        ScanStep.DEVICE -> Status.NORMAL
        ScanStep.MEMORY -> StatusRules.ram(c.device.ram().valueOrNull()?.usedPercent)
        ScanStep.STORAGE -> StatusRules.storage(c.device.storage().valueOrNull()?.freePercent)
        ScanStep.BATTERY -> {
            val b = c.device.battery()
            StatusRules.battery(b.level.valueOrNull(), b.isCharging)
        }
        ScanStep.THERMAL -> StatusRules.thermal(c.device.thermal().valueOrNull())
        ScanStep.NETWORK -> if (c.device.network().connected) Status.NORMAL else Status.WARNING
        ScanStep.DISPLAY -> if (c.device.display().refreshHz.valueOrNull() != null) Status.NORMAL else Status.UNAVAILABLE
        ScanStep.GAMES -> if (c.prefs.games.first().isEmpty()) Status.UNAVAILABLE else Status.NORMAL
    }
}

// ---------------------------------------------------------------- Game library
data class GamesUi(
    val loading: Boolean = true,
    val all: List<GameEntry> = emptyList(),
    val shown: List<GameEntry> = emptyList(),
    val query: GameQuery = GameQuery(),
    val installedIds: Set<String> = emptySet()
)

sealed interface AppsUi {
    data object Loading : AppsUi
    data class Ready(val apps: List<InstalledApp>) : AppsUi
    data object Failed : AppsUi
}

enum class OpenResult { OPENED, NOT_INSTALLED, FAILED }

class GamesViewModel(private val c: AppContainer) : ViewModel() {
    private val query = MutableStateFlow(GameQuery())
    private val refresh = MutableStateFlow(0)

    val ui: StateFlow<GamesUi> = combine(c.prefs.games, query, refresh) { games, q, _ ->
        val installed = games.filter { g ->
            val pkg = g.packageName
            pkg != null && c.installed.isInstalled(pkg)
        }.map { it.id }.toSet()
        GamesUi(false, games, GameRules.apply(games, installed, q), q, installed)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GamesUi())

    private val _apps = MutableStateFlow<AppsUi>(AppsUi.Loading)
    val apps: StateFlow<AppsUi> = _apps.asStateFlow()

    /** Dipanggil saat layar kembali aktif: status "terpasang" dihitung ulang dari PackageManager. */
    fun refreshInstalled() {
        refresh.value += 1
    }

    fun setText(t: String) = query.update { it.copy(text = t) }
    fun setCategory(cat: GameCategory?) = query.update { it.copy(category = cat) }
    fun setInstall(f: InstallFilter) = query.update { it.copy(install = f) }
    fun setSort(s: GameSort) = query.update { it.copy(sort = s) }

    fun loadApps() {
        viewModelScope.launch {
            _apps.value = AppsUi.Loading
            _apps.value = try {
                AppsUi.Ready(c.installed.list())
            } catch (e: Exception) {
                AppsUi.Failed
            }
        }
    }

    fun add(name: String, pkg: String?, category: GameCategory, onResult: (AddResult) -> Unit) {
        viewModelScope.launch {
            var result = AddResult.INVALID
            c.prefs.updateGames { list ->
                val entry = GameEntry(UUID.randomUUID().toString(), name, pkg, category, System.currentTimeMillis())
                val (r, next) = GameRules.tryAdd(list, entry)
                result = r
                next
            }
            if (result == AddResult.ADDED) c.progress.record(ActivityEvent.GameAdded)
            onResult(result)
        }
    }

    fun remove(id: String) {
        viewModelScope.launch { c.prefs.updateGames { l -> l.filterNot { it.id == id } } }
    }

    fun update(game: GameEntry) {
        viewModelScope.launch { c.prefs.updateGames { l -> l.map { if (it.id == game.id) game else it } } }
    }

    /** Membuka game lewat intent peluncur resmi. Bila profil game punya pengingat istirahat, sesi dimulai. */
    fun open(game: GameEntry, onResult: (OpenResult, Boolean) -> Unit) {
        val pkg = game.packageName
        val intent = pkg?.let { c.installed.launchIntent(it) }
        if (intent == null) {
            onResult(OpenResult.NOT_INSTALLED, false)
            return
        }
        try {
            c.app.startActivity(intent)
        } catch (e: Exception) {
            onResult(OpenResult.FAILED, false)
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            c.prefs.updateGames { l ->
                l.map { if (it.id == game.id) it.copy(lastPlayedAt = now, launchCount = it.launchCount + 1) else it }
            }
            c.progress.record(ActivityEvent.GameLaunched)
            var started = false
            if (game.profile.breakMinutes > 0 && c.prefs.activeSession.first() == null) {
                c.sessions.start(game.name, game.id, game.profile.breakMinutes)
                started = true
            }
            onResult(OpenResult.OPENED, started)
        }
    }
}

// ---------------------------------------------------------------- Performance monitor
data class MonitorUi(
    val latest: DeviceSnapshot? = null,
    val samples: List<Sample> = emptyList(),
    val paused: Boolean = false
)

class PerformanceViewModel(private val c: AppContainer) : ViewModel() {
    private val buffer = ArrayDeque<Sample>()
    private var latestFps: Float? = null
    private var sinceSave = 0
    private val paused = MutableStateFlow(false)

    val history: StateFlow<List<Sample>> =
        c.prefs.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** Mengambil sampel nyata tiap 2 detik hanya saat layar terlihat (WhileSubscribed). */
    val ui: StateFlow<MonitorUi> = combine(c.device.snapshots(2_000), paused) { snap, isPaused ->
        if (!isPaused) record(snap)
        MonitorUi(snap, buffer.toList(), isPaused)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MonitorUi())

    fun reportFps(fps: Float?) {
        latestFps = fps
    }

    fun togglePause() = paused.update { !it }

    fun clearHistory() {
        viewModelScope.launch { c.prefs.clearHistory() }
    }

    private fun record(s: DeviceSnapshot) {
        if (buffer.lastOrNull()?.t == s.time) return
        buffer.addLast(
            Sample(
                t = s.time,
                ram = s.ram.valueOrNull()?.usedPercent,
                battery = s.battery.level.valueOrNull()?.toFloat(),
                tempC = s.battery.tempC.valueOrNull(),
                storageUsed = s.storage.valueOrNull()?.usedPercent,
                fps = latestFps
            )
        )
        while (buffer.size > LIVE_MAX) buffer.removeFirst()
        sinceSave++
        if (sinceSave >= SAVE_EVERY) {
            sinceSave = 0
            val point = average(buffer.toList().takeLast(SAVE_EVERY))
            viewModelScope.launch { c.prefs.appendHistory(point) }
        }
    }

    private fun average(list: List<Sample>): Sample {
        fun avg(sel: (Sample) -> Float?): Float? =
            list.mapNotNull(sel).takeIf { it.isNotEmpty() }?.average()?.toFloat()
        return Sample(list.last().t, avg { it.ram }, avg { it.battery }, avg { it.tempC }, avg { it.storageUsed }, avg { it.fps })
    }

    companion object {
        const val LIVE_MAX = 150  // ± 5 menit pada interval 2 detik
        const val SAVE_EVERY = 15 // satu titik riwayat per ± 30 detik pemantauan
    }
}

// ---------------------------------------------------------------- Gaming tools
data class CleanerUi(
    val appDataBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val lastFreed: Long? = null,
    val busy: Boolean = false
)

class ToolsViewModel(private val c: AppContainer) : ViewModel() {
    val activeSession: StateFlow<ActiveSession?> =
        c.prefs.activeSession.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
    val sessions: StateFlow<List<GameSession>> =
        c.prefs.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    val games: StateFlow<List<GameEntry>> =
        c.prefs.games.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _cleaner = MutableStateFlow(CleanerUi())
    val cleaner: StateFlow<CleanerUi> = _cleaner.asStateFlow()

    fun startSession(name: String, gameId: String?, breakMinutes: Int) {
        viewModelScope.launch { c.sessions.start(name, gameId, breakMinutes) }
    }

    fun stopSession(onSaved: (GameSession?) -> Unit) {
        viewModelScope.launch { onSaved(c.sessions.stop()) }
    }

    fun tookBreak() {
        viewModelScope.launch { c.progress.record(ActivityEvent.BreakTaken) }
    }

    fun clearSessions() {
        viewModelScope.launch { c.prefs.clearSessions() }
    }

    fun refreshCleaner() {
        viewModelScope.launch {
            val (data, cache) = withContext(Dispatchers.IO) { c.device.appDataBytes() to c.device.cacheBytes() }
            _cleaner.update { it.copy(appDataBytes = data, cacheBytes = cache) }
        }
    }

    fun clean() {
        viewModelScope.launch {
            _cleaner.update { it.copy(busy = true) }
            val freed = withContext(Dispatchers.IO) { c.device.clearCache() }
            val (data, cache) = withContext(Dispatchers.IO) { c.device.appDataBytes() to c.device.cacheBytes() }
            _cleaner.value = CleanerUi(data, cache, freed, false)
        }
    }
}
