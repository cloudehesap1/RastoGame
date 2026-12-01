package com.rasto.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.PlayerAvatar
import com.rasto.core.designsystem.RastoButton
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.model.ProfileRules
import com.rasto.core.model.countryFlag
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun EditProfileScreen(repo: ProfileRepository, onBack: () -> Unit) {
    val me by repo.me.collectAsState()
    val profile = me
    if (profile == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf(profile.username) }
    var country by remember { mutableStateOf(profile.country ?: "TR") }
    var saving by remember { mutableStateOf(false) }
    var photoBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var pickCountry by remember { mutableStateOf(false) }

    val localErr = ProfileRules.validateUsername(username)?.text()
    val changed = username.trim() != profile.username || country != profile.country

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            photoBusy = true
            scope.launch {
                runCatching { repo.setAvatar(ImageCompressor.toAvatarJpeg(context, uri)) }
                    .onSuccess { info = "Fotoğraf güncellendi" }
                    .onFailure { error = it.userMessage() }
                photoBusy = false
            }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
            Text("Profili düzenle", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.clickable(enabled = !photoBusy) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    PlayerAvatar(model = profile.avatarModel, size = 120.dp, ring = true)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(40.dp).clip(RoundedCornerShape(50)).background(RastoColors.BrandGradient),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.AddAPhoto, "Fotoğraf değiştir", tint = Color.White, modifier = Modifier.size(20.dp)) }
                }
            }
            if (profile.avatarData != null) {
                TextButton(
                    onClick = {
                        photoBusy = true
                        scope.launch {
                            runCatching { repo.removeAvatar() }.onFailure { error = it.userMessage() }
                            photoBusy = false
                        }
                    },
                    enabled = !photoBusy,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text("Fotoğrafı kaldır", color = RastoColors.TextSecondary) }
            }
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.take(ProfileRules.USERNAME_MAX).replace(" ", ""); error = null },
                label = { Text("Kullanıcı adı") },
                prefix = { Text("@") },
                singleLine = true,
                isError = localErr != null,
                supportingText = { Text(localErr ?: "3–20 karakter: harf, rakam, _ ve .") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .border(1.dp, RastoColors.Outline, RoundedCornerShape(12.dp))
                    .clickable { pickCountry = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ülke", color = RastoColors.TextSecondary, modifier = Modifier.weight(1f))
                Text("${countryFlag(country)} ${countryName(country)}")
            }
            Text(
                "Cinsiyet ve doğum tarihi güvenlik nedeniyle kayıttan sonra uygulamadan değiştirilemez.",
                style = MaterialTheme.typography.bodyMedium, color = RastoColors.TextSecondary,
            )
            error?.let { Text(it, color = RastoColors.Error) }
            info?.let { Text(it, color = RastoColors.Success) }
        }
        RastoButton(
            text = "Kaydet",
            enabled = changed && localErr == null,
            loading = saving,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            onClick = {
                saving = true
                error = null
                scope.launch {
                    runCatching {
                        repo.updateProfile(
                            username = username.trim().takeIf { it != profile.username },
                            country = country.takeIf { it != profile.country },
                        )
                    }.onSuccess { onBack() }.onFailure { error = it.userMessage() }
                    saving = false
                }
            },
        )
    }

    if (pickCountry) CountryPickerDialog(onDismiss = { pickCountry = false }) { country = it; pickCountry = false }
}

internal fun countryName(code: String): String = Locale("", code).getDisplayCountry(Locale("tr"))

@Composable
private fun CountryPickerDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val all = remember {
        Locale.getISOCountries().map { it to countryName(it) }.sortedBy { it.second }
    }
    val filtered = all.filter { query.isBlank() || it.second.contains(query, ignoreCase = true) || it.first.equals(query, true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ülke seç") },
        text = {
            Column {
                OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true, label = { Text("Ara") })
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.height(320.dp)) {
                    items(filtered, key = { it.first }) { (code, name) ->
                        Text(
                            "${countryFlag(code)}  $name",
                            modifier = Modifier.fillMaxWidth().clickable { onPick(code) }.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}
