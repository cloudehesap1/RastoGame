package com.rasto.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.min

private val palette = mapOf(
    "disc_pool" to listOf(Color(0xFF0F5132), Color(0xFF14B8A6)),
    "eight_ball" to listOf(Color(0xFF064E3B), Color(0xFF22C55E)),
    "air_hockey" to listOf(Color(0xFF1E3A8A), Color(0xFF38BDF8)),
    "ludo" to listOf(Color(0xFF7C2D12), Color(0xFFF59E0B)),
    "tic_tac_toe" to listOf(Color(0xFF4C1D95), Color(0xFFA78BFA)),
    "chess" to listOf(Color(0xFF292524), Color(0xFF78716C)),
    "checkers" to listOf(Color(0xFF7F1D1D), Color(0xFFF87171)),
    "connect_four" to listOf(Color(0xFF1E40AF), Color(0xFF60A5FA)),
    "domino" to listOf(Color(0xFF111827), Color(0xFF4B5563)),
    "rps" to listOf(Color(0xFF831843), Color(0xFFF472B6)),
    "basketball" to listOf(Color(0xFF7C2D12), Color(0xFFFB923C)),
    "bowling" to listOf(Color(0xFF312E81), Color(0xFF818CF8)),
)

/** Her oyun için kodla çizilmiş kapak görseli (harici görsel/telif gerektirmez). */
@Composable
fun GameArt(gameId: String, modifier: Modifier = Modifier) {
    val colors = palette[gameId] ?: listOf(Color(0xFF312E81), Color(0xFF7C5CFF))
    Box(modifier.background(Brush.linearGradient(colors))) {
        Canvas(Modifier.fillMaxSize()) {
            when (gameId) {
                "disc_pool" -> discPool()
                "eight_ball" -> eightBall()
                "air_hockey" -> airHockey()
                "ludo" -> ludo()
                "tic_tac_toe" -> ticTacToe()
                "chess" -> board(Color(0xFFE7E5E4), Color(0xFF57534E), pieces = false)
                "checkers" -> board(Color(0xFFFDE68A), Color(0xFF7F1D1D), pieces = true)
                "connect_four" -> connectFour()
                "domino" -> domino()
                "rps" -> rps()
                "basketball" -> basketball()
                "bowling" -> bowling()
            }
        }
    }
}

private val DrawScope.u get() = min(size.width, size.height)
private val DrawScope.c get() = Offset(size.width / 2, size.height / 2)

private fun DrawScope.discPool() {
    val s = u * 0.72f
    val tl = Offset(c.x - s / 2, c.y - s / 2)
    drawRoundRect(Color(0xFF7C4A1E), tl, Size(s, s), CornerRadius(s * 0.08f))
    drawRoundRect(Color(0xFFF5E6C8), tl + Offset(s * 0.06f, s * 0.06f), Size(s * 0.88f, s * 0.88f), CornerRadius(s * 0.04f))
    listOf(0.13f to 0.13f, 0.87f to 0.13f, 0.13f to 0.87f, 0.87f to 0.87f).forEach { (x, y) ->
        drawCircle(Color(0xFF1C1917), s * 0.06f, tl + Offset(s * x, s * y))
    }
    drawCircle(Color(0xFFDC2626), s * 0.05f, c)
    listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1, 0 to -2, 0 to 2).forEachIndexed { i, (dx, dy) ->
        drawCircle(if (i % 2 == 0) Color(0xFF111827) else Color.White, s * 0.045f, c + Offset(dx * s * 0.1f, dy * s * 0.09f))
    }
}

private fun DrawScope.eightBall() {
    val r = u * 0.28f
    drawCircle(Color(0x33000000), r, c + Offset(r * 0.12f, r * 0.15f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFF4B5563), Color(0xFF030712)), c - Offset(r * 0.4f, r * 0.4f), r * 1.6f), r, c)
    drawCircle(Color.White, r * 0.42f, c - Offset(r * 0.12f, r * 0.12f))
    val p = c - Offset(r * 0.12f, r * 0.12f)
    drawCircle(Color(0xFF111827), r * 0.11f, p - Offset(0f, r * 0.12f), style = Stroke(r * 0.07f))
    drawCircle(Color(0xFF111827), r * 0.14f, p + Offset(0f, r * 0.13f), style = Stroke(r * 0.07f))
}

