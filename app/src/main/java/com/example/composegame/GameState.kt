package com.example.composegame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.random.Random

enum class Phase { Countdown, Playing, Paused, Over }

enum class Kind(val emoji: String, val points: Int) {
    Apple("🍎", 10),
    Star("⭐", 30),
    Bomb("💣", 0),
}

/** 떨어지는 물건 하나. x, y는 화면 크기에 대한 비율(0~1), speed는 1초에 내려가는 화면 높이 비율. */
data class Item(val kind: Kind, val x: Float, val y: Float, val speed: Float)

const val ROUND_MS = 30_000L
const val START_LIVES = 3
const val BASKET_Y = 0.88f
const val BASKET_HALF_WIDTH = 0.11f

/**
 * 게임 규칙과 상태. 시간은 스스로 재지 않고, 코루틴이 advance / tick / spawn 을 불러 줄 때만 흐른다.
 * phase 가 바뀐 뒤 코루틴이 취소되기 전에 한 번 더 불릴 수 있어서, 셋 다 Playing 이 아니면 무시한다.
 */
class GameState(private val random: Random = Random.Default) {
    var phase by mutableStateOf(Phase.Countdown)
        private set
    var countdown by mutableIntStateOf(3)
        private set
    var score by mutableIntStateOf(0)
        private set
    var lives by mutableIntStateOf(START_LIVES)
        private set
    var timeLeftMs by mutableLongStateOf(ROUND_MS)
        private set
    var basketX by mutableFloatStateOf(0.5f)
        private set
    var items by mutableStateOf(emptyList<Item>())
        private set

    /** 0(시작) → 1(끝). 뒤로 갈수록 빨리, 자주 떨어진다. */
    private val progress get() = 1f - timeLeftMs.toFloat() / ROUND_MS
    val spawnIntervalMs get() = (900 - 500 * progress).toLong()

    fun countDown() {
        if (phase != Phase.Countdown) return
        countdown--
        if (countdown == 0) phase = Phase.Playing
    }

    fun spawn() {
        if (phase != Phase.Playing) return
        val roll = random.nextFloat()
        val kind = if (roll < 0.30f) Kind.Bomb else if (roll < 0.42f) Kind.Star else Kind.Apple
        val x = 0.08f + random.nextFloat() * 0.84f
        val speed = 0.35f + 0.35f * progress + random.nextFloat() * 0.1f
        items = items + Item(kind, x, 0f, speed)
    }

    /** 물건을 dt초만큼 내린다. 바구니 높이를 지나는 순간에 받았는지 정한다. */
    fun advance(dt: Float) {
        if (phase != Phase.Playing) return
        items = items.mapNotNull { item ->
            val next = item.copy(y = item.y + item.speed * dt)
            val crossed = item.y < BASKET_Y && next.y >= BASKET_Y
            if (crossed && abs(item.x - basketX) <= BASKET_HALF_WIDTH) {
                catch(item.kind)
                null
            } else {
                next.takeIf { it.y < 1.05f }
            }
        }
        if (lives <= 0) phase = Phase.Over
    }

    fun tick(elapsedMs: Long) {
        if (phase != Phase.Playing) return
        timeLeftMs = (timeLeftMs - elapsedMs).coerceAtLeast(0)
        if (timeLeftMs == 0L) phase = Phase.Over
    }

    fun moveBasket(x: Float) {
        if (phase == Phase.Countdown || phase == Phase.Playing) {
            basketX = x.coerceIn(BASKET_HALF_WIDTH, 1f - BASKET_HALF_WIDTH)
        }
    }

    fun pause() {
        if (phase == Phase.Countdown || phase == Phase.Playing) phase = Phase.Paused
    }

    /** 바로 움직이면 놓치기 쉬우므로 다시 3초를 세고 이어 간다. */
    fun resume() {
        if (phase != Phase.Paused) return
        countdown = 3
        phase = Phase.Countdown
    }

    fun restart() {
        score = 0
        lives = START_LIVES
        timeLeftMs = ROUND_MS
        items = emptyList()
        basketX = 0.5f
        countdown = 3
        phase = Phase.Countdown
    }

    private fun catch(kind: Kind) {
        if (kind == Kind.Bomb) lives-- else score += kind.points
    }

    /** 첫 줄은 점수·목숨·남은 시간·바구니, 그다음 줄마다 물건 하나. */
    fun encode(): String =
        (listOf("$score,$lives,$timeLeftMs,$basketX") + items.map { "${it.kind},${it.x},${it.y},${it.speed}" })
            .joinToString("\n")

    companion object {
        /** 언제 저장됐든 멈춘 상태로 되살린다. 읽을 수 없는 내용이면 null. */
        fun decode(text: String): GameState? = runCatching {
            val lines = text.lines().map { it.split(",") }
            GameState().apply {
                score = lines[0][0].toInt()
                lives = lines[0][1].toInt()
                timeLeftMs = lines[0][2].toLong()
                basketX = lines[0][3].toFloat()
                items = lines.drop(1).map { Item(Kind.valueOf(it[0]), it[1].toFloat(), it[2].toFloat(), it[3].toFloat()) }
                phase = Phase.Paused
            }
        }.getOrNull()
    }
}
