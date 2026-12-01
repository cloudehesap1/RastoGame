package com.rasto.authentication

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rasto.core.designsystem.RastoButton
import com.rasto.core.designsystem.RastoColors
import com.rasto.networking.NakamaException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SignInScreen(
    authRepository: AuthRepository,
    onlineAvailable: Boolean,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize().background(RastoColors.Background)) {
        OrbitBackdrop()
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(RastoColors.BrandGradient),
                contentAlignment = Alignment.Center,
            ) {
                Text("R", style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(20.dp))
            Text("Rasto", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Oyna, tanış, konuş.",
                style = MaterialTheme.typography.bodyLarge,
                color = RastoColors.TextSecondary,
            )
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Feature(Icons.Filled.SportsEsports, "Mini oyunlar")
                Feature(Icons.Filled.Mic, "Sesli sohbet")
                Feature(Icons.Filled.Forum, "Yeni arkadaşlar")
            }
            Spacer(Modifier.weight(1f))

            var slow by remember { mutableStateOf(false) }
            LaunchedEffect(loading) {
                slow = false
                if (loading) {
                    delay(4000)
                    slow = true
                }
            }
            if (loading && slow) {
                Text(
                    "Sunucu uyanıyor, bu ilk girişte 1 dakikayı bulabilir…",
                    color = RastoColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
            }
            if (error != null) {
                Text(
                    error!!,
                    color = RastoColors.Error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )
            }
            if (onlineAvailable) {
                RastoButton(
                    text = "Google ile devam et",
                    icon = Icons.AutoMirrored.Filled.Login,
                    loading = loading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        error = null
                        loading = true
                        scope.launch {
                            authRepository.signInWithGoogle(context).onFailure { e ->
                                error = when (e) {
                                    is GoogleSignInError.Cancelled -> null
                                    is GoogleSignInError -> e.message
                                    is NakamaException -> when (e.kind) {
                                        NakamaException.Kind.NETWORK -> "Sunucuya ulaşılamadı. İnternet bağlantını kontrol et."
                                        NakamaException.Kind.UNAUTHORIZED -> "Google hesabı doğrulanamadı."
                                        NakamaException.Kind.FORBIDDEN -> "Bu hesap askıya alınmış."
                                        else -> e.message
                                    }
                                    else -> "Beklenmeyen bir hata oluştu."
                                }
                            }
                            loading = false
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = { scope.launch { authRepository.enterOffline() } },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, RastoColors.Outline),
            ) {
                Icon(Icons.Filled.SportsEsports, null, tint = RastoColors.Accent)
                Text("  Çevrimdışı oyna", color = RastoColors.TextPrimary, style = MaterialTheme.typography.labelLarge)
            }
            if (!onlineAvailable) {
                Text(
                    "Online giriş ve gerçek oyuncularla eşleşme, sunucu bağlandığında açılacak. " +
                        "Şimdilik bilgisayara karşı ve aynı telefonda iki kişi oynayabilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RastoColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Devam ederek ", style = MaterialTheme.typography.labelSmall, color = RastoColors.TextSecondary)
                LinkText("Kullanım Koşulları", onOpenTerms)
                Text(" ve ", style = MaterialTheme.typography.labelSmall, color = RastoColors.TextSecondary)
                LinkText("Gizlilik Politikası", onOpenPrivacy)
            }
            Text("'nı okuduğunu onaylarsın.", style = MaterialTheme.typography.labelSmall, color = RastoColors.TextSecondary)
        }
    }
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = RastoColors.Accent,
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun Feature(icon: ImageVector, label: String) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(RastoColors.Surface).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = RastoColors.Accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = RastoColors.TextSecondary)
    }
}

@Composable
private fun OrbitBackdrop() {
    val t by rememberInfiniteTransition(label = "orbit").animateFloat(
        0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width / 2, size.height * 0.32f)
        val r = size.minDimension * 0.42f
        listOf(RastoColors.Primary, RastoColors.Hot, RastoColors.Accent).forEachIndexed { i, color ->
            val a = t + i * 2.1f
            val p = Offset(c.x + cos(a) * r, c.y + sin(a) * r * 0.6f)
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent), center = p, radius = r * 0.9f),
                radius = r * 0.9f, center = p,
            )
        }
    }
}
