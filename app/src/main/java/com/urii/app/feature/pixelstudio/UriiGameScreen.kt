package com.urii.app.feature.pixelstudio

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.urii.app.core.designsystem.UriiStrings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.urii.app.R
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.datastore.UriiRewardsStore
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.feature.auth.UriiPrimaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import javax.inject.Inject

private enum class ActiveMiniGame { HUB, MEMORY_CARDS, CATCH_BEADS }

private data class CardLevelConfig(
    val level: Int,
    val label: String,
    val pairs: Int,
    val cols: Int,
    val timeSeconds: Int,
    val baseCoins: Int,
    val threeStarBonus: Int,
)

private val CARD_LEVELS = listOf(
    CardLevelConfig(1, "Cấp 1 (Dễ)", 6, 3, 55, 20, 10),
    CardLevelConfig(2, "Cấp 2 (Vừa)", 8, 4, 75, 35, 15),
    CardLevelConfig(3, "Cấp 3 (Khó)", 10, 4, 90, 55, 20),
)

private val CARD_ART_POOL: List<Int> = listOf(
    R.drawable.chat_sticker_01,
    R.drawable.chat_sticker_02,
    R.drawable.chat_sticker_04,
    R.drawable.chat_sticker_09,
    R.drawable.chat_sticker_10,
    R.drawable.chat_sticker_11,
    R.drawable.chat_sticker_12,
    R.drawable.chat_sticker_14,
    R.drawable.chat_sticker_19,
    R.drawable.chat_sticker_20,
    R.drawable.urii_mascot_wave,
    R.drawable.img_urii_pixel_bow,
    R.drawable.img_urii_iron_mini,
)

private data class MemoryCard(
    val uid: Int,
    val pairId: Int,
    val imageRes: Int,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false,
)

@HiltViewModel
class UriiGameHubViewModel @Inject constructor(
    val rewardsStore: UriiRewardsStore,
    val sessionStore: SessionStore,
    private val repo: com.urii.app.data.UriiRepository,
) : ViewModel() {
    fun refreshRewards() = rewardsStore.refresh(sessionStore.currentUser.value?.id)

    fun tryConsumePlay(): Boolean = rewardsStore.consumeGamePlay(sessionStore.currentUser.value?.id)

    fun awardGameCoins(amount: Int, gameName: String = "Urii Game"): Int {
        val uid = sessionStore.currentUser.value?.id
        val localAward = rewardsStore.awardGameCoins(uid, amount)
        if (!uid.isNullOrBlank() && amount > 0) {
            viewModelScope.launch {
                val res = repo.awardGameReward(amount, gameName)
                if (res is com.urii.app.core.common.ApiResult.Success) {
                    val r = res.data
                    rewardsStore.applyServerSnapshot(
                        userId = uid,
                        coins = r.coins,
                        streak = r.streak,
                        checkedInToday = r.checkedInToday,
                        nextCheckInReward = r.nextCheckInReward,
                        dailyGameCoinsEarned = r.dailyGameCoinsEarned,
                        dailyGameCoinsCap = r.dailyGameCoinsCap,
                    )
                }
            }
        }
        return localAward
    }
}

