package com.rasto.app

import android.app.Application
import android.content.Context
import com.rasto.authentication.AuthRepository
import com.rasto.authentication.DataStoreSessionStore
import com.rasto.authentication.GoogleSignInClient
import com.rasto.networking.NakamaClient
import com.rasto.networking.NakamaConfig
import com.rasto.networking.SessionManager
import com.rasto.profile.ProfileRepository

/** Basit, elle kurulmuş bağımlılık kabı (ek DI kütüphanesi gerektirmez). */
class AppContainer(context: Context) {
    val nakamaConfig = NakamaConfig(
        host = BuildConfig.NAKAMA_HOST,
        port = BuildConfig.NAKAMA_PORT,
        useSsl = BuildConfig.NAKAMA_SSL,
        serverKey = BuildConfig.NAKAMA_SERVER_KEY,
    )
    private val nakamaClient = NakamaClient(nakamaConfig)
    private val sessionStore = DataStoreSessionStore(context)
    private val sessionManager = SessionManager(nakamaClient, sessionStore)

    val authRepository = AuthRepository(
        config = nakamaConfig,
        client = nakamaClient,
        sessionManager = sessionManager,
        store = sessionStore,
        google = GoogleSignInClient(BuildConfig.GOOGLE_WEB_CLIENT_ID),
    )
    val profileRepository = ProfileRepository(nakamaClient, sessionManager)
}

class RastoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
