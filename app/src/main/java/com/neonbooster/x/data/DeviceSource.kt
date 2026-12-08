package com.neonbooster.x.data

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.view.Display
import com.neonbooster.x.core.Reading
import com.neonbooster.x.core.Reason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

data class RamInfo(val totalBytes: Long, val availBytes: Long, val lowMemory: Boolean) {
    val usedBytes: Long get() = totalBytes - availBytes
    val usedPercent: Float get() = usedBytes * 100f / totalBytes
}

data class StorageInfo(val totalBytes: Long, val freeBytes: Long) {
    val usedBytes: Long get() = totalBytes - freeBytes
    val usedPercent: Float get() = usedBytes * 100f / totalBytes
    val freePercent: Float get() = freeBytes * 100f / totalBytes
}

enum class ChargeState { CHARGING, DISCHARGING, FULL, NOT_CHARGING, UNKNOWN }
enum class PlugType { NONE, AC, USB, WIRELESS, UNKNOWN }
enum class BatteryHealth { GOOD, OVERHEAT, DEAD, OVER_VOLTAGE, FAILURE, COLD, UNKNOWN }

data class BatteryInfo(
    val level: Reading<Int>,
    val tempC: Reading<Float>,
    val charge: ChargeState,
    val plug: PlugType,
    val health: BatteryHealth,
    val voltageMv: Reading<Int>,
    val technology: String?,
    val cycles: Reading<Int>
) {
    val isCharging: Boolean get() = charge == ChargeState.CHARGING
}

enum class Transport { NONE, WIFI, CELLULAR, ETHERNET, BLUETOOTH, VPN, OTHER }

data class NetInfo(
    val connected: Boolean,
    val transport: Transport,
    val validated: Boolean,
    val metered: Boolean,
    val downKbps: Reading<Int>,
    val upKbps: Reading<Int>,
    val signalDbm: Reading<Int>
)

data class DisplayInfo(val refreshHz: Reading<Float>, val maxHz: Reading<Float>)

data class DeviceSnapshot(
    val time: Long,
    val model: String,
    val androidRelease: String,
    val sdk: Int,
    val ram: Reading<RamInfo>,
    val storage: Reading<StorageInfo>,
    val battery: BatteryInfo,
    val thermal: Reading<Int>,
    val network: NetInfo,
    val display: DisplayInfo,
    val dnd: Reading<Boolean>
)

/**
 * Semua angka di sini dibaca langsung dari API Android publik tanpa izin berbahaya.
 * Bila perangkat/versi Android tidak menyediakannya, hasilnya Reading.Unsupported — bukan angka tebakan.
 */
class DeviceSource(context: Context) {
    private val app = context.applicationContext

    fun model(): String {
        val maker = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        return if (maker.isBlank() || model.startsWith(maker, ignoreCase = true)) model else "$maker $model"
    }

    fun ram(): Reading<RamInfo> = try {
        val am = app.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        if (mi.totalMem > 0) Reading.Ok(RamInfo(mi.totalMem, mi.availMem, mi.lowMemory))
        else Reading.Unsupported(Reason.DEVICE)
    } catch (e: Exception) {
        Reading.Unsupported(Reason.SYSTEM_RESTRICTED)
    }

    fun storage(): Reading<StorageInfo> = try {
        val st = StatFs(Environment.getDataDirectory().path)
        if (st.totalBytes > 0) Reading.Ok(StorageInfo(st.totalBytes, st.availableBytes))
        else Reading.Unsupported(Reason.DEVICE)
    } catch (e: Exception) {
        Reading.Unsupported(Reason.SYSTEM_RESTRICTED)
    }

    fun battery(): BatteryInfo {
        val na = Reading.Unsupported(Reason.DEVICE)
        val i: Intent = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return BatteryInfo(na, na, ChargeState.UNKNOWN, PlugType.UNKNOWN, BatteryHealth.UNKNOWN, na, null, na)

        val rawLevel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val level: Reading<Int> =
            if (rawLevel >= 0 && scale > 0) Reading.Ok(rawLevel * 100 / scale) else na

        val rawTemp = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) // persepuluh °C
        val temp: Reading<Float> = if (rawTemp > 0) Reading.Ok(rawTemp / 10f) else na

        val charge = when (i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> ChargeState.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargeState.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> ChargeState.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargeState.NOT_CHARGING
            else -> ChargeState.UNKNOWN
        }
        val plug = when (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            0 -> PlugType.NONE
            BatteryManager.BATTERY_PLUGGED_AC -> PlugType.AC
            BatteryManager.BATTERY_PLUGGED_USB -> PlugType.USB
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> PlugType.WIRELESS
            else -> PlugType.UNKNOWN
        }
        val health = when (i.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.FAILURE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
            else -> BatteryHealth.UNKNOWN
        }
        val volt = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val voltage: Reading<Int> = if (volt > 0) Reading.Ok(volt) else na

