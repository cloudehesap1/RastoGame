package com.rasto.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.PlayerAvatar
import com.rasto.core.designsystem.RastoCard
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.StatPill
import com.rasto.core.model.Gender
import com.rasto.core.model.PlayerProfile
import com.rasto.core.model.countryFlag
import kotlinx.coroutines.launch
import java.util.Locale

/** Kendi profilin (alt menüdeki "Profil" sekmesi). */
@Composable
fun MyProfileScreen(
    repo: ProfileRepository,
    onEdit: () -> Unit,
    onPrivacy: () -> Unit,
    onSignOut: () -> Unit,
    onAccountDeleted: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
) {
    val me by repo.me.collectAsState()
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { repo.loadMe() }.onFailure { if (me == null) error = it.userMessage() }
    }

    val profile = me
    if (profile == null) {
        LoadingOrError(error) {
            error = null
            scope.launch { runCatching { repo.loadMe() }.onFailure { error = it.userMessage() } }
        }
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProfileHeader(profile, onlineOverride = if (repo.offline) null else true)
        if (repo.offline) {
            RastoCard(Modifier.fillMaxWidth()) {
                Text(
                    "Çevrimdışı profil: bilgilerin sadece bu telefonda saklanır. İstatistikler bilgisayara karşı " +
                        "oynadığın oyunlardan gelir. Sunucu bağlanınca Google ile online hesap açılacak.",
                    style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary,
                )
            }
        }
        StatsCard(profile)
        BadgesCard(profile)
        RastoCard(contentPadding = PaddingValues(vertical = 4.dp)) {
            Column {
                ActionRow(Icons.Filled.Edit, "Profili düzenle", onClick = onEdit)
                HorizontalDivider(color = RastoColors.Outline)
                ActionRow(Icons.Filled.Lock, "Gizlilik ve engellenenler", onClick = onPrivacy)
                HorizontalDivider(color = RastoColors.Outline)
                ActionRow(Icons.Filled.Description, "Kullanım Koşulları", onClick = onOpenTerms)
                HorizontalDivider(color = RastoColors.Outline)
                ActionRow(Icons.Filled.Info, "Gizlilik Politikası", onClick = onOpenPrivacyPolicy)
                HorizontalDivider(color = RastoColors.Outline)
                ActionRow(Icons.AutoMirrored.Filled.Logout, if (repo.offline) "Çevrimdışı moddan çık" else "Çıkış yap", onClick = onSignOut)
                HorizontalDivider(color = RastoColors.Outline)
                ActionRow(Icons.Filled.DeleteForever, if (repo.offline) "Çevrimdışı verileri sil" else "Hesabı sil", tint = RastoColors.Error) { confirmDelete = true }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmDelete) {
        var typed by remember { mutableStateOf("") }
        var deleteError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!deleting) confirmDelete = false },
            title = { Text("Hesabın kalıcı olarak silinsin mi?") },
            text = {
                Column {
                    Text(
                        "Profilin, fotoğrafın, istatistiklerin ve ayarların silinir. Bu işlem geri alınamaz. " +
                            "Onaylamak için kullanıcı adını (${profile.username}) yaz.",
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = typed, onValueChange = { typed = it }, singleLine = true)
                    deleteError?.let { Text(it, color = RastoColors.Error) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = typed.trim().equals(profile.username, ignoreCase = true) && !deleting,
                    onClick = {
                        deleting = true
                        scope.launch {
                            runCatching { repo.deleteAccount() }
                                .onSuccess { confirmDelete = false; onAccountDeleted() }
                                .onFailure { deleteError = it.userMessage() }
                            deleting = false
                        }
                    },
                ) { Text(if (deleting) "Siliniyor…" else "Kalıcı olarak sil", color = RastoColors.Error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }, enabled = !deleting) { Text("Vazgeç") } },
        )
    }
}

