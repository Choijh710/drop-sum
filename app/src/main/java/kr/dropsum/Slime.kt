package kr.dropsum

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

private val colors = listOf(
    Color(0xff55edb4), Color(0xff61c7ff), Color(0xffffd55b), Color(0xffff8c70),
    Color(0xffc29aff), Color(0xffff90c6), Color(0xffb6ec58), Color(0xff63e6fa),
    Color(0xffffad48), Color(0xff9aabff), Color(0xffff7495), Color(0xffffed93)
)
private val face = Color(0xff282342)
private val gold = Color(0xffffdb55)
private val smile = Stroke(7f, cap = StrokeCap.Round)

@Composable
fun SlimeGuide(highest: Int) {
    val first = max(0, highest - 5)
    val icons = remember(first) { List(7) { Ball(1 shl (first + it + 1), 0f, 0f) } }
    val path = remember { Path() }
    Canvas(Modifier.fillMaxWidth().height(48.dp)) {
        val gap = size.width / 7
        val r = min(gap * .29f, size.height * .28f)
        for ((i, b) in icons.withIndex()) {
            val x = gap * (i + .5f)
            val y = size.height * .54f
            if (i > 0) {
                val tip = Offset(x - gap / 2 + r * .1f, y)
                for (side in listOf(-1, 1)) {
                    drawLine(Color(0xff7e8bab), tip, tip + Offset(-r * .24f, side * r * .26f),
                        r * .11f, StrokeCap.Round)
                }
            }
            translate(x, y) { scale(r / b.radius, Offset.Zero) { drawSlime(b, path, 0) } }
        }
    }
}

// Each design is drawn in local coordinates with a 100-unit radius.
internal fun DrawScope.drawSlime(b: Ball, path: Path, tick: Int, aiming: Boolean = false) {
    val tint = colors[b.stage % colors.size]
    translate(b.x, b.y) {
        scale(b.radius / 100f, Offset.Zero) {
            fun point(i: Int): Offset {
                val y = Jelly.sines[i]
                val spread = 1f + .09f * y
                return Offset(Jelly.cosines[i] * spread, y) * (100f * b.skin.reach[i])
            }
            path.reset()
            val start = (point(Jelly.N - 1) + point(0)) * .5f
            path.moveTo(start.x, start.y)
            for (i in 0 until Jelly.N) {
                val p = point(i)
                val end = (p + point((i + 1) % Jelly.N)) * .5f
                path.quadraticBezierTo(p.x, p.y, end.x, end.y)
            }
            path.close()
            drawPath(path, Brush.radialGradient(listOf(lerp(tint, Color.White, .42f),
                tint, lerp(tint, face, .32f)), Offset(-22f, -40f), 151f))
            drawPath(path, Color.White.copy(.38f), style = Stroke(3.5f))
            scale(1f, b.skin.top.coerceIn(.78f, 1.2f), Offset.Zero) {
                rotate(-32f, Offset(-49f, -58f)) {
                    drawOval(Color.White.copy(.69f), Offset(-65f, -66f), Size(32f, 16f))
                }
                drawCircle(Color.White.copy(.7f), 5f, Offset(-68f, -37f))
                accessory(b.stage, path, tint)
            }
            translate(0f, (b.skin.top - b.skin.reach[Jelly.N / 4]) * -25f) {
                expression(b, tick, aiming)
            }
            if (b.skin.sparkle > 0) {
                val progress = 1f - b.skin.sparkle
                for (i in 0..7) {
                    val angle = i * PI / 4 + .19
                    val p = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (87f + 72f * progress)
                    val ray = 18f * sin(PI * progress).toFloat()
                    drawLine(gold, p - Offset(ray, 0f), p + Offset(ray, 0f), 5f, StrokeCap.Round)
                    drawLine(Color.White, p - Offset(0f, ray), p + Offset(0f, ray), 5f, StrokeCap.Round)
                }
            }
        }
    }
}

