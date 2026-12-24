package br.com.estudos.app.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.estudos.app.R
import br.com.estudos.app.data.plural
import br.com.estudos.app.ui.components.LibIcons
import br.com.estudos.app.ui.fx.GradientButton
import br.com.estudos.app.ui.fx.SkeletonBlock
import br.com.estudos.app.ui.fx.rememberFxEnabled

/** Aba "Início": logo, resumo dos sinais, botão de praticar, atalhos, sinal do dia, revisão e favoritos. */
@Composable
fun LibHomeScreen(
    vm: LibHomeViewModel,
    onOpenTab: (Int) -> Unit,
    onOpenSign: (String) -> Unit,
    onPractice: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReview: () -> Unit,
    onPracticeSign: (String) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val fx = rememberFxEnabled()
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceContainerLow)))
    ) {
        // Skeleton handoff: os blocos cinza dão lugar ao conteúdo com uma transição suave.
        Crossfade(targetState = state.loading, animationSpec = tween(if (fx) 320 else 0), label = "homeHandoff") { loading ->
            LazyColumn(
                Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") { Header(onOpenSettings) }
                if (loading) {
                    item(key = "sk-summary") { SkeletonBlock(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(24.dp)) }
                    item(key = "sk-practice") { SkeletonBlock(Modifier.fillMaxWidth().height(60.dp), RoundedCornerShape(30.dp)) }
                    item(key = "sk-pills") { SkeletonBlock(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(24.dp)) }
                    item(key = "sk-card") { SkeletonBlock(Modifier.fillMaxWidth().height(110.dp), RoundedCornerShape(24.dp)) }
                } else {
                    item(key = "summary") {
                        Card(Modifier.fillMaxWidth().clickable { onOpenTab(1) }, shape = RoundedCornerShape(24.dp)) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF6A4DF4), Color(0xFF3B2FA3)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(LibIcons.Bars, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Seus sinais", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        plural(state.signCount, "sinal cadastrado", "sinais cadastrados") + " • " +
                                            plural(state.learnedCount, "aprendido", "aprendidos"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item(key = "practice") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GradientButton(
                                text = "Praticar sinais",
                                onClick = onPractice,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = state.signCount > 0,
                                leading = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White) }
                            )
                            if (state.signCount == 0) {
                                Text(
                                    "Cadastre sinais para começar a praticar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item(key = "areas") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Pill("Sinais", LibIcons.Bars, Modifier.weight(1f)) { onOpenTab(1) }
                            Pill("Gramática", LibIcons.Book, Modifier.weight(1f)) { onOpenTab(2) }
                            Pill("Teoria", LibIcons.Cap, Modifier.weight(1f)) { onOpenTab(3) }
                        }
                    }
                    item(key = "sign-of-day") {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Sinal do dia", style = MaterialTheme.typography.titleMedium)
                                val day = state.signOfDay
                                if (day == null) {
                                    Text(
                                        "Cadastre o primeiro sinal para ver um sinal por dia aqui.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(onClick = { onOpenTab(1) }, modifier = Modifier.fillMaxWidth()) { Text("Ir para Sinais") }
                                } else {
                                    Text(day.name, style = MaterialTheme.typography.headlineSmall)
                                    state.signOfDayReason?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onOpenSign(day.id) }, modifier = Modifier.weight(1f)) { Text("Ver sinal") }
                                        Button(onClick = { onPracticeSign(day.id) }, modifier = Modifier.weight(1f)) { Text("Praticar") }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "review") {
                        Card(Modifier.fillMaxWidth().clickable { onOpenReview() }, shape = RoundedCornerShape(24.dp)) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Revisar agora", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (state.reviewCount == 0) {
                                            "Nenhum sinal precisa de revisão agora."
                                        } else {
                                            plural(state.reviewCount, "sinal para revisar", "sinais para revisar")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item(key = "tools") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Pill("Favoritos", Icons.Filled.Star, Modifier.weight(1f), onOpenFavorites)
                            Pill("Buscar", Icons.Filled.Search, Modifier.weight(1f), onOpenSearch)
                            Pill("Histórico", Icons.AutoMirrored.Filled.List, Modifier.weight(1f), onOpenHistory)
                        }
                    }
                    if (state.favoriteSigns.isNotEmpty()) {
                        item(key = "fav-title") {
                            Text("Sinais favoritos", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        items(state.favoriteSigns, key = { "sign-" + it.id }) { sign ->
                            Card(Modifier.fillMaxWidth().clickable { onOpenSign(sign.id) }, shape = RoundedCornerShape(20.dp)) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(sign.name, style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    if (state.favoriteTheory.isNotEmpty()) {
                        item(key = "fav-theory") {
                            Text(
                                plural(state.favoriteTheory.size, "bloco favorito na Teoria", "blocos favoritos na Teoria"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.lib_logo), contentDescription = "Lib", modifier = Modifier.size(64.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Lib", fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text(
                "Aprenda. Pratique. Comunique-se.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Icon(Icons.Filled.Settings, contentDescription = "Configurações")
        }
    }
}

@Composable
private fun Pill(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
