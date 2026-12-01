package com.rasto.app.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.rasto.app.games.GameCard
import com.rasto.app.games.GameSheet
import com.rasto.core.model.GameInfo
import com.rasto.engine.Difficulty
import com.rasto.games.PlayMode
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.rasto.core.designsystem.PlayerAvatar
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.SectionTitle
import com.rasto.core.model.GameCatalog
import com.rasto.profile.ProfileRepository

@Composable
fun HomeScreen(
    repo: ProfileRepository,
    onlineAvailable: Boolean,
    onOpenGames: () -> Unit,
    onOpenProfile: () -> Unit,
    onPlay: (String, PlayMode, Difficulty) -> Unit,
) {
    val me by repo.me.collectAsState()
    var sheetGame by remember { mutableStateOf<GameInfo?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Merhaba,", style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary)
                Text("@${me?.username.orEmpty()}", style = MaterialTheme.typography.headlineSmall)
            }
            Box(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onOpenProfile)) {
                PlayerAvatar(model = me?.avatarModel, size = 48.dp, online = if (repo.offline) null else true)
            }
        }

        // Hızlı oyun kartı
        Column(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(RastoColors.BrandGradient).padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bolt, null, tint = Color.White, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hızlı Oyun", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (repo.offline) "Çevrimdışı moddasın: bilgisayara karşı ya da yanındaki arkadaşınla aynı telefonda oyna."
                else "Bir oyun seç ve oynamaya başla. Gerçek oyuncularla eşleşme yakında.",
                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f),
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("disc_pool", "air_hockey").forEach { id ->
                    val g = GameCatalog.byId(id)!!
                    Text(
                        "▶ ${g.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.28f))
                            .clickable { sheetGame = g }.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
            if (!onlineAvailable || repo.offline) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Online eşleşme: sunucu bağlanınca açılacak",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
        }

        SectionTitle(
            "Oyunlar",
            modifier = Modifier.padding(horizontal = 16.dp),
            action = {
                Text("Tümü", color = RastoColors.Accent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable(onClick = onOpenGames).padding(6.dp))
            },
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        ) {
            items(GameCatalog.all.filter { it.playable }, key = { it.id }) { game ->
                GameCard(game, Modifier.width(150.dp)) { sheetGame = game }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    sheetGame?.let { g -> GameSheet(g, onlineAvailable, onDismiss = { sheetGame = null }) { m, d -> sheetGame = null; onPlay(g.id, m, d) } }
}
