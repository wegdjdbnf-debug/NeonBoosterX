package com.neonbooster.x.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.neonbooster.x.R
import com.neonbooster.x.data.BatteryHealth
import com.neonbooster.x.data.ChargeState
import com.neonbooster.x.data.PlugType
import com.neonbooster.x.data.Transport
import com.neonbooster.x.domain.Badge
import com.neonbooster.x.domain.GameCategory
import com.neonbooster.x.domain.GraphicsPreset
import com.neonbooster.x.domain.ThemeId

@Composable
fun chargeLabel(s: ChargeState): String = stringResource(
    when (s) {
        ChargeState.CHARGING -> R.string.charge_charging
        ChargeState.DISCHARGING -> R.string.charge_discharging
        ChargeState.FULL -> R.string.charge_full
        ChargeState.NOT_CHARGING -> R.string.charge_not_charging
        ChargeState.UNKNOWN -> R.string.charge_unknown
    }
)

@Composable
fun plugLabel(p: PlugType): String = stringResource(
    when (p) {
        PlugType.NONE -> R.string.plug_none
        PlugType.AC -> R.string.plug_ac
        PlugType.USB -> R.string.plug_usb
        PlugType.WIRELESS -> R.string.plug_wireless
        PlugType.UNKNOWN -> R.string.plug_unknown
    }
)

@Composable
fun healthLabel(h: BatteryHealth): String = stringResource(
    when (h) {
        BatteryHealth.GOOD -> R.string.health_good
        BatteryHealth.OVERHEAT -> R.string.health_overheat
        BatteryHealth.DEAD -> R.string.health_dead
        BatteryHealth.OVER_VOLTAGE -> R.string.health_over_voltage
        BatteryHealth.FAILURE -> R.string.health_failure
        BatteryHealth.COLD -> R.string.health_cold
        BatteryHealth.UNKNOWN -> R.string.health_unknown
    }
)

@Composable
fun transportLabel(t: Transport): String = stringResource(
    when (t) {
        Transport.NONE -> R.string.transport_none
        Transport.WIFI -> R.string.transport_wifi
        Transport.CELLULAR -> R.string.transport_cellular
        Transport.ETHERNET -> R.string.transport_ethernet
        Transport.BLUETOOTH -> R.string.transport_bluetooth
        Transport.VPN -> R.string.transport_vpn
        Transport.OTHER -> R.string.transport_other
    }
)

@Composable
fun thermalLabel(level: Int): String = stringResource(
    when (level) {
        0 -> R.string.thermal_none
        1 -> R.string.thermal_light
        2 -> R.string.thermal_moderate
        3 -> R.string.thermal_severe
        4 -> R.string.thermal_critical
        5 -> R.string.thermal_emergency
        else -> R.string.thermal_shutdown
    }
)

@Composable
fun categoryLabel(c: GameCategory): String = stringArrayResource(R.array.game_categories)[c.ordinal]

@Composable
fun graphicsLabel(g: GraphicsPreset): String = stringArrayResource(R.array.gfx_presets)[g.ordinal]

@Composable
fun themeName(t: ThemeId): String = stringArrayResource(R.array.theme_names)[t.ordinal]

@Composable
fun badgeName(b: Badge): String = stringArrayResource(R.array.badge_names)[b.ordinal]

@Composable
fun badgeDescription(b: Badge): String = stringArrayResource(R.array.badge_descriptions)[b.ordinal]

@Composable
fun yesNo(value: Boolean): String = stringResource(if (value) R.string.label_yes else R.string.label_no)
