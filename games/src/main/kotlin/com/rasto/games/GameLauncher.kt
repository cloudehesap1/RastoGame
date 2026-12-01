package com.rasto.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoColors
import com.rasto.engine.Difficulty

/** Bu modülde gerçekten oynanabilir olan oyunlar. */
val OFFLINE_GAMES = setOf("tic_tac_toe", "connect_four", "rps", "checkers", "chess", "air_hockey", "disc_pool")

@Composable
fun GamePlayScreen(setup: GameSetup, onFinished: (GameResult) -> Unit, onExit: () -> Unit) {
    when (setup.gameId) {
        "tic_tac_toe" -> XoxGame(setup, onFinished, onExit)
        "connect_four" -> ConnectFourGame(setup, onFinished, onExit)
        "rps" -> RpsGame(setup, onFinished, onExit)
        "checkers" -> DamaGame(setup, onFinished, onExit)
        "chess" -> ChessGame(setup, onFinished, onExit)
        "air_hockey" -> AirHockeyScreen(setup, onFinished, onExit)
        "disc_pool" -> DiscPoolScreen(setup, onFinished, onExit)
        else -> onExit()
    }
}

/** Oyun seçilince açılan kip seçimi (alt sayfa içeriği). */
@Composable
fun ModePicker(
    onlineAvailable: Boolean,
    onlineStage: String,
    onStart: (PlayMode, Difficulty) -> Unit,
) {
    var difficulty by remember { mutableStateOf(Difficulty.MEDIUM) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModeRow(Icons.Filled.SmartToy, "Bilgisayara karşı", "Çevrimdışı · rakip açıkça bilgisayardır", RastoColors.Hot) {
            onStart(PlayMode.CPU, difficulty)
        }
        Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Zorluk:", style = MaterialTheme.typography.labelLarge, color = RastoColors.TextSecondary)
            Difficulty.entries.forEach { d ->
                FilterChip(
                    selected = d == difficulty, onClick = { difficulty = d }, label = { Text(d.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RastoColors.Hot.copy(alpha = 0.25f)),
                )
            }
        }
        ModeRow(Icons.Filled.Groups, "Aynı telefonda 2 kişi", "Yanındaki arkadaşınla sırayla oyna", RastoColors.Accent) {
            onStart(PlayMode.LOCAL, difficulty)
        }
        ModeRow(
            Icons.Filled.Public, "Online eşleşme",
            if (onlineAvailable) "Gerçek oyuncularla — $onlineStage" else "Sunucu bağlanınca açılacak · $onlineStage",
            RastoColors.Primary, enabled = false,
        ) {}
    }
}

@Composable
private fun ModeRow(icon: ImageVector, title: String, subtitle: String, tint: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(RastoColors.SurfaceHigh)
            .border(1.dp, if (enabled) tint.copy(alpha = 0.5f) else RastoColors.Outline, RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick).padding(14.dp).alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary)
        }
    }
}
