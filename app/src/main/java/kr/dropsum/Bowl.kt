package kr.dropsum

import kotlin.math.*

/** Lower arc of one circle, shared by the drawing, aim guide and solver. */
object Bowl {
    const val CENTER = Game.WIDTH / 2
    const val RADIUS = 340f
    val edgeAngle = Math.toDegrees(asin(CENTER / RADIUS.toDouble())).toFloat()
    val rise = RADIUS - sqrt(RADIUS * RADIUS - CENTER * CENTER)

    fun touches(b: Ball, height: Float): Boolean {
        if (b.y < height - rise - b.radius) return false
        val dx = b.x - CENTER
        val dy = b.y - height + RADIUS
        val limit = RADIUS - b.radius
        return dx * dx + dy * dy >= limit * limit
    }

    fun resolve(b: Ball, height: Float, damp: Boolean) {
        if (!touches(b, height)) return
        val dx = b.x - CENTER
        val dy = b.y - height + RADIUS
        val distance = hypot(dx, dy)
        val nx = dx / distance
        val ny = dy / distance
        val approach = b.vx * nx + b.vy * ny
        b.skin.press(nx, ny, .09f, approach)
        val depth = max(0f, distance - (RADIUS - .91f * b.radius))
        b.x -= nx * depth
        b.y -= ny * depth

        // Gravity keeps its downhill component. Apply rolling drag once per step.
        val bounce = if (approach > 160f) -.12f * approach else min(0f, approach)
        val tangent = (b.vx * ny - b.vy * nx) * (if (damp) .968f else 1f)
        b.vx = tangent * ny + bounce * nx
        b.vy = -tangent * nx + bounce * ny
    }
}