        val cycles: Reading<Int> = if (Build.VERSION.SDK_INT >= 34) {
            val c = i.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
            if (c >= 0) Reading.Ok(c) else na
        } else {
            Reading.Unsupported(Reason.ANDROID_VERSION)
        }
        val tech = i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }
        return BatteryInfo(level, temp, charge, plug, health, voltage, tech, cycles)
    }

    /** Status termal sistem (Android 10+). Nilai 0 = normal ... 3 = berat ... 6 = shutdown. */
    fun thermal(): Reading<Int> {
        if (Build.VERSION.SDK_INT < 29) return Reading.Unsupported(Reason.ANDROID_VERSION)
        return try {
            Reading.Ok(app.getSystemService(PowerManager::class.java).currentThermalStatus)
        } catch (e: Exception) {
            Reading.Unsupported(Reason.DEVICE)
        }
    }

    fun network(): NetInfo {
        val na = Reading.Unsupported(Reason.DEVICE)
        val none = NetInfo(false, Transport.NONE, false, false, na, na, na)
        return try {
            val cm = app.getSystemService(ConnectivityManager::class.java)
            val net = cm.activeNetwork ?: return none
            val caps = cm.getNetworkCapabilities(net) ?: return none
            val transport = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Transport.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Transport.CELLULAR
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Transport.ETHERNET
                caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> Transport.BLUETOOTH
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> Transport.VPN
                else -> Transport.OTHER
            }
            val down = caps.linkDownstreamBandwidthKbps
            val up = caps.linkUpstreamBandwidthKbps
            val signal: Reading<Int> = when {
                Build.VERSION.SDK_INT < 29 -> Reading.Unsupported(Reason.ANDROID_VERSION)
                caps.signalStrength == NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED -> na
                else -> Reading.Ok(caps.signalStrength)
            }
            NetInfo(
                connected = true,
                transport = transport,
                validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                downKbps = if (down > 0) Reading.Ok(down) else na,
                upKbps = if (up > 0) Reading.Ok(up) else na,
                signalDbm = signal
            )
        } catch (e: Exception) {
            none
        }
    }

    fun display(): DisplayInfo {
        val na = Reading.Unsupported(Reason.DEVICE)
        return try {
            val d = app.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
                ?: return DisplayInfo(na, na)
            val max = d.supportedModes.maxOfOrNull { it.refreshRate }
            DisplayInfo(Reading.Ok(d.refreshRate), if (max != null) Reading.Ok(max) else na)
        } catch (e: Exception) {
            DisplayInfo(na, na)
        }
    }

    /** Status Jangan Ganggu (hanya dibaca; aplikasi tidak pernah mengubahnya). */
    fun dnd(): Reading<Boolean> = try {
        when (app.getSystemService(NotificationManager::class.java).currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN -> Reading.Unsupported(Reason.DEVICE)
            NotificationManager.INTERRUPTION_FILTER_ALL -> Reading.Ok(false)
            else -> Reading.Ok(true)
        }
    } catch (e: Exception) {
        Reading.Unsupported(Reason.SYSTEM_RESTRICTED)
    }

    fun snapshot(): DeviceSnapshot = DeviceSnapshot(
        time = System.currentTimeMillis(),
        model = model(),
        androidRelease = Build.VERSION.RELEASE.orEmpty(),
        sdk = Build.VERSION.SDK_INT,
        ram = ram(),
        storage = storage(),
        battery = battery(),
        thermal = thermal(),
        network = network(),
        display = display(),
        dnd = dnd()
    )

    fun snapshots(intervalMs: Long): Flow<DeviceSnapshot> = flow {
        while (true) {
            emit(snapshot())
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.Default)

    // ---------- Data milik aplikasi ini saja ----------
    fun appDataBytes(): Long =
        dirSize(app.filesDir) + cacheBytes()

    fun cacheBytes(): Long =
        dirSize(app.cacheDir) + (app.externalCacheDir?.let { dirSize(it) } ?: 0L)

    /** Hanya menghapus isi cache aplikasi ini sendiri. Data aplikasi lain tidak pernah disentuh. */
    fun clearCache(): Long {
        val before = cacheBytes()
        listOfNotNull(app.cacheDir, app.externalCacheDir).forEach { dir ->
            dir.listFiles()?.forEach { it.deleteRecursively() }
        }
        return (before - cacheBytes()).coerceAtLeast(0L)
    }

    private fun dirSize(f: File): Long =
        if (f.isFile) f.length() else (f.listFiles()?.sumOf { dirSize(it) } ?: 0L)
}
