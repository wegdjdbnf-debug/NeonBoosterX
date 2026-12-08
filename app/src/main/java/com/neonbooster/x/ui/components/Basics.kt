package com.neonbooster.x.ui.components

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.neonbooster.x.R
import com.neonbooster.x.core.Reading
import com.neonbooster.x.core.Reason
import com.neonbooster.x.core.Status
import com.neonbooster.x.ui.theme.InkBlack
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.NeutralGray
import com.neonbooster.x.ui.theme.TextMuted
import com.neonbooster.x.ui.theme.TextPrimary
import com.neonbooster.x.ui.theme.statusColor

/** Nilai berulang untuk animasi tak-hingga; bila dimatikan (hemat baterai) nilainya statis dan tidak memicu frame. */
@Composable
fun rememberLoop(
    enabled: Boolean,
    from: Float,
    to: Float,
    durationMs: Int,
    reverse: Boolean = false,
    easing: Easing = LinearEasing
): State<Float> =
    if (enabled) {
        rememberInfiniteTransition(label = "loop").animateFloat(
            initialValue = from,
            targetValue = to,
            animationSpec = infiniteRepeatable(
                tween(durationMs, easing = easing),
                if (reverse) RepeatMode.Reverse else RepeatMode.Restart
            ),
            label = "loopValue"
        )
    } else {
        remember(from) { mutableFloatStateOf(from) }
    }

@Composable
fun reasonLabel(reason: Reason): String = when (reason) {
    Reason.DEVICE -> stringResource(R.string.unsupported_device)
    Reason.ANDROID_VERSION -> stringResource(R.string.unsupported_android)
    Reason.SYSTEM_RESTRICTED -> stringResource(R.string.unsupported_restricted)
}

/** Tampilkan nilai nyata, atau alasan jelas bahwa fitur tidak didukung. */
@Composable
inline fun <T> Reading<T>.display(format: (T) -> String): String = when (this) {
    is Reading.Ok -> format(value)
    is Reading.Unsupported -> reasonLabel(reason)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color = LocalNeon.current.palette.primary,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && onClick != null) 0.975f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "press"
    )
    var m = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.035f))))
        .border(
            1.dp,
            Brush.linearGradient(listOf(accent.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f), accent.copy(alpha = 0.25f))),
            shape
        )
    if (onClick != null) {
        m = m.clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
    }
    Column(m.padding(padding), content = content)
}

@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = LocalNeon.current.palette.primary,
    filled: Boolean = true,
    enabled: Boolean = true
) {
    val env = LocalNeon.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.45f, stiffness = 700f),
        label = "btn"
    )
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (filled) InkBlack else accent
    val bg: Brush = if (filled) Brush.horizontalGradient(listOf(accent, env.palette.secondary))
    else SolidColor(accent.copy(alpha = 0.12f))
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.4f
                }
                .clip(shape)
                .background(bg)
                .border(1.dp, accent.copy(alpha = 0.8f), shape)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(18.dp), tint = contentColor)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NeonChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalNeon.current.palette
    val bg by animateColorAsState(
        if (selected) p.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        label = "chip"
    )
    val border = if (selected) p.primary else Color.White.copy(alpha = 0.14f)
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) TextPrimary else TextMuted,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
fun GlowText(
    text: String,
    modifier: Modifier = Modifier,
    glow: Color = LocalNeon.current.palette.secondary,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    textAlign: TextAlign? = null
) {
    Text(
        text,
        modifier,
        color = Color.White,
        textAlign = textAlign,
        style = style.copy(shadow = Shadow(glow.copy(alpha = 0.9f), Offset.Zero, 18f))
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(top = 6.dp, bottom = 2.dp),
        color = LocalNeon.current.palette.secondary,
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
fun StatusChip(status: Status, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    val label = when (status) {
        Status.NORMAL -> stringResource(R.string.status_normal)
        Status.WARNING -> stringResource(R.string.status_warning)
        Status.UNAVAILABLE -> stringResource(R.string.status_unavailable)
    }
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.5f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
fun NeonProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val env = LocalNeon.current
    val p by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        if (env.animate) tween(400) else snap(),
        label = "bar"
    )
    val shimmer by rememberLoop(env.animate, 0f, 1f, 1400)
    Box(modifier.height(10.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(p)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(env.palette.primary, env.palette.secondary)))
        )
        if (env.animate) {
            Canvas(Modifier.fillMaxSize()) {
                val x = size.width * shimmer
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                        startX = x - 60.dp.toPx(),
                        endX = x + 60.dp.toPx()
                    )
                )
            }
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onBackground,
    note: String? = null
) {
    Column(modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(12.dp))
            Text(
                value,
                modifier = Modifier.weight(1.2f),
                color = valueColor,
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
            )
        }
        if (note != null) {
            Text(note, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(48.dp), tint = LocalNeon.current.palette.primary)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = TextMuted, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    val p = LocalNeon.current.palette
    Row(
        modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) TextPrimary else TextMuted, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = p.primary,
                uncheckedThumbColor = NeutralGray,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

@Composable
fun IconPill(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary
) {
    Box(
        modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconPill(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), onBack)
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            Modifier.weight(1f),
            color = TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        trailing()
    }
}

@Composable
fun NeonTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    val p = LocalNeon.current.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = singleLine,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.primary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
            cursorColor = p.secondary,
            focusedLabelColor = p.primary,
            unfocusedLabelColor = TextMuted,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )
}

/** Dialog bergaya glass. scroll=false untuk konten yang berisi LazyColumn (tinggi dibatasi 600dp). */
@Composable
fun NeonDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: Boolean = true,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalNeon.current.palette
    val shape = RoundedCornerShape(26.dp)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 600.dp)
                .clip(shape)
                .background(Color(0xF2100E22))
                .border(1.dp, Brush.linearGradient(listOf(p.primary.copy(alpha = 0.7f), Color.White.copy(alpha = 0.08f))), shape)
                .padding(20.dp)
        ) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            val body = if (scroll) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            else Modifier.weight(1f, fill = false)
            Column(body, content = content)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), content = actions)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF100E22),
        title = { Text(title, color = TextPrimary) },
        text = { Text(body, color = TextMuted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = LocalNeon.current.palette.secondary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = TextMuted) } }
    )
}
