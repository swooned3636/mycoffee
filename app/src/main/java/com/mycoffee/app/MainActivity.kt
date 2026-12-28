package com.mycoffee.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.mycoffee.app.ui.AppNav
import com.mycoffee.app.ui.theme.MyCoffeeTheme
import com.mycoffee.app.ui.theme.isAppInDarkTheme

class MainActivity : ComponentActivity() {
    /** Counts widget taps; each one opens a new shot form. */
    private var newShotRequests by mutableIntStateOf(0)

    private fun handle(intent: Intent) {
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (intent.action == ACTION_NEW_SHOT && !fromRecents) newShotRequests++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            val dark = isAppInDarkTheme()
            // Status bar sits on the terracotta header (light icons); the nav bar follows the app theme.
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
            }
            MyCoffeeTheme {
                AppNav(newShotRequests)
            }
        }
    }

    companion object {
        const val ACTION_NEW_SHOT = "com.mycoffee.app.NEW_SHOT"
    }
}
