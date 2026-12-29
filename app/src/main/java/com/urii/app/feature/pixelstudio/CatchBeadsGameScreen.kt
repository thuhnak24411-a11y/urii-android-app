package com.urii.app.feature.pixelstudio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt
import kotlin.random.Random

private data class CatchLevelConfig(
    val level: Int,
    val title: String,
    val targetScore: Int,
    val timeSec: Int,
    val spawnIntervalSec: Float,
    val fallSpeed: Float, // normalized screen height per second
    val coinReward: Int
)

private val CATCH_LEVELS = listOf(
    CatchLevelConfig(1, "Cấp độ 1", targetScore = 120, timeSec = 45, spawnIntervalSec = 0.85f, fallSpeed = 0.42f, coinReward = 140),
    CatchLevelConfig(2, "Cấp độ 2", targetScore = 260, timeSec = 50, spawnIntervalSec = 0.68f, fallSpeed = 0.52f, coinReward = 260),
    CatchLevelConfig(3, "Cấp độ 3", targetScore = 440, timeSec = 55, spawnIntervalSec = 0.54f, fallSpeed = 0.62f, coinReward = 420),
)

private enum class FallingKind {
    BEAD, STAR, TIMER, MAGNET, DOUBLE_SCORE, ROCK
}

private val BEAD_COLORS = listOf(
    Color(0xFFE53935), // Red
    Color(0xFFFF9800), // Orange
    Color(0xFFFDD835), // Yellow
    Color(0xFF43A047), // Green
    Color(0xFF1E88E5), // Blue
    Color(0xFFEC407A), // Pink
    Color(0xFF8E24AA), // Purple
)

private class FallingItem(
    val kind: FallingKind,
    var xNorm: Float, // 0.08 .. 0.92
    var yNorm: Float, // -0.05 .. 1.05
    val speedFactor: Float,
    val color: Color,
)

