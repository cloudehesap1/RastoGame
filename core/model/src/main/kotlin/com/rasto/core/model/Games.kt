package com.rasto.core.model

enum class GameKind { TURN_BASED, REALTIME_PHYSICS }

/**
 * Oyun kataloğu. [playable] yalnızca oyun gerçekten uçtan uca (iki cihaz, sunucu
 * doğrulaması) çalıştığında true yapılır; arayüz buna göre "Oyna" ya da "Yakında" gösterir.
 */
data class GameInfo(
    val id: String,
    val name: String,
    val tagline: String,
    val kind: GameKind,
    val plannedStage: Int,
    val playable: Boolean = false,
)

object GameCatalog {
    val all: List<GameInfo> = listOf(
        GameInfo("disc_pool", "Disc Pool", "Diskleri cebe sok, rakibini geride bırak", GameKind.REALTIME_PHYSICS, 3),
        GameInfo("eight_ball", "8 Ball Pool", "Klasik bilardo, 8 numara sona", GameKind.REALTIME_PHYSICS, 6),
        GameInfo("air_hockey", "Air Hockey", "Hızlı refleks, tek parmak", GameKind.REALTIME_PHYSICS, 6),
        GameInfo("ludo", "Ludo", "Zar at, taşlarını eve taşı", GameKind.TURN_BASED, 6),
        GameInfo("tic_tac_toe", "XOX", "Üçünü yan yana diz", GameKind.TURN_BASED, 6),
        GameInfo("chess", "Satranç", "Şah mat edene kadar", GameKind.TURN_BASED, 6),
        GameInfo("checkers", "Dama", "Atla, ye, dama çık", GameKind.TURN_BASED, 6),
        GameInfo("connect_four", "Connect Four", "Dört taşı birleştir", GameKind.TURN_BASED, 6),
        GameInfo("domino", "Domino", "Sayıları eşleştir", GameKind.TURN_BASED, 6),
        GameInfo("rps", "Taş-Kağıt-Makas", "Akıl oyunu, 3 tur", GameKind.TURN_BASED, 6),
        GameInfo("basketball", "Basketbol Atış", "Sayıyı en çok sen at", GameKind.REALTIME_PHYSICS, 6),
        GameInfo("bowling", "Mini Bowling", "Strike peşinde", GameKind.REALTIME_PHYSICS, 6),
    )

    fun byId(id: String): GameInfo? = all.firstOrNull { it.id == id }
}
