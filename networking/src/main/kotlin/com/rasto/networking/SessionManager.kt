package com.rasto.networking

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface SessionStore {
    suspend fun load(): NakamaSession?
    suspend fun save(session: NakamaSession)
    suspend fun clear()
}

/**
 * Geçerli oturumu verir; süresi dolmuşsa yeniler. Yenileme de mümkün değilse
 * oturumu temizler ve [NakamaException.Kind.UNAUTHORIZED] fırlatır.
 */
class SessionManager(
    private val client: NakamaClient,
    private val store: SessionStore,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    private val mutex = Mutex()

    suspend fun current(): NakamaSession? = store.load()

    suspend fun requireSession(): NakamaSession = mutex.withLock {
        val session = store.load() ?: throw notSignedIn()
        val now = clock()
        if (!session.isExpired(now)) return@withLock session
        if (!session.canRefresh(now)) {
            store.clear()
            throw notSignedIn()
        }
        val refreshed = try {
            client.refresh(session)
        } catch (e: NakamaException) {
            if (e.kind == NakamaException.Kind.UNAUTHORIZED) store.clear()
            throw e
        }
        store.save(refreshed)
        refreshed
    }

    /** Oturumla çağrı yapar; sunucu 401 dönerse bir kez yenileyip tekrar dener. */
    suspend fun <T> withSession(block: suspend (NakamaSession) -> T): T {
        val session = requireSession()
        return try {
            block(session)
        } catch (e: NakamaException) {
            if (e.kind != NakamaException.Kind.UNAUTHORIZED || !session.canRefresh(clock())) throw e
            val refreshed = mutex.withLock { client.refresh(session).also { store.save(it) } }
            block(refreshed)
        }
    }

    private fun notSignedIn() = NakamaException(NakamaException.Kind.UNAUTHORIZED, 401, "Oturum bulunamadı")
}