private class PopBadge(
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
    var basketX by remember { mutableFloatStateOf(0.5f) } // 0.14 .. 0.86
    var score by remember { mutableIntStateOf(0) }
    var hearts by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableFloatStateOf(config.timeSec.toFloat()) }
    var combo by remember { mutableIntStateOf(0) }
    var magnetSec by remember { mutableFloatStateOf(0f) }
    var doubleSec by remember { mutableFloatStateOf(0f) }
    var girlMood by remember { mutableStateOf("run") } // run | win | sad
    var moodTimer by remember { mutableFloatStateOf(0f) }
    var awardedCoins by remember { mutableIntStateOf(0) }

    var spawnAccum by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val items = remember { mutableStateListOf<FallingItem>() }
    val popups = remember { mutableStateListOf<PopBadge>() }

    val leftSource = remember { MutableInteractionSource() }
    val rightSource = remember { MutableInteractionSource() }
    val leftPressed by leftSource.collectIsPressedAsState()
    val rightPressed by rightSource.collectIsPressedAsState()

    fun resetLevel(newIdx: Int) {
        levelIdx = newIdx.coerceIn(0, CATCH_LEVELS.lastIndex)
        val cfg = CATCH_LEVELS[levelIdx]
        basketX = 0.5f
        score = 0
        hearts = 3
        timeLeft = cfg.timeSec.toFloat()
        combo = 0
        magnetSec = 0f
        doubleSec = 0f
        girlMood = "run"
        moodTimer = 0f
        awardedCoins = 0
        spawnAccum = 0f
        items.clear()
        popups.clear()
        gameState = CatchGameState.PLAYING
    }

    fun addPopup(text: String, x: Float, y: Float, color: Color) {
        popups.add(PopBadge(text, x.coerceIn(0.15f, 0.85f), y.coerceIn(0.15f, 0.82f), color))
        if (popups.size > 10) popups.removeAt(0)
    }

    // Main 60 FPS game loop
    LaunchedEffect(gameState, levelIdx, leftPressed, rightPressed) {
        if (gameState != CatchGameState.PLAYING) return@LaunchedEffect
        var lastNs = 0L
        while (gameState == CatchGameState.PLAYING) {
            withFrameNanos { ns ->
                if (lastNs == 0L) { lastNs = ns; return@withFrameNanos }
                val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = ns

                // Move basket via arrow buttons
                val moveDir = (if (rightPressed) 1f else 0f) - (if (leftPressed) 1f else 0f)
                if (moveDir != 0f) {
                    basketX = (basketX + moveDir * 0.92f * dt).coerceIn(0.14f, 0.86f)
                }

                // Timers
                timeLeft = (timeLeft - dt).coerceAtLeast(0f)
                if (magnetSec > 0f) magnetSec = (magnetSec - dt).coerceAtLeast(0f)
                if (doubleSec > 0f) doubleSec = (doubleSec - dt).coerceAtLeast(0f)
                if (moodTimer > 0f) {
                    moodTimer -= dt
                    if (moodTimer <= 0f) girlMood = "run"
                }

                // Spawn falling beads & special items
                spawnAccum += dt
                if (spawnAccum >= config.spawnIntervalSec) {
                    spawnAccum = 0f
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.13f -> FallingKind.ROCK
                        roll < 0.19f -> FallingKind.STAR
                        roll < 0.23f -> FallingKind.TIMER
                        roll < 0.27f -> FallingKind.MAGNET
                        roll < 0.31f -> FallingKind.DOUBLE_SCORE
                        else -> FallingKind.BEAD
                    }
                    items.add(
                        FallingItem(
                            kind = kind,
                            xNorm = 0.09f + Random.nextFloat() * 0.82f,
                            yNorm = 0.08f,
                            speedFactor = 0.88f + Random.nextFloat() * 0.34f,
                            color = BEAD_COLORS.random()
                        )
                    )
                }

                // Update falling items & collision with basket
                val catchY = 0.77f
                val iter = items.iterator()
                while (iter.hasNext()) {
                    val it = iter.next()
                    if (magnetSec > 0f && it.kind != FallingKind.ROCK && it.yNorm > 0.20f) {
                        val dx = basketX - it.xNorm
                        it.xNorm += dx * (dt * 4.5f).coerceAtMost(0.25f)
                    }
                    it.yNorm += config.fallSpeed * it.speedFactor * dt

                    val hitX = abs(it.xNorm - basketX) < 0.145f
                    val hitY = it.yNorm in (catchY - 0.045f)..(catchY + 0.055f)
                    if (hitX && hitY) {
                        iter.remove()
                        val mult = if (doubleSec > 0f) 2 else 1
                        when (it.kind) {
                            FallingKind.BEAD -> {
                                combo++
                                val bonus = if (combo >= 5) 5 else 0
                                val gain = (10 + bonus) * mult
                                score += gain
                                girlMood = "win"; moodTimer = 0.35f
                                playTone(ToneGenerator.TONE_PROP_BEEP, 55)
                                addPopup(
                                    if (combo >= 5) "+$gain COMBO!" else "+$gain",
                                    it.xNorm, catchY - 0.07f,
                                    if (mult > 1) Color(0xFFE69500) else UriiColors.Primary
                                )
                            }
                            FallingKind.STAR -> {
                                combo++
                                val gain = 50 * mult
                                score += gain
                                girlMood = "win"; moodTimer = 0.55f
                                playTone(ToneGenerator.TONE_PROP_ACK, 130)
                                addPopup("+$gain ⭐", it.xNorm, catchY - 0.08f, Color(0xFFD99000))
                            }
                            FallingKind.TIMER -> {
                                timeLeft += 10f
                                playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                                addPopup("+10 GIÂY!", it.xNorm, catchY - 0.08f, Color(0xFF1F6E35))
                            }
                            FallingKind.MAGNET -> {
                                magnetSec = 5f
                                playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
                                addPopup("NAM CHÂM!", it.xNorm, catchY - 0.08f, Color(0xFF1E88E5))
                            }
                            FallingKind.DOUBLE_SCORE -> {
                                doubleSec = 6f
                                playTone(ToneGenerator.TONE_PROP_ACK, 120)
                                addPopup("x2 ĐIỂM!", it.xNorm, catchY - 0.08f, Color(0xFFE69500))
                            }
                            FallingKind.ROCK -> {
                                combo = 0
                                hearts = (hearts - 1).coerceAtLeast(0)
                                girlMood = "sad"; moodTimer = 0.7f
                                playTone(ToneGenerator.TONE_PROP_NACK, 200)
                                addPopup("NÈ ĐÁ! -1❤", it.xNorm, catchY - 0.08f, UriiColors.Error)
                            }
                        }
                    } else if (it.yNorm > 1.02f) {
                        if (it.kind == FallingKind.BEAD) combo = 0
                        iter.remove()
                    }
                }

                // Update floating popups
                val pIter = popups.iterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.yNorm -= 0.16f * dt
                    p.life -= 1.25f * dt
                    if (p.life <= 0f) pIter.remove()
                }

                // Check win / lose
                if (score >= config.targetScore) {
                    gameState = CatchGameState.WON
                    girlMood = "win"
                    val got = onAwardCoins(config.coinReward)
                    awardedCoins = got
                    playTone(ToneGenerator.TONE_CDMA_CONFIRM, 300)
                    if (got > 0) onShowMessage("Chiến thắng! +$got Xu Urii")
                } else if (hearts <= 0 || timeLeft <= 0f) {
                    gameState = CatchGameState.LOST
                    girlMood = "sad"
                    playTone(ToneGenerator.TONE_PROP_NACK, 280)
                }

                frameTick = ns
            }
        }
    }

    val fillRatio = (score.toFloat() / config.targetScore.toFloat()).coerceIn(0f, 1f)
    val basketRes = when {
        fillRatio >= 0.75f -> R.drawable.catch_basket_full
        fillRatio >= 0.3f -> R.drawable.catch_basket_half
        else -> R.drawable.catch_basket_empty
    }
    val girlRes = when (girlMood) {
        "win" -> R.drawable.catch_girl_win
        "sad" -> R.drawable.catch_girl_sad
        else -> R.drawable.catch_girl_run
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = "Hứng Hạt Nhựa",
            onBack = onBack,
            actions = {
                IconButton(onClick = { soundOn = !soundOn }) {
                    Icon(
                        if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        "Âm thanh",
                        tint = UriiColors.PrimaryDark
                    )
                }
                IconButton(onClick = {
                    gameState = if (gameState == CatchGameState.PLAYING) CatchGameState.PAUSED else CatchGameState.PLAYING
                }) {
                    Icon(
                        if (gameState == CatchGameState.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        "Tạm dừng",
                        tint = UriiColors.PrimaryDark
                    )
                }
                IconButton(onClick = { resetLevel(levelIdx) }) {
                    Icon(Icons.Filled.Refresh, "Chơi lại", tint = UriiColors.Primary)
                }
            }
        )
        UriiCheckerboardStrip(rows = 1, squareSize = 7.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)

        // Level & HUD Header (styled cleanly in Urii brand palette)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CATCH_LEVELS.forEachIndexed { idx, lvl ->
                    val active = idx == levelIdx
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) UriiColors.Primary else UriiColors.Cream,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { resetLevel(idx) }
                    ) {
                        Text(
                            lvl.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) Color.White else UriiColors.PrimaryDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (magnetSec > 0f) {
                    Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFE3F2FD)) {
                        Text("Nam châm ${magnetSec.roundToInt()}s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF1565C0), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (doubleSec > 0f) {
                    Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFFFF3CC)) {
                        Text("x2 ${doubleSec.roundToInt()}s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFD99000), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UriiColors.Cream,
                    border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ĐIỂM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant)
                        Text("$score", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = UriiColors.PrimaryDark)
                    }
                }
                // Goal bar card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UriiColors.SurfaceCard,
                    border = BorderStroke(1.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "Mục tiêu: $score/${config.targetScore}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = UriiColors.PrimaryDark
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(999.dp)).background(UriiColors.OutlineVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillRatio)
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(UriiGradients.BrandRed)
                            )
                        }
                    }
                }
                // Timer & Hearts
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UriiColors.Cream,
                    border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier.weight(1.1f)
                ) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Filled.Timer, null, tint = UriiColors.Primary, modifier = Modifier.size(13.dp))
                            Text(
                                "00:%02d".format(timeLeft.toInt().coerceAtLeast(0)),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = if (timeLeft < 10f) UriiColors.Error else UriiColors.PrimaryDark
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    if (idx < hearts) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    null,
                                    tint = if (idx < hearts) UriiColors.Primary else UriiColors.Outline,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Playfield Canvas + Sprites
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFFFFF4D6),
                            0.62f to Color(0xFFFFFAF0),
                            0.84f to Color(0xFFE7F4D5),
                            1.0f to Color(0xFFCCE8AA)
                        )
                    )
                )
                .pointerInput(gameState) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (gameState == CatchGameState.PLAYING && size.width > 0) {
                            basketX = (basketX + dragAmount / size.width.toFloat()).coerceIn(0.14f, 0.86f)
                        }
                    }
                }
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            @Suppress("UNUSED_EXPRESSION") frameTick

            // Hanging bead tree branches at top
            Image(
                painter = painterResource(R.drawable.catch_branch_left),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.align(Alignment.TopStart).size(92.dp).offset(x = (-6).dp, y = (-4).dp)
            )
            Image(
                painter = painterResource(R.drawable.catch_branch_right),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.align(Alignment.TopEnd).size(92.dp).offset(x = 6.dp, y = (-4).dp)
            )

            // Decorative meadow flowers & cheering pets
            Image(
                painter = painterResource(R.drawable.catch_flowers),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 6.dp).size(58.dp)
            )
            Image(
                painter = painterResource(R.drawable.catch_pets),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp).size(72.dp)
            )

            // Draw falling Perler beads with trails
            Canvas(modifier = Modifier.fillMaxSize()) {
                items.filter { it.kind == FallingKind.BEAD }.forEach { bead ->
                    val cx = bead.xNorm * size.width
                    val cy = bead.yNorm * size.height
                    // Trail
                    drawLine(
                        color = bead.color.copy(alpha = 0.3f),
                        start = Offset(cx, cy - 38f),
                        end = Offset(cx, cy - 6f),
                        strokeWidth = 14f
                    )
                    // Bead body
                    drawCircle(color = bead.color, radius = 14.dp.toPx(), center = Offset(cx, cy))
                    // Highlight rim
                    drawCircle(color = Color.White.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                    // Perler hollow center hole
                    drawCircle(color = Color(0xCCFFF8E8), radius = 5.5.dp.toPx(), center = Offset(cx, cy))
                    drawRect(color = Color.Transparent, topLeft = Offset.Zero, size = Size.Zero)
                }
            }

            // Special falling items (extracted crisp sprites!)
            items.filter { it.kind != FallingKind.BEAD }.forEach { fallingItem ->
                val res = when (fallingItem.kind) {
                    FallingKind.STAR -> R.drawable.catch_item_star
                    FallingKind.TIMER -> R.drawable.catch_item_timer
                    FallingKind.MAGNET -> R.drawable.catch_item_magnet
                    FallingKind.DOUBLE_SCORE -> R.drawable.catch_item_x2
                    else -> R.drawable.catch_item_rock
                }
                val itemSizePx = with(density) { 42.dp.toPx() }
                Image(
                    painter = painterResource(res),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(42.dp)
                        .offset {
                            IntOffset(
                                x = (fallingItem.xNorm * wPx - itemSizePx / 2f).roundToInt(),
                                y = (fallingItem.yNorm * hPx - itemSizePx / 2f).roundToInt()
                            )
                        }
                )
            }

            // Character + Basket moving together
            val basketW = 86.dp
            val basketWPx = with(density) { basketW.toPx() }
            val basketY = hPx * 0.72f
            Image(
                painter = painterResource(girlRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(58.dp)
                    .offset {
                        IntOffset(
                            x = (basketX * wPx - basketWPx / 2f - with(density) { 26.dp.toPx() }).roundToInt(),
                            y = (basketY + with(density) { 24.dp.toPx() }).roundToInt()
                        )
                    }
            )
            Image(
                painter = painterResource(basketRes),
                contentDescription = "Giỏ hứng hạt",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(basketW)
                    .height(66.dp)
                    .offset {
                        IntOffset(
                            x = (basketX * wPx - basketWPx / 2f).roundToInt(),
                            y = basketY.roundToInt()
                        )
                    }
            )

            // Floating score popups
            popups.forEach { p ->
                Text(
                    text = p.text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontSize = 14.sp),
                    color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (p.xNorm * wPx - with(density) { 34.dp.toPx() }).roundToInt(),
                            y = (p.yNorm * hPx).roundToInt()
                        )
                    }
                )
            }
        }

        // Bottom Controls + Basket Fill Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = if (leftPressed) UriiColors.Primary else UriiColors.Cream,
                border = BorderStroke(1.5.dp, UriiColors.Primary.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable(interactionSource = leftSource, indication = null) {
                        basketX = (basketX - 0.1f).coerceIn(0.14f, 0.86f)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "Sang trái",
                        tint = if (leftPressed) Color.White else UriiColors.PrimaryDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.Cream,
                    border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder)
                ) {
                    Text(
                        "Giỏ hạt nhựa: ${(fillRatio * 100).toInt()}% đầy",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = UriiColors.PrimaryDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    "Kéo ngang hoặc bấm nút ← → để hứng hạt • Tránh đá nứt!",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = UriiColors.OnSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = CircleShape,
                color = if (rightPressed) UriiColors.Primary else UriiColors.Cream,
                border = BorderStroke(1.5.dp, UriiColors.Primary.copy(alpha = 0.55f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable(interactionSource = rightSource, indication = null) {
                        basketX = (basketX + 0.1f).coerceIn(0.14f, 0.86f)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        "Sang phải",
                        tint = if (rightPressed) Color.White else UriiColors.PrimaryDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    // Pause / Win / Lost dialogs
    if (gameState == CatchGameState.PAUSED) {
        Dialog(onDismissRequest = { gameState = CatchGameState.PLAYING }) {
            Surface(shape = RoundedCornerShape(24.dp), color = UriiColors.SurfaceCard, border = BorderStroke(1.4.dp, UriiColors.SoftTaglineBorder)) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tạm dừng", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                    UriiGradientButton("Chơi tiếp", onClick = { gameState = CatchGameState.PLAYING })
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = UriiColors.Cream,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).clickable { resetLevel(levelIdx) }
                    ) {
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
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (won) "HOÀN THÀNH!" else if (hearts <= 0) "HẾT TIM RỒI!" else "HẾT GIỜ!",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = if (won) UriiColors.Primary else UriiColors.Error
                    )
                    if (won) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    Icons.Filled.Star,
                                    null,
                                    tint = if (idx < stars) Color(0xFFE6A100) else UriiColors.OutlineVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                    Image(
                        painter = painterResource(if (won) R.drawable.catch_basket_full else R.drawable.catch_girl_sad),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                    Text("Điểm: $score / ${config.targetScore}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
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
                    Text(
                        "Quay lại chọn game",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = UriiColors.OnSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onBack).padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
