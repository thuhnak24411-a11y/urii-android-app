package com.urii.app.feature.pixelstudio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import com.urii.app.core.designsystem.UriiStrings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.urii.app.R
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradientButton
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiTopBar
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class CatchLevelConfig(
    val level: Int,
    val title: String,
    val targetScore: Int,
    val maxTimeSec: Float,
    val spawnIntervalSec: Float,
    val fallSpeed: Float,
    val telegraphSec: Float,
    val coinReward: Int,
)

private val CATCH_LEVELS = listOf(
    CatchLevelConfig(1, "Cấp 1", targetScore = 180, maxTimeSec = 45f, spawnIntervalSec = 0.84f, fallSpeed = 0.38f, telegraphSec = 0.0f, coinReward = 20),
    CatchLevelConfig(2, "Cấp 2", targetScore = 320, maxTimeSec = 48f, spawnIntervalSec = 0.68f, fallSpeed = 0.46f, telegraphSec = 0.42f, coinReward = 35),
    CatchLevelConfig(3, "Cấp 3", targetScore = 490, maxTimeSec = 50f, spawnIntervalSec = 0.56f, fallSpeed = 0.53f, telegraphSec = 0.48f, coinReward = 55),
    CatchLevelConfig(4, "Cấp 4", targetScore = 700, maxTimeSec = 55f, spawnIntervalSec = 0.46f, fallSpeed = 0.62f, telegraphSec = 0.55f, coinReward = 80),
)

private val SPAWN_LANES = listOf(0.11f, 0.27f, 0.43f, 0.59f, 0.75f, 0.89f)

private enum class BeadColorKey(val dotColor: Color, val drawableRes: Int) {
    RED(Color(0xFFE53935), R.drawable.catch_bead_red),
    ORANGE(Color(0xFFFF9800), R.drawable.catch_bead_orange),
    YELLOW(Color(0xFFFDD835), R.drawable.catch_bead_yellow),
    GREEN(Color(0xFF43A047), R.drawable.catch_bead_green),
    BLUE(Color(0xFF1E88E5), R.drawable.catch_bead_blue),
    PINK(Color(0xFFEC407A), R.drawable.catch_bead_pink),
    PURPLE(Color(0xFF8E24AA), R.drawable.catch_bead_purple),
}

private enum class FallingKind {
    SINGLE_BEAD,
    CLUSTER_3,
    CLUSTER_MULTI,
    CLUSTER_SPARKLE,
    STAR_SPECIAL,
    TIMER_PLUS,
    MAGNET,
    COIN_2X,
    OBSTACLE_ROCK,
    OBSTACLE_BEADS,
}

private class FallingItem(
    val uid: Int,
    val kind: FallingKind,
    var xNorm: Float,
    var yNorm: Float,
    val speedFactor: Float,
    val beadColor: BeadColorKey = BeadColorKey.RED,
    val sizeDp: Float = 40f,
    var telegraphLeft: Float = 0f,
    var spinPhase: Float = 0f,
)

private class VfxBurst(
    val uid: Int,
    val res: Int,
    val xNorm: Float,
    val yNorm: Float,
    val sizeDp: Float,
    var life: Float = 1.0f,
)

private class AmbientLeaf(
    val uid: Int,
    var xNorm: Float,
    var yNorm: Float,
    val driftSpeed: Float,
    val swayPhase: Float,
    val fallSpeed: Float,
    val baseScale: Float,
)

private class PopBadge(
    val uid: Int,
    val text: String,
    val xNorm: Float,
    var yNorm: Float,
    val color: Color,
    var life: Float = 1.0f,
)

private enum class CatchGameState {
    PLAYING, PAUSED, WON, LOST
}

