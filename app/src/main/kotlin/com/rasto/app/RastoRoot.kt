package com.rasto.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rasto.app.legal.LegalDoc
import com.rasto.app.legal.LegalScreen
import com.rasto.app.main.MainScaffold
import com.rasto.authentication.AuthState
import com.rasto.authentication.SignInScreen
import com.rasto.core.designsystem.RastoColors
import com.rasto.networking.NakamaException
import com.rasto.profile.OnboardingScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface Gate {
    data object Loading : Gate
    data class Failed(val message: String) : Gate
    data object NeedsProfile : Gate
    data object Ready : Gate
}

/** Uygulamanın kök durum makinesi: yapılandırma → giriş → profil oluşturma → ana ekran. */
@Composable
fun RastoRoot(container: AppContainer) {
    val auth = container.authRepository
    val profiles = container.profileRepository
    val state by auth.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var legal by remember { mutableStateOf<LegalDoc?>(null) }

    LaunchedEffect(Unit) {
        launch { auth.wakeUpServer() }
        auth.restore()
    }

    val signOut: () -> Unit = {
        scope.launch {
            auth.signOut(context)
            profiles.clear()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = { it::class },
            label = "root",
        ) { s ->
            when (s) {
                AuthState.Loading -> Splash()
                is AuthState.NotConfigured -> ServerSetupScreen(s.missing)
                AuthState.SignedOut -> SignInScreen(
                    authRepository = auth,
                    onOpenTerms = { legal = LegalDoc.TERMS },
                    onOpenPrivacy = { legal = LegalDoc.PRIVACY },
                )
                is AuthState.SignedIn -> {
                    var gate by remember(s.userId) { mutableStateOf<Gate>(Gate.Loading) }
                    var attempt by remember { mutableIntStateOf(0) }
                    LaunchedEffect(s.userId, attempt) {
                        gate = Gate.Loading
                        gate = try {
                            if (profiles.loadMe().profileCompleted) Gate.Ready else Gate.NeedsProfile
                        } catch (e: NakamaException) {
                            if (e.kind == NakamaException.Kind.UNAUTHORIZED) {
                                signOut(); Gate.Loading
                            } else {
                                Gate.Failed(
                                    if (e.kind == NakamaException.Kind.NETWORK) "Sunucuya ulaşılamadı." else e.message,
                                )
                            }
                        } catch (e: Exception) {
                            Gate.Failed(e.message ?: "Beklenmeyen hata")
                        }
                    }
                    when (val g = gate) {
                        Gate.Loading -> Splash()
                        is Gate.Failed -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(g.message, color = RastoColors.TextSecondary)
                                TextButton(onClick = { attempt++ }) {
                                    Icon(Icons.Filled.Refresh, null); Text(" Tekrar dene")
                                }
                                TextButton(onClick = signOut) { Text("Çıkış yap", color = RastoColors.TextSecondary) }
                            }
                        }
                        Gate.NeedsProfile -> OnboardingScreen(
                            repo = profiles,
                            onFinished = { gate = Gate.Ready },
                            onSignOut = signOut,
                            onOpenTerms = { legal = LegalDoc.TERMS },
                            onOpenPrivacy = { legal = LegalDoc.PRIVACY },
                        )
                        Gate.Ready -> MainScaffold(
                            container = container,
                            onSignOut = signOut,
                            onAccountDeleted = {
                                scope.launch { auth.onAccountDeleted(context); profiles.clear() }
                            },
                            onOpenLegal = { legal = it },
                        )
                    }
                }
            }
        }
        // Hukuki metinler alttaki ekranın durumunu kaybetmeden üstte açılır.
        legal?.let { doc -> LegalScreen(doc, onBack = { legal = null }) }
    }
}

@Composable
private fun Splash() {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(4000)
        slow = true
    }
    Box(Modifier.fillMaxSize().background(RastoColors.Background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = RastoColors.Primary)
            if (slow) {
                Text(
                    "Sunucu uyanıyor, 1 dakikayı bulabilir…",
                    color = RastoColors.TextSecondary,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}
