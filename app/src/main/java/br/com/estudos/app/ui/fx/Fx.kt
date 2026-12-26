package br.com.estudos.app.ui.fx

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.estudos.app.ui.settings.LibSettings
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/** Cores dos efeitos de resposta. */
object FxColors {
    val Green = Color(0xFF3DDC84)
    val GreenDeep = Color(0xFF2E7D32)
    val Red = Color(0xFFFF5252)
}

/**
 * true quando as animações extras podem rodar: a opção em Configurações está ligada
 * e o sistema não está com as animações desativadas (Opções do desenvolvedor / economia de energia).
 */
@Composable
fun rememberFxEnabled(): Boolean {
    val context = LocalContext.current
    val systemOff = remember {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (e: Exception) {
            false
        }
    }
    return LibSettings.extraAnimations && !systemOff
}

private fun easeOut(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c) * (1f - c)
}

// ====================================================================== resposta: acerto e erro

enum class AnswerEffect { NONE, CORRECT, WRONG }

/**
 * Envolve uma alternativa e mostra o efeito do resultado.
 *  - CORRECT: contorno verde e uma explosão bem leve de partículas verdes.
 *  - WRONG: leve zoom na alternativa; depois um X vermelho "cai" no centro (como um dardo visto de frente),
 *    o zoom volta ao normal acompanhando o X e a alternativa ganha um contorno vermelho leve.
 * Com as animações extras desligadas, só aparecem o contorno e o X, sem movimento.
 */
@Composable
fun AnswerFx(
    effect: AnswerEffect,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    content: @Composable () -> Unit
) {
    val fx = rememberFxEnabled()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(effect, fx) {
        when {
            effect == AnswerEffect.NONE -> progress.snapTo(0f)
            !fx -> progress.snapTo(1f)
            else -> {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(if (effect == AnswerEffect.WRONG) 560 else 700, easing = LinearEasing))
            }
        }
    }
    val wrong = effect == AnswerEffect.WRONG
    val outline = when (effect) {
        AnswerEffect.WRONG -> FxColors.Red
        AnswerEffect.CORRECT -> FxColors.Green
        AnswerEffect.NONE -> Color.Transparent
    }
    Box(
        modifier.graphicsLayer {
            val p = progress.value
            val s = if (wrong && fx) {
                if (p < 0.3f) 1f + 0.06f * (p / 0.3f) else 1.06f - 0.06f * easeOut((p - 0.3f) / 0.7f)
            } else {
                1f
            }
            scaleX = s
            scaleY = s
        }
    ) {
        content()
        if (effect != AnswerEffect.NONE) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = if (fx) progress.value.coerceIn(0f, 1f) else 1f }
                    .border(2.dp, outline, shape)
            )
        }
        if (wrong) {
            Canvas(
                Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
                    .graphicsLayer {
                        val q = ((progress.value - 0.3f) / 0.7f).coerceIn(0f, 1f)
                        val s = if (fx) 1f + 0.9f * (1f - easeOut(q)) else 1f
                        scaleX = s
                        scaleY = s
                        alpha = if (fx) minOf(1f, q * 2.5f) else 1f
                    }
            ) {
                val stroke = 5.dp.toPx()
                val pad = size.minDimension * 0.18f
                drawLine(FxColors.Red, Offset(pad, pad), Offset(size.width - pad, size.height - pad), stroke, StrokeCap.Round)
                drawLine(FxColors.Red, Offset(size.width - pad, pad), Offset(pad, size.height - pad), stroke, StrokeCap.Round)
            }
        }
        if (effect == AnswerEffect.CORRECT && fx) {
            Canvas(Modifier.matchParentSize()) {
                val q = progress.value
                if (q < 1f) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val e = easeOut(q)
                    val count = 16
                    for (i in 0 until count) {
                        val angle = (2.0 * PI * i / count).toFloat() + (i % 3) * 0.11f
                        val reach = 44.dp.toPx() + 22.dp.toPx() * (i % 3)
                        val d = reach * e
                        val x = cx + cos(angle) * d * 1.7f
                        val y = cy + sin(angle) * d
                        val a = (1f - q).coerceIn(0f, 1f)
                        drawCircle(FxColors.Green, radius = (3.4f - 1.6f * q).dp.toPx(), center = Offset(x, y), alpha = a)
                    }
                    drawCircle(
                        FxColors.Green,
                        radius = 18.dp.toPx() + 70.dp.toPx() * e,
                        center = Offset(cx, cy),
                        alpha = (1f - q) * 0.25f,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }
    }
}

// ====================================================================== continuar sobre as respostas

/** Tira a cor do conteúdo (amount de 0 a 1; 1 = cinza). */
fun Modifier.desaturate(amount: Float): Modifier =
    if (amount <= 0.01f) {
        this
    } else {
        this.drawWithCache {
            val paint = Paint().apply {
                colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1f - amount) })
            }
            onDrawWithContent {
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
                    drawContent()
                    canvas.restore()
                }
            }
        }
    }