@Composable
fun UriiGameEntryScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    hubViewModel: UriiGameHubViewModel = hiltViewModel(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsPrefs = remember(context) {
        context.getSharedPreferences("urii_app_settings", android.content.Context.MODE_PRIVATE)
    }
    var soundEnabled by remember { mutableStateOf(settingsPrefs.getBoolean("game_sound_enabled", true)) }
    val bgmPlayer = remember(context) {
        runCatching {
            android.media.MediaPlayer.create(context, R.raw.bgm_game)?.apply {
                isLooping = true
                setVolume(0.35f, 0.35f)
            }
        }.getOrNull()
    }
    var mode by remember { mutableStateOf(ActiveMiniGame.HUB) }
    var pendingGameIntro by remember { mutableStateOf<ActiveMiniGame?>(null) }
    val rewards by hubViewModel.rewardsStore.state.collectAsStateWithLifecycle()

    LaunchedEffect(soundEnabled, mode) {
        if (soundEnabled && mode != ActiveMiniGame.HUB) {
            runCatching { if (bgmPlayer?.isPlaying == false) bgmPlayer.start() }
        } else {
            runCatching { if (bgmPlayer?.isPlaying == true) bgmPlayer.pause() }
        }
    }
    DisposableEffect(settingsPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "game_sound_enabled") {
                soundEnabled = prefs.getBoolean("game_sound_enabled", true)
            }
        }
        settingsPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            settingsPrefs.unregisterOnSharedPreferenceChangeListener(listener)
            runCatching {
                bgmPlayer?.stop()
                bgmPlayer?.release()
            }
        }
    }

    LaunchedEffect(Unit) { hubViewModel.refreshRewards() }

    pendingGameIntro?.let { target ->
        val isMemory = target == ActiveMiniGame.MEMORY_CARDS
        GameGuidePagerDialog(
            isMemory = isMemory,
            subtitle = UriiStrings.t(
                "Còn ${rewards.remainingPlays}/${rewards.maxDailyGamePlays} lượt chơi hôm nay • Tối đa ${rewards.dailyGameCoinsCap} xu/ngày",
                "${rewards.remainingPlays}/${rewards.maxDailyGamePlays} plays left today • Max ${rewards.dailyGameCoinsCap} coins/day"
            ),
            primaryButtonText = if (rewards.remainingPlays > 0) UriiStrings.t("Bắt đầu chơi", "Start Playing") else UriiStrings.t("Hết lượt hôm nay", "No plays left"),
            primaryEnabled = rewards.remainingPlays > 0,
            onPrimaryClick = {
                if (hubViewModel.tryConsumePlay()) {
                    pendingGameIntro = null
                    mode = target
                } else {
                    onShowMessage(
                        UriiStrings.t(
                            "Bạn đã dùng hết ${rewards.maxDailyGamePlays} lượt chơi hôm nay. Quay lại vào ngày mai nhé!",
                            "You have used all ${rewards.maxDailyGamePlays} plays today. Come back tomorrow!"
                        )
                    )
                }
            },
            onDismiss = { pendingGameIntro = null }
        )
    }

    when (mode) {
        ActiveMiniGame.HUB -> {
            Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
                UriiTopBar(
                    title = "Urii Game",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = {
                            soundEnabled = !soundEnabled
                            settingsPrefs.edit().putBoolean("game_sound_enabled", soundEnabled).apply()
                        }) {
                            Icon(
                                if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Nhạc nền",
                                tint = UriiColors.PrimaryDark
                            )
                        }
                    }
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(UriiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(UriiGradients.WarmCream),
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    // Decorative interactive sticker scene BEHIND content
                                    Image(
                                        painter = painterResource(R.drawable.sticker_scene_friends),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .matchParentSize()
                                            .graphicsLayer(alpha = 0.24f),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Image(
                                                    painter = painterResource(R.drawable.ic_urii_coin),
                                                    contentDescription = "Xu Urii",
                                                    modifier = Modifier.size(24.dp),
                                                )
                                                Text(
                                                    "${rewards.coins} ${com.urii.app.core.designsystem.UriiStrings.t("Xu Urii", "Urii Coins")}",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = UriiColors.PrimaryDark,
                                                )
                                            }
                                            Text(
                                                com.urii.app.core.designsystem.UriiStrings.t("Quy ước: 1 xu = 1₫", "Rate: 1 coin = 1₫"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = UriiColors.OnSurfaceVariant,
                                            )
                                            Text(
                                                com.urii.app.core.designsystem.UriiStrings.t(
                                                    "Hôm nay: ${rewards.dailyGameCoinsEarned}/${rewards.dailyGameCoinsCap} xu  |  Lượt chơi: ${rewards.remainingPlays}/${rewards.maxDailyGamePlays}",
                                                    "Today: ${rewards.dailyGameCoinsEarned}/${rewards.dailyGameCoinsCap} coins  |  Plays left: ${rewards.remainingPlays}/${rewards.maxDailyGamePlays}"
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = UriiColors.Primary,
                                            )
                                        }
                                        Image(
                                            painter = painterResource(R.drawable.urii_mascot_wave),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(66.dp, 54.dp),
                                        )
                                    }
                                }
                                UriiCheckerboardStrip(rows = 1, squareSize = 8.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)
                            }
                        }
                    }

                    item {
                        Text(
                            com.urii.app.core.designsystem.UriiStrings.t("Chọn trò chơi", "Choose a game"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = UriiColors.PrimaryDark
                        )
                    }

                    item {
                        GameChoiceCard(
                            title = com.urii.app.core.designsystem.UriiStrings.t("Lật Thẻ Tìm Cặp", "Memory Match"),
                            tags = listOf(
                                com.urii.app.core.designsystem.UriiStrings.t("Mới", "New"),
                                "+20–75 ${com.urii.app.core.designsystem.UriiStrings.t("xu", "coins")}",
                                com.urii.app.core.designsystem.UriiStrings.t("Còn ${rewards.remainingPlays}/${rewards.maxDailyGamePlays}", "${rewards.remainingPlays}/${rewards.maxDailyGamePlays} left")
                            ),
                            description = com.urii.app.core.designsystem.UriiStrings.t(
                                "Lật thẻ logo Urii tìm cặp sticker, mascot đáng yêu. Cấp cao thử thách hơn, thưởng xu lớn hơn.",
                                "Flip Urii cards to match cute stickers and mascots. Higher levels bring bigger coin rewards."
                            ),
                            iconRes = R.drawable.game_icon_memory,
                            tileBg = UriiColors.SoftProductsTile,
                            onClick = { pendingGameIntro = ActiveMiniGame.MEMORY_CARDS },
                        )
                    }

                    item {
                        GameChoiceCard(
                            title = com.urii.app.core.designsystem.UriiStrings.t("Hứng Hạt Nhựa", "Bead Catcher"),
                            tags = listOf(
                                "Hot",
                                "+20–80 ${com.urii.app.core.designsystem.UriiStrings.t("xu", "coins")}",
                                com.urii.app.core.designsystem.UriiStrings.t("Còn ${rewards.remainingPlays}/${rewards.maxDailyGamePlays}", "${rewards.remainingPlays}/${rewards.maxDailyGamePlays} left")
                            ),
                            description = com.urii.app.core.designsystem.UriiStrings.t(
                                "Hứng hạt nhựa rơi từ cây Perler, ăn ngôi sao, đồng hồ, nam châm, xu x2 và né đá nứt.",
                                "Catch falling Perler beads, grab stars, clocks, magnets, x2 coins, and dodge cracked rocks."
                            ),
                            iconRes = R.drawable.game_icon_catch,
                            tileBg = UriiColors.Cream,
                            onClick = { pendingGameIntro = ActiveMiniGame.CATCH_BEADS },
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = UriiColors.HeroCream,
                            border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.sticker_cat_brown),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(44.dp),
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Nhiều mini-game mới sắp ra mắt!", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                                    Text("Tích lũy thật nhiều Xu Urii mỗi ngày nhé.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        ActiveMiniGame.MEMORY_CARDS -> {
            MemoryCardGameScreen(
                onBack = { mode = ActiveMiniGame.HUB },
                onAwardCoins = { amount -> hubViewModel.awardGameCoins(amount, "Lật Thẻ Tìm Cặp") },
                onShowMessage = onShowMessage,
            )
        }

        ActiveMiniGame.CATCH_BEADS -> {
            CatchBeadsGameScreen(
                onBack = { mode = ActiveMiniGame.HUB },
                onAwardCoins = { amount -> hubViewModel.awardGameCoins(amount, "Hứng Hạt Nhựa") },
                onShowMessage = onShowMessage,
            )
        }
    }
}

