package com.rasto.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoButton
import com.rasto.core.designsystem.RastoCard
import com.rasto.core.designsystem.RastoColors
import com.rasto.core.designsystem.UpcomingNotice

private const val GUIDE_URL = "https://github.com/cloudehesap1/RastoGame/blob/main/docs/TELEFONDAN-KURULUM.md"
private const val APK_URL = "https://github.com/cloudehesap1/RastoGame/releases/download/son-surum/Rasto.apk"

/**
 * APK sunucu bilgisi olmadan derlendiyse gösterilir. Sahte giriş/eşleşme yapılmaz;
 * eksik olan ayarlar açıkça listelenir.
 */
@Composable
fun ServerSetupScreen(missing: List<String>) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
        UpcomingNotice(
            icon = Icons.Filled.Dns,
            title = "Sunucu bağlantısı ayarlanmamış",
            body = "Bu APK, Rasto sunucusunun adresi olmadan derlendi. Giriş, profil ve eşleştirme gerçek sunucu gerektirir; " +
                "sunucu olmadan sahte veri gösterilmez.",
            stage = "Kurulum gerekli",
        )
        RastoCard(Modifier.fillMaxWidth()) {
            Column {
                Text("Eksik ayarlar", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                missing.forEach { Text("• $it", color = RastoColors.TextSecondary) }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Sunucu kurulumu tamamlandığında yeni sürüm hazırlanacak. " +
                        "Güncel APK'yı her zamanki bağlantıdan indirip üzerine kurman yeterli; bu ekran kaybolacak.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        RastoButton(
            text = "Kurulum rehberini aç",
            onClick = { uriHandler.openUri(GUIDE_URL) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { uriHandler.openUri(APK_URL) }, modifier = Modifier.fillMaxWidth()) {
            Text("Güncel APK'yı indir", color = RastoColors.Accent)
        }
    }
}