private fun DrawScope.airHockey() {
    val w = u * 0.5f
    val h = u * 0.78f
    val tl = Offset(c.x - w / 2, c.y - h / 2)
    drawRoundRect(Color(0xFFE0F2FE), tl, Size(w, h), CornerRadius(w * 0.2f))
    drawLine(Color(0xFFEF4444), Offset(tl.x, c.y), Offset(tl.x + w, c.y), w * 0.03f)
    drawCircle(Color(0xFFEF4444), w * 0.16f, c, style = Stroke(w * 0.03f))
    drawCircle(Color(0xFF111827), w * 0.08f, c + Offset(w * 0.12f, -h * 0.08f))
    drawCircle(Color(0xFFDC2626), w * 0.13f, Offset(c.x, tl.y + h * 0.18f))
    drawCircle(Color(0xFF2563EB), w * 0.13f, Offset(c.x - w * 0.1f, tl.y + h * 0.82f))
}

private fun DrawScope.ludo() {
    val s = u * 0.66f
    val tl = Offset(c.x - s / 2, c.y - s / 2)
    val q = s / 2
    listOf(Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFF3B82F6), Color(0xFFFACC15)).forEachIndexed { i, col ->
        val o = tl + Offset((i % 2) * q, (i / 2) * q)
        drawRoundRect(col, o, Size(q, q), CornerRadius(q * 0.12f))
        drawCircle(Color.White, q * 0.3f, o + Offset(q / 2, q / 2))
        drawCircle(col, q * 0.14f, o + Offset(q / 2, q / 2))
    }
    drawRoundRect(Color.White, c - Offset(s * 0.12f, s * 0.12f), Size(s * 0.24f, s * 0.24f), CornerRadius(s * 0.05f))
    drawCircle(Color(0xFF111827), s * 0.025f, c)
}

private fun DrawScope.ticTacToe() {
    val s = u * 0.62f
    val tl = Offset(c.x - s / 2, c.y - s / 2)
    val w = s * 0.045f
    for (i in 1..2) {
        drawLine(Color.White, tl + Offset(s * i / 3, 0f), tl + Offset(s * i / 3, s), w)
        drawLine(Color.White, tl + Offset(0f, s * i / 3), tl + Offset(s, s * i / 3), w)
    }
    fun cell(col: Int, row: Int) = tl + Offset(s * (col + 0.5f) / 3, s * (row + 0.5f) / 3)
    val a = s * 0.1f
    listOf(0 to 0, 1 to 1, 2 to 2).forEach { (x, y) ->
        val p = cell(x, y)
        drawLine(Color(0xFF22D3EE), p - Offset(a, a), p + Offset(a, a), w * 1.2f)
        drawLine(Color(0xFF22D3EE), p + Offset(-a, a), p + Offset(a, -a), w * 1.2f)
    }
    listOf(2 to 0, 0 to 2).forEach { (x, y) -> drawCircle(Color(0xFFFF4D8D), a, cell(x, y), style = Stroke(w * 1.2f)) }
}