/** Başka bir oyuncunun profili. */
@Composable
fun PlayerProfileScreen(repo: ProfileRepository, userId: String, onBack: () -> Unit) {
    var profile by remember { mutableStateOf<PlayerProfile?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(userId, attempt) {
        runCatching { repo.load(userId) }.onSuccess { profile = it }.onFailure { error = it.userMessage() }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
        val p = profile
        if (p == null) {
            LoadingOrError(error) { error = null; attempt++ }
        } else {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ProfileHeader(p, onlineOverride = null)
                StatsCard(p)
                BadgesCard(p)
            }
        }
    }
}

@Composable
private fun LoadingOrError(error: String?, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        if (error == null) {
            CircularProgressIndicator(color = RastoColors.Primary)
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error, color = RastoColors.TextSecondary)
                TextButton(onClick = onRetry) {
                    Icon(Icons.Filled.Refresh, null)
                    Text(" Tekrar dene")
                }
            }
        }
    }
}

@Composable
fun ProfileHeader(profile: PlayerProfile, onlineOverride: Boolean?) {
    val clipboard = LocalClipboardManager.current
    val online = onlineOverride ?: profile.online
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        PlayerAvatar(model = profile.avatarModel, size = 112.dp, online = online, ring = true)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(profile.username, style = MaterialTheme.typography.headlineSmall)
            profile.gender?.let { g ->
                Spacer(Modifier.size(6.dp))
                Icon(
                    if (g == Gender.MALE) Icons.Filled.Male else Icons.Filled.Female, null,
                    tint = if (g == Gender.MALE) RastoColors.Accent else RastoColors.Hot,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            profile.playerNo?.let { no ->
                Chip("ID $no", icon = Icons.Filled.ContentCopy) { clipboard.setText(AnnotatedString(no.toString())) }
            }
            profile.country?.takeIf { profile.privacy.showCountry || profile.isSelf }?.let { c ->
                val name = Locale("", c).getDisplayCountry(Locale("tr"))
                Chip("${countryFlag(c)} $name")
            }
            when (online) {
                true -> Chip("● Çevrimiçi", color = RastoColors.Online)
                false -> Chip("Çevrimdışı")
                null -> {}
            }
        }
    }
}

@Composable
private fun Chip(text: String, icon: ImageVector? = null, color: Color = RastoColors.TextSecondary, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(RastoColors.SurfaceHigh)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
        if (icon != null) {
            Spacer(Modifier.size(4.dp))
            Icon(icon, null, tint = color, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun StatsCard(profile: PlayerProfile) {
    RastoCard(Modifier.fillMaxWidth()) {
        if (!profile.statsVisible) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, tint = RastoColors.TextSecondary)
                Text("  Bu oyuncu istatistiklerini gizlemiş.", color = RastoColors.TextSecondary)
            }
            return@RastoCard
        }
        val s = profile.stats
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatPill(s.gamesPlayed.toString(), "Oyun")
                StatPill(s.wins.toString(), "Galibiyet")
                StatPill(s.losses.toString(), "Mağlubiyet")
                StatPill(s.friendCount.toString(), "Arkadaş")
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Kazanma oranı", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text("%${s.winRatePercent}", style = MaterialTheme.typography.labelLarge, color = RastoColors.Accent)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { s.winRatePercent / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = RastoColors.Accent,
                trackColor = RastoColors.SurfaceHigh,
            )
            Spacer(Modifier.height(14.dp))
            Text("En çok oynadığı oyunlar", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            if (s.topGames.isEmpty()) {
                Text("Henüz oyun oynanmadı.", style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary)
            } else {
                Text(s.topGames.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BadgesCard(profile: PlayerProfile) {
    if (!profile.statsVisible) return
    RastoCard(Modifier.fillMaxWidth()) {
        Column {
            Text("Rozetler", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (profile.stats.badges.isEmpty()) {
                Text("Henüz rozet kazanılmadı.", style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    profile.stats.badges.forEach { b ->
                        Row(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(RastoColors.SurfaceHigh).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.EmojiEvents, null, tint = RastoColors.Warning, modifier = Modifier.size(16.dp))
                            Text(" $b", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, tint: Color = RastoColors.TextPrimary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.size(14.dp))
        Text(label, color = tint, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
    }
}