@Composable
private fun GameChoiceCard(
    title: String,
    tags: List<String>,
    description: String,
    iconRes: Int,
    @Suppress("UNUSED_PARAMETER") tileBg: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = UriiColors.SurfaceCard,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, UriiColors.SoftCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(66.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    tags.forEachIndexed { idx, tag ->
                        val bg = when (idx) {
                            0 -> UriiColors.Primary
                            1 -> UriiColors.Cream
                            else -> UriiColors.SurfaceContainer
                        }
                        val fg = when (idx) {
                            0 -> Color.White
                            1 -> UriiColors.PrimaryDark
                            else -> UriiColors.OnSurfaceVariant
                        }
                        UriiStatusBadge(tag, bg, fg)
                    }
                }
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                Text(description, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = UriiColors.Primary)
        }
    }
}

@Composable
private fun MemoryCardGameScreen(
    onBack: () -> Unit,
    onAwardCoins: (Int) -> Int,
    onShowMessage: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsPrefs = remember(context) { context.getSharedPreferences("urii_app_settings", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var levelIdx by remember { mutableIntStateOf(0) }
    val config = CARD_LEVELS[levelIdx]
    var soundOn by remember { mutableStateOf(settingsPrefs.getBoolean("game_sound_enabled", true)) }
    val toneGen = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { toneGen?.release() } }

    fun playTone(tone: Int, durationMs: Int = 90) {
        if (!soundOn) return
        runCatching { toneGen?.startTone(tone, durationMs) }
    }

    fun buildDeck(cfg: CardLevelConfig): List<MemoryCard> {
        val chosen = CARD_ART_POOL.shuffled().take(cfg.pairs)
        var uid = 0
        return chosen.flatMapIndexed { pairIdx, res ->
            listOf(
                MemoryCard(uid = uid++, pairId = pairIdx, imageRes = res),
                MemoryCard(uid = uid++, pairId = pairIdx, imageRes = res),
            )
        }.shuffled()
    }

    var deck by remember(config.level) { mutableStateOf(buildDeck(config)) }
    var firstIdx by remember(config.level) { mutableStateOf<Int?>(null) }
    var lockBoard by remember(config.level) { mutableStateOf(false) }
    var moves by remember(config.level) { mutableIntStateOf(0) }
    var score by remember(config.level) { mutableIntStateOf(0) }
    var combo by remember(config.level) { mutableIntStateOf(0) }
    var timeLeft by remember(config.level) { mutableIntStateOf(config.timeSeconds) }
    var gameEnded by remember(config.level) { mutableStateOf(false) }
    var won by remember(config.level) { mutableStateOf(false) }
    var earnedCoins by remember(config.level) { mutableIntStateOf(0) }
    var popText by remember(config.level) { mutableStateOf<String?>(null) }
    var hintUsed by remember(config.level) { mutableStateOf(false) }

    fun restart() {
        deck = buildDeck(config)
        firstIdx = null
        lockBoard = false
        moves = 0
        score = 0
        combo = 0
        timeLeft = config.timeSeconds
        gameEnded = false
        won = false
        earnedCoins = 0
        popText = null
        hintUsed = false
    }

    // Countdown timer
    LaunchedEffect(config.level, gameEnded) {
        while (!gameEnded && timeLeft > 0) {
            delay(1000.milliseconds)
            timeLeft--
        }
        if (!gameEnded && timeLeft == 0) {
            gameEnded = true
            won = false
            playTone(ToneGenerator.TONE_PROP_NACK, 260)
        }
    }

    // Auto-clear floating pop text
    LaunchedEffect(popText) {
        if (popText != null) {
            delay(850.milliseconds)
            popText = null
        }
    }

    val matchedPairs = deck.count { it.isMatched } / 2
    val stars = when {
        !won -> 0
        moves <= config.pairs + 3 -> 3
        moves <= config.pairs + 7 -> 2
        else -> 1
    }

    fun onCardClick(idx: Int) {
        if (lockBoard || gameEnded) return
        val card = deck[idx]
        if (card.isFaceUp || card.isMatched) return
        playTone(ToneGenerator.TONE_PROP_BEEP, 55)
        deck = deck.toMutableList().also { it[idx] = card.copy(isFaceUp = true) }

        val prev = firstIdx
        if (prev == null) {
            firstIdx = idx
            return
        }
        moves++
        firstIdx = null
        val prevCard = deck[prev]
        if (prevCard.pairId == card.pairId) {
            combo++
            val pts = 100 * combo
            score += pts
            popText = if (combo >= 2) "x$combo COMBO! +$pts" else "CẶP ĐÚNG! +$pts"
            playTone(ToneGenerator.TONE_PROP_ACK, 150)
            deck = deck.toMutableList().also {
                it[prev] = it[prev].copy(isMatched = true, isFaceUp = true)
                it[idx] = it[idx].copy(isMatched = true, isFaceUp = true)
            }
            if (deck.all { it.isMatched }) {
                won = true
                gameEnded = true
                val winStars = when {
                    moves <= config.pairs + 3 -> 3
                    moves <= config.pairs + 7 -> 2
                    else -> 1
                }
                val reward = config.baseCoins + (if (winStars == 3) config.threeStarBonus else 0)
                earnedCoins = onAwardCoins(reward)
                playTone(ToneGenerator.TONE_CDMA_CONFIRM, 300)
                if (earnedCoins > 0) onShowMessage("Chiến thắng! +$earnedCoins Xu Urii")
            }
        } else {
            combo = 0
            lockBoard = true
            playTone(ToneGenerator.TONE_PROP_NACK, 100)
            scope.launch {
                delay(620.milliseconds)
                deck = deck.toMutableList().also {
                    it[prev] = it[prev].copy(isFaceUp = false)
                    it[idx] = it[idx].copy(isFaceUp = false)
                }
                lockBoard = false
            }
        }
    }

    val rows = (deck.size + config.cols - 1) / config.cols
    val mins = timeLeft / 60
    val secs = timeLeft % 60
    val timerProgress = (timeLeft.toFloat() / config.timeSeconds.toFloat()).coerceIn(0f, 1f)

    var showGuideDialog by remember { mutableStateOf(false) }
    if (showGuideDialog) {
        GameGuidePagerDialog(
            isMemory = true,
            subtitle = UriiStrings.t("Vuốt để xem từng bước chơi", "Swipe to view each step"),
            primaryButtonText = UriiStrings.t("Tiếp tục chơi", "Resume"),
            primaryEnabled = true,
            onPrimaryClick = { showGuideDialog = false },
            onDismiss = { showGuideDialog = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = UriiStrings.t("Lật Thẻ Tìm Cặp", "Memory Match"),
            onBack = onBack,
            actions = {
                IconButton(onClick = { showGuideDialog = true }) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = UriiStrings.t("Hướng dẫn", "Guide"), tint = UriiColors.PrimaryDark)
                }
                IconButton(onClick = { soundOn = !soundOn }) {
                    Icon(
                        if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = UriiStrings.t("Âm thanh", "Sound"),
                        tint = UriiColors.PrimaryDark,
                    )
                }
                IconButton(onClick = { restart() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = UriiStrings.t("Chơi lại", "Restart"), tint = UriiColors.PrimaryDark)
                }
            },
        )
        UriiCheckerboardStrip(rows = 1, squareSize = 7.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = UriiSpacing.PageMargin, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Level selector
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CARD_LEVELS.forEachIndexed { i, cfg ->
                    val selected = levelIdx == i
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) UriiColors.Primary else UriiColors.SurfaceCard,
                        border = if (selected) null else BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { levelIdx = i },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                            Text(
                                cfg.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) UriiColors.OnPrimary else UriiColors.OnSurface,
                            )
                        }
                    }
                }
            }

            // Timer bar + Stats in unified Urii cream style
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = UriiColors.HeroCream,
                border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Timer, null, tint = UriiColors.Primary, modifier = Modifier.size(16.dp))
                            Text("%02d:%02d".format(mins, secs), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                        }
                        Text("Điểm: $score", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.Primary)
                        Text("Lượt: $moves • $matchedPairs/${config.pairs}", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                    }
                    LinearProgressIndicator(
                        progress = { timerProgress },
                        color = if (timerProgress > 0.3f) UriiColors.Primary else UriiColors.Error,
                        trackColor = UriiColors.Cream,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                    )
                }
            }

            // Floating Pop Text + Board
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = UriiColors.Cream.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (c in 0 until config.cols) {
                                    val idx = r * config.cols + c
                                    if (idx < deck.size) {
                                        FlipMemoryCard(
                                            card = deck[idx],
                                            onClick = { onCardClick(idx) },
                                            modifier = Modifier.weight(1f).aspectRatio(0.86f),
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Pop-up feedback badge
                androidx.compose.animation.AnimatedVisibility(
                    visible = popText != null,
                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.6f),
                    exit = fadeOut(tween(240)) + slideOutVertically { -it / 2 },
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = UriiColors.Primary,
                        shadowElevation = 6.dp,
                        border = BorderStroke(2.dp, UriiColors.Cream),
                    ) {
                        Text(
                            text = popText.orEmpty(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
                            color = UriiColors.Cream,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Bottom Hint & Shuffle bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hintUsed) UriiColors.SurfaceContainer else UriiColors.Cream,
                    border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !hintUsed && !lockBoard && !gameEnded) {
                            hintUsed = true
                            lockBoard = true
                            deck = deck.map { if (!it.isMatched) it.copy(isFaceUp = true) else it }
                            playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
                            scope.launch {
                                delay(1100L)
                                deck = deck.map { if (!it.isMatched) it.copy(isFaceUp = false) else it }
                                firstIdx = null
                                lockBoard = false
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Lightbulb, null, tint = UriiColors.PrimaryDark, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hintUsed) "Đã gợi ý" else "Gợi ý (1 lần)", style = MaterialTheme.typography.labelLarge, color = UriiColors.PrimaryDark)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UriiColors.SoftProductsTile,
                    border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !lockBoard && !gameEnded) {
                            deck = deck.shuffled()
                            firstIdx = null
                            playTone(ToneGenerator.TONE_PROP_BEEP, 70)
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Shuffle, null, tint = UriiColors.Primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Xáo bài", style = MaterialTheme.typography.labelLarge, color = UriiColors.Primary)
                    }
                }
            }
        }
    }

    if (gameEnded) {
        AlertDialog(
            onDismissRequest = { restart() },
            containerColor = UriiColors.SurfaceCard,
            title = {
                Text(
                    if (won) "Chiến thắng!" else "Hết giờ rồi!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = UriiColors.PrimaryDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(if (won) R.drawable.urii_mascot_wave else R.drawable.sticker_cat_brown),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(72.dp),
                    )
                    if (won) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) { i ->
                                Icon(
                                    Icons.Filled.Star,
                                    null,
                                    tint = if (i < stars) Color(0xFFE6A100) else UriiColors.OutlineVariant,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        Text("Điểm: $score • $moves lượt", style = MaterialTheme.typography.titleMedium, color = UriiColors.OnSurface)
                        UriiStatusBadge(
                            if (earnedCoins > 0) "+$earnedCoins Xu Urii (1 xu = 1₫)" else "Đã đạt giới hạn 1.000 xu/ngày",
                            UriiColors.Cream,
                            UriiColors.PrimaryDark,
                        )
                    } else {
                        Text("Thử lại để tìm đủ ${config.pairs} cặp thẻ nhé!", style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            },
            confirmButton = {
                UriiPrimaryButton(
                    text = if (won && levelIdx < CARD_LEVELS.lastIndex) "Cấp tiếp theo" else "Chơi lại",
                    onClick = {
                        if (won && levelIdx < CARD_LEVELS.lastIndex) levelIdx++ else restart()
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text("Về chọn game", color = UriiColors.OnSurfaceVariant) }
            },
        )
    }
}

@Composable
private fun FlipMemoryCard(
    card: MemoryCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (card.isFaceUp || card.isMatched) 180f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "cardFlip",
    )
    val density = LocalDensity.current.density
    val showBack = rotation > 90f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            card.isMatched -> UriiColors.Cream
            showBack -> UriiColors.SurfaceCard
            else -> UriiColors.HeroCream
        },
        shadowElevation = if (card.isMatched) 4.dp else 2.dp,
        border = BorderStroke(
            width = if (card.isMatched) 2.2.dp else 1.2.dp,
            color = if (card.isMatched) Color(0xFFE6A100) else if (showBack) UriiColors.SoftTaglineBorder else UriiColors.Primary,
        ),
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(6.dp), contentAlignment = Alignment.Center) {
            if (!showBack) {
                // Card front (face-down): Official Urii Logo + subtle retro feel
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Image(
                        painter = painterResource(R.drawable.urii_logo_brand),
                        contentDescription = "Thẻ Urii",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    )
                }
            } else {
                // Card back (face-up): Stickers / Mascot / Perler Beads
                Image(
                    painter = painterResource(card.imageRes),
                    contentDescription = "Sticker",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f },
                )
            }
        }
    }
}