private fun DrawScope.board(light: Color, dark: Color, pieces: Boolean) {
    val n = 5
    val s = u * 0.7f
    val cs = s / n
    val tl = Offset(c.x - s / 2, c.y - s / 2)
    for (x in 0 until n) for (y in 0 until n) {
        drawRect(if ((x + y) % 2 == 0) light else dark, tl + Offset(x * cs, y * cs), Size(cs, cs))
    }
    if (pieces) {
        for (x in 0 until n) for (y in 0 until n) {
            if ((x + y) % 2 == 1 && y != 2) {
                drawCircle(if (y < 2) Color(0xFF111827) else Color(0xFFF8FAFC), cs * 0.36f, tl + Offset((x + 0.5f) * cs, (y + 0.5f) * cs))
            }
        }
    } else {
        // Basit şah silueti
        val k = c
        drawCircle(Color(0xFF0C0A09), cs * 0.55f, k + Offset(0f, cs * 0.2f))
        drawRect(Color(0xFF0C0A09), k + Offset(-cs * 0.6f, cs * 0.55f), Size(cs * 1.2f, cs * 0.35f))
        drawRect(Color(0xFF0C0A09), k + Offset(-cs * 0.08f, -cs * 0.75f), Size(cs * 0.16f, cs * 0.6f))
        drawRect(Color(0xFF0C0A09), k + Offset(-cs * 0.28f, -cs * 0.6f), Size(cs * 0.56f, cs * 0.16f))
    }
}

private fun DrawScope.connectFour() {
    val cols = 5
    val rows = 4
    val cell = u * 0.14f
    val tl = Offset(c.x - cols * cell / 2, c.y - rows * cell / 2)
    drawRoundRect(Color(0xFF1D4ED8), tl - Offset(cell * 0.15f, cell * 0.15f), Size(cols * cell + cell * 0.3f, rows * cell + cell * 0.3f), CornerRadius(cell * 0.3f))
    val filled = mapOf((0 to 3) to 1, (1 to 3) to 2, (1 to 2) to 1, (2 to 3) to 1, (2 to 2) to 2, (2 to 1) to 1, (3 to 3) to 2, (3 to 2) to 2, (3 to 1) to 2, (3 to 0) to 1)
    for (x in 0 until cols) for (y in 0 until rows) {
        val col = when (filled[x to y]) { 1 -> Color(0xFFEF4444); 2 -> Color(0xFFFACC15); else -> Color(0xFF0B1437) }
        drawCircle(col, cell * 0.38f, tl + Offset((x + 0.5f) * cell, (y + 0.5f) * cell))
    }
}

private fun DrawScope.domino() {
    fun tile(center: Offset, a: Int, b: Int, rot: Boolean) {
        val w = u * 0.2f
        val h = u * 0.4f
        val sz = if (rot) Size(h, w) else Size(w, h)
        val tl = center - Offset(sz.width / 2, sz.height / 2)
        drawRoundRect(Color(0xFFF8FAFC), tl, sz, CornerRadius(w * 0.15f))
        if (rot) drawLine(Color(0xFF9CA3AF), Offset(center.x, tl.y + w * 0.1f), Offset(center.x, tl.y + w * 0.9f), w * 0.04f)
        else drawLine(Color(0xFF9CA3AF), Offset(tl.x + w * 0.1f, center.y), Offset(tl.x + w * 0.9f, center.y), w * 0.04f)
        fun pips(half: Offset, n: Int) {
            val d = w * 0.22f
            val pts = when (n) {
                1 -> listOf(Offset.Zero)
                2 -> listOf(Offset(-d, -d), Offset(d, d))
                3 -> listOf(Offset(-d, -d), Offset.Zero, Offset(d, d))
                4 -> listOf(Offset(-d, -d), Offset(d, -d), Offset(-d, d), Offset(d, d))
                5 -> listOf(Offset(-d, -d), Offset(d, -d), Offset.Zero, Offset(-d, d), Offset(d, d))
                else -> listOf(Offset(-d, -d), Offset(d, -d), Offset(-d, 0f), Offset(d, 0f), Offset(-d, d), Offset(d, d))
            }
            pts.forEach { drawCircle(Color(0xFF111827), w * 0.07f, half + it) }
        }
        val off = if (rot) Offset(h / 4, 0f) else Offset(0f, h / 4)
        pips(center - off, a)
        pips(center + off, b)
    }
    tile(c + Offset(-u * 0.14f, 0f), 6, 3, rot = false)
    tile(c + Offset(u * 0.14f, u * 0.05f), 5, 2, rot = false)
}

