package br.com.estudos.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.estudos.app.ui.fx.rememberFxEnabled

/** Ícones desenhados em vetor (sem emojis), no estilo da tela de referência. */
object LibIcons {
    private fun build(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    private val ink = SolidColor(Color.Black)

    val Home: ImageVector by lazy {
        build("LibHome") {
            path(fill = ink, stroke = ink, strokeLineWidth = 1.4f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2.8f)
                lineTo(2.2f, 11.4f)
                lineTo(5f, 11.4f)
                verticalLineTo(20.5f)
                horizontalLineTo(10f)
                verticalLineTo(14.5f)
                horizontalLineTo(14f)
                verticalLineTo(20.5f)
                horizontalLineTo(19f)
                verticalLineTo(11.4f)
                lineTo(21.8f, 11.4f)
                close()
            }
        }
    }

    val Bars: ImageVector by lazy {
        build("LibBars") {
            path(fill = ink, stroke = ink, strokeLineWidth = 1.6f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 12.5f); lineTo(8f, 12.5f); lineTo(8f, 19.5f); lineTo(4.5f, 19.5f); close()
                moveTo(10.25f, 4.5f); lineTo(13.75f, 4.5f); lineTo(13.75f, 19.5f); lineTo(10.25f, 19.5f); close()
                moveTo(16f, 8.5f); lineTo(19.5f, 8.5f); lineTo(19.5f, 19.5f); lineTo(16f, 19.5f); close()
            }
        }
    }

    val Book: ImageVector by lazy {
        build("LibBook") {
            path(fill = ink, stroke = ink, strokeLineWidth = 0.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11.4f, 6.2f)
                curveTo(9.9f, 4.9f, 7.6f, 4.3f, 3.6f, 4.3f)
                verticalLineTo(18.2f)
                curveTo(7.4f, 18.2f, 9.8f, 18.9f, 11.4f, 20.2f)
                close()
                moveTo(12.6f, 6.2f)
                curveTo(14.1f, 4.9f, 16.4f, 4.3f, 20.4f, 4.3f)
                verticalLineTo(18.2f)
                curveTo(16.6f, 18.2f, 14.2f, 18.9f, 12.6f, 20.2f)
                close()
            }
        }
    }

    val Cap: ImageVector by lazy {
        build("LibCap") {
            path(fill = ink, stroke = ink, strokeLineWidth = 0.8f, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                lineTo(1.8f, 8.8f)
                lineTo(12f, 14.1f)
                lineTo(19.9f, 10f)
                verticalLineTo(16f)
                horizontalLineTo(21.8f)
                verticalLineTo(8.8f)
                close()
                moveTo(5.4f, 12.6f)
                verticalLineTo(16.8f)
                curveTo(5.4f, 18.5f, 8.4f, 20.2f, 12f, 20.2f)
                curveTo(15.6f, 20.2f, 18.6f, 18.5f, 18.6f, 16.8f)
                verticalLineTo(12.6f)
                lineTo(12f, 16f)
                close()
            }
        }
    }
}

private val TabIcons: List<ImageVector> get() = listOf(LibIcons.Home, LibIcons.Bars, LibIcons.Book, LibIcons.Cap)
private val TabLabels = listOf("Início", "Sinais", "Gramática", "Teoria")

/**
 * Barra de navegação inferior flutuante: só ícones, centralizada, com um "pílula" que desliza até a aba escolhida
 * (tap pill glide). Os nomes das abas ficam disponíveis para leitores de tela.
 */
@Composable
fun LibNavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val fx = rememberFxEnabled()
    val shape = RoundedCornerShape(32.dp)
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val pill = MaterialTheme.colorScheme.primaryContainer
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 12.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(shape)
                .background(container)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .padding(6.dp)
        ) {
            val itemWidth = maxWidth / 4
            val pillX by animateDpAsState(
                targetValue = itemWidth * selected,
                animationSpec = if (fx) spring(dampingRatio = 0.72f, stiffness = 420f) else snap(),
                label = "navPill"
            )
            Box(
                Modifier
                    .offset(x = pillX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(pill)
            )
            Row(Modifier.fillMaxSize()) {
                TabIcons.forEachIndexed { index, icon ->
                    val tint by animateColorAsState(
                        if (index == selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "navTint"
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .semantics { contentDescription = TabLabels[index] }
                            .clickable(role = Role.Tab) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = TabLabels[index], tint = tint, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
    }
}
