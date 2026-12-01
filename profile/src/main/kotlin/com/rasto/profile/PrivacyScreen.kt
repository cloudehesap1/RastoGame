package com.rasto.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoCard
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.UpcomingNotice
import com.rasto.core.model.PrivacySettings
import com.rasto.core.model.Visibility
import kotlinx.coroutines.launch

@Composable
fun PrivacyScreen(repo: ProfileRepository, onBack: () -> Unit) {
    val me by repo.me.collectAsState()
    val profile = me
    if (profile == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun save(update: PrivacySettings) {
        busy = true
        error = null
        scope.launch {
            runCatching { repo.updatePrivacy(update) }.onFailure { error = it.userMessage() }
            busy = false
        }
    }
    val p = profile.privacy

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
            Text("Gizlilik", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RastoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToggleRow("Çevrimiçi durumumu göster", p.showOnlineStatus, busy) { save(p.copy(showOnlineStatus = it)) }
                    ToggleRow("Ülkemi göster", p.showCountry, busy) { save(p.copy(showCountry = it)) }
                    ToggleRow("Arkadaşlık isteği alabilirim", p.allowFriendRequests, busy) { save(p.copy(allowFriendRequests = it)) }
                }
            }
            RastoCard(Modifier.fillMaxWidth()) {
                Column {
                    Text("İstatistiklerimi kimler görebilir", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    VisibilityChips(p.showStats, busy) { save(p.copy(showStats = it)) }
                }
            }
            RastoCard(Modifier.fillMaxWidth()) {
                Column {
                    Text("Bana kimler mesaj gönderebilir", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    VisibilityChips(p.allowMessagesFrom, busy) { save(p.copy(allowMessagesFrom = it)) }
                }
            }
            error?.let { Text(it, color = RastoColors.Error) }
            Text("Engellenen kullanıcılar", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            UpcomingNotice(
                icon = Icons.Filled.Block,
                title = "Engelleme listesi",
                body = "Engelleme ve şikâyet; oyuncularla gerçekten karşılaşılan eşleştirme ve sohbet özellikleriyle birlikte gelecek.",
                stage = "Aşama 2–5",
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, busy: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked, enabled = !busy, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = RastoColors.Primary),
        )
    }
}

@Composable
private fun VisibilityChips(current: Visibility, busy: Boolean, onPick: (Visibility) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Visibility.EVERYONE to "Herkes", Visibility.FRIENDS to "Arkadaşlar", Visibility.NOBODY to "Hiç kimse").forEach { (v, label) ->
            FilterChip(selected = current == v, enabled = !busy, onClick = { onPick(v) }, label = { Text(label) })
        }
    }
}
