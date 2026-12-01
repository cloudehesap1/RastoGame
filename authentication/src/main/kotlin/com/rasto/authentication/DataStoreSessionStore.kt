package com.rasto.authentication

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rasto.networking.NakamaSession
import com.rasto.networking.SessionStore
import kotlinx.coroutines.flow.first

private val Context.sessionDataStore by preferencesDataStore(name = "rasto_session")

/**
 * Sadece Nakama oturum tokenlarını uygulamanın özel alanında saklar.
 * Google hesap parolası veya Google ID token'ı hiçbir yerde saklanmaz.
 */
class DataStoreSessionStore(context: Context) : SessionStore {
    private val store = context.applicationContext.sessionDataStore
    private val tokenKey = stringPreferencesKey("token")
    private val refreshKey = stringPreferencesKey("refresh_token")

    override suspend fun load(): NakamaSession? {
        val prefs = store.data.first()
        val token = prefs[tokenKey] ?: return null
        return NakamaSession(token, prefs[refreshKey].orEmpty())
    }

    override suspend fun save(session: NakamaSession) {
        store.edit {
            it[tokenKey] = session.token
            it[refreshKey] = session.refreshToken
        }
    }

    override suspend fun clear() {
        store.edit { it.clear() }
    }
}

private val Context.modeDataStore by preferencesDataStore(name = "rasto_mode")

/** Kullanıcı çevrimdışı kipi seçtiyse uygulama yeniden açılınca da o kipte başlar. */
class ModeStore(context: Context) {
    private val store = context.applicationContext.modeDataStore
    private val offlineKey = booleanPreferencesKey("offline")

    suspend fun isOffline(): Boolean = store.data.first()[offlineKey] == true

    suspend fun setOffline(value: Boolean) {
        store.edit { it[offlineKey] = value }
    }
}
