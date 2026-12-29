package com.urii.app.core.datastore

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-user Xu Urii, Daily Check-In & Daily Play Limit store.
 * Always commits synchronously (`commit = true`) so closing the app immediately
 * after checking in or winning a game never loses coins, streak, or play counts.
 * Convention: 1 xu = 1đ.
 */
data class RewardsSnapshot(
    val userId: String = "guest",
    val coins: Int = 0,
    val streak: Int = 0,
    val checkedInToday: Boolean = false,
    val nextCheckInReward: Int = 100,
    val dailyGameCoinsEarned: Int = 0,
    val dailyGameCoinsCap: Int = 250,
    val gamePlaysToday: Int = 0,
    val maxDailyGamePlays: Int = 5,
) {
    val remainingPlays: Int get() = (maxDailyGamePlays - gamePlaysToday).coerceAtLeast(0)
}

@Singleton
class UriiRewardsStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val streakRewards = listOf(100, 150, 200, 250, 300, 400, 600)
    private val dailyGameCap = 250
    private val maxDailyPlays = 5
    private val _state = MutableStateFlow(RewardsSnapshot())
    val state: StateFlow<RewardsSnapshot> = _state.asStateFlow()

    private fun prefs(userId: String) =
        context.getSharedPreferences("urii_rewards_${userId.ifBlank { "guest" }}", Context.MODE_PRIVATE)

    private fun todayStr(): String = LocalDate.now().toString()
    private fun yesterdayStr(): String = LocalDate.now().minusDays(1).toString()

    fun refresh(userId: String?) {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        val p = prefs(uid)
        val today = todayStr()
        val lastCheckIn = p.getString("last_check_in", null)
        val savedStreak = p.getInt("streak", 0)
        val checkedToday = lastCheckIn == today
        val effectiveStreak = when {
            checkedToday -> savedStreak.coerceAtLeast(1)
            lastCheckIn == yesterdayStr() -> savedStreak
            else -> 0
        }
        val nextDayIdx = effectiveStreak % streakRewards.size
        val gameDate = p.getString("game_date", null)
        val gameEarned = if (gameDate == today) p.getInt("game_earned", 0) else 0
        val playDate = p.getString("play_date", null)
        val playsToday = if (playDate == today) p.getInt("plays_today", 0) else 0

        _state.value = RewardsSnapshot(
            userId = uid,
            coins = p.getInt("coins", 0),
            streak = effectiveStreak,
            checkedInToday = checkedToday,
            nextCheckInReward = streakRewards[nextDayIdx],
            dailyGameCoinsEarned = gameEarned,
            dailyGameCoinsCap = dailyGameCap,
            gamePlaysToday = playsToday,
            maxDailyGamePlays = maxDailyPlays,
        )
    }

    /** Returns coins earned (> 0) if check-in succeeded, or 0 if already checked in today. */
    fun checkIn(userId: String?): Int {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val cur = _state.value
        if (cur.checkedInToday) return 0
        val newStreak = cur.streak + 1
        val reward = streakRewards[(newStreak - 1) % streakRewards.size]
        val newCoins = cur.coins + reward
        prefs(uid).edit(commit = true) {
            putInt("coins", newCoins)
            putInt("streak", newStreak)
            putString("last_check_in", todayStr())
        }
        refresh(uid)
        return reward
    }

    /** Consumes 1 daily reward play if available. Returns true if allowed. */
    fun consumeGamePlay(userId: String?): Boolean {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val cur = _state.value
        if (cur.gamePlaysToday >= maxDailyPlays) return false
        prefs(uid).edit(commit = true) {
            putString("play_date", todayStr())
            putInt("plays_today", cur.gamePlaysToday + 1)
        }
        refresh(uid)
        return true
    }

    /** Awards game coins up to the daily cap. Returns actual coins awarded. */
    fun awardGameCoins(userId: String?, requestedCoins: Int): Int {
        if (requestedCoins <= 0) return 0
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val cur = _state.value
        val remaining = (dailyGameCap - cur.dailyGameCoinsEarned).coerceAtLeast(0)
        val grant = minOf(requestedCoins, remaining)
        if (grant <= 0) return 0
        prefs(uid).edit(commit = true) {
            putInt("coins", cur.coins + grant)
            putString("game_date", todayStr())
            putInt("game_earned", cur.dailyGameCoinsEarned + grant)
        }
        refresh(uid)
        return grant
    }

    /** Deducts spent Urii Coins (1 xu = 1₫) synchronously when placing an order. */
    fun deductCoins(userId: String?, amount: Int): Int {
        if (amount <= 0) return _state.value.coins
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val cur = _state.value
        val next = (cur.coins - amount).coerceAtLeast(0)
        prefs(uid).edit(commit = true) {
            putInt("coins", next)
        }
        _state.value = cur.copy(userId = uid, coins = next)
        return next
    }

    /** Syncs coin balance strictly from server after an order spend/refund. */
    fun setCoinsExact(userId: String?, exactCoins: Int) {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val next = exactCoins.coerceAtLeast(0)
        prefs(uid).edit(commit = true) {
            putInt("coins", next)
        }
        _state.value = _state.value.copy(userId = uid, coins = next)
    }

    fun shouldAutoShowCheckIn(userId: String?): Boolean {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val cur = _state.value
        if (cur.checkedInToday) return false
        val dismissedDate = prefs(uid).getString("popup_dismissed_date", null)
        return dismissedDate != todayStr()
    }

    fun markCheckInPopupShownToday(userId: String?) {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        prefs(uid).edit(commit = true) {
            putString("popup_dismissed_date", todayStr())
        }
    }

    fun rewardForDay(dayIndexZeroBased: Int): Int =
        streakRewards[dayIndexZeroBased.coerceIn(0, streakRewards.lastIndex)]

    /**
     * Safely merges Backend rewards snapshot into local cache so an empty/stale server
     * response never wipes out freshly earned local coins or today's check-in.
     */
    fun applyServerSnapshot(
        userId: String?,
        coins: Int,
        streak: Int,
        checkedInToday: Boolean,
        nextCheckInReward: Int,
        dailyGameCoinsEarned: Int,
        dailyGameCoinsCap: Int
    ) {
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val local = _state.value
        val mergedCoins = maxOf(local.coins, coins.coerceAtLeast(0))
        val mergedStreak = maxOf(local.streak, streak.coerceAtLeast(0))
        val mergedChecked = local.checkedInToday || checkedInToday
        val mergedGameEarned = maxOf(local.dailyGameCoinsEarned, dailyGameCoinsEarned.coerceAtLeast(0))
        val effectiveCap = minOf(dailyGameCap, dailyGameCoinsCap.coerceAtLeast(1))

        prefs(uid).edit(commit = true) {
            putInt("coins", mergedCoins)
            putInt("streak", mergedStreak)
            if (mergedChecked) putString("last_check_in", todayStr())
            putString("game_date", todayStr())
            putInt("game_earned", mergedGameEarned)
        }
        _state.value = local.copy(
            userId = uid,
            coins = mergedCoins,
            streak = mergedStreak,
            checkedInToday = mergedChecked,
            nextCheckInReward = if (mergedChecked) nextCheckInReward else local.nextCheckInReward,
            dailyGameCoinsEarned = mergedGameEarned,
            dailyGameCoinsCap = effectiveCap,
        )
    }
}
