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
import com.rasto.core.designsystem.PlayerAvatar
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.SectionTitle
import com.rasto.core.model.GameCatalog
import com.rasto.profile.ProfileRepository

@Composable
fun HomeScreen(repo: ProfileRepository, onOpenGames: () -> Unit, onOpenProfile: () -> Unit) {
    val me by repo.me.collectAsState()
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
                PlayerAvatar(model = me?.avatarModel, size = 48.dp, online = true)
            }
        }

        // Hızlı oyun kartı: eşleştirme sunucusu (Aşama 2) gelene kadar pasif ve bunu açıkça söyler.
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
                "Bir oyun seç, gerçek bir oyuncuyla eşleş, oynarken sesli sohbet et.",
                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Eşleştirme Aşama 2'de açılacak",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.25f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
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
            items(GameCatalog.all.take(6), key = { it.id }) { game ->
                GameCard(game, Modifier.width(150.dp), onClick = onOpenGames)
            }
        }
    }
}