private fun DrawScope.rps() {
    val r = u * 0.13f
    drawCircle(Color(0xFF9CA3AF), r, c + Offset(-u * 0.2f, u * 0.1f))
    drawRect(Color.White, c + Offset(-r * 0.75f, -u * 0.22f), Size(r * 1.5f, r * 1.9f))
    drawLine(Color(0xFF9CA3AF), c + Offset(-r * 0.5f, -u * 0.17f), c + Offset(r * 0.5f, -u * 0.17f), r * 0.1f)
    drawLine(Color(0xFF9CA3AF), c + Offset(-r * 0.5f, -u * 0.12f), c + Offset(r * 0.5f, -u * 0.12f), r * 0.1f)
    val sc = c + Offset(u * 0.2f, u * 0.1f)
    drawCircle(Color(0xFFFDE68A), r * 0.4f, sc + Offset(-r * 0.5f, r * 0.6f), style = Stroke(r * 0.15f))
    drawCircle(Color(0xFFFDE68A), r * 0.4f, sc + Offset(r * 0.5f, r * 0.6f), style = Stroke(r * 0.15f))
    drawLine(Color(0xFFE5E7EB), sc + Offset(-r * 0.3f, r * 0.25f), sc + Offset(r * 0.5f, -r * 1.1f), r * 0.18f)
    drawLine(Color(0xFFE5E7EB), sc + Offset(r * 0.3f, r * 0.25f), sc + Offset(-r * 0.5f, -r * 1.1f), r * 0.18f)
}

private fun DrawScope.basketball() {
    val r = u * 0.2f
    val hoop = Offset(c.x + u * 0.12f, c.y - u * 0.22f)
    drawRect(Color.White, hoop + Offset(-u * 0.14f, -u * 0.14f), Size(u * 0.28f, u * 0.18f), style = Stroke(u * 0.015f))
    drawLine(Color(0xFFF97316), hoop + Offset(-u * 0.08f, u * 0.05f), hoop + Offset(u * 0.08f, u * 0.05f), u * 0.02f)
    val b = Offset(c.x - u * 0.08f, c.y + u * 0.1f)
    drawCircle(Color(0xFFEA580C), r, b)
    drawLine(Color(0xFF431407), b - Offset(r, 0f), b + Offset(r, 0f), r * 0.07f)
    drawLine(Color(0xFF431407), b - Offset(0f, r), b + Offset(0f, r), r * 0.07f)
    drawCircle(Color(0xFF431407), r * 0.7f, b - Offset(r * 0.95f, 0f), style = Stroke(r * 0.07f))
    drawCircle(Color(0xFF431407), r * 0.7f, b + Offset(r * 0.95f, 0f), style = Stroke(r * 0.07f))
}

private fun DrawScope.bowling() {
    val pw = u * 0.07f
    listOf(0 to 0, -1 to 1, 1 to 1, -2 to 2, 0 to 2, 2 to 2).forEach { (dx, row) ->
        val base = Offset(c.x + u * 0.1f + dx * pw * 0.9f, c.y - u * 0.22f + row * pw * 0.9f)
        drawOval(Color.White, base - Offset(pw / 2, 0f), Size(pw, pw * 2.2f))
        drawCircle(Color.White, pw * 0.32f, base - Offset(0f, pw * 0.15f))
        drawLine(Color(0xFFDC2626), base + Offset(-pw * 0.3f, pw * 0.5f), base + Offset(pw * 0.3f, pw * 0.5f), pw * 0.12f)
    }
    val ball = Offset(c.x - u * 0.15f, c.y + u * 0.18f)
    drawCircle(Color(0xFF1E1B4B), u * 0.14f, ball)
    listOf(Offset(-0.04f, -0.05f), Offset(0.02f, -0.06f), Offset(-0.01f, 0f)).forEach {
        drawCircle(Color(0xFF0A0A1A), u * 0.018f, ball + Offset(it.x * u, it.y * u))
    }
}
