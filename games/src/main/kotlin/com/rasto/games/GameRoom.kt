package com.rasto.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rasto.core.designsystem.PlayerAvatar
import com.rasto.core.designsystem.RastoButton
import com.rasto.core.designsystem.RastoColors
import com.rasto.engine.Difficulty
import com.rasto.engine.Outcome
import com.rasto.engine.Side
import kotlinx.coroutines.delay

/** Oyun kipi: bilgisayara karşı veya aynı telefonda iki kişi. Online kip sunucuyla gelecek. */
enum class PlayMode { CPU, LOCAL }

data class PlayerSlot(
    val name: String,
    val avatar: Any? = null,
    val isCpu: Boolean = false,
    val color: Color,
)

/** Biten oyunun sonucu: P1 (cihaz sahibi) açısından. */
data class GameResult(
    val gameId: String,
    val mode: PlayMode,
    val difficulty: Difficulty?,
    val outcome: Outcome,
    val durationSec: Long,
)

data class GameSetup(
    val gameId: String,
    val mode: PlayMode,
    val difficulty: Difficulty,
    val me: PlayerSlot,
) {
    val opponent: PlayerSlot
        get() = if (mode == PlayMode.CPU) {
            PlayerSlot("Bilgisayar · ${difficulty.label}", isCpu = true, color = RastoColors.Hot)
        } else {
            PlayerSlot("Oyuncu 2", color = RastoColors.Hot)
        }

    val p1: PlayerSlot get() = if (mode == PlayMode.LOCAL) me.copy(name = me.name.ifBlank { "Oyuncu 1" }) else me

    fun slot(side: Side) = if (side == Side.P1) p1 else opponent
}

/**
 * Oyun odası iskeleti (spesifikasyon bölüm 8):
 * üstte iki oyuncu + skor + sıra göstergesi, ortada oyun, altta durum ve çıkış.
 * Çevrimdışı kipte sohbet ve mikrofon yoktur (Aşama 4'te online odada eklenecek).
 */
@Composable
fun GameRoom(
    setup: GameSetup,
    matchKey: Int,
    turn: Side?,
    scoreP1: String? = null,
    scoreP2: String? = null,
    status: String,
    outcome: Outcome,
    onExit: () -> Unit,
    onRematch: () -> Unit,
    resultExtra: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var confirmExit by remember { mutableStateOf(false) }
    var elapsed by remember(matchKey) { mutableLongStateOf(0L) }
    LaunchedEffect(outcome == Outcome.Ongoing, matchKey) {
        while (outcome == Outcome.Ongoing) { delay(1000); elapsed++ }
    }
    BackHandler { if (outcome == Outcome.Ongoing) confirmExit = true else onExit() }

    Column(
        Modifier.fillMaxSize().background(RastoColors.Background).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayerChip(setup.p1, active = turn == Side.P1 && outcome == Outcome.Ongoing, score = scoreP1, alignEnd = false)
            Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("VS", style = MaterialTheme.typography.labelLarge, color = RastoColors.TextSecondary, fontWeight = FontWeight.Black)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, null, tint = RastoColors.TextSecondary, modifier = Modifier.size(12.dp))
                    Text(" ${elapsed / 60}:${(elapsed % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelSmall, color = RastoColors.TextSecondary)
                }
            }
            PlayerChip(setup.opponent, active = turn == Side.P2 && outcome == Outcome.Ongoing, score = scoreP2, alignEnd = true)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center, content = content)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                status,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = { if (outcome == Outcome.Ongoing) confirmExit = true else onExit() }) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, "Oyundan çık", tint = RastoColors.TextSecondary)
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Oyundan çıkılsın mı?") },
            text = { Text("Oyun yarıda kalırsa kayıp olarak sayılır.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; onExit() }) { Text("Çık", color = RastoColors.Error) } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Devam et") } },
        )
    }

    if (outcome != Outcome.Ongoing) {
        GameOverDialog(setup, outcome, elapsed, resultExtra, onRematch, onExit)
    }
}

