package com.example.composegame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameStateTest {
    private fun playing(seed: Int = 1) = GameState(Random(seed)).apply { repeat(3) { countDown() } }

    /** kind 가 나올 때까지 떨어뜨리고, 그 물건만 바구니로 받는다. */
    private fun GameState.catchOne(kind: Kind) {
        while (true) {
            spawn()
            val item = items.last()
            moveBasket(if (item.kind == kind) item.x else if (item.x < 0.5f) 1f else 0f)
            advance(10f)
            if (item.kind == kind) return
        }
    }

    @Test
    fun 셋을_세면_시작한다() {
        val s = GameState()
        repeat(2) { s.countDown() }
        assertEquals(Phase.Countdown, s.phase)
        s.countDown()
        assertEquals(Phase.Playing, s.phase)
    }

    @Test
    fun 과일은_점수_폭탄은_목숨() {
        val s = playing()
        s.catchOne(Kind.Apple)
        assertEquals(10, s.score)
        s.catchOne(Kind.Star)
        assertEquals(40, s.score)
        s.catchOne(Kind.Bomb)
        assertEquals(2, s.lives)
        assertEquals(40, s.score)
    }

    @Test
    fun 폭탄_세_번이면_끝난다() {
        val s = playing()
        repeat(3) { s.catchOne(Kind.Bomb) }
        assertEquals(Phase.Over, s.phase)
    }

    @Test
    fun 시간이_다_되면_끝난다() {
        val s = playing()
        s.tick(ROUND_MS + 50)
        assertEquals(0L, s.timeLeftMs)
        assertEquals(Phase.Over, s.phase)
    }

    @Test
    fun 멈춘_동안에는_아무것도_변하지_않고_이어_하면_그대로다() {
        val s = playing()
        s.spawn()
        s.advance(0.5f)
        s.tick(1000)
        s.pause()
        val before = s.items
        s.advance(1f)
        s.tick(1000)
        s.spawn()
        assertEquals(before, s.items)
        assertEquals(ROUND_MS - 1000, s.timeLeftMs)
        s.resume()
        assertEquals(Phase.Countdown, s.phase)
        repeat(3) { s.countDown() }
        assertEquals(before, s.items)
    }

    @Test
    fun 저장했다_되살리면_멈춘_상태로_그대로다() {
        val s = playing()
        s.catchOne(Kind.Apple)
        s.catchOne(Kind.Bomb)
        s.tick(5000)
        s.spawn()
        s.advance(0.5f)
        val r = GameState.decode(s.encode())!!
        assertEquals(Phase.Paused, r.phase)
        assertEquals(listOf(s.score, s.lives, s.timeLeftMs, s.basketX, s.items), listOf(r.score, r.lives, r.timeLeftMs, r.basketX, r.items))
        r.resume()
        assertEquals(Phase.Countdown, r.phase)
    }

    @Test
    fun 깨진_저장은_무시한다() {
        assertEquals(null, GameState.decode(""))
        assertEquals(null, GameState.decode("10,3,20000,0.5\nBanana,0,0,1"))
    }

    @Test
    fun 바구니는_화면_밖으로_나가지_않고_물건은_점점_자주_나온다() {
        val s = playing()
        s.moveBasket(-1f)
        assertEquals(BASKET_HALF_WIDTH, s.basketX)
        val first = s.spawnIntervalMs
        s.tick(ROUND_MS / 2)
        assertTrue(s.spawnIntervalMs < first)
    }
}
