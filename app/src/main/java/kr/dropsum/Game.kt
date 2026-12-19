package kr.dropsum

import kotlin.math.*
import kotlin.random.Random

class Ball(val value: Int, var x: Float, var y: Float) {
    val stage = value.countTrailingZeroBits() - 1
    val radius = min(65f, 17f + 4f * value.countTrailingZeroBits())
    var vx = 0f
    var vy = 0f
    var overflow = 0f
    val mass = value.toFloat()
    val skin = Jelly()

    fun advance() {
        vy += 1450 * Game.STEP
        x += vx * Game.STEP
        y += vy * Game.STEP
        vx *= .994f
    }
}

class Game(private val random: Random = Random.Default) {
    companion object {
        const val WIDTH = 360f
        const val LIMIT = 104f
        const val STEP = 1f / 120
    }

    val balls = mutableListOf<Ball>()
    var highestStage = 0
        private set
    private var startX = 0f
    private var entry = 0f
    private fun spawn(): Ball {
        val value = 1 shl random.nextInt(1, 6)
        startX = if (random.nextBoolean()) -40f else WIDTH + 40f
        entry = 0f
        return Ball(value, startX, 46f)
    }
    var active = spawn()
        private set
    var aiming = false
        private set
    val power get() = hypot(active.vx, active.vy) / 960f
    var over = false
        private set
    val score get() = balls.sumOf { it.value }
    val ready get() = !over && entry >= 1f

    fun grab(x: Float, y: Float): Boolean {
        aiming = ready && hypot(x - active.x, y - active.y) <= active.radius + 10f
        return aiming
    }

    fun aim(dx: Float, dy: Float) {
        if (!aiming) return
        val down = max(0f, dy)
        val speed = 960f / max(170f, hypot(dx, down))
        active.vx = dx * speed
        active.vy = down * speed
    }

    fun cancel() {
        aiming = false
        active.vx = 0f
        active.vy = 0f
    }

    fun drop() {
        if (!aiming || !ready) return
        aiming = false
        balls.add(active)
        highestStage = max(highestStage, active.stage)
        active = spawn()
    }

    fun step(height: Float) {
        if (over) return
        entry = min(1f, entry + STEP / .48f)
        active.x = WIDTH / 2 + (startX - WIDTH / 2) * (1f - entry).pow(3)
        for (b in balls) {
            b.advance()
            b.skin.resetContacts()
        }
        repeat(6) { pass ->
            resolvePairs()
            for (b in balls) {
                val r = b.radius
                if (b.x < r || b.x > WIDTH - r) {
                    val side = if (b.x < r) -1f else 1f
                    b.skin.press(side, 0f, .07f, b.vx * side)
                    b.x = b.x.coerceIn(r * .93f, WIDTH - r * .93f)
                    if (b.vx * side > 0) b.vx *= -.32f
                }
                Bowl.resolve(b, height, damp = pass == 0)
            }
        }
        // Only count sustained overflow. A new ball must travel through the line.
        for (b in balls) {
            b.skin.update()
            b.overflow = if (b.y - b.radius * b.skin.top < LIMIT) b.overflow + STEP else 0f
            if (b.overflow >= 1f) over = true
        }
    }

    private fun resolvePairs() {
        for (i in balls.indices) {
            val a = balls[i]
            for (j in i + 1 until balls.size) {
                val b = balls[j]
                val dx = b.x - a.x
                val dy = b.y - a.y
                val distance = sqrt(dx * dx + dy * dy)
                val overlap = a.radius + b.radius - distance
                if (overlap < 0) continue
                if (a.value == b.value) {
                    balls[i] = Ball(a.value * 2, (a.x + b.x) / 2, (a.y + b.y) / 2)
                    balls[i].apply {
                        vx = (a.vx + b.vx) / 2
                        vy = (a.vy + b.vy) / 2
                        skin.merge(dx, dy)
                    }
                    balls.removeAt(j)
                    highestStage = max(highestStage, balls[i].stage)
                    return // Revisit the new ball on the next solver pass.
                }
                val nx = if (distance == 0f) 1f else dx / distance
                val ny = if (distance == 0f) 0f else dy / distance
                val shareA = b.mass / (a.mass + b.mass)
                val shareB = 1f - shareA
                val closing = max(0f, (a.vx - b.vx) * nx + (a.vy - b.vy) * ny)
                // Leave room for soft contact. The lighter skin yields more.
                val dentA = .035f + .105f * shareA
                val dentB = .035f + .105f * shareB
                val give = a.radius * dentA + b.radius * dentB
                val compression = min(1f, overlap / give)
                a.skin.press(nx, ny, dentA * compression, closing * shareA)
                b.skin.press(-nx, -ny, dentB * compression, closing * shareB)
                val correction = max(0f, overlap - give)
                a.x -= nx * correction * shareA
                a.y -= ny * correction * shareA
                b.x += nx * correction * shareB
                b.y += ny * correction * shareB
                val impulse = closing * (if (closing > 150f) 1.13f else compression)
                a.vx -= impulse * nx * shareA
                a.vy -= impulse * ny * shareA
                b.vx += impulse * nx * shareB
                b.vy += impulse * ny * shareB
            }
        }
    }
}
