package com.rasto.authentication

import android.content.Context
import com.rasto.networking.NakamaClient
import com.rasto.networking.NakamaConfig
import com.rasto.networking.NakamaException
import com.rasto.networking.NakamaSession
import com.rasto.networking.SessionManager
import com.rasto.networking.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AuthState {
    data object Loading : AuthState
    /** APK'ya sunucu adresi veya Google Client ID eklenmemiş. */
    data class NotConfigured(val missing: List<String>) : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val userId: String) : AuthState
}

class AuthRepository(
    private val config: NakamaConfig,
    private val client: NakamaClient,
    private val sessionManager: SessionManager,
    private val store: SessionStore,
    private val google: GoogleSignInClient,
) {
    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    /** Uygulama açılır açılmaz sunucuyu uyandırmaya başlar (kullanıcı giriş ekranındayken). */
    suspend fun wakeUpServer() {
        if (config.isConfigured) runCatching { client.healthcheck() }
    }

    suspend fun restore() {
        val missing = buildList {
            if (!config.isConfigured) add("Nakama sunucu adresi / anahtarı")
            if (!google.isConfigured) add("Google Web Client ID")
        }
        if (missing.isNotEmpty()) {
            _state.value = AuthState.NotConfigured(missing)
            return
        }
        val session = try {
            sessionManager.requireSession()
        } catch (e: NakamaException) {
            // Ağ hatasında mevcut oturumu silmeyiz; çevrimdışı açılışta kullanıcı tekrar giriş yapmak zorunda kalmasın.
            if (e.kind == NakamaException.Kind.NETWORK) store.load() else null
        }
        _state.value = if (session != null) AuthState.SignedIn(session.userId) else AuthState.SignedOut
    }

    /** Google ID token alır, Nakama'da sunucu tarafı doğrulama ile oturum açar. */
    suspend fun signInWithGoogle(activityContext: Context): Result<Unit> = runCatching {
        val idToken = google.requestIdToken(activityContext)
        val auth = client.authenticateGoogle(idToken)
        store.save(auth.session)
        _state.value = AuthState.SignedIn(auth.session.userId)
    }

    suspend fun signOut(context: Context) {
        val session: NakamaSession? = store.load()
        if (session != null) runCatching { client.logout(session) }
        store.clear()
        google.clearState(context)
        _state.value = AuthState.SignedOut
    }

    /** Hesap sunucuda silindikten sonra yerel durumu temizler. */
    suspend fun onAccountDeleted(context: Context) {
        store.clear()
        google.clearState(context)
        _state.value = AuthState.SignedOut
    }
}
