package br.com.estudos.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.estudos.app.R
import br.com.estudos.app.ui.fx.rememberFxEnabled

/** Tela de abertura: logo pulsando e barra de progresso enquanto o banco abre. */
@Composable
fun LibSplash(progress: Float, modifier: Modifier = Modifier) {
    val fx = rememberFxEnabled()
    val pulse = if (fx) {
        val transition = rememberInfiniteTransition(label = "splashLogo")
        transition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "splashPulse"
        ).value
    } else {
        1f
    }
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), tween(if (fx) 260 else 0), label = "splashProgress")
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF241A66), Color(0xFF0A0A1C)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(
                painter = painterResource(R.drawable.lib_logo),
                contentDescription = "Lib",
                modifier = Modifier.size(120.dp).graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
            )
            Text("Lib", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
            Text("Aprenda. Pratique. Comunique-se.", color = Color(0xFFB8B5E0), fontSize = 14.sp)
            LinearProgressIndicator(
                progress = { shown },
                modifier = Modifier.width(190.dp).clip(RoundedCornerShape(50)),
                color = Color(0xFF9B87FF),
                trackColor = Color(0x33FFFFFF)
            )
        }
    }
}
