package com.example.composegame

import android.content.Context

/** 하던 판을 파일에 남긴다. 앱이 튕기거나 종료돼도 다시 열면 멈춘 상태로 이어 할 수 있다. */
class SavedGame(context: Context) {
    private val prefs = context.getSharedPreferences("saved_game", Context.MODE_PRIVATE)

    fun load(): GameState? = prefs.getString("game", null)?.let(GameState::decode)

    fun save(state: GameState) {
        if (state.phase == Phase.Over) clear() else prefs.edit().putString("game", state.encode()).apply()
    }

    fun clear() = prefs.edit().remove("game").apply()
}
