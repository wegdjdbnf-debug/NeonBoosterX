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
import com.neonbooster.x.ui.Routes
import com.neonbooster.x.ui.components.*
import com.neonbooster.x.ui.theme.*
import com.neonbooster.x.ui.vm.*
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
private fun versionName(ctx: android.content.Context): String = try {
    ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"
} catch (e: Exception) {
    "1.0"
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    ToolPage(stringResource(R.string.about_title), onBack) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            NeonLogo(Modifier.size(120.dp), spin = true)
            GlowText(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 3.sp))
            Text(stringResource(R.string.app_tagline), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.about_version_fmt, versionName(ctx)), color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
        Text(stringResource(R.string.about_body), color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
        GlassCard(Modifier.fillMaxWidth(), accent = OkGreen) {
            Text(stringResource(R.string.about_can_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.about_can_body), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
        GlassCard(Modifier.fillMaxWidth(), accent = WarnAmber) {
            Text(stringResource(R.string.about_cannot_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.about_cannot_body), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    ToolPage(stringResource(R.string.privacy_title), onBack) {
        GlassCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.privacy_body), color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val titles = stringArrayResource(R.array.help_faq_titles)
    val bodies = stringArrayResource(R.array.help_faq_bodies)
    var open by rememberSaveable { mutableIntStateOf(-1) }
    ToolPage(stringResource(R.string.help_title), onBack) {
        titles.forEachIndexed { i, title ->
            GlassCard(Modifier.fillMaxWidth().animateContentSize(), onClick = { open = if (open == i) -1 else i }) {
                Text(title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                if (open == i) {
                    Spacer(Modifier.height(6.dp))
                    Text(bodies[i], color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth(), accent = LocalNeon.current.palette.secondary) {
            Text(stringResource(R.string.help_perm_title), color = TextPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.help_perm_body), color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
    }
}
