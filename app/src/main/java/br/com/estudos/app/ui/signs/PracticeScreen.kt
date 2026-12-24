@file:OptIn(ExperimentalMaterial3Api::class)

package br.com.estudos.app.ui.signs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import br.com.estudos.app.ui.fx.AnswerEffect
import br.com.estudos.app.ui.fx.AnswerFx
import br.com.estudos.app.ui.fx.ContinueLayer
import br.com.estudos.app.ui.fx.OriginAwareDialog
import br.com.estudos.app.ui.fx.SwipeContinueHost
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.estudos.app.data.SignEntity
import br.com.estudos.app.domain.signs.PracticeContexts
import br.com.estudos.app.domain.signs.PracticeGroup
import br.com.estudos.app.domain.signs.PracticeMode
import br.com.estudos.app.domain.signs.PracticePlanner
import br.com.estudos.app.domain.signs.PracticeQuestion
import br.com.estudos.app.domain.signs.SignType
import kotlin.math.roundToInt

@Composable
fun PracticeScreen(vm: PracticeViewModel, onBack: () -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Praticar sinais", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (vm.loading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                when (vm.phase) {
                    PracticePhase.SETUP -> SetupView(vm)
                    PracticePhase.SESSION -> SessionView(vm)
                    PracticePhase.DONE -> DoneView(vm, onBack)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ configuração

@Composable
private fun SetupView(vm: PracticeViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(vm.folderName, style = MaterialTheme.typography.titleMedium)
        Text(
            "Escolha quantos sinais de cada grupo entram nesta prática (máximo de 50 por grupo). " +
                "Use as setas para ajustar de um em um. Sem escolher contexto, os sinais são sorteados entre todos os contextos.",
            style = MaterialTheme.typography.bodyMedium
        )
        PracticeGroup.values().forEach { group -> GroupSetup(vm, group) }

        Text("Modo de prática", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        ModeOption("Sinal → nome (vejo o sinal e escolho o nome)", vm.mode == PracticeMode.SIGN_TO_NAME) {
            vm.mode = PracticeMode.SIGN_TO_NAME
        }
        ModeOption("Nome → sinal (vejo o nome e escolho o sinal)", vm.mode == PracticeMode.NAME_TO_SIGN) {
            vm.mode = PracticeMode.NAME_TO_SIGN
        }
        ModeOption("Mesclado", vm.mode == PracticeMode.MIXED) { vm.mode = PracticeMode.MIXED }

        if (vm.totalSigns < 2) {
            Text(
                "Cadastre pelo menos 2 sinais nesta pasta para poder praticar.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Button(
            onClick = { vm.start() },
            enabled = vm.canStart,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Text("Começar (${vm.wantPractice + vm.wantNew + vm.wantStale + vm.wantCompound} sinais)")
        }
    }
}

@Composable
private fun GroupSetup(vm: PracticeViewModel, group: PracticeGroup) {
    val available = vm.availableFor(group)
    val max = PracticePlanner.maxFor(available)
    val value = vm.wantFor(group).coerceIn(0, max)
    val selected = vm.selectedContexts(group)
    val options = vm.contextOptions(group)
    var showContexts by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Text(group.title, style = MaterialTheme.typography.titleSmall)
        Text(
            if (max == 0) "Nenhum sinal neste grupo" else "$value de $max (disponíveis: $available)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Sem sinais no grupo: barra cinza e sem arrastar (enabled = false).
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.adjustWant(group, -1) }, enabled = max > 0 && value > 0) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Diminuir um sinal")
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { vm.setWant(group, it.roundToInt()) },
                valueRange = 0f..max.coerceAtLeast(1).toFloat(),
                steps = (max - 1).coerceAtLeast(0),
                enabled = max > 0,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.adjustWant(group, 1) }, enabled = max > 0 && value < max) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Aumentar um sinal")
            }
        }
        TextButton(
            onClick = { showContexts = true },
            enabled = options.isNotEmpty(),
            modifier = Modifier.onGloballyPositioned { origin = it.boundsInWindow().center }
        ) {
            Text(
                if (selected.isEmpty()) "Escolher contexto (aleatório entre todos)"
                else "Contextos: " + options.filter { it.key in selected }.joinToString(", ") { it.label },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (showContexts) {
        ContextPickerDialog(
            title = group.title,
            options = options,
            selected = selected,
            origin = origin,
            onConfirm = { keys ->
                vm.setContexts(group, keys)
                showContexts = false
            },
            onDismiss = { showContexts = false }
        )
    }
}

/** Janela para escolher quantos contextos quiser. Nenhum marcado = todos. */
/** Janela para escolher quantos contextos quiser. Nenhum marcado = todos. Cresce a partir do botão que a abriu. */
@Composable
private fun ContextPickerDialog(
    title: String,
    options: List<PracticeContexts.Option>,
    selected: Set<String>,
    origin: Offset?,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var chosen by remember { mutableStateOf(selected) }
    OriginAwareDialog(origin = origin, onDismiss = onDismiss) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Contextos: $title", style = MaterialTheme.typography.titleMedium)
            Text(
                "Marque um ou mais contextos. Sem nenhum marcado, vale todos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    val checked = option.key in chosen
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            chosen = if (checked) chosen - option.key else chosen + option.key
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { chosen = if (it) chosen + option.key else chosen - option.key }
                        )
                        Text(option.label + " (" + option.count + ")", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { chosen = emptySet() }) { Text("Limpar") }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                TextButton(onClick = { onConfirm(chosen) }) { Text("Pronto") }
            }
        }
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onSelect), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

