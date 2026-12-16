package com.example.composegame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TitleScreen(onStart: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Sky)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("과일 바구니", color = Ink, fontSize = 44.sp, fontWeight = FontWeight.Black)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("손가락을 좌우로 움직여 바구니로 받으세요.", color = Ink)
            Text("🍎 사과 10점", color = Ink)
            Text("⭐ 별 30점", color = Ink)
            Text("💣 폭탄은 피하세요. 세 번 받으면 끝나요.", color = Ink)
            Text("30초 동안 점점 빨라집니다.", color = Ink)
        }
        Button(onClick = onStart) { Text("시작", fontSize = 20.sp) }
    }
}
