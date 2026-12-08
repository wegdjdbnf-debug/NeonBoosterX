package com.neonbooster.x

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.neonbooster.x.core.withAppLanguage
import com.neonbooster.x.ui.AppRoot
import com.neonbooster.x.ui.theme.NeonTheme
import com.neonbooster.x.ui.vm.LocalContainer
import com.neonbooster.x.ui.vm.MainViewModel

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel((application as NeonApp).container) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Tahan splash sistem sampai pengaturan terbaca → tema/bahasa tidak berkedip.
        splash.setKeepOnScreenCondition { vm.settings.value == null }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val container = (application as NeonApp).container
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val s = settings
            if (s != null) {
                val localized = remember(s.language) { this@MainActivity.withAppLanguage(s.language) }
                CompositionLocalProvider(
                    LocalContext provides localized,
                    LocalConfiguration provides localized.resources.configuration,
                    LocalContainer provides container
                ) {
                    NeonTheme(s.theme, animate = s.fancyAnimations, lowPower = s.batterySaverUi) {
                        AppRoot(vm, s)
                    }
                }
            }
        }
    }
}