/**
 * Mostra o botão "Continuar" depois de uma resposta.
 *  - [dimBehind] = true (acertou): depois da explosão verde, as respostas ficam cinzas e com blur
 *    (o blur só existe no Android 12 ou mais novo) e o botão aparece por cima delas.
 *  - [dimBehind] = false: o botão aparece acima das respostas, sem escurecer nada.
 * Enquanto [active], toques nas respostas são bloqueados.
 */
@Composable
fun ContinueLayer(
    active: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Continuar",
    dimBehind: Boolean = true,
    content: @Composable () -> Unit
) {
    val fx = rememberFxEnabled()
    val dimTarget = if (active && dimBehind) 1f else 0f
    val dim by animateFloatAsState(
        targetValue = dimTarget,
        animationSpec = tween(if (fx) 300 else 0, delayMillis = if (fx && dimTarget > 0f) 450 else 0),
        label = "continueDim"
    )
    val showButton = active && (!fx || !dimBehind || dim > 0.4f)
    Column(modifier) {
        if (!dimBehind) {
            AnimatedVisibility(visible = showButton, enter = if (fx) fadeIn() + scaleIn(initialScale = 0.85f) else fadeIn(tween(0))) {
                Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) { Text(label) }
            }
        }
        DimmedAnswers(
            active = active,
            dimBehind = dimBehind,
            fx = fx,
            dim = dim,
            showButton = showButton,
            label = label,
            onContinue = onContinue,
            content = content
        )
    }
}

/**
 * Respostas (com cinza e blur quando [dimBehind]) e, por cima, o botão "Continuar".
 * Fica numa função própria para que o Box não herde o escopo do Column (o AnimatedVisibility do Column não pode ser usado aqui).
 */
@Composable
private fun DimmedAnswers(
    active: Boolean,
    dimBehind: Boolean,
    fx: Boolean,
    dim: Float,
    showButton: Boolean,
    label: String,
    onContinue: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(Modifier.fillMaxWidth()) {
        val blurRadius = if (fx) (7f * dim).dp else 0.dp
        Box(
            Modifier
                .desaturate(if (fx) dim else 0f)
                .then(if (blurRadius.value > 0.1f) Modifier.blur(blurRadius) else Modifier)
                .alpha(1f - 0.35f * (if (active && dimBehind) maxOf(dim, if (fx) 0f else 1f) else 0f))
        ) { content() }
        if (active) {
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
        }
        if (dimBehind) {
            AnimatedVisibility(
                visible = showButton,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
                enter = if (fx) fadeIn() + scaleIn(initialScale = 0.85f) else fadeIn(tween(0))
            ) {
                Button(onClick = onContinue) { Text(label) }
            }
        }
    }
}

// ====================================================================== arrastar para continuar

/** Resistência progressiva (como nas notificações do One UI): começa 1:1 e vai ficando mais "pesado". */
internal fun resistDrag(raw: Float, width: Float): Float {
    val limit = width * 0.6f
    val shown = limit * (1f - exp(-abs(raw) / limit))
    return if (raw < 0f) -shown else shown
}

/**
 * Envolve a tela da questão. Quando [enabled] (a pergunta já foi respondida), o usuário pode arrastar a tela
 * para o lado, com resistência progressiva e uma pequena inclinação; passando de ~30% da largura (ou com um
 * arremesso rápido) a tela sai e [onContinue] é chamado. O botão "Continuar" usa o mesmo movimento
 * por meio de `requestContinue`. A tela nova entra deslizando pelo lado oposto.
 */
@Composable
fun SwipeContinueHost(
    enabled: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (requestContinue: () -> Unit) -> Unit
) {
    val fx = rememberFxEnabled()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1080f) }
    var raw by remember { mutableFloatStateOf(0f) }
    val latest by rememberUpdatedState(onContinue)

    fun finish(direction: Float) {
        scope.launch {
            if (!fx) {
                latest()
                return@launch
            }
            offset.animateTo(direction * width, tween(220, easing = FastOutLinearInEasing))
            latest()
            raw = 0f
            offset.snapTo(-direction * width)
            offset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    val dragState = rememberDraggableState { delta ->
        raw += delta
        scope.launch { offset.snapTo(resistDrag(raw, width)) }
    }
    val dragModifier = if (enabled && fx) {
        Modifier.draggable(
            state = dragState,
            orientation = Orientation.Horizontal,
            onDragStopped = { velocity ->
                val commit = abs(raw) > width * 0.30f || abs(velocity) > 1800f
                if (commit && raw != 0f) {
                    finish(if (raw < 0f) -1f else 1f)
                } else {
                    raw = 0f
                    offset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 300f))
                }
            }
        )
    } else {
        Modifier
    }

    Box(
        modifier
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .then(dragModifier)
            .graphicsLayer {
                val o = offset.value
                translationX = o
                rotationZ = (o / width) * 7f
                alpha = 1f - minOf(0.35f, abs(o) / width * 0.5f)
            }
    ) {
        content { finish(-1f) }
    }
}

// ====================================================================== esqueleto (skeleton handoff)

