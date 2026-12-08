package com.neonbooster.x.data

import android.app.Application
import com.neonbooster.x.domain.ActivityEvent
import com.neonbooster.x.domain.Badge
import com.neonbooster.x.notify.Reminders
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Mencatat XP/statistik dan memancarkan badge baru agar UI bisa menampilkan animasi pencapaian. */
class ProgressTracker(private val prefs: PrefsRepository) {
    private val _newBadges = MutableSharedFlow<Badge>(extraBufferCapacity = 8)
    val newBadges: SharedFlow<Badge> = _newBadges.asSharedFlow()

    suspend fun record(event: ActivityEvent) {
        prefs.recordEvent(event).forEach { _newBadges.tryEmit(it) }
    }
}

/** Service locator sederhana (tanpa framework DI) agar mudah dibaca dan dites. */
class AppContainer(val app: Application) {
    val prefs = PrefsRepository(app)
    val device = DeviceSource(app)
    val installed = InstalledApps(app)
    val reminders = Reminders(app)
    val progress = ProgressTracker(prefs)
    val sessions = SessionController(prefs, reminders, progress)
}
