package com.rasto.core.model

enum class GameKind { TURN_BASED, REALTIME_PHYSICS }

/**
 * Oyun kataloğu.
 * [offlinePlayable]: bilgisayara karşı / aynı telefonda gerçekten oynanabiliyor.
 * [onlinePlayable]: iki cihaz arasında sunucu doğrulamalı çalışıyor (henüz hiçbiri; Aşama 2–3).
 */
data class GameInfo(
    val id: String,
    val name: String,
    val tagline: String,
    val kind: GameKind,
    val plannedStage: Int,
    val offlinePlayable: Boolean = false,
    val onlinePlayable: Boolean = false,
) {
    val playable: Boolean get() = offlinePlayable || onlinePlayable
}

object GameCatalog {
    val all: List<GameInfo> = listOf(
        GameInfo("disc_pool", "Disc Pool", "Diskleri cebe sok, rakibini geride bırak", GameKind.REALTIME_PHYSICS, 3, offlinePlayable = true),
        GameInfo("eight_ball", "8 Ball Pool", "Klasik bilardo, 8 numara sona", GameKind.REALTIME_PHYSICS, 6),
        GameInfo("air_hockey", "Air Hockey", "Hızlı refleks, tek parmak · 7 gol", GameKind.REALTIME_PHYSICS, 6, offlinePlayable = true),
        GameInfo("ludo", "Ludo", "Zar at, taşlarını eve taşı", GameKind.TURN_BASED, 6),
        GameInfo("tic_tac_toe", "XOX", "Üçünü yan yana diz", GameKind.TURN_BASED, 6, offlinePlayable = true),
        GameInfo("chess", "Satranç", "Şah mat edene kadar", GameKind.TURN_BASED, 6, offlinePlayable = true),
        GameInfo("checkers", "Dama", "Türk daması · almak zorunlu", GameKind.TURN_BASED, 6, offlinePlayable = true),
        GameInfo("connect_four", "Connect Four", "Dört taşı birleştir", GameKind.TURN_BASED, 6, offlinePlayable = true),
        GameInfo("domino", "Domino", "Sayıları eşleştir", GameKind.TURN_BASED, 6),
        GameInfo("rps", "Taş-Kağıt-Makas", "3 turda 2 kazanan alır", GameKind.TURN_BASED, 6, offlinePlayable = true),
        GameInfo("basketball", "Basketbol Atış", "Sayıyı en çok sen at", GameKind.REALTIME_PHYSICS, 6),
        GameInfo("bowling", "Mini Bowling", "Strike peşinde", GameKind.REALTIME_PHYSICS, 6),
    )

    fun byId(id: String): GameInfo? = all.firstOrNull { it.id == id }
}
