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
 * Local per-user Xu Urii & Daily Check-In rewards store.
 * Convention: 1 xu = 1đ.
 * - Daily check-in streak rewards (Day 1..7): 100, 150, 200, 250, 300, 400, 600 xu.
 * - Urii Game rewards capped at 1,000 xu/day to keep the 1 xu = 1đ economy fair.
 */
data class RewardsSnapshot(
    val userId: String = "guest",
    val coins: Int = 0,
    val streak: Int = 0,
    val checkedInToday: Boolean = false,
    val nextCheckInReward: Int = 100,
    val dailyGameCoinsEarned: Int = 0,
    val dailyGameCoinsCap: Int = 1000,
)

@Singleton
class UriiRewardsStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val streakRewards = listOf(100, 150, 200, 250, 300, 400, 600)
    private val dailyGameCap = 1000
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
        val nextDayIdx = if (checkedToday) {
            (effectiveStreak % streakRewards.size)
        } else {
            (effectiveStreak % streakRewards.size)
        }
        val gameDate = p.getString("game_date", null)
        val gameEarned = if (gameDate == today) p.getInt("game_earned", 0) else 0

        _state.value = RewardsSnapshot(
            userId = uid,
            coins = p.getInt("coins", 0),
            streak = effectiveStreak,
            checkedInToday = checkedToday,
            nextCheckInReward = streakRewards[nextDayIdx],
            dailyGameCoinsEarned = gameEarned,
            dailyGameCoinsCap = dailyGameCap,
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
        prefs(uid).edit {
            putInt("coins", newCoins)
            putInt("streak", newStreak)
            putString("last_check_in", todayStr())
        }
        refresh(uid)
        return reward
    }

    /** Awards game coins up to the daily 1,000 xu cap. Returns actual coins awarded. */
    fun awardGameCoins(userId: String?, requestedCoins: Int): Int {
        if (requestedCoins <= 0) return 0
        val uid = userId?.takeIf { it.isNotBlank() } ?: "guest"
        refresh(uid)
        val cur = _state.value
        val remaining = (dailyGameCap - cur.dailyGameCoinsEarned).coerceAtLeast(0)
        val grant = minOf(requestedCoins, remaining)
        if (grant <= 0) return 0
        prefs(uid).edit {
            putInt("coins", cur.coins + grant)
            putString("game_date", todayStr())
            putInt("game_earned", cur.dailyGameCoinsEarned + grant)
        }
        refresh(uid)
        return grant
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
        prefs(uid).edit {
            putString("popup_dismissed_date", todayStr())
        }
    }

    fun rewardForDay(dayIndexZeroBased: Int): Int =
        streakRewards[dayIndexZeroBased.coerceIn(0, streakRewards.lastIndex)]

    /** Syncs authoritative rewards snapshot returned by Backend MongoDB into local cache & UI. */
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
        prefs(uid).edit {
            putInt("coins", coins.coerceAtLeast(0))
            putInt("streak", streak.coerceAtLeast(0))
            if (checkedInToday) putString("last_check_in", todayStr())
            putString("game_date", todayStr())
            putInt("game_earned", dailyGameCoinsEarned.coerceAtLeast(0))
        }
        _state.value = RewardsSnapshot(
            userId = uid,
            coins = coins.coerceAtLeast(0),
            streak = streak.coerceAtLeast(0),
            checkedInToday = checkedInToday,
            nextCheckInReward = nextCheckInReward,
            dailyGameCoinsEarned = dailyGameCoinsEarned.coerceAtLeast(0),
            dailyGameCoinsCap = dailyGameCoinsCap
        )
    }
}
