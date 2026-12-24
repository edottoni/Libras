package br.com.estudos.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.estudos.app.ui.AppNav
import br.com.estudos.app.ui.LibSplash
import br.com.estudos.app.ui.settings.LibSettings
import br.com.estudos.app.ui.theme.LibTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as StudyApp
        setContent {
            LibTheme {
                var progress by remember { mutableFloatStateOf(0f) }
                var ready by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    val start = SystemClock.uptimeMillis()
                    app.warmUp { progress = it }
                    // Mostra a abertura por um tempo mínimo (curto) para a animação não "piscar".
                    val minimum = if (LibSettings.extraAnimations) 900L else 250L
                    val left = minimum - (SystemClock.uptimeMillis() - start)
                    if (left > 0) delay(left)
                    progress = 1f
                    delay(if (LibSettings.extraAnimations) 160L else 0L)
                    ready = true
                }
                Box(Modifier.fillMaxSize()) {
                    AppNav(app)
                    AnimatedVisibility(
                        visible = !ready,
                        exit = fadeOut(tween(350)) + scaleOut(tween(350), targetScale = 1.05f)
                    ) {
                        LibSplash(progress)
                    }
                }
            }
        }
    }
}