@Composable
private fun RowScope.PlayerChip(slot: PlayerSlot, active: Boolean, score: String?, alignEnd: Boolean) {
    val border by animateColorAsState(if (active) slot.color else RastoColors.Outline, label = "b")
    val scale by animateFloatAsState(if (active) 1f else 0.94f, label = "s")
    Row(
        Modifier.weight(1f).scale(scale).clip(RoundedCornerShape(18.dp)).background(RastoColors.Surface)
            .border(2.dp, border, RoundedCornerShape(18.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
    ) {
        if (!alignEnd) Avatar(slot)
        Column(
            Modifier.weight(1f, fill = false).padding(horizontal = 8.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        ) {
            Text(slot.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (score != null) Text(score, style = MaterialTheme.typography.titleLarge, color = slot.color, fontWeight = FontWeight.Black)
            else if (active) Text("Sırada", style = MaterialTheme.typography.labelSmall, color = slot.color)
        }
        if (alignEnd) Avatar(slot)
    }
}

@Composable
private fun Avatar(slot: PlayerSlot) {
    if (slot.isCpu) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(slot.color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.SmartToy, "Bilgisayar", tint = slot.color) }
    } else {
        PlayerAvatar(model = slot.avatar, size = 40.dp)
    }
}

@Composable
private fun GameOverDialog(
    setup: GameSetup,
    outcome: Outcome,
    elapsed: Long,
    extra: String?,
    onRematch: () -> Unit,
    onExit: () -> Unit,
) {
    val (title, color) = when (outcome) {
        is Outcome.Win -> {
            val w = setup.slot(outcome.side)
            when {
                setup.mode == PlayMode.CPU && outcome.side == Side.P1 -> "Kazandın!" to RastoColors.Success
                setup.mode == PlayMode.CPU -> "Bilgisayar kazandı" to RastoColors.Hot
                else -> "${w.name} kazandı!" to w.color
            }
        }
        else -> "Berabere" to RastoColors.Warning
    }
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier.clip(RoundedCornerShape(28.dp)).background(RastoColors.Surface)
                .border(1.dp, RastoColors.Outline, RoundedCornerShape(28.dp)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(if (outcome is Outcome.Win && (outcome.side == Side.P1 || setup.mode == PlayMode.LOCAL)) "🏆" else if (outcome is Outcome.Win) "🤖" else "🤝",
                style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = color, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("Süre ${elapsed / 60} dk ${elapsed % 60} sn", color = RastoColors.TextSecondary)
            if (extra != null) Text(extra, color = RastoColors.TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            RastoButton("Tekrar oyna", onClick = onRematch, icon = Icons.Filled.Replay, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Oyunlara dön", color = RastoColors.TextSecondary) }
        }
    }
}

/** Ortak: sıra/sonuç metni. */
fun statusText(setup: GameSetup, outcome: Outcome, turn: Side, thinking: Boolean): String = when (outcome) {
    is Outcome.Win -> "${setup.slot(outcome.side).name} kazandı"
    Outcome.Draw -> "Berabere"
    Outcome.Ongoing -> when {
        thinking -> "Bilgisayar düşünüyor…"
        setup.mode == PlayMode.CPU && turn == Side.P1 -> "Sıra sende"
        else -> "Sıra: ${setup.slot(turn).name}"
    }
}

/** Oyun bitince sonucu bir kez bildirir (istatistik kaydı için). */
@Composable
fun ReportResult(setup: GameSetup, matchKey: Int, outcome: Outcome, onFinished: (GameResult) -> Unit) {
    val start = remember(matchKey) { System.currentTimeMillis() }
    LaunchedEffect(matchKey, outcome) {
        if (outcome != Outcome.Ongoing) {
            onFinished(
                GameResult(
                    setup.gameId, setup.mode, setup.difficulty.takeIf { setup.mode == PlayMode.CPU }, outcome,
                    (System.currentTimeMillis() - start) / 1000,
                ),
            )
        }
    }
}
