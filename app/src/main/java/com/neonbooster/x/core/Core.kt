package com.neonbooster.x.core

import android.content.Context
import android.content.res.Configuration
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Hasil pembacaan sistem: nilai nyata ATAU alasan jelas kenapa tidak tersedia.
 * Tidak ada jalur untuk mengisi angka karangan.
 */
sealed class Reading<out T> {
    data class Ok<out T>(val value: T) : Reading<T>()
    data class Unsupported(val reason: Reason) : Reading<Nothing>()
}

enum class Reason { DEVICE, ANDROID_VERSION, SYSTEM_RESTRICTED }

fun <T> Reading<T>.valueOrNull(): T? = when (this) {
    is Reading.Ok -> value
    is Reading.Unsupported -> null
}

enum class Status { NORMAL, WARNING, UNAVAILABLE }

/** Ambang status. Konservatif dan sengaja dipusatkan di sini supaya mudah disesuaikan. */
object StatusRules {
    const val RAM_WARN_PERCENT = 85f
    const val STORAGE_WARN_FREE_PERCENT = 10f
    const val BATTERY_WARN_LEVEL = 20
    const val TEMP_WARN_C = 40f
    const val THERMAL_WARN_LEVEL = 2 // PowerManager.THERMAL_STATUS_MODERATE
    const val FPS_WARN_RATIO = 0.8f

    fun ram(usedPercent: Float?): Status = when {
        usedPercent == null -> Status.UNAVAILABLE
        usedPercent >= RAM_WARN_PERCENT -> Status.WARNING
        else -> Status.NORMAL
    }

    fun storage(freePercent: Float?): Status = when {
        freePercent == null -> Status.UNAVAILABLE
        freePercent < STORAGE_WARN_FREE_PERCENT -> Status.WARNING
        else -> Status.NORMAL
    }

    fun battery(level: Int?, charging: Boolean): Status = when {
        level == null -> Status.UNAVAILABLE
        level < BATTERY_WARN_LEVEL && !charging -> Status.WARNING
        else -> Status.NORMAL
    }

    fun temperature(celsius: Float?): Status = when {
        celsius == null -> Status.UNAVAILABLE
        celsius >= TEMP_WARN_C -> Status.WARNING
        else -> Status.NORMAL
    }

    fun thermal(level: Int?): Status = when {
        level == null -> Status.UNAVAILABLE
        level >= THERMAL_WARN_LEVEL -> Status.WARNING
        else -> Status.NORMAL
    }

    fun fps(fps: Float?, refreshHz: Float?): Status = when {
        fps == null || refreshHz == null -> Status.UNAVAILABLE
        fps < refreshHz * FPS_WARN_RATIO -> Status.WARNING
        else -> Status.NORMAL
    }
}

object Formatters {
    fun bytes(value: Long): String {
        if (value < 0) return "—"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var v = value.toDouble()
        var i = 0
        while (v >= 1024.0 && i < units.lastIndex) {
            v /= 1024.0
            i++
        }
        return if (i == 0) "$value B" else String.format(Locale.US, "%.1f %s", v, units[i])
    }

    fun percent(value: Float): String = String.format(Locale.US, "%.0f%%", value)

    fun decimal(value: Float, digits: Int = 1): String = String.format(Locale.US, "%." + digits + "f", value)

    fun duration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun clock(ms: Long): String = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(ms))

    fun dateTime(ms: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))
}

enum class AppLanguage(val tag: String?) { SYSTEM(null), ID("id"), EN("en") }

/** Context dengan bahasa pilihan pengguna (dipakai Compose via LocalContext dan oleh notifikasi). */
fun Context.withAppLanguage(language: AppLanguage): Context {
    val tag = language.tag ?: return this
    val config = Configuration(resources.configuration)
    config.setLocale(Locale.forLanguageTag(tag))
    return createConfigurationContext(config)
}