/** Bloco cinza com brilho passando, para mostrar enquanto os dados carregam. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(14.dp)) {
    val fx = rememberFxEnabled()
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.outlineVariant
    val shift = if (fx) {
        val transition = rememberInfiniteTransition(label = "skeleton")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "skeletonShift"
        ).value
    } else {
        0.5f
    }
    Box(
        modifier.clip(shape).drawBehind {
            val w = size.width.coerceAtLeast(1f)
            val x = (shift * 2f - 0.5f) * w
            drawRect(Brush.horizontalGradient(listOf(base, highlight, base), startX = x, endX = x + w * 0.6f))
        }
    )
}

// ====================================================================== segurar para confirmar

/**
 * Botão de ação destrutiva: é preciso segurar até a barra encher. Soltar antes cancela.
 * Para leitores de tela, um toque duplo confirma direto.
 */
@Composable
fun HoldToConfirmButton(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 1100,
    color: Color = MaterialTheme.colorScheme.error
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(onConfirm)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .height(44.dp)
            .clip(shape)
            .border(1.5.dp, color, shape)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = "$label. Segure para confirmar."
                onClick(label = label) {
                    latest()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val job = scope.launch {
                            progress.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                            latest()
                            progress.snapTo(0f)
                        }
                        tryAwaitRelease()
                        if (job.isActive) {
                            job.cancel()
                            scope.launch { progress.animateTo(0f, tween(180)) }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    scaleX = progress.value
                }
                .background(color.copy(alpha = 0.28f))
                .align(Alignment.CenterStart)
        )
        Text(label, color = color, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp))
    }
}

// ====================================================================== interruptor com "squash"

/** Interruptor cujo botão estica ao se mover e volta ao tamanho normal (toggle squash). */
@Composable
fun SquashSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val fx = rememberFxEnabled()
    val p by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (fx) spring(dampingRatio = 0.55f, stiffness = 320f) else tween(0),
        label = "squashSwitch"
    )
    val trackOn = MaterialTheme.colorScheme.primary
    val trackOff = MaterialTheme.colorScheme.outline
    val thumbColor = MaterialTheme.colorScheme.onPrimary
    val track = Color(
        red = trackOff.red + (trackOn.red - trackOff.red) * p.coerceIn(0f, 1f),
        green = trackOff.green + (trackOn.green - trackOff.green) * p.coerceIn(0f, 1f),
        blue = trackOff.blue + (trackOn.blue - trackOff.blue) * p.coerceIn(0f, 1f)
    )
    val trackWidth = 56.dp
    val padding = 4.dp
    val baseThumb = 24.dp
    Box(
        modifier
            .size(width = trackWidth, height = 32.dp)
            .clip(CircleShape)
            .background(track)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
    ) {
        val stretch = (1f - abs(2f * p.coerceIn(0f, 1f) - 1f)).coerceIn(0f, 1f)
        val thumbWidth = baseThumb + 12.dp * stretch
        val travel = trackWidth - padding * 2 - thumbWidth
        Box(
            Modifier
                .offset(x = padding + travel * p.coerceIn(0f, 1f), y = padding)
                .size(width = thumbWidth, height = baseThumb)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

// ====================================================================== botão que vira progresso

/** Botão que encolhe e vira um círculo de progresso enquanto a ação roda (button to progress). */
@Composable
fun ProgressButton(
    text: String,
    running: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val fx = rememberFxEnabled()
    val fraction by animateFloatAsState(
        targetValue = if (running && fx) 0.16f else 1f,
        animationSpec = tween(if (fx) 280 else 0),
        label = "progressButton"
    )
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Button(
            onClick = onClick,
            enabled = enabled && !running,
            modifier = Modifier.fillMaxWidth(fraction).height(48.dp),
            contentPadding = if (running && fx) PaddingValues(0.dp) else PaddingValues(horizontal = 24.dp, vertical = 8.dp)
        ) {
            if (running && fx) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = LocalContentColor.current)
            } else {
                Text(text)
            }
        }
    }
}

// ====================================================================== menu que nasce do botão

/**
 * Janela que cresce a partir do ponto de origem (o botão que a abriu) — origin aware menu.
 * [origin] é o centro do botão em coordenadas da janela (use `boundsInWindow().center`).
 */
@Composable
fun OriginAwareDialog(origin: Offset?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val fx = rememberFxEnabled()
    val anim = remember { Animatable(if (fx) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (fx) anim.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 380f))
    }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .onGloballyPositioned { bounds = it.boundsInWindow() }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                    .graphicsLayer {
                        val p = anim.value
                        val s = 0.55f + 0.45f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                        val b = bounds
                        val o = origin
                        transformOrigin = if (b != null && o != null && b.width > 0f && b.height > 0f) {
                            TransformOrigin((o.x - b.left) / b.width, (o.y - b.top) / b.height)
                        } else {
                            TransformOrigin.Center
                        }
                    },
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp
            ) { content() }
        }
    }
}

/** Botão grande com degradê roxo (ação principal da tela inicial). */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: @Composable (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .height(60.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF9B87FF), Color(0xFF6A4DF4))))
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) leading()
            Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}