// ------------------------------------------------------------------ sessão

@Composable
private fun SessionView(vm: PracticeViewModel) {
    val question = vm.current ?: return
    SwipeContinueHost(
        enabled = vm.awaitingContinue,
        onContinue = { vm.continueNext() },
        modifier = Modifier.fillMaxSize()
    ) { requestContinue ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Sinal ${vm.index + 1} de ${vm.questions.size}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                if (!vm.showIntro && !vm.awaitingContinue) {
                    TextButton(onClick = { vm.skip() }) { Text("Pular") }
                }
            }
            LevelBar(vm.index.toFloat() / vm.questions.size, Modifier.fillMaxWidth())

            if (vm.showIntro) {
                IntroView(vm, question)
            } else if (question.composite != null) {
                CompositePractice(vm, question, requestContinue)
            } else if (question.direction == PracticeMode.SIGN_TO_NAME) {
                SignToName(vm, question, requestContinue)
            } else {
                NameToSign(vm, question, requestContinue)
            }
        }
    }
}

private fun effectFor(vm: PracticeViewModel, key: String): AnswerEffect = when {
    vm.awaitingContinue && key == vm.correctKey -> AnswerEffect.CORRECT
    key in vm.wrongIds -> AnswerEffect.WRONG
    else -> AnswerEffect.NONE
}

