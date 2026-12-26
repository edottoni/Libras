@file:OptIn(ExperimentalMaterial3Api::class)

package br.com.estudos.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.estudos.app.ui.components.BitmapCache
import br.com.estudos.app.ui.fx.SquashSwitch

@Composable
fun SettingsScreen(onBack: () -> Unit, onTransfer: () -> Unit, onHelp: () -> Unit) {
    val context = LocalContext.current
    var cacheKb by remember { mutableIntStateOf(BitmapCache.usedKb()) }
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (e: Exception) {
            ""
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Aparência", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.values().forEach { mode ->
                            FilterChip(
                                selected = LibSettings.themeMode == mode,
                                onClick = { LibSettings.updateThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Animações extras", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Explosão verde ao acertar, X ao errar, arrastar para continuar e transições. " +
                                    "Desligue se preferir o app mais simples ou para economizar bateria.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SquashSwitch(
                            checked = LibSettings.extraAnimations,
                            onCheckedChange = { LibSettings.updateExtraAnimations(it) }
                        )
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Seus dados", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onTransfer, modifier = Modifier.fillMaxWidth()) { Text("Importar e exportar") }
                    OutlinedButton(onClick = onHelp, modifier = Modifier.fillMaxWidth()) { Text("Ajuda e formato do TXT") }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Memória", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "As imagens são carregadas só quando aparecem na tela e em tamanho reduzido. " +
                            "Quando o aparelho precisa de memória, o app libera as imagens guardadas sozinho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Imagens em memória agora: ${cacheKb / 1024} MB", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            BitmapCache.clear()
                            cacheKb = BitmapCache.usedKb()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Liberar memória agora") }
                }
            }
            if (version.isNotBlank()) {
                Text(
                    "Lib · versão $version · tudo fica salvo só no seu aparelho",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
