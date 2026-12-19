package kr.dropsum

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private val game = Game(Random(1))

    @Test fun entryCentersFromBothSidesAndRequiresGrab() {
        val starts = (1..24).map { Game(Random(it)).active.x }
        assertTrue(starts.any { it < 0 } && starts.any { it > Game.WIDTH })
        assertFalse(game.grab(game.active.x, 46f))
        repeat(60) { game.step(600f) }
        assertEquals(180f, game.active.x)
        assertFalse(game.grab(20f, 46f))
        game.drop()
        assertTrue(game.balls.isEmpty())
        assertTrue(game.grab(180f, 46f))
        game.aim(-85f, 0f)
        assertEquals(.5f, game.power, .001f)
        game.aim(300f, 400f)
        assertEquals(1f, game.power, .001f)
        game.drop()
        game.drop()
        assertEquals(576f, game.balls.single().vx, .01f)
        assertEquals(768f, game.balls.single().vy, .01f)
        assertFalse(game.ready)
    }

    @Test fun cancelledDragDoesNotFire() {
        repeat(60) { game.step(600f) }
        game.grab(180f, 46f)
        game.aim(150f, 80f)
        game.cancel()
        game.drop()
        assertEquals(0f, game.power)
        assertTrue(game.balls.isEmpty())
    }

    @Test fun heavyBallPushesLightBallAndSkinRecovers() {
        val heavy = Ball(32, 100f, 200f)
        val light = Ball(2, 158f, 200f)
        heavy.vx = 420f
        game.balls.addAll(listOf(heavy, light))
        game.step(700f)
        assertTrue(light.vx > heavy.vx)
        assertTrue(heavy.vx > 360f)
        assertTrue(light.skin.reach[16] < light.skin.top)
        repeat(120) { light.skin.resetContacts(); light.skin.update() }
        assertEquals(1f, light.skin.reach[16], .005f)
    }

    @Test fun floorFlattensRestingBall() {
        val b = Ball(8, 180f, 200f)
        game.balls.add(b)
        repeat(240) { game.step(600f) }
        assertTrue(b.skin.reach[Jelly.N / 4] < .95f)
        assertTrue(b.skin.reach[0] > 1f)
    }

    @Test fun bothEdgesRollToCenter() {
        for (start in listOf(35f, 325f)) {
            val round = Game()
            val ball = Ball(4, start, 200f)
            round.balls.add(ball)
            repeat(480) { round.step(600f) }
            assertEquals(180f, ball.x, 5f)
            assertTrue(kotlin.math.abs(ball.vx) < 8f)
        }
    }

    @Test fun matchingBallsMeetFromOppositeSides() {
        game.balls.addAll(listOf(Ball(8, 40f, 250f), Ball(8, 320f, 250f)))
        repeat(240) { game.step(600f) }
        assertEquals(16, game.balls.single().value)
        assertEquals(180f, game.balls.single().x, 1f)
    }

    @Test fun mergeAdvancesGuideAndSparkleExpires() {
        game.balls.addAll(listOf(Ball(32, 150f, 250f), Ball(32, 210f, 250f)))
        game.step(600f)
        val slime = game.balls.single()
        assertEquals(5, game.highestStage)
        assertEquals(64, game.score)
        assertTrue(slime.skin.sparkle > .9f)
        repeat(60) { game.step(600f) }
        assertEquals(0f, slime.skin.sparkle)
    }

    @Test fun faceRecoversAfterPressureLifts() {
        val skin = Jelly()
        skin.press(0f, -1f, .13f, 0f)
        assertTrue(skin.squeezed)
        skin.resetContacts()
        assertFalse(skin.squeezed)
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
                game.grab(180f, 46f)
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
