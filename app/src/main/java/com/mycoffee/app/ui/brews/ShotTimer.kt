package com.mycoffee.app.ui.brews

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mycoffee.app.data.Bean
import com.mycoffee.app.data.fmtShot
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.delay

/** Stopwatch covering the screen it is placed over, running as soon as it opens; the screen stays on. Going back discards the time. */
@Composable
fun ShotTimer(target: Bean?, onCancel: () -> Unit, onStop: (preinfusionSec: Int?, totalSec: Int) -> Unit) {
    val start = rememberSaveable { SystemClock.elapsedRealtime() }
    fun elapsed() = ((SystemClock.elapsedRealtime() - start) / 1000).toInt()
    var seconds by remember { mutableIntStateOf(elapsed()) }
    var preinfusion by rememberSaveable { mutableStateOf<Int?>(null) }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        focusManager.clearFocus() // closes the form's keyboard, which would cover half the timer
        while (true) {
            seconds = elapsed()
            delay(100)
        }
    }

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Landscape phones: smaller digits, to leave room for the target and pre-infusion lines.
    val digits = if (LocalConfiguration.current.screenHeightDp < 500) 80.sp else 160.sp
    BackHandler(onBack = onCancel)
    // Not a Dialog: its window starts below the status bar, which pushes the Stop button off the bottom.
    Surface(Modifier.fillMaxSize(), color = Brand.Header) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("$seconds", style = MaterialTheme.typography.headlineLarge.copy(fontSize = digits, lineHeight = digits), color = Color.White)
                timerHint(seconds, target?.targetTimeMinSec, target?.targetTimeMaxSec)?.let {
                    Text(it, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                }
                preinfusion?.let {
                    Text("Préinfusion : ${it.fmtShot()}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
            if (preinfusion == null) {
                TextButton(onClick = { preinfusion = elapsed() }, Modifier.height(64.dp)) {
                    Text("Fin de préinfusion", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }
            Button(
                onClick = { onStop(preinfusion, elapsed()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Card, contentColor = Brand.Terracotta),
            ) { Text("Stop", style = MaterialTheme.typography.headlineLarge) }
        }
    }
}

private fun timerHint(seconds: Int, min: Int?, max: Int?): String? = when {
    min == null && max == null -> null
    min != null && seconds < min -> "Cible dans ${min - seconds} s"
    max != null && seconds > max -> "Cible dépassée de ${seconds - max} s"
    else -> "Dans la cible"
}
