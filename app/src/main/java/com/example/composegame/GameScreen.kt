package com.example.composegame

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val Sky = Color(0xFFCFEBFF)
val Ink = Color(0xFF1D2B3A)
private val Wicker = Color(0xFFB5793A)
private val WickerDark = Color(0xFF8A5622)

@Composable
fun GameScreen(onExit: () -> Unit) {
    val state = remember { GameState() }
    GameCoroutines(state)

    Box(Modifier.fillMaxSize().background(Sky)) {
        PlayField(state)
        Hud(state, Modifier.safeDrawingPadding())
        when (state.phase) {
            Phase.Countdown -> Text(
                "${state.countdown}",
                Modifier.align(Alignment.Center),
                color = Ink,
                fontSize = 120.sp,
                fontWeight = FontWeight.Black,
            )
            Phase.Over -> Panel(
                title = if (state.lives == 0) "펑! 게임 끝" else "시간 끝!",
                body = "점수 ${state.score}점",
                button = "다시 하기",
                onButton = state::restart,
                onExit = onExit,
                modifier = Modifier.align(Alignment.Center),
            )
            Phase.Playing, Phase.Paused -> Unit
        }
    }
}

/**
 * 게임의 시간을 흐르게 하는 코루틴들. key 가 phase 라서 단계가 바뀌면 이전 코루틴이 취소되고,
 * Playing 안의 셋은 같은 부모의 자식이라 함께 취소된다.
 */
@Composable
private fun GameCoroutines(state: GameState) {
    LaunchedEffect(state.phase) {
        when (state.phase) {
            Phase.Countdown -> while (true) {
                delay(1000)
                state.countDown()
            }
            Phase.Playing -> {
                launch { frameLoop(state) }
                launch { spawner(state) }
                launch { timer(state) }
            }
            Phase.Paused, Phase.Over -> Unit
        }
    }
}

private suspend fun frameLoop(state: GameState) {
    var last = withFrameNanos { it }
    while (true) {
        val now = withFrameNanos { it }
        state.advance((now - last) / 1_000_000_000f)
        last = now
    }
}

private suspend fun spawner(state: GameState) {
    while (true) {
        state.spawn()
        delay(state.spawnIntervalMs)
    }
}

/** delay 는 요청보다 조금 늦게 깨어나므로 횟수를 세지 않고 실제로 지난 시간을 잰다. */
private suspend fun timer(state: GameState) {
    var last = SystemClock.elapsedRealtime()
    while (true) {
        delay(100)
        val now = SystemClock.elapsedRealtime()
        state.tick(now - last)
        last = now
    }
}

@Composable
private fun PlayField(state: GameState) {
    val measurer = rememberTextMeasurer()
    Canvas(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val finger = awaitPointerEvent().changes.firstOrNull { it.pressed } ?: continue
                        state.moveBasket(finger.position.x / size.width)
                    }
                }
            },
    ) {
        for (item in state.items) {
            val emoji = measurer.measure(item.kind.emoji, TextStyle(fontSize = 40.sp))
            drawText(
                emoji,
                topLeft = Offset(
                    item.x * size.width - emoji.size.width / 2f,
                    item.y * size.height - emoji.size.height / 2f,
                ),
            )
        }
        val half = BASKET_HALF_WIDTH * size.width
        val left = state.basketX * size.width - half
        val top = BASKET_Y * size.height
        drawRoundRect(Wicker, Offset(left, top), Size(half * 2, 48.dp.toPx()), CornerRadius(16.dp.toPx()))
        drawRoundRect(WickerDark, Offset(left, top), Size(half * 2, 12.dp.toPx()), CornerRadius(6.dp.toPx()))
    }
}

@Composable
private fun Hud(state: GameState, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${state.score}점", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("⏱ ${(state.timeLeftMs + 999) / 1000}", color = Ink, fontSize = 24.sp)
        Text("❤️".repeat(state.lives), fontSize = 20.sp)
    }
}

@Composable
private fun Panel(
    title: String,
    body: String,
    button: String,
    onButton: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .background(Color.White, RoundedCornerShape(24.dp))
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Text(body, color = Ink, fontSize = 20.sp)
        Button(onClick = onButton) { Text(button) }
        TextButton(onClick = onExit) { Text("처음으로") }
    }
}