@Composable
fun CatchBeadsGameScreen(
    onBack: () -> Unit,
    onAwardCoins: (Int) -> Int,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val settingsPrefs = remember(context) { context.getSharedPreferences("urii_app_settings", Context.MODE_PRIVATE) }
    var soundOn by remember { mutableStateOf(settingsPrefs.getBoolean("game_sound_enabled", true)) }
    val toneGen = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { toneGen?.release() } }

    fun playTone(tone: Int, durationMs: Int = 80) {
        if (!soundOn) return
        runCatching { toneGen?.startTone(tone, durationMs) }
    }

    var levelIdx by remember { mutableIntStateOf(0) }
    val config = CATCH_LEVELS[levelIdx]

    var gameState by remember { mutableStateOf(CatchGameState.PLAYING) }

    // High-frequency animation values stored in mutable floats & read ONLY inside graphicsLayer (GPU thread!)
    val animFrame = remember { mutableLongStateOf(0L) }
    val targetBasketX = remember { mutableFloatStateOf(0.5f) }
    val smoothBasketX = remember { mutableFloatStateOf(0.5f) }
    val basketVelocity = remember { mutableFloatStateOf(0f) }
    val basketBounce = remember { mutableFloatStateOf(0f) }
    val screenShakeTimer = remember { mutableFloatStateOf(0f) }
    val clockSec = remember { mutableFloatStateOf(0f) }

    // Low-frequency HUD states (only trigger recomposition when integer values actually change!)
    var score by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(3) }
    var displayTimeSec by remember { mutableIntStateOf(config.maxTimeSec.toInt()) }
    var displayMagnetSec by remember { mutableIntStateOf(0) }
    var displayDoubleSec by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var missedCount by remember { mutableIntStateOf(0) }
    var girlMood by remember { mutableStateOf("run") }
    var awardedCoins by remember { mutableIntStateOf(0) }

    // Internal simulation variables (zero recompositions!)
    val sim = remember {
        object {
            var timeLeft = config.maxTimeSec
            var magnetSec = 0f
            var doubleSec = 0f
            var starCooldown = 18f
            var magnetCooldown = 14f
            var lastObstacleLane = -1
            var consecutiveSameObsLane = 0
            var pityBoost = false
            var moodTimer = 0f
            var spawnTimer = 0.3f
            var nextUid = 1
        }
    }

    val items = remember { mutableStateListOf<FallingItem>() }
    val bursts = remember { mutableStateListOf<VfxBurst>() }
    val popups = remember { mutableStateListOf<PopBadge>() }
    val collectedColors = remember { mutableStateMapOf<BeadColorKey, Int>() }
    val leaves = remember {
        mutableStateListOf(
            AmbientLeaf(1, 0.16f, 0.12f, 0.045f, 0.2f, 0.068f, 0.95f),
            AmbientLeaf(2, 0.78f, 0.28f, 0.052f, 1.7f, 0.058f, 1.1f),
            AmbientLeaf(3, 0.44f, 0.54f, 0.038f, 3.1f, 0.074f, 0.85f),
            AmbientLeaf(4, 0.62f, 0.08f, 0.042f, 4.4f, 0.062f, 0.9f),
        )
    }

    val leftSource = remember { MutableInteractionSource() }
    val rightSource = remember { MutableInteractionSource() }
    val leftPressed by leftSource.collectIsPressedAsState()
    val rightPressed by rightSource.collectIsPressedAsState()

    fun resetLevel(newIdx: Int) {
        levelIdx = newIdx.coerceIn(0, CATCH_LEVELS.lastIndex)
        val cfg = CATCH_LEVELS[levelIdx]
        targetBasketX.floatValue = 0.5f
        smoothBasketX.floatValue = 0.5f
        basketVelocity.floatValue = 0f
        basketBounce.floatValue = 0f
        screenShakeTimer.floatValue = 0f
        score = 0
        hearts = 3
        displayTimeSec = cfg.maxTimeSec.toInt()
        displayMagnetSec = 0
        displayDoubleSec = 0
        combo = 0
        missedCount = 0
        girlMood = "run"
        awardedCoins = 0
        sim.timeLeft = cfg.maxTimeSec
        sim.magnetSec = 0f
        sim.doubleSec = 0f
        sim.starCooldown = 18f
        sim.magnetCooldown = 14f
        sim.lastObstacleLane = -1
        sim.consecutiveSameObsLane = 0
        sim.pityBoost = false
        sim.moodTimer = 0f
        sim.spawnTimer = 0.3f
        items.clear()
        bursts.clear()
        popups.clear()
        collectedColors.clear()
        gameState = CatchGameState.PLAYING
    }

    fun addPopup(text: String, x: Float, y: Float, color: Color) {
        popups.add(PopBadge(sim.nextUid++, text, x.coerceIn(0.14f, 0.86f), y.coerceIn(0.16f, 0.82f), color))
        if (popups.size > 10) popups.removeAt(0)
    }

    fun addBurst(res: Int, x: Float, y: Float, sizeDp: Float) {
        bursts.add(VfxBurst(sim.nextUid++, res, x, y, sizeDp))
        if (bursts.size > 8) bursts.removeAt(0)
    }

    fun pickSafeLane(isObstacle: Boolean): Int {
        val bx = smoothBasketX.floatValue
        val basketLane = SPAWN_LANES.indices.minByOrNull { abs(SPAWN_LANES[it] - bx) } ?: 2
        if (!isObstacle) return Random.nextInt(SPAWN_LANES.size)
        val candidates = SPAWN_LANES.indices.filter { lane ->
            val tooManySame = (lane == sim.lastObstacleLane && sim.consecutiveSameObsLane >= 2)
            val fairOffset = abs(lane - basketLane) >= 1
            !tooManySame && fairOffset
        }.ifEmpty { SPAWN_LANES.indices.filter { it != sim.lastObstacleLane } }
        val chosen = candidates.random()
        if (chosen == sim.lastObstacleLane) sim.consecutiveSameObsLane++ else {
            sim.lastObstacleLane = chosen
            sim.consecutiveSameObsLane = 1
        }
        return chosen
    }

    fun rollElementKind(): FallingKind {
        val fillRatio = (score.toFloat() / config.targetScore.toFloat()).coerceIn(0f, 1f)
        val hasSpecialOnScreen = items.any {
            it.kind == FallingKind.STAR_SPECIAL ||
                it.kind == FallingKind.TIMER_PLUS ||
                it.kind == FallingKind.MAGNET ||
                it.kind == FallingKind.COIN_2X
        }
        if (!hasSpecialOnScreen && sim.pityBoost) {
            sim.pityBoost = false
            return if (sim.timeLeft < config.maxTimeSec * 0.5f) FallingKind.TIMER_PLUS else FallingKind.STAR_SPECIAL
        }
        if (!hasSpecialOnScreen && sim.starCooldown <= 0f) {
            sim.starCooldown = 18f + Random.nextFloat() * 7f
            return FallingKind.STAR_SPECIAL
        }
        if (!hasSpecialOnScreen && sim.magnetCooldown <= 0f && sim.magnetSec <= 0f) {
            sim.magnetCooldown = 17f + Random.nextFloat() * 6f
            return FallingKind.MAGNET
        }

        val (wSingle, wCluster, wPower, rawObs) = when (config.level) {
            1 -> listOf(75, 15, 8, 2)
            2, 3 -> listOf(55, 20, 12, 13)
            else -> listOf(42, 28, 15, 15)
        }
        val wObs = if (fillRatio >= 0.85f) (rawObs / 3) else rawObs
        val total = wSingle + wCluster + wPower + wObs
        val r = Random.nextInt(total)

        return when {
            r < wSingle -> FallingKind.SINGLE_BEAD
            r < wSingle + wCluster -> {
                val cr = Random.nextFloat()
                when {
                    config.level >= 4 && cr < 0.35f -> FallingKind.CLUSTER_SPARKLE
                    cr < 0.25f -> FallingKind.CLUSTER_SPARKLE
                    cr < 0.60f -> FallingKind.CLUSTER_MULTI
                    else -> FallingKind.CLUSTER_3
                }
            }
            r < wSingle + wCluster + wPower && !hasSpecialOnScreen -> {
                val candidates = buildList {
                    if (sim.timeLeft < config.maxTimeSec * 0.5f) add(FallingKind.TIMER_PLUS)
                    if (combo >= 4 && sim.doubleSec <= 0f) add(FallingKind.COIN_2X)
                    if (sim.magnetSec <= 0f) add(FallingKind.MAGNET)
                    add(FallingKind.STAR_SPECIAL)
                }
                candidates.random()
            }
            r >= wSingle + wCluster + wPower -> {
                if (Random.nextBoolean()) FallingKind.OBSTACLE_ROCK else FallingKind.OBSTACLE_BEADS
            }
            else -> FallingKind.SINGLE_BEAD
        }
    }

    // Butter-smooth GPU-driven game loop (zero full-screen recompositions!)
    LaunchedEffect(gameState, levelIdx, leftPressed, rightPressed) {
        if (gameState != CatchGameState.PLAYING) return@LaunchedEffect
        var lastNs = 0L
        while (gameState == CatchGameState.PLAYING) {
            withFrameNanos { ns ->
                if (lastNs == 0L) { lastNs = ns; return@withFrameNanos }
                val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNs = ns
                clockSec.floatValue += dt

                // Button movement shifts target; smooth exponential damping glides basket!
                val moveDir = (if (rightPressed) 1f else 0f) - (if (leftPressed) 1f else 0f)
                if (moveDir != 0f) {
                    targetBasketX.floatValue = (targetBasketX.floatValue + moveDir * 1.05f * dt).coerceIn(0.13f, 0.87f)
                }
                val prevX = smoothBasketX.floatValue
                val smoothFactor = 1f - exp((-16f * dt).toDouble()).toFloat()
                smoothBasketX.floatValue = prevX + (targetBasketX.floatValue - prevX) * smoothFactor
                basketVelocity.floatValue = ((smoothBasketX.floatValue - prevX) / dt).coerceIn(-3f, 3f)

                if (basketBounce.floatValue > 0f) {
                    basketBounce.floatValue = (basketBounce.floatValue - dt * 4.5f).coerceAtLeast(0f)
                }

                // Timers (only update Compose State when integer value changes!)
                sim.timeLeft = (sim.timeLeft - dt).coerceAtLeast(0f)
                val secInt = sim.timeLeft.toInt().coerceAtLeast(0)
                if (secInt != displayTimeSec) displayTimeSec = secInt

                sim.starCooldown -= dt
                sim.magnetCooldown -= dt
                if (sim.magnetSec > 0f) sim.magnetSec = (sim.magnetSec - dt).coerceAtLeast(0f)
                val magInt = sim.magnetSec.roundToInt().coerceAtLeast(0)
                if (magInt != displayMagnetSec) displayMagnetSec = magInt

                if (sim.doubleSec > 0f) sim.doubleSec = (sim.doubleSec - dt).coerceAtLeast(0f)
                val dblInt = sim.doubleSec.roundToInt().coerceAtLeast(0)
                if (dblInt != displayDoubleSec) displayDoubleSec = dblInt

                if (screenShakeTimer.floatValue > 0f) {
                    screenShakeTimer.floatValue = (screenShakeTimer.floatValue - dt).coerceAtLeast(0f)
                }
                if (sim.moodTimer > 0f) {
                    sim.moodTimer -= dt
                    if (sim.moodTimer <= 0f && girlMood != "run") girlMood = "run"
                }

                // Ambient drifting leaves
                val t = clockSec.floatValue
                for (i in leaves.indices) {
                    val leaf = leaves[i]
                    leaf.yNorm += leaf.fallSpeed * dt
                    leaf.xNorm += sin((t * 1.9f + leaf.swayPhase).toDouble()).toFloat() * leaf.driftSpeed * dt
                    if (leaf.yNorm > 1.06f) {
                        leaf.yNorm = -0.05f
                        leaf.xNorm = 0.08f + Random.nextFloat() * 0.84f
                    }
                }

                // Lane-based spawning
                sim.spawnTimer -= dt
                if (sim.spawnTimer <= 0f) {
                    val kind = rollElementKind()
                    val isObs = kind == FallingKind.OBSTACLE_ROCK || kind == FallingKind.OBSTACLE_BEADS
                    val lane = pickSafeLane(isObs)
                    val dpSize = when (kind) {
                        FallingKind.SINGLE_BEAD -> 32f
                        FallingKind.CLUSTER_3 -> 44f
                        FallingKind.CLUSTER_MULTI -> 50f
                        FallingKind.CLUSTER_SPARKLE -> 56f
                        FallingKind.STAR_SPECIAL, FallingKind.TIMER_PLUS, FallingKind.MAGNET, FallingKind.COIN_2X -> 44f
                        FallingKind.OBSTACLE_ROCK, FallingKind.OBSTACLE_BEADS -> 42f
                    }
                    items.add(
                        FallingItem(
                            uid = sim.nextUid++,
                            kind = kind,
                            xNorm = SPAWN_LANES[lane],
                            yNorm = 0.14f,
                            speedFactor = 0.88f + Random.nextFloat() * 0.30f,
                            beadColor = BeadColorKey.entries.random(),
                            sizeDp = dpSize,
                            telegraphLeft = if (config.level >= 2 && (isObs || kind == FallingKind.CLUSTER_SPARKLE)) config.telegraphSec else 0f,
                            spinPhase = Random.nextFloat() * 6.28f
                        )
                    )
                    sim.spawnTimer = config.spawnIntervalSec * (if (sim.doubleSec > 0f) 0.90f else 1.0f)
                }

                // Update falling items and collisions
                val bx = smoothBasketX.floatValue
                val catchY = 0.77f
                var i = items.size - 1
                while (i >= 0) {
                    val item = items[i]
                    if (item.telegraphLeft > 0f) {
                        item.telegraphLeft = (item.telegraphLeft - dt).coerceAtLeast(0f)
                        i--
                        continue
                    }
                    val isObs = item.kind == FallingKind.OBSTACLE_ROCK || item.kind == FallingKind.OBSTACLE_BEADS
                    if (sim.magnetSec > 0f && !isObs && item.yNorm > 0.18f && abs(item.xNorm - bx) < 0.38f) {
                        val magnetLerp = 1f - exp((-8.5f * dt).toDouble()).toFloat()
                        item.xNorm += (bx - item.xNorm) * magnetLerp
                    }
                    item.yNorm += config.fallSpeed * item.speedFactor * dt

                    val hitX = abs(item.xNorm - bx) < 0.14f
                    val hitY = item.yNorm in (catchY - 0.048f)..(catchY + 0.056f)
                    if (hitX && hitY) {
                        items.removeAt(i)
                        val mult2x = if (sim.doubleSec > 0f) 2 else 1
                        val comboMult = if (combo >= 8) 1.5f else if (combo >= 4) 1.25f else 1.0f
                        when (item.kind) {
                            FallingKind.SINGLE_BEAD -> {
                                combo++
                                val gain = (10f * comboMult * mult2x).roundToInt()
                                score += gain
                                basketBounce.floatValue = 0.75f
                                collectedColors[item.beadColor] = (collectedColors[item.beadColor] ?: 0) + 1
                                girlMood = "win"; sim.moodTimer = 0.32f
                                playTone(ToneGenerator.TONE_PROP_BEEP, 50)
                                addPopup(
                                    if (combo >= 5) "+$gain COMBO" else "+$gain",
                                    item.xNorm, catchY - 0.07f,
                                    if (mult2x > 1) Color(0xFFD99000) else UriiColors.Primary
                                )
                            }
                            FallingKind.CLUSTER_3 -> {
                                combo++
                                val gain = (25f * comboMult * mult2x).roundToInt()
                                score += gain
                                basketBounce.floatValue = 0.95f
                                repeat(3) {
                                    val ck = BeadColorKey.entries.random()
                                    collectedColors[ck] = (collectedColors[ck] ?: 0) + 1
                                }
                                addBurst(R.drawable.catch_vfx_spark, item.xNorm, catchY, 58f)
                                girlMood = "win"; sim.moodTimer = 0.4f
                                playTone(ToneGenerator.TONE_PROP_ACK, 90)
                                addPopup("+$gain CỤM 3", item.xNorm, catchY - 0.08f, Color(0xFF1E88E5))
                            }
                            FallingKind.CLUSTER_MULTI -> {
                                combo++
                                val gain = (40f * comboMult * mult2x).roundToInt()
                                score += gain
                                basketBounce.floatValue = 1.0f
                                repeat(4) {
                                    val ck = BeadColorKey.entries.random()
                                    collectedColors[ck] = (collectedColors[ck] ?: 0) + 1
                                }
                                addBurst(R.drawable.catch_vfx_spark, item.xNorm, catchY, 68f)
                                girlMood = "win"; sim.moodTimer = 0.45f
                                playTone(ToneGenerator.TONE_PROP_ACK, 120)
                                addPopup("+$gain CỤM HẠT", item.xNorm, catchY - 0.08f, Color(0xFF8E24AA))
                            }
                            FallingKind.CLUSTER_SPARKLE -> {
                                combo++
                                val gain = (60f * comboMult * mult2x).roundToInt()
                                score += gain
                                basketBounce.floatValue = 1.0f
                                repeat(5) {
                                    val ck = BeadColorKey.entries.random()
                                    collectedColors[ck] = (collectedColors[ck] ?: 0) + 1
                                }
                                addBurst(R.drawable.catch_vfx_spark, item.xNorm, catchY, 84f)
                                girlMood = "win"; sim.moodTimer = 0.55f
                                playTone(ToneGenerator.TONE_PROP_ACK, 150)
                                addPopup("+$gain LẤP LÁNH", item.xNorm, catchY - 0.09f, Color(0xFFD99000))
                            }
                            FallingKind.STAR_SPECIAL -> {
                                combo++
                                val gain = 80 * mult2x
                                score += gain
                                basketBounce.floatValue = 1.0f
                                addBurst(R.drawable.catch_vfx_spark, bx, catchY, 96f)
                                girlMood = "win"; sim.moodTimer = 0.6f
                                playTone(ToneGenerator.TONE_CDMA_CONFIRM, 140)
                                addPopup("+$gain SAO VÀNG", item.xNorm, catchY - 0.09f, Color(0xFFD99000))
                            }
                            FallingKind.TIMER_PLUS -> {
                                sim.timeLeft = (sim.timeLeft + 8f).coerceAtMost(config.maxTimeSec)
                                displayTimeSec = sim.timeLeft.toInt()
                                basketBounce.floatValue = 0.8f
                                playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                                addPopup("+8 GIÂY", item.xNorm, catchY - 0.08f, Color(0xFF1F6E35))
                            }
                            FallingKind.MAGNET -> {
                                sim.magnetSec = 7.0f
                                displayMagnetSec = 7
                                basketBounce.floatValue = 0.8f
                                playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                                addPopup("NAM CHÂM 7s", item.xNorm, catchY - 0.08f, Color(0xFF1565C0))
                            }
                            FallingKind.COIN_2X -> {
                                sim.doubleSec = 9.0f
                                displayDoubleSec = 9
                                basketBounce.floatValue = 0.8f
                                playTone(ToneGenerator.TONE_PROP_ACK, 120)
                                addPopup("x2 ĐIỂM 9s", item.xNorm, catchY - 0.08f, Color(0xFFE69500))
                            }
                            FallingKind.OBSTACLE_ROCK, FallingKind.OBSTACLE_BEADS -> {
                                combo = 0
                                sim.doubleSec = 0f
                                displayDoubleSec = 0
                                hearts = (hearts - 1).coerceAtLeast(0)
                                sim.pityBoost = true
                                screenShakeTimer.floatValue = 0.35f
                                addBurst(R.drawable.catch_vfx_crack, item.xNorm, catchY, 72f)
                                girlMood = "sad"; sim.moodTimer = 0.75f
                                playTone(ToneGenerator.TONE_PROP_NACK, 200)
                                addPopup("NỨT VỠ -1 TIM", item.xNorm, catchY - 0.08f, UriiColors.Error)
                            }
                        }
                    } else if (item.yNorm > 0.94f) {
                        if (!isObs) {
                            if (item.kind == FallingKind.SINGLE_BEAD || item.kind == FallingKind.CLUSTER_3) {
                                missedCount++
                                if (combo >= 4) sim.pityBoost = true
                                combo = 0
                            }
                            addBurst(R.drawable.catch_vfx_splash, item.xNorm, 0.91f, 64f)
                        } else {
                            addBurst(R.drawable.catch_vfx_crack, item.xNorm, 0.91f, 44f)
                        }
                        items.removeAt(i)
                    }
                    i--
                }

                // Update VFX bursts and popups backwards (zero allocations!)
                var bi = bursts.size - 1
                while (bi >= 0) {
                    val b = bursts[bi]
                    b.life -= 2.2f * dt
                    if (b.life <= 0f) bursts.removeAt(bi)
                    bi--
                }
                var pi = popups.size - 1
                while (pi >= 0) {
                    val p = popups[pi]
                    p.yNorm -= 0.14f * dt
                    p.life -= 1.25f * dt
                    if (p.life <= 0f) popups.removeAt(pi)
                    pi--
                }

                if (score >= config.targetScore) {
                    gameState = CatchGameState.WON
                    girlMood = "win"
                    val got = onAwardCoins(config.coinReward)
                    awardedCoins = got
                    playTone(ToneGenerator.TONE_CDMA_CONFIRM, 300)
                    if (got > 0) onShowMessage("Chiến thắng! +$got Xu Urii")
                } else if (hearts <= 0 || sim.timeLeft <= 0f) {
                    gameState = CatchGameState.LOST
                    girlMood = "sad"
                    playTone(ToneGenerator.TONE_PROP_NACK, 280)
                }

                // Advance GPU frame signal (only read inside graphicsLayer!)
                animFrame.longValue = ns
            }
        }
    }

    val fillRatio = (score.toFloat() / config.targetScore.toFloat()).coerceIn(0f, 1f)
    val basketRes = when {
        fillRatio >= 0.85f -> R.drawable.catch_basket_full
        fillRatio >= 0.35f -> R.drawable.catch_basket_half
        else -> R.drawable.catch_basket_empty
    }
    val girlRes = when (girlMood) {
        "win" -> R.drawable.catch_girl_win
        "sad" -> R.drawable.catch_girl_sad
        else -> R.drawable.catch_girl_run
    }

    var showGuideDialog by remember { mutableStateOf(false) }
    if (showGuideDialog) {
        GameGuidePagerDialog(
            isMemory = false,
            subtitle = UriiStrings.t("Vuốt để xem từng bước chơi", "Swipe to view each step"),
            primaryButtonText = UriiStrings.t("Tiếp tục chơi", "Resume"),
            primaryEnabled = true,
            onPrimaryClick = {
                showGuideDialog = false
                if (gameState == CatchGameState.PAUSED) gameState = CatchGameState.PLAYING
            },
            onDismiss = {
                showGuideDialog = false
                if (gameState == CatchGameState.PAUSED) gameState = CatchGameState.PLAYING
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = UriiStrings.t("Hứng Hạt Nhựa", "Bead Catcher"),
            onBack = onBack,
            actions = {
                IconButton(onClick = {
                    if (gameState == CatchGameState.PLAYING) gameState = CatchGameState.PAUSED
                    showGuideDialog = true
                }) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, UriiStrings.t("Hướng dẫn", "Guide"), tint = UriiColors.PrimaryDark)
                }
                IconButton(onClick = { soundOn = !soundOn }) {
                    Icon(if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, UriiStrings.t("Âm thanh", "Sound"), tint = UriiColors.PrimaryDark)
                }
                IconButton(onClick = {
                    gameState = if (gameState == CatchGameState.PLAYING) CatchGameState.PAUSED else CatchGameState.PLAYING
                }) {
                    Icon(if (gameState == CatchGameState.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause, UriiStrings.t("Tạm dừng", "Pause"), tint = UriiColors.PrimaryDark)
                }
                IconButton(onClick = { resetLevel(levelIdx) }) {
                    Icon(Icons.Filled.Refresh, UriiStrings.t("Chơi lại", "Restart"), tint = UriiColors.Primary)
                }
            }
        )
        UriiCheckerboardStrip(rows = 1, squareSize = 7.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)

        // Low-frequency HUD (never recomposes per frame!)
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                CATCH_LEVELS.forEachIndexed { idx, lvl ->
                    val active = idx == levelIdx
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) UriiColors.Primary else UriiColors.Cream,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { resetLevel(idx) }
                    ) {
                        Text(lvl.title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) Color.White else UriiColors.PrimaryDark, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (displayMagnetSec > 0) {
                    Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFE3F2FD)) {
                        Text("Nam châm ${displayMagnetSec}s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFF1565C0), modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                }
                if (displayDoubleSec > 0) {
                    Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFFFF3CC)) {
                        Text("x2 ${displayDoubleSec}s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFFD99000), modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(14.dp), color = UriiColors.Cream, border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ĐIỂM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant)
                        Text(score.toString(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = UriiColors.PrimaryDark)
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = UriiColors.SurfaceCard, border = BorderStroke(1.dp, UriiColors.SoftCardBorder), modifier = Modifier.weight(1.4f)) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Mục tiêu: $score/${config.targetScore}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = UriiColors.PrimaryDark)
                        Box(modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(999.dp)).background(UriiColors.OutlineVariant)) {
                            Box(modifier = Modifier.fillMaxWidth(fillRatio).height(9.dp).clip(RoundedCornerShape(999.dp)).background(UriiGradients.BrandRed))
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = UriiColors.Cream, border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder), modifier = Modifier.weight(1.1f)) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Filled.Timer, null, tint = UriiColors.Primary, modifier = Modifier.size(13.dp))
                            Text(
                                "00:%02d".format(displayTimeSec.coerceAtLeast(0)),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = if (displayTimeSec < 10) UriiColors.Error else UriiColors.PrimaryDark
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { idx ->
                                Icon(if (idx < hearts) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = if (idx < hearts) UriiColors.Primary else UriiColors.Outline, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }

        // Playfield — ALL moving elements rendered purely via GPU graphicsLayer!
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp)
                .graphicsLayer {
                    animFrame.longValue
                    val shake = screenShakeTimer.floatValue
                    translationX = if (shake > 0f) sin((clockSec.floatValue * 70f).toDouble()).toFloat() * 14f * (shake / 0.35f) else 0f
                }
                .clip(RoundedCornerShape(22.dp))
                .pointerInput(gameState) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (gameState == CatchGameState.PLAYING && size.width > 0) {
                            targetBasketX.floatValue = (targetBasketX.floatValue + dragAmount / size.width.toFloat()).coerceIn(0.13f, 0.87f)
                        }
                    }
                }
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val density = LocalDensity.current

            Image(
                painter = painterResource(R.drawable.catch_bg_meadow),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Ambient drifting leaves with smooth rotation sway (GPU only)
            leaves.forEach { leaf ->
                key(leaf.uid) {
                    Image(
                        painter = painterResource(R.drawable.catch_leaf),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                animFrame.longValue
                                val t = clockSec.floatValue
                                translationX = leaf.xNorm * wPx
                                translationY = leaf.yNorm * hPx
                                rotationZ = sin((t * 2.4f + leaf.swayPhase).toDouble()).toFloat() * 28f
                                scaleX = leaf.baseScale
                                scaleY = leaf.baseScale
                                alpha = 0.85f
                            }
                    )
                }
            }

            Image(
                painter = painterResource(R.drawable.catch_pets),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 8.dp)
                    .size(66.dp)
                    .graphicsLayer {
                        animFrame.longValue
                        val bob = abs(sin((clockSec.floatValue * 4.5f).toDouble())).toFloat() * 4f
                        translationY = -bob
                    }
            )

            // Falling elements keyed by stable uid, positioned on GPU RenderThread!
            items.forEach { item ->
                key(item.uid) {
                    val res = when (item.kind) {
                        FallingKind.SINGLE_BEAD -> item.beadColor.drawableRes
                        FallingKind.CLUSTER_3 -> R.drawable.catch_cluster_3
                        FallingKind.CLUSTER_MULTI -> R.drawable.catch_cluster_multi
                        FallingKind.CLUSTER_SPARKLE -> R.drawable.catch_cluster_sparkle
                        FallingKind.STAR_SPECIAL -> R.drawable.catch_item_star
                        FallingKind.TIMER_PLUS -> R.drawable.catch_item_timer
                        FallingKind.MAGNET -> R.drawable.catch_item_magnet
                        FallingKind.COIN_2X -> R.drawable.catch_item_x2
                        FallingKind.OBSTACLE_ROCK -> R.drawable.catch_item_rock
                        FallingKind.OBSTACLE_BEADS -> R.drawable.catch_obstacle_beads
                    }
                    val itemSizePx = with(density) { item.sizeDp.dp.toPx() }
                    Image(
                        painter = painterResource(res),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(item.sizeDp.dp)
                            .graphicsLayer {
                                animFrame.longValue
                                val t = clockSec.floatValue
                                val shakeX = if (item.telegraphLeft > 0f) sin((t * 48f).toDouble()).toFloat() * 5.5f else 0f
                                translationX = item.xNorm * wPx - itemSizePx / 2f + shakeX
                                translationY = item.yNorm * hPx - itemSizePx / 2f
                                rotationZ = when (item.kind) {
                                    FallingKind.STAR_SPECIAL, FallingKind.COIN_2X -> sin((t * 4f + item.spinPhase).toDouble()).toFloat() * 14f
                                    FallingKind.SINGLE_BEAD -> sin((t * 3f + item.spinPhase).toDouble()).toFloat() * 8f
                                    else -> 0f
                                }
                                val pulse = if (item.kind == FallingKind.STAR_SPECIAL || item.kind == FallingKind.CLUSTER_SPARKLE) {
                                    1f + sin((t * 6f + item.spinPhase).toDouble()).toFloat() * 0.08f
                                } else 1f
                                scaleX = pulse
                                scaleY = pulse
                            }
                    )
                }
            }

            // VFX bursts with smooth pop-in & fade (GPU only)
            bursts.forEach { b ->
                key(b.uid) {
                    val bPx = with(density) { b.sizeDp.dp.toPx() }
                    Image(
                        painter = painterResource(b.res),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(b.sizeDp.dp)
                            .graphicsLayer {
                                animFrame.longValue
                                val life = b.life.coerceIn(0f, 1f)
                                val popScale = 1.25f - life * 0.35f
                                translationX = b.xNorm * wPx - bPx / 2f
                                translationY = b.yNorm * hPx - bPx / 2f
                                scaleX = popScale
                                scaleY = popScale
                                alpha = life
                            }
                    )
                }
            }

            // Girl + Basket with smooth damping, running bob, tilt and squash-and-stretch catch bounce!
            val basketW = 88.dp
            val basketWPx = with(density) { basketW.toPx() }
            val girlOffset = with(density) { 26.dp.toPx() }
            val girlYOffset = with(density) { 24.dp.toPx() }
            val basketY = hPx * 0.72f

            Image(
                painter = painterResource(girlRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(58.dp)
                    .graphicsLayer {
                        animFrame.longValue
                        val speed = abs(basketVelocity.floatValue)
                        val bob = if (speed > 0.08f) abs(sin((clockSec.floatValue * 14f).toDouble())).toFloat() * 6f else 0f
                        translationX = smoothBasketX.floatValue * wPx - basketWPx / 2f - girlOffset
                        translationY = basketY + girlYOffset - bob
                        scaleX = if (basketVelocity.floatValue > 0.15f) -1f else 1f
                    }
            )
            if (fillRatio >= 0.85f) {
                val sparkHalf = with(density) { 48.dp.toPx() }
                val sparkYOff = with(density) { 18.dp.toPx() }
                Image(
                    painter = painterResource(R.drawable.catch_vfx_spark),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            animFrame.longValue
                            val t = clockSec.floatValue
                            translationX = smoothBasketX.floatValue * wPx - sparkHalf
                            translationY = basketY - sparkYOff
                            rotationZ = t * 24f
                            alpha = 0.52f + sin((t * 5f).toDouble()).toFloat() * 0.18f
                        }
                )
            }
            Image(
                painter = painterResource(basketRes),
                contentDescription = "Giỏ hứng hạt",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(basketW)
                    .height(66.dp)
                    .graphicsLayer {
                        animFrame.longValue
                        val b = basketBounce.floatValue
                        transformOrigin = TransformOrigin(0.5f, 0.85f)
                        translationX = smoothBasketX.floatValue * wPx - basketWPx / 2f
                        translationY = basketY
                        scaleX = 1f + b * 0.14f
                        scaleY = 1f - b * 0.12f
                        rotationZ = basketVelocity.floatValue * 4.5f
                    }
            )

            // Floating score popups with smooth scale-pop & fade (GPU only)
            popups.forEach { p ->
                key(p.uid) {
                    val xOff = with(density) { 38.dp.toPx() }
                    Text(
                        text = p.text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontSize = 13.sp),
                        color = p.color,
                        modifier = Modifier.graphicsLayer {
                            animFrame.longValue
                            val life = p.life.coerceIn(0f, 1f)
                            val sc = if (life > 0.78f) 1.25f else 1.0f
                            translationX = p.xNorm * wPx - xOff
                            translationY = p.yNorm * hPx
                            scaleX = sc
                            scaleY = sc
                            alpha = life
                        }
                    )
                }
            }
        }

        // Bottom Controls and Basket Fill Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = if (leftPressed) UriiColors.Primary else UriiColors.Cream,
                border = BorderStroke(1.5.dp, UriiColors.Primary.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier.size(54.dp).clip(CircleShape).clickable(interactionSource = leftSource, indication = null) {
                    targetBasketX.floatValue = (targetBasketX.floatValue - 0.12f).coerceIn(0.13f, 0.87f)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Sang trái", tint = if (leftPressed) Color.White else UriiColors.PrimaryDark, modifier = Modifier.size(26.dp))
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(shape = RoundedCornerShape(999.dp), color = UriiColors.Cream, border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder)) {
                    Text(
                        "Giỏ hạt nhựa: ${(fillRatio * 100).toInt()}% đầy",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = UriiColors.PrimaryDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text("Kéo ngang hoặc bấm ← → để hứng hạt, né đá nứt", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant, textAlign = TextAlign.Center)
            }

            Surface(
                shape = CircleShape,
                color = if (rightPressed) UriiColors.Primary else UriiColors.Cream,
                border = BorderStroke(1.5.dp, UriiColors.Primary.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier.size(54.dp).clip(CircleShape).clickable(interactionSource = rightSource, indication = null) {
                    targetBasketX.floatValue = (targetBasketX.floatValue + 0.12f).coerceIn(0.13f, 0.87f)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "Sang phải", tint = if (rightPressed) Color.White else UriiColors.PrimaryDark, modifier = Modifier.size(26.dp))
                }
            }
        }
    }

    if (gameState == CatchGameState.PAUSED) {
        Dialog(onDismissRequest = { gameState = CatchGameState.PLAYING }) {
            Surface(shape = RoundedCornerShape(24.dp), color = UriiColors.SurfaceCard, border = BorderStroke(1.4.dp, UriiColors.SoftTaglineBorder)) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tạm dừng", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                    UriiGradientButton("Chơi tiếp", onClick = { gameState = CatchGameState.PLAYING })
                    Surface(shape = RoundedCornerShape(999.dp), color = UriiColors.Cream, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).clickable { resetLevel(levelIdx) }) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
                            Text("Chơi lại cấp độ này", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                        }
                    }
                }
            }
        }
    }

    if (gameState == CatchGameState.WON || gameState == CatchGameState.LOST) {
        val won = gameState == CatchGameState.WON
        val stars = when {
            !won -> 0
            hearts >= 3 -> 3
            hearts == 2 -> 2
            else -> 1
        }
        Dialog(onDismissRequest = {}) {
            Surface(shape = RoundedCornerShape(24.dp), color = UriiColors.SurfaceCard, border = BorderStroke(1.5.dp, if (won) Color(0xFFE6B800) else UriiColors.Error.copy(alpha = 0.5f))) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        if (won) "HOÀN THÀNH" else if (hearts <= 0) "HẾT TIM RỒI" else "HẾT GIỜ",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = if (won) UriiColors.Primary else UriiColors.Error
                    )
                    if (won) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) { idx ->
                                Icon(Icons.Filled.Star, null, tint = if (idx < stars) Color(0xFFE6A100) else UriiColors.OutlineVariant, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                    Image(
                        painter = painterResource(if (won) R.drawable.catch_tray else R.drawable.catch_girl_sad),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.width(if (won) 150.dp else 92.dp).height(96.dp)
                    )
                    Text("Điểm: $score / ${config.targetScore} (Trượt: $missedCount)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                    if (collectedColors.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(14.dp), color = UriiColors.HeroCream, border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Phân loại khay hạt đã hứng", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    collectedColors.entries.sortedByDescending { it.value }.take(5).forEach { (ck, cnt) ->
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Box(Modifier.size(10.dp).clip(CircleShape).background(ck.dotColor))
                                            Text(cnt.toString(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (won && awardedCoins > 0) {
                        Surface(shape = RoundedCornerShape(999.dp), color = UriiColors.Cream) {
                            Text("+$awardedCoins Xu Urii", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFFD99000), modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                        }
                    }
                    UriiGradientButton(
                        text = if (won && levelIdx < CATCH_LEVELS.lastIndex) "Cấp độ tiếp theo" else "Chơi lại",
                        onClick = {
                            if (won && levelIdx < CATCH_LEVELS.lastIndex) resetLevel(levelIdx + 1)
                            else resetLevel(levelIdx)
                        }
                    )
                    Text("Quay lại chọn game", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurfaceVariant, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 3.dp))
                }
            }
        }
    }
}
