package com.example.ui

import com.example.data.MatchCategory

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab {
    HOME, MATCHES, WALLET, PROFILE
}

sealed interface OverlayScreen {
    data object None : OverlayScreen
    data class Category(val category: MatchCategory) : OverlayScreen
    data class MatchDetail(val tournamentId: String) : OverlayScreen
    data object AdminDashboard : OverlayScreen
    data object Challenges : OverlayScreen
    data object Leaderboard : OverlayScreen
    data object SeasonPass : OverlayScreen
    data object MySquad : OverlayScreen
    data object DailyCheckIn : OverlayScreen
    data object ReferEarn : OverlayScreen
    data object SupportRules : OverlayScreen
    data object Settings : OverlayScreen
    data object MissionsAndRank : OverlayScreen
    data object LuckyDraw : OverlayScreen
    data class ChatHub(val initialThreadId: String? = null) : OverlayScreen
}

data class ToastMessage(
    val id: Long,
    val text: String,
    val isError: Boolean = false
)
