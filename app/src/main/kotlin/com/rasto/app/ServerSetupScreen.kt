package com.rasto.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoCard
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.UpcomingNotice

/**
 * APK sunucu bilgisi olmadan derlendiyse gösterilir. Sahte giriş/eşleşme yapılmaz;
 * eksik olan ayarlar açıkça listelenir.
 */
@Composable
fun ServerSetupScreen(missing: List<String>) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
        UpcomingNotice(
            icon = Icons.Filled.Dns,
            title = "Sunucu bağlantısı ayarlanmamış",
            body = "Bu APK, Rasto sunucusunun adresi olmadan derlendi. Giriş, profil ve eşleştirme gerçek sunucu gerektirir; " +
                "sunucu olmadan sahte veri gösterilmez.",
            stage = "Kurulum gerekli",
        )
        RastoCard {
            Column {
                Text("Eksik ayarlar", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                missing.forEach { Text("• $it", color = RastoColors.TextSecondary) }
                Spacer(Modifier.height(12.dp))
                Text(
                    "GitHub deposunda Settings → Secrets and variables → Actions bölümüne RASTO_NAKAMA_HOST, " +
                        "RASTO_NAKAMA_SERVER_KEY ve RASTO_GOOGLE_WEB_CLIENT_ID eklenip APK yeniden derlenmeli. " +
                        "Ayrıntılar deponun README dosyasında.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