@Composable
fun GameGuidePagerDialog(
    isMemory: Boolean,
    subtitle: String? = null,
    primaryButtonText: String = UriiStrings.t("Bắt đầu chơi", "Start Playing"),
    primaryEnabled: Boolean = true,
    onPrimaryClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val pages = remember(isMemory) {
        if (isMemory) {
            listOf(
                R.drawable.guide_flip_1 to UriiStrings.t("Bước 1: Bắt đầu chơi", "Step 1: Start Playing"),
                R.drawable.guide_flip_2 to UriiStrings.t("Bước 2: Lật thẻ tìm cặp giống nhau", "Step 2: Flip cards to match pairs"),
                R.drawable.guide_flip_3 to UriiStrings.t("Bước 3: Ghi nhớ thẻ & dùng trợ giúp", "Step 3: Memorize & use power-ups"),
                R.drawable.guide_flip_4 to UriiStrings.t("Bước 4: Hoàn thành & nhận thưởng xu", "Step 4: Complete & earn coins"),
            )
        } else {
            listOf(
                R.drawable.guide_catch_1 to UriiStrings.t("Bước 1: Bắt đầu chơi", "Step 1: Start Playing"),
                R.drawable.guide_catch_2 to UriiStrings.t("Bước 2: Kéo giỏ hứng hạt nhựa", "Step 2: Move basket to catch beads"),
                R.drawable.guide_catch_3 to UriiStrings.t("Bước 3: Ăn vật phẩm & né đá nứt", "Step 3: Grab power-ups & dodge rocks"),
                R.drawable.guide_catch_4 to UriiStrings.t("Bước 4: Hoàn thành & nhận thưởng", "Step 4: Complete & claim rewards"),
            )
        }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = UriiColors.SurfaceCard,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .heightIn(max = 760.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Column(modifier = Modifier.fillMaxWidth().background(UriiGradients.WarmCream)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(if (isMemory) R.drawable.game_icon_memory else R.drawable.game_icon_catch),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isMemory) UriiStrings.t("Hướng dẫn: Lật Thẻ Tìm Cặp", "Guide: Memory Match")
                                else UriiStrings.t("Hướng dẫn: Hứng Hạt Nhựa", "Guide: Bead Catcher"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = UriiColors.PrimaryDark,
                            )
                            Text(
                                subtitle ?: UriiStrings.t(
                                    "Trang ${pagerState.currentPage + 1} / ${pages.size} • Vuốt để lật trang",
                                    "Page ${pagerState.currentPage + 1} / ${pages.size} • Swipe to turn"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = UriiColors.OnSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = UriiStrings.t("Đóng", "Close"), tint = UriiColors.PrimaryDark)
                        }
                    }
                    UriiCheckerboardStrip(rows = 1, squareSize = 7.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)
                }

                // Swipeable full-illustration guide pages
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .background(Color(0xFFFFFBF2)),
                ) { page ->
                    val (resId, caption) = pages[page]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFFFBF2),
                            border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Image(
                                painter = painterResource(resId),
                                contentDescription = caption,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.75f),
                            )
                        }
                        Text(
                            UriiStrings.t(
                                "Trang ${page + 1}/${pages.size} • $caption",
                                "Page ${page + 1}/${pages.size} • $caption"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = UriiColors.PrimaryDark,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Footer navigation bar + Start CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UriiColors.HeroCream)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            enabled = pagerState.currentPage > 0,
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                UriiStrings.t("← Trước", "← Prev"),
                                color = if (pagerState.currentPage > 0) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(pages.size) { i ->
                                val active = pagerState.currentPage == i
                                Box(
                                    modifier = Modifier
                                        .size(width = if (active) 20.dp else 7.dp, height = 7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) UriiColors.Primary else UriiColors.OutlineVariant)
                                        .clickable { scope.launch { pagerState.animateScrollToPage(i) } },
                                )
                            }
                        }

                        TextButton(
                            enabled = pagerState.currentPage < pages.lastIndex,
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                UriiStrings.t("Tiếp →", "Next →"),
                                color = if (pagerState.currentPage < pages.lastIndex) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(0.35f),
                        ) {
                            Text(UriiStrings.t("Đóng", "Close"), color = UriiColors.OnSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (primaryEnabled) UriiColors.Primary else UriiColors.OutlineVariant,
                            modifier = Modifier
                                .weight(0.65f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = primaryEnabled, onClick = onPrimaryClick),
                        ) {
                            Text(
                                primaryButtonText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
