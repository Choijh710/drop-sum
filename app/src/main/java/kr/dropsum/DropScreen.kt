package kr.dropsum

import android.graphics.Paint
import android.graphics.Typeface
import android.util.Log
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

private val ink = Color(0xff10162c)
private val mint = Color(0xff79f5d3)
private val palette = listOf(mint, Color(0xff9ecaff), Color(0xffffda75), Color(0xffff9a84),
    Color(0xffd4afff), Color(0xfffa9aca), Color(0xffbef47b))

@Composable
private fun label(text: String, size: Int, color: Color = Color.White) {
    BasicText(text, style = TextStyle(color, size.sp, FontWeight.Bold))
}

@Composable
fun DropScreen() {
    var game by remember { mutableStateOf(Game()) }
    var paused by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Int?>(null) }
    var height by remember { mutableFloatStateOf(0f) }
    val frame = remember { mutableIntStateOf(0) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val running = lifecycle == Lifecycle.State.RESUMED && !paused && result == null && height > 0
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            color = ink.toArgb()
        }
    }

    if (running) {
        LaunchedEffect(game, height) {
            Log.d("DropLoop", "START frame=${frame.intValue}")
            try {
                var last = withFrameNanos { it }
                var elapsed = 0f
                while (!game.over) {
                    val now = withFrameNanos { it }
                    elapsed += ((now - last) / 1e9f).coerceAtMost(.05f)
                    last = now
                    while (elapsed >= Game.STEP && !game.over) {
                        game.step(height)
                        elapsed -= Game.STEP
                    }
                    frame.intValue++
                }
                result = game.score
            } finally {
                Log.d("DropLoop", "STOP frame=${frame.intValue} over=${game.over}")
            }
        }
    }

    Column(Modifier.fillMaxSize().background(ink).safeDrawingPadding().padding(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            label("DROP SUM", 24, mint)
            Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xff293252))
                .clickable(enabled = running) { paused = true }.padding(16.dp, 14.dp)) {
                label("Ⅱ   일시정지", 14)
            }
        }
        val shape = RoundedCornerShape(22.dp)
        Box(Modifier.fillMaxWidth().weight(1f).clip(shape)
            .background(Color(0xff1c2542)).border(2.dp, Color(0xff414e73), shape),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().onSizeChanged {
                if (it.width > 0) height = Game.WIDTH * it.height / it.width
            }.pointerInput(game, running) {
                if (!running) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (!game.ready) return@awaitEachGesture
                    down.consume()
                    game.aim(down.position.x * Game.WIDTH / size.width)
                    while (true) {
                        val p = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (p.isConsumed) break
                        game.aim(p.position.x * Game.WIDTH / size.width)
                        p.consume()
                        if (!p.pressed) {
                            game.drop()
                            break
                        }
                    }
                }
            }) {
                frame.intValue // Invalidate only drawing on each simulation frame.
                scale(size.width / Game.WIDTH, Offset.Zero) {
                    for (x in 18..342 step 27) for (y in 130..height.toInt() step 27)
                        drawCircle(Color(0xff343f60), 1.3f, Offset(x.toFloat(), y.toFloat()))
                    drawLine(Color(0xffff8497), Offset(0f, Game.LIMIT), Offset(Game.WIDTH, Game.LIMIT),
                        2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                    if (game.ready) {
                        val a = game.active
                        drawLine(mint.copy(.4f), Offset(a.x, a.y), Offset(a.x, height),
                            2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 8f)))
                        drawBall(a, paint)
                    }
                    game.balls.forEach { drawBall(it, paint) }
                }
            }
            if (paused || result != null) {
                Column(Modifier.fillMaxSize().background(ink.copy(.9f)),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    label(if (paused) "일시정지" else "게임 오버", 28)
                    result?.let { label("총점  $it", 40, mint) }
                    Spacer(Modifier.height(24.dp))
                    Box(Modifier.clip(shape).background(mint).clickable {
                        if (paused) paused = false else {
                            game = Game()
                            result = null
                        }
                    }.padding(40.dp, 16.dp)) {
                        label(if (paused) "계속하기" else "다시 시작", 18, ink)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            label("좌우로 끌고 놓으세요  ·  같은 숫자끼리 합쳐져요", 13, Color(0xffc2ceec))
        }
    }
}

private fun DrawScope.drawBall(ball: Ball, paint: Paint) {
    val center = Offset(ball.x, ball.y)
    val color = palette[(ball.value.countTrailingZeroBits() - 1) % palette.size]
    drawCircle(color, ball.radius, center)
    drawCircle(Color.White.copy(.36f), ball.radius * .11f, center - Offset(ball.radius * .4f, ball.radius * .6f))
    val number = ball.value.toString()
    paint.textSize = ball.radius * minOf(1f, 2.65f / number.length)
    drawContext.canvas.nativeCanvas.drawText(number, ball.x, ball.y - (paint.ascent() + paint.descent()) / 2, paint)
}
