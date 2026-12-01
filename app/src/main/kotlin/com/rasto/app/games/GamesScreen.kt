package com.rasto.app.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoButton
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.model.GameCatalog
import com.rasto.core.model.GameInfo
import com.rasto.core.model.GameKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen() {
    var selected by remember { mutableStateOf<GameInfo?>(null) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text("Oyunlar", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Oyunlar sunucu doğrulamalı çok oyunculu olarak tek tek açılacak. İlk oyun: Disc Pool.",
                    style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary,
                )
            }
        }
        items(GameCatalog.all, key = { it.id }) { game -> GameCard(game) { selected = game } }
    }

    selected?.let { game ->
        ModalBottomSheet(onDismissRequest = { selected = null }, containerColor = RastoColors.Surface) {
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
                GameArt(game.id, Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp)))
                Spacer(Modifier.height(16.dp))
                Text(game.name, style = MaterialTheme.typography.headlineSmall)
                Text(game.tagline, color = RastoColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Text(
                    "1v1 · " + if (game.kind == GameKind.TURN_BASED) "Sıra tabanlı" else "Gerçek zamanlı fizik",
                    style = MaterialTheme.typography.labelLarge, color = RastoColors.Accent,
                )
                Spacer(Modifier.height(20.dp))
                RastoButton(
                    text = if (game.playable) "Oyna" else "Henüz oynanamıyor · Aşama ${game.plannedStage}",
                    enabled = game.playable,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun GameCard(game: GameInfo, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(RastoColors.Surface).clickable(onClick = onClick),
    ) {
        GameArt(game.id, Modifier.fillMaxWidth().aspectRatio(1.25f))
        Column(Modifier.padding(12.dp)) {
            Text(game.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Row {
                Text(
                    if (game.playable) "Oyna" else "Yakında",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (game.playable) RastoColors.Success else RastoColors.Warning,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background((if (game.playable) RastoColors.Success else RastoColors.Warning).copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}
