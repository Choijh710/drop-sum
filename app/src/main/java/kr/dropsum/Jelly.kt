package kr.dropsum

import kotlin.math.*

/** Radial springs let several contacts flatten different sides at once. */
class Jelly {
    companion object {
        const val N = 32
        val cosines = FloatArray(N) { cos(it * 2 * PI / N).toFloat() }
        val sines = FloatArray(N) { sin(it * 2 * PI / N).toFloat() }
    }

    val reach = FloatArray(N) { 1f }
    val top get() = reach[N * 3 / 4]
    private val speed = FloatArray(N)
    private val dent = FloatArray(N)
    private var bulge = 0f
    private var impact = 0f
    var sparkle = 0f
        private set
    var squeezed = false
        private set

    fun resetContacts() {
        dent.fill(0f)
        bulge = 0f
        impact = 0f
        squeezed = false
    }

    fun press(nx: Float, ny: Float, depth: Float, approach: Float) {
        if (depth <= 0f && approach <= 0f) return
        if (ny < -.4f && depth > .085f) squeezed = true
        val kick = (approach / 115f).coerceIn(0f, 10f)
        bulge = max(bulge, depth * .58f)
        for (i in 0 until N) {
            val dot = nx * cosines[i] + ny * sines[i]
            if (dot > .72f) dent[i] = max(dent[i], depth * (dot - .72f) / .28f)
            if (kick > impact) speed[i] += (kick - impact) * (1f - 2f * dot * dot)
        }
        impact = max(impact, kick)
    }

    fun merge(dx: Float, dy: Float) {
        sparkle = 1f
        val angle = atan2(dy, dx)
        for (i in 0 until N) {
            reach[i] = 1.15f + .32f * cos(2 * (i * 2 * PI / N - angle)).toFloat()
        }
    }

    fun update() {
        sparkle = max(0f, sparkle - Game.STEP / .48f)
        for (i in 0 until N) {
            val target = 1f + bulge - dent[i] * 1.58f
            speed[i] += ((target - reach[i]) * 510f - speed[i] * 14f) * Game.STEP
            reach[i] = (reach[i] + speed[i] * Game.STEP).coerceIn(.68f, 1.5f)
        }
    }
}
