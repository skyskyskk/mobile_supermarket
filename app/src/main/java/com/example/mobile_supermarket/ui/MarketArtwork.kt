package com.example.mobile_supermarket.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

internal enum class MarketIcon { Home, Grid, Cart, Person, Chart, Box, Orders, Back, Plus, Coin }

@Composable
internal fun OutlineIcon(icon: MarketIcon, tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            fun line(vararg points: Float) {
                val path = Path().apply {
                    moveTo(points[0], points[1])
                    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
                }
                drawPath(path, tint, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            fun ring(x: Float, y: Float, radius: Float) =
                drawCircle(tint, radius, Offset(x, y), style = Stroke(1.7f))
            when (icon) {
                MarketIcon.Home -> {
                    line(3f, 11f, 12f, 3f, 21f, 11f, 21f, 20f, 3f, 20f, 3f, 11f)
                    line(9f, 20f, 9f, 14f, 15f, 14f, 15f, 20f)
                }
                MarketIcon.Grid -> for (x in listOf(4f, 14f)) for (y in listOf(4f, 14f)) {
                    drawRoundRect(tint, Offset(x, y), Size(6f, 6f), CornerRadius(1.2f), style = Stroke(1.6f))
                }
                MarketIcon.Cart -> {
                    line(2f, 4f, 5f, 4f, 8f, 16f, 18f, 16f, 21f, 7f, 6f, 7f)
                    ring(9f, 20f, 1f); ring(18f, 20f, 1f)
                }
                MarketIcon.Person -> { ring(12f, 8f, 3.4f); line(4f, 21f, 4f, 18f, 7f, 15f, 17f, 15f, 20f, 18f, 20f, 21f) }
                MarketIcon.Chart -> { line(4f, 4f, 4f, 20f, 21f, 20f); line(9f, 15f, 9f, 11f); line(14f, 15f, 14f, 7f); line(19f, 15f, 19f, 5f) }
                MarketIcon.Box -> {
                    line(4f, 8f, 12f, 4f, 20f, 8f, 20f, 17f, 12f, 21f, 4f, 17f, 4f, 8f, 12f, 12f, 20f, 8f)
                    line(12f, 12f, 12f, 21f)
                }
                MarketIcon.Orders -> { line(6f, 4f, 18f, 4f, 18f, 21f, 6f, 21f, 6f, 4f); line(9f, 9f, 15f, 9f); line(9f, 14f, 15f, 14f) }
                MarketIcon.Back -> { line(11f, 5f, 4f, 12f, 11f, 19f); line(4f, 12f, 21f, 12f) }
                MarketIcon.Plus -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
                MarketIcon.Coin -> { ring(12f, 12f, 8f); line(12f, 7f, 13.5f, 10.5f, 17f, 12f, 13.5f, 13.5f, 12f, 17f, 10.5f, 13.5f, 7f, 12f, 10.5f, 10.5f, 12f, 7f) }
            }
        }
    }
}

internal enum class SnackArt(val background: Color, val wrapper: Color, val trim: Color) {
    Chips(Color(0xFFFFE6BF), Color(0xFFBA411D), Color(0xFFFFCB6A)),
    Soda(Color(0xFFDCEBED), Color(0xFF276468), Color(0xFFA8DFC6)),
    Nuts(Color(0xFFE7EDCF), Color(0xFF5C6F3E), Color(0xFFF7D38C)),
    Candy(Color(0xFFF5E0E9), Color(0xFF9F3F66), Color(0xFFF9B6C9))
}

@Composable
internal fun SnackIllustration(art: SnackArt, modifier: Modifier, duo: Boolean = false) {
    Canvas(modifier) {
        val unit = minOf(size.width, size.height) / 112f
        val cream = Color(0xFFFFF6DA)
        translate((size.width - unit * 112f) / 2, (size.height - unit * 112f) / 2) {
            scale(unit, unit, Offset.Zero) {
                drawCircle(art.trim.copy(alpha = .38f), 47f, Offset(56f, 56f))
                drawOval(Color(0xFF402119).copy(alpha = .15f), Offset(20f, 92f), Size(76f, 10f))
                if (duo || art == SnackArt.Soda) {
                    rotate(14f, Offset(65f, 56f)) {
                        val x = if (duo) 63f else 36f
                        drawRoundRect(SnackArt.Soda.wrapper, Offset(x, 18f), Size(39f, 73f), CornerRadius(9f))
                        drawRoundRect(cream, Offset(x + 4f, 19f), Size(31f, 5f), CornerRadius(2f))
                        drawRoundRect(SnackArt.Soda.trim, Offset(x + 4f, 41f), Size(31f, 32f), CornerRadius(6f))
                        drawCircle(SnackArt.Soda.wrapper, 6f, Offset(x + 19f, 56f), style = Stroke(2f))
                        drawCircle(SnackArt.Soda.wrapper, 2f, Offset(x + 23f, 49f))
                    }
                }
                if (art != SnackArt.Soda || duo) {
                    val x = if (duo) 10f else 27f
                    rotate(-13f, Offset(x + 29f, 55f)) {
                        val packet = Path().apply {
                            moveTo(x, 16f); lineTo(x + 58f, 16f); lineTo(x + 54f, 29f)
                            lineTo(x + 56f, 79f); lineTo(x + 59f, 90f); lineTo(x, 90f)
                            lineTo(x + 3f, 79f); lineTo(x + 4f, 30f); close()
                        }
                        drawPath(packet, art.wrapper)
                        drawLine(art.trim, Offset(x + 5f, 22f), Offset(x + 53f, 22f), 3f)
                        drawLine(art.trim, Offset(x + 5f, 85f), Offset(x + 53f, 85f), 3f)
                        drawRoundRect(cream, Offset(x + 10f, 40f), Size(39f, 32f), CornerRadius(8f))
                        for (i in 0..2) rotate(21f * i - 23f, Offset(x + 24f + 6f * i, 56f)) {
                            drawOval(art.trim, Offset(x + 16f + i * 6f, 48f), Size(11f, 17f))
                        }
                    }
                }
            }
        }
    }
}
