package com.neonbooster.x.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neonbooster.x.R
import com.neonbooster.x.ui.components.GlowText
import com.neonbooster.x.ui.components.NeonLogo
import com.neonbooster.x.ui.components.NeonProgressBar
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.TextMuted
import kotlinx.coroutines.delay

/** Splash dalam-aplikasi: logo neon 3D berputar + pulse. Mode kurangi-animasi memperpendek jadi ±0,6 detik. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val env = LocalNeon.current
    val appear = remember { Animatable(0f) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(if (env.animate) 1100 else 250, easing = FastOutSlowInEasing))
        delay(if (env.animate) 1200L else 350L)
        finish()
    }
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NeonLogo(
            Modifier
                .size(170.dp)
                .graphicsLayer {
                    alpha = appear.value
                    scaleX = 0.55f + 0.45f * appear.value
                    scaleY = 0.55f + 0.45f * appear.value
                },
            spin = true
        )
        Spacer(Modifier.height(20.dp))
        GlowText(
            stringResource(R.string.app_name),
            Modifier.graphicsLayer { alpha = appear.value },
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.app_tagline),
            Modifier.graphicsLayer { alpha = appear.value },
            color = TextMuted,
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.sp)
        )
        Spacer(Modifier.height(32.dp))
        NeonProgressBar(appear.value, Modifier.fillMaxWidth(0.5f))
    }
}