private fun DrawScope.expression(b: Ball, tick: Int, aiming: Boolean) {
    val flying = !aiming && hypot(b.vx, b.vy) > 330f
    val happy = b.skin.sparkle > .2f
    val blink = (tick + b.stage * 41 + b.x.toInt()) % 227 in 220..226
    for (sign in listOf(-1f, 1f)) {
        val x = sign * 36f
        drawOval(Color(0x99ff718c), Offset(sign * 55f - 16f, 21f), Size(32f, 15f))
        when {
            happy -> drawArc(face, 195f, 150f, false, Offset(x - 12f, -3f), Size(24f, 27f), style = smile)
            flying || b.skin.squeezed -> {
                val inner = Offset(x - sign * 9f, 7f)
                for (dy in listOf(-10f, 10f))
                    drawLine(face, inner, Offset(x + sign * 10f, 7f + dy), 7f, StrokeCap.Round)
                if (!flying) drawCircle(Color(0xffdafaff), 7f, Offset(sign * 49f, 21f))
            }
            blink && !aiming -> drawLine(face, Offset(x - 10f, 7f), Offset(x + 10f, 7f), 6f, StrokeCap.Round)
            else -> {
                if (aiming) drawCircle(Color.White, 21f, Offset(x, 6f))
                val look = Offset(x + b.vx / 145f, 6f + b.vy / 180f)
                drawOval(face, look - Offset(11f, 16f), Size(22f, 32f))
                drawCircle(Color.White, 4.5f, look - Offset(3f, 7f))
            }
        }
    }
    when {
        happy || flying -> {
            drawOval(face, Offset(-15f, 17f), Size(30f, 26f))
            drawOval(Color(0xffff92a4), Offset(-10f, 30f), Size(20f, 10f))
        }
        aiming -> drawCircle(face, 8f, Offset(0f, 25f))
        b.skin.squeezed -> drawArc(face, 200f, 140f, false, Offset(-12f, 22f), Size(24f, 20f), style = smile)
        else -> drawArc(face, 15f, 150f, false, Offset(-13f, 11f), Size(26f, 22f), style = smile)
    }
}

private fun DrawScope.accessory(stage: Int, path: Path, tint: Color) {
    when (stage % 6) {
        0 -> {
            drawLine(face.copy(.5f), Offset(0f, -83f), Offset(0f, -104f), 6f)
            for (s in listOf(-1f, 1f)) {
                rotate(-s * 30f, Offset(0f, -99f)) {
                    drawOval(Color(0xffabf55e), Offset(s * 15f - 20f, -110f), Size(40f, 21f))
                }
            }
        }
        1 -> for (s in listOf(-1f, 1f)) {
            val p = Offset(s * 35f, -83f)
            drawCircle(tint, 21f, p)
            drawCircle(face, 12f, p)
            drawCircle(Color.White, 5f, p - Offset(3f, 4f))
        }
        2 -> {
            for (i in 0..4) {
                val angle = i * 2 * PI / 5
                drawCircle(Color(0xfffff6ef), 14f,
                    Offset(37f + 18 * cos(angle).toFloat(), -78f + 18 * sin(angle).toFloat()))
            }
            drawCircle(Color(0xffff9040), 12f, Offset(37f, -78f))
        }
        3 -> for (s in listOf(-1f, 1f)) {
            path.reset()
            path.moveTo(s * 72f, -52f)
            path.quadraticBezierTo(s * 95f, -148f, s * 20f, -83f)
            path.close()
            drawPath(path, tint)
            drawCircle(Color(0xffffcbad), 10f, Offset(s * 60f, -83f))
        }
        4 -> for (s in listOf(-1f, 1f)) {
            rotate(20f * s, Offset(s * 30f, -71f)) {
                drawOval(tint, Offset(s * 30f - 17f, -121f), Size(34f, 61f))
                drawOval(Color(0xffffc7e2), Offset(s * 30f - 8f, -112f), Size(16f, 35f))
            }
        }
        5 -> {
            path.reset()
            path.moveTo(-34f, -74f)
            path.lineTo(-46f, -114f)
            path.lineTo(-19f, -98f)
            path.lineTo(0f, -124f)
            path.lineTo(19f, -98f)
            path.lineTo(46f, -114f)
            path.lineTo(34f, -74f)
            path.close()
            drawPath(path, gold)
            drawCircle(Color(0xfff04e80), 8f, Offset(0f, -90f))
        }
    }
    // Distinguish advanced ranks even after the body palette repeats.
    repeat(stage / 6) { i ->
        drawCircle(Color.White, 6f, Offset((i - (stage / 6 - 1) / 2f) * 17f, -43f))
    }
}