@Composable
private fun ColumnScope.IntroView(vm: PracticeViewModel, question: PracticeQuestion) {
    val sign = question.sign
    Text("Sinal novo", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    SignMediaPager(vm.mediaBySign[sign.id].orEmpty(), Modifier.align(Alignment.CenterHorizontally))
    Text(sign.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(
        listOfNotNull(
            SignType.from(sign.type).label,
            sign.contextText.trim().ifEmpty { null }
        ).joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text("Observe o sinal e depois responda à pergunta.", style = MaterialTheme.typography.bodyMedium)
    Button(onClick = { vm.continueFromIntro() }, modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
}

/** Sinal composto: mídia em cima e 4 combinações de componentes; só uma está certa. */
@Composable
private fun ColumnScope.CompositePractice(vm: PracticeViewModel, question: PracticeQuestion, onContinue: () -> Unit) {
    val composite = question.composite ?: return
    SignMediaPager(vm.mediaBySign[question.sign.id].orEmpty(), Modifier.align(Alignment.CenterHorizontally))
    Text("Este é um sinal composto. Quais sinais o formam, nesta ordem?", style = MaterialTheme.typography.titleMedium)
    ContinueLayer(active = vm.awaitingContinue, onContinue = onContinue) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            composite.options.forEachIndexed { i, ids ->
                val key = "c$i"
                AnswerFx(effectFor(vm, key), Modifier.fillMaxWidth(), CircleShape) {
                    OutlinedButton(
                        onClick = { vm.chooseComposite(i) },
                        enabled = key !in vm.wrongIds && (!vm.awaitingContinue || key == vm.correctKey),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ids.joinToString(" + ") { vm.labelOf(it) }, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Sinal > nome: mídia em cima e 4 nomes embaixo; o errado ganha um X e o certo mostra o botão Continuar. */
@Composable
private fun ColumnScope.SignToName(vm: PracticeViewModel, question: PracticeQuestion, onContinue: () -> Unit) {
    SignMediaPager(vm.mediaBySign[question.sign.id].orEmpty(), Modifier.align(Alignment.CenterHorizontally))
    Text("Qual é o nome deste sinal?", style = MaterialTheme.typography.titleMedium)
    ContinueLayer(active = vm.awaitingContinue, onContinue = onContinue) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            question.options.forEach { option ->
                AnswerFx(effectFor(vm, option.id), Modifier.fillMaxWidth(), CircleShape) {
                    OutlinedButton(
                        onClick = { vm.choose(option) },
                        enabled = option.id !in vm.wrongIds && (!vm.awaitingContinue || option.id == vm.correctKey),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(option.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Nome > sinal: nome em cima e a mídia de 4 sinais embaixo (2 por linha). */
@Composable
private fun NameToSign(vm: PracticeViewModel, question: PracticeQuestion, onContinue: () -> Unit) {
    Text("Qual é o sinal de:", style = MaterialTheme.typography.titleMedium)
    Text(question.sign.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
    ContinueLayer(active = vm.awaitingContinue, onContinue = onContinue) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            question.options.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { option ->
                        SignTile(vm, option, Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SignTile(vm: PracticeViewModel, option: SignEntity, modifier: Modifier) {
    val wrong = option.id in vm.wrongIds
    val first = vm.mediaBySign[option.id].orEmpty().firstOrNull()
    AnswerFx(effectFor(vm, option.id), modifier.aspectRatio(1f), MaterialTheme.shapes.medium) {
        Card(Modifier.fillMaxSize().alpha(if (wrong) 0.55f else 1f)) {
            Box(Modifier.fillMaxSize()) {
                if (first != null) {
                    SignMediaContent(first, Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium))
                }
                // Camada de toque por cima da mídia (o vídeo não captura o toque).
                Box(Modifier.fillMaxSize().clickable(enabled = !wrong && !vm.awaitingContinue) { vm.choose(option) })
            }
        }
    }
}

// ------------------------------------------------------------------ fim

@Composable
private fun DoneView(vm: PracticeViewModel, onBack: () -> Unit) {
    val total = vm.questions.size - vm.skippedCount
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(if (vm.skippedCount > 0) "Prática pausada" else "Prática concluída!", style = MaterialTheme.typography.headlineSmall)
        Text(
            if (total > 0) {
                "Você acertou $total de $total sinais; ${vm.firstTryCorrect} de primeira."
            } else {
                "Nenhuma pergunta foi respondida nesta rodada."
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        if (vm.skippedCount > 0) {
            Text(
                "${vm.skippedCount} ${if (vm.skippedCount == 1) "pergunta foi pulada" else "perguntas foram puladas"}.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Button(onClick = { vm.redoSkipped() }, modifier = Modifier.fillMaxWidth()) {
                Text("Fazer questões puladas (${vm.skippedCount})")
            }
        }
        if (vm.learnedNow > 0) {
            Text(
                "${if (vm.learnedNow == 1) "1 sinal passou" else "${vm.learnedNow} sinais passaram"} a contar como aprendido(s).",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
        if (vm.skippedCount > 0) {
            OutlinedButton(onClick = { vm.backToSetup() }, modifier = Modifier.fillMaxWidth()) { Text("Praticar novamente") }
        } else {
            Button(onClick = { vm.backToSetup() }, modifier = Modifier.fillMaxWidth()) { Text("Praticar novamente") }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
    }
}
