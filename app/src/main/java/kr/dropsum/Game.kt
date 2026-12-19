package kr.dropsum

import kotlin.math.*
import kotlin.random.Random

class Ball(val value: Int, var x: Float, var y: Float) {
    val radius = min(65f, 17f + 4f * value.countTrailingZeroBits())
    var vx = 0f
    var vy = 0f
    var overflow = 0f
}

class Game(private val random: Random = Random.Default) {
    companion object {
        const val WIDTH = 360f
        const val LIMIT = 104f
        const val STEP = 1f / 120
    }

    val balls = mutableListOf<Ball>()
    private var left = true
    private fun spawn() = Ball(1 shl random.nextInt(1, 6), if (left) 44f else WIDTH - 44f, 46f)
    var active = spawn()
        private set
    var cooldown = 0f
        private set
    var over = false
        private set
    val score get() = balls.sumOf { it.value }
    val ready get() = !over && cooldown <= 0

    fun aim(x: Float) {
        if (ready) active.x = x.coerceIn(active.radius, WIDTH - active.radius)
    }

    fun drop() {
        if (!ready) return
        balls.add(active)
        left = !left
        active = spawn()
        cooldown = .48f
    }

    fun step(height: Float) {
        if (over) return
        cooldown = max(0f, cooldown - STEP)
        for (b in balls) {
            b.vy += 1450 * STEP
            b.x += b.vx * STEP
            b.y += b.vy * STEP
            b.vx *= .994f
        }
        repeat(6) {
            resolvePairs()
            for (b in balls) {
                val r = b.radius
                if (b.x < r || b.x > WIDTH - r) {
                    b.x = b.x.coerceIn(r, WIDTH - r)
                    b.vx *= -.23f
                }
                if (b.y >= height - r) {
                    b.y = height - r
                    b.vy = min(0f, b.vy)
                    b.vx *= .92f
                }
            }
        }
        // Only count sustained overflow. A new ball must travel through the line.
        for (b in balls) {
            b.overflow = if (b.y - b.radius < LIMIT) b.overflow + STEP else 0f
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
                    balls.removeAt(j)
                    return // Revisit the new ball on the next solver pass.
                }
                val nx = if (distance == 0f) 1f else dx / distance
                val ny = if (distance == 0f) 0f else dy / distance
                a.x -= nx * overlap / 2
                a.y -= ny * overlap / 2
                b.x += nx * overlap / 2
                b.y += ny * overlap / 2
                val impulse = max(0f, (a.vx - b.vx) * nx + (a.vy - b.vy) * ny) * .52f
                a.vx -= impulse * nx
                a.vy -= impulse * ny
                b.vx += impulse * nx
                b.vy += impulse * ny
            }
        }
    }
}
