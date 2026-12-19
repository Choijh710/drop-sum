package kr.dropsum

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private val game = Game(Random(1))

    @Test fun dropClampsAndAlternates() {
        assertTrue(game.active.x < 180)
        game.aim(-500f)
        game.drop()
        game.drop()
        val first = game.balls.single()
        assertEquals(first.radius, first.x)
        assertTrue(game.active.x > 180)
        repeat(240) { game.step(600f) }
        assertFalse(game.over)
        assertEquals(600f - first.radius, first.y)
        assertTrue(game.ready)
    }

    @Test fun chainPreservesSum() {
        game.balls.addAll(listOf(Ball(2, 60f, 300f), Ball(2, 100f, 300f), Ball(4, 128f, 300f)))
        game.step(600f)
        assertEquals(8, game.balls.single().value)
        assertEquals(8, game.score)
    }

    @Test fun persistentOverflowFreezesScore() {
        game.balls.addAll(listOf(Ball(4, 60f, 100f), Ball(8, 180f, 100f)))
        repeat(130) { game.step(140f) }
        assertTrue(game.over)
        game.drop()
        assertEquals(12, game.score)
    }

    @Test fun fullRoundEndsWithSumOfDrops() {
        var sum = 0
        repeat(15000) {
            if (game.ready) {
                assertTrue(game.active.value in listOf(2,4,8,16,32))
                sum += game.active.value
                game.aim(180f)
                game.drop()
            }
            game.step(600f)
            if (game.over) {
                assertEquals(sum, game.score)
                return
            }
        }
        fail("Stack never overflowed")
    }
}
