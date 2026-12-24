@file:OptIn(ExperimentalMaterial3Api::class)

package br.com.estudos.app.ui.home

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import br.com.estudos.app.data.ImportAction
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.estudos.app.data.CourseEntity
import br.com.estudos.app.data.plural
import br.com.estudos.app.domain.txt.Severity
import br.com.estudos.app.ui.fx.ProgressButton
import br.com.estudos.app.ui.components.ConfirmDialog
import br.com.estudos.app.ui.components.EntryCard
import br.com.estudos.app.ui.components.MenuAction
import br.com.estudos.app.ui.components.NameCoverDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransferScreen(vm: HomeViewModel, onBack: () -> Unit) {
    val courses by vm.courses.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val zipPreview by vm.zipPreview.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    var showExport by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.export(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.onZipPicked(uri)
    }
    val isBusy = busy != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importar e exportar") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (busy != null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(busy.orEmpty(), style = MaterialTheme.typography.labelMedium)
            }
            Text("Backup em ZIP", style = MaterialTheme.typography.titleMedium)
            Text(
                "O ZIP leva a Teoria (pastas, textos, vídeos com miniatura e título, exercícios e mídias), os Sinais e a " +
                    "Gramática, com um manifesto que confere o tamanho e o SHA-256 das mídias.",
                style = MaterialTheme.typography.bodyMedium
            )
            ProgressButton(
                text = "Exportar (ZIP)",
                running = isBusy,
                onClick = { showExport = true },
                enabled = !courses.isNullOrEmpty()
            )
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Importar ZIP") }
            Text(
                "Importar traz o conteúdo do ZIP como itens novos (sinais na biblioteca de Sinais, gramática em Gramática " +
                    "e o resto na Teoria). Para sinais que já existem, você escolhe: novo, ignorar, mesclar ou substituir. " +
                    "Pastas de pacotes antigos viram pastas da Teoria.",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "TXT: exercícios, sinais e gramática também podem ser exportados e importados em TXT dentro das respectivas telas.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    val allCourses = courses
    if (showExport && allCourses != null) {
        ExportDialog(
            courses = allCourses,
            onDismiss = { showExport = false },
            onConfirm = { ids ->
                showExport = false
                vm.setExportSelection(ids)
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                exportLauncher.launch("lib_$stamp.zip")
            }
        )
    }

    val zip = zipPreview
    if (zip != null) {
        val stats = zip.plan.stats
        var signPolicy by remember(zip) { mutableStateOf(ImportAction.NEW) }
        var confirmReplace by remember(zip) { mutableStateOf(false) }
        if (confirmReplace) {
            ConfirmDialog(
                title = "Substituir sinais existentes?",
                text = "Os sinais do ZIP que já existem (mesmo identificador, ou mesmo nome e contexto) terão " +
                    "significados, observações e mídias trocados pelos do ZIP. Essa ação não pode ser desfeita.",
                confirmLabel = "Substituir",
                onConfirm = {
                    confirmReplace = false
                    vm.confirmZipImport(signPolicy)
                },
                onDismiss = { confirmReplace = false },
                holdToConfirm = true
            )
        }
        AlertDialog(
            onDismissRequest = { vm.cancelZipImport() },
            title = { Text("Pré-visualização da importação") },
            text = {
                LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${plural(stats.courses, "pasta de primeiro nível", "pastas de primeiro nível")}, ${plural(stats.folders, "pasta", "pastas")}, " +
                                    "${plural(stats.exercises, "exercício", "exercícios")}, " +
                                    "${plural(stats.questions, "questão", "questões")} e " +
                                    plural(stats.media, "mídia", "mídias") + ".",
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (stats.signFolders > 0 || stats.grammarFolders > 0) {
                                Text(
                                    "Sinais: ${stats.signs} (${plural(stats.signMedia, "mídia", "mídias")}) em " +
                                        "${plural(stats.signFolders, "pasta", "pastas")}. Gramática: " +
                                        "${plural(stats.grammarSets, "exercício", "exercícios")} e " +
                                        "${plural(stats.grammarQuestions, "questão", "questões")} em " +
                                        "${plural(stats.grammarFolders, "pasta", "pastas")}.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                "Exercícios, teoria e gramática entram como itens NOVOS, com identificadores novos " +
                                    "(importar o mesmo ZIP duas vezes cria cópias). Sinais vão para a biblioteca de Sinais.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (stats.signs > 0) {
                                Text("Se um sinal do ZIP já existir:", style = MaterialTheme.typography.titleSmall)
                                ImportAction.values().forEach { action ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable { signPolicy = action },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = signPolicy == action, onClick = { signPolicy = action })
                                        Text(
                                            when (action) {
                                                ImportAction.NEW -> "Importar como novo (padrão)"
                                                ImportAction.IGNORE -> "Ignorar (manter o que já existe)"
                                                ImportAction.MERGE -> "Mesclar com o que já existe"
                                                ImportAction.REPLACE -> "Substituir (pede confirmação)"
                                            },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                            if (!zip.plan.canImport) {
                                Text(
                                    "Nada para importar. Veja os problemas abaixo e a tela de Ajuda.",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    if (zip.plan.issues.isNotEmpty()) {
                        item { Text("Problemas encontrados:", style = MaterialTheme.typography.titleSmall) }
                        items(zip.plan.issues) { issue ->
                            val kind = if (issue.severity == Severity.ERROR) "Erro" else "Aviso"
                            val line = if (issue.line > 0) " (linha ${issue.line})" else ""
                            Text(
                                "$kind — ${issue.where}$line: ${issue.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (issue.severity == Severity.ERROR) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (signPolicy == ImportAction.REPLACE && stats.signs > 0) confirmReplace = true else vm.confirmZipImport(signPolicy)
                    },
                    enabled = zip.plan.canImport
                ) { Text("Importar") }
            },
            dismissButton = { TextButton(onClick = { vm.cancelZipImport() }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ExportDialog(
    courses: List<CourseEntity>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var selected by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exportar áreas (ZIP)") },
        text = {
            Column {
                Text(
                    "Escolha as áreas. O ZIP terá uma pasta por área (Teoria, Sinais, Gramática) com os TXT, as mídias " +
                        "e as miniaturas dos vídeos.",
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(
                    onClick = {
                        selected = if (selected.size == courses.size) emptySet() else courses.map { it.id }.toSet()
                    }
                ) { Text(if (selected.size == courses.size) "Desmarcar todos" else "Selecionar todos") }
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(courses, key = { it.id }) { course ->
                        val checked = course.id in selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { selected = if (checked) selected - course.id else selected + course.id }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Text(course.name, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected.isNotEmpty(),
                onClick = { onConfirm(courses.map { it.id }.filter { it in selected }) }
            ) { Text("Escolher destino…") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
