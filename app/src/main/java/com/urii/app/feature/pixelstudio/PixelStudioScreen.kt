package com.urii.app.feature.pixelstudio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.SampleMapDto
import com.urii.app.data.UriiRepository
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import com.urii.app.feature.maps.BeadPaletteData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import javax.inject.Inject

/**
 * Pixel Game bead-placing puzzle powered by built-in starter levels and real sample maps
 * grouped into difficulty tiers (Dễ / Trung bình / Khó).
 */
@Entity(tableName = "pixel_studio_progress")
data class StudioProgressEntity(
    @PrimaryKey val levelId: Int,
    val title: String,
    val completed: Boolean,
    val accuracyPercent: Int,
    val completedAt: Long,
)

@Dao
interface StudioProgressDao {
    @Query("SELECT * FROM pixel_studio_progress ORDER BY levelId ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<StudioProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: StudioProgressEntity)
}

@Database(entities = [StudioProgressEntity::class], version = 1, exportSchema = false)
abstract class PixelStudioDatabase : RoomDatabase() {
    abstract fun dao(): StudioProgressDao
}

data class StudioLevel(
    val id: Int,
    val title: String,
    val difficulty: String, // Dễ | Trung bình | Khó
    val size: Int,
    val palette: List<Color>,
    val target: List<Int>,
    val previewImageUrl: String? = null,
)

private val GAME_DIFFICULTIES = listOf("Dễ", "Trung bình", "Khó")

private val STARTER_LEVELS = listOf(
    StudioLevel(
        id = 1,
        title = "Trái tim Urii",
        difficulty = "Dễ",
        size = 5,
        palette = listOf(UriiColors.Surface, Color(0xFFD32F2F)),
        target = listOf(
            0, 1, 0, 1, 0,
            1, 1, 1, 1, 1,
            1, 1, 1, 1, 1,
            0, 1, 1, 1, 0,
            0, 0, 1, 0, 0
        )
    ),
    StudioLevel(
        id = 2,
        title = "Mèo pixel nhỏ",
        difficulty = "Dễ",
        size = 5,
        palette = listOf(UriiColors.Surface, Color(0xFFFFB300), Color(0xFF222222)),
        target = listOf(
            1, 0, 0, 0, 1,
            1, 1, 1, 1, 1,
            1, 2, 1, 2, 1,
            1, 1, 2, 1, 1,
            0, 1, 1, 1, 0
        )
    ),
    StudioLevel(
        id = 3,
        title = "Ngôi sao sáng",
        difficulty = "Trung bình",
        size = 7,
        palette = listOf(UriiColors.Surface, Color(0xFFF5B700), Color(0xFFB20D16)),
        target = listOf(
            0, 0, 0, 1, 0, 0, 0,
            0, 0, 1, 1, 1, 0, 0,
            1, 1, 1, 2, 1, 1, 1,
            0, 1, 1, 1, 1, 1, 0,
            0, 1, 2, 1, 2, 1, 0,
            1, 1, 0, 0, 0, 1, 1,
            1, 0, 0, 0, 0, 0, 1
        )
    ),
    StudioLevel(
        id = 4,
        title = "Nấm đáng yêu",
        difficulty = "Khó",
        size = 8,
        palette = listOf(UriiColors.Surface, Color(0xFFB20D16), Color(0xFFFFFFFF), Color(0xFFFFE0B2), Color(0xFF4E342E)),
        target = listOf(
            0, 0, 1, 1, 1, 1, 0, 0,
            0, 1, 2, 1, 1, 2, 1, 0,
            1, 1, 1, 1, 2, 1, 1, 1,
            1, 2, 1, 1, 1, 1, 1, 1,
            0, 1, 1, 1, 1, 1, 1, 0,
            0, 0, 3, 4, 3, 4, 0, 0,
            0, 0, 3, 3, 3, 3, 0, 0,
            0, 0, 0, 3, 3, 0, 0, 0
        )
    )
)

data class GameLevelEntry(
    val id: Int,
    val title: String,
    val difficulty: String,
    val sampleMap: SampleMapDto? = null,
    val builtIn: StudioLevel? = null,
)

data class PixelGameUiState(
    val progress: List<StudioProgressEntity> = emptyList(),
    val entries: List<GameLevelEntry> = STARTER_LEVELS.map { GameLevelEntry(it.id, it.title, it.difficulty, builtIn = it) },
    val activeLevel: StudioLevel = STARTER_LEVELS.first(),
    val loadingLevel: Boolean = false,
)

@HiltViewModel
class PixelStudioViewModel @Inject constructor(
    private val db: PixelStudioDatabase,
    private val repo: UriiRepository
) : ViewModel() {
    private val generatedCache = HashMap<Int, StudioLevel>()
    private val _uiState = MutableStateFlow(PixelGameUiState())
    val uiState: StateFlow<PixelGameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            db.dao().observeAll().collect { list ->
                _uiState.update { it.copy(progress = list) }
            }
        }
        viewModelScope.launch {
            val mapsRes = repo.getSampleMaps()
            if (mapsRes is ApiResult.Success) {
                val validMaps = mapsRes.data.filter { !it.mainImage.isNullOrBlank() }
                val mapEntries = validMaps.take(18).map { map ->
                    val diff = normalizeDifficulty(map.difficulty)
                    val stableId = 1000 + abs(map.mapId.hashCode() % 100000)
                    GameLevelEntry(
                        id = stableId,
                        title = map.mapName.ifBlank { "Map ${map.mapId}" },
                        difficulty = diff,
                        sampleMap = map
                    )
                }
                val combined = STARTER_LEVELS.map { GameLevelEntry(it.id, it.title, it.difficulty, builtIn = it) } + mapEntries
                _uiState.update { it.copy(entries = combined) }
            }
        }
    }

    fun selectEntry(entry: GameLevelEntry) {
        entry.builtIn?.let { lv ->
            _uiState.update { it.copy(activeLevel = lv, loadingLevel = false) }
            return
        }
        generatedCache[entry.id]?.let { cached ->
            _uiState.update { it.copy(activeLevel = cached, loadingLevel = false) }
            return
        }
        val sample = entry.sampleMap ?: return
        _uiState.update { it.copy(loadingLevel = true) }
        viewModelScope.launch {
            val built = buildLevelFromSampleMap(entry.id, entry.title, entry.difficulty, sample)
            if (built != null) {
                generatedCache[entry.id] = built
                _uiState.update { it.copy(activeLevel = built, loadingLevel = false) }
            } else {
                _uiState.update { it.copy(loadingLevel = false) }
            }
        }
    }

    fun saveCompletion(level: StudioLevel, accuracy: Int) {
        viewModelScope.launch {
            db.dao().save(
                StudioProgressEntity(
                    levelId = level.id,
                    title = level.title,
                    completed = accuracy >= 80,
                    accuracyPercent = accuracy,
                    completedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun normalizeDifficulty(raw: String?): String {
        val lower = raw?.lowercase().orEmpty()
        return when {
            lower.contains("khó") || lower.contains("hard") -> "Khó"
            lower.contains("trung") || lower.contains("medium") -> "Trung bình"
            else -> "Dễ"
        }
    }

    private suspend fun buildLevelFromSampleMap(
        levelId: Int,
        title: String,
        difficulty: String,
        map: SampleMapDto
    ): StudioLevel? = withContext(Dispatchers.IO) {
        val url = ImageUrlResolver.resolve(map.mainImage) ?: return@withContext null
        val bitmap: Bitmap = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                doInput = true
            }
            conn.connect()
            try {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext null

        val gridSize = when (difficulty) {
            "Khó" -> 9
            "Trung bình" -> 7
            else -> 6
        }
        val maxColors = when (difficulty) {
            "Khó" -> 6
            "Trung bình" -> 5
            else -> 4
        }

        val scaled = bitmap.scale(gridSize, gridSize, filter = true)
        val rawBeads = ArrayList<com.urii.app.feature.maps.BeadColor>(gridSize * gridSize)
        val freq = LinkedHashMap<com.urii.app.feature.maps.BeadColor, Int>()
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val px = scaled[x, y]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                var best = BeadPaletteData.ALL.first()
                var bestDist = Int.MAX_VALUE
                for (c in BeadPaletteData.ALL) {
                    val dr = r - c.r; val dg = g - c.g; val db = b - c.b
                    val d = dr * dr * 2 + dg * dg * 4 + db * db * 3
                    if (d < bestDist) { bestDist = d; best = c }
                }
                rawBeads.add(best)
                freq[best] = (freq[best] ?: 0) + 1
            }
        }
        if (scaled != bitmap) scaled.recycle()
        bitmap.recycle()

        val topBeads = freq.entries.sortedByDescending { it.value }.take(maxColors).map { it.key }
        if (topBeads.isEmpty()) return@withContext null
        val palette = topBeads.map { Color(it.argb) }
        val target = rawBeads.map { rb ->
            var bestIdx = 0
            var bestDist = Int.MAX_VALUE
            topBeads.forEachIndexed { idx, tb ->
                val dr = rb.r - tb.r; val dg = rb.g - tb.g; val db = rb.b - tb.b
                val d = dr * dr * 2 + dg * dg * 4 + db * db * 3
                if (d < bestDist) { bestDist = d; bestIdx = idx }
            }
            bestIdx
        }

        StudioLevel(
            id = levelId,
            title = title,
            difficulty = difficulty,
            size = gridSize,
            palette = palette,
            target = target,
            previewImageUrl = url
        )
    }
}

@Composable
fun PixelStudioScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onAwardCoins: (Int) -> Int = { 0 },
    viewModel: PixelStudioViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progress = uiState.progress
    val level = uiState.activeLevel
    var selectedDifficulty by remember { mutableStateOf("Dễ") }
    val filteredEntries = remember(uiState.entries, selectedDifficulty) {
        uiState.entries.filter { it.difficulty == selectedDifficulty }.ifEmpty { uiState.entries }
    }

    val board = remember(level.id) { mutableStateListOf(*Array(level.size * level.size) { 0 }) }
    var selectedColorIdx by remember(level.id) { mutableIntStateOf(if (level.palette.size > 1) 1 else 0) }
    var lastAccuracy by remember(level.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(level.id) { lastAccuracy = null }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Pixel Game", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Friendly playful header without exposing any internal/backend details
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(R.drawable.sticker_puppy),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(44.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        "Xếp hạt theo mẫu!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = UriiColors.PrimaryDark
                    )
                    val badgesEarned = progress.count { it.completed }
                    Text(
                        "Đã chinh phục $badgesEarned / ${uiState.entries.size} màn chơi",
                        style = MaterialTheme.typography.bodySmall,
                        color = UriiColors.OnSurfaceVariant
                    )
                }
            }

            // Difficulty filter tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GAME_DIFFICULTIES.forEach { diff ->
                    val selected = selectedDifficulty == diff
                    val count = uiState.entries.count { it.difficulty == diff }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) UriiColors.Primary else UriiColors.SurfaceCard,
                        border = if (selected) null else BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                selectedDifficulty = diff
                                uiState.entries.firstOrNull { it.difficulty == diff }?.let {
                                    viewModel.selectEntry(it)
                                }
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = if (count > 0) "$diff ($count)" else diff,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) UriiColors.OnPrimary else UriiColors.OnSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Horizontal level selector powered by starters + real sample maps
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredEntries, key = { it.id }) { entry ->
                    val done = progress.any { (it.levelId == entry.id) && it.completed }
                    val isActive = entry.id == level.id
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isActive) UriiColors.Cream else UriiColors.SurfaceCard,
                        border = BorderStroke(
                            if (isActive) 1.5.dp else 0.8.dp,
                            if (isActive) UriiColors.Primary else UriiColors.SoftCardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { viewModel.selectEntry(entry) }
                    ) {
                        Text(
                            text = "${entry.title}${if (done) " ✓" else ""}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isActive) UriiColors.PrimaryDark else UriiColors.OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            if (uiState.loadingLevel) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(color = UriiColors.Primary)
                        Text("Đang chuẩn bị bàn chơi từ map mẫu...", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                    }
                }
            } else {
                // Palette selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Màu hạt:", style = MaterialTheme.typography.labelLarge, color = UriiColors.PrimaryDark)
                    level.palette.forEachIndexed { idx, color ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(color, CircleShape)
                                .border(
                                    width = if (selectedColorIdx == idx) 3.dp else 1.dp,
                                    color = if (selectedColorIdx == idx) UriiColors.Primary else UriiColors.Outline,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorIdx = idx }
                        )
                    }
                }

                // Target preview (grid + original sample map photo when available)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mẫu pixel", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                        Column(
                            Modifier
                                .size(76.dp)
                                .background(UriiColors.SurfaceCard)
                                .border(1.dp, UriiColors.SoftCardBorder)
                        ) {
                            for (y in 0 until level.size) {
                                Row(Modifier.weight(1f)) {
                                    for (x in 0 until level.size) {
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .background(level.palette[level.target[y * level.size + x]])
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (!level.previewImageUrl.isNullOrBlank()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Ảnh gốc", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                            AsyncImage(
                                model = level.previewImageUrl,
                                contentDescription = level.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, UriiColors.SoftCardBorder, RoundedCornerShape(10.dp))
                            )
                        }
                    }
                    Text(
                        "${level.title}\nLưới ${level.size}×${level.size}\nChạm từng ô để xếp hạt!",
                        style = MaterialTheme.typography.bodySmall,
                        color = UriiColors.OnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Interactive bead board
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(UriiColors.SurfaceCard, MaterialTheme.shapes.medium)
                        .border(1.dp, UriiColors.SoftCardBorder, MaterialTheme.shapes.medium)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (y in 0 until level.size) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (x in 0 until level.size) {
                                val idx = y * level.size + x
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(level.palette[board[idx]], CircleShape)
                                        .border(0.8.dp, UriiColors.OutlineVariant, CircleShape)
                                        .clickable { board[idx] = selectedColorIdx }
                                )
                            }
                        }
                    }
                }

                lastAccuracy?.let { acc ->
                    UriiStatusBadge(
                        if (acc >= 80) "Hoàn thành! Độ chính xác $acc%" else "Độ chính xác $acc% — Thử lại nhé!",
                        if (acc >= 80) UriiColors.SuccessContainer else UriiColors.WarningContainer,
                        if (acc >= 80) UriiColors.OnSuccessContainer else UriiColors.OnWarningContainer
                    )
                }

                UriiPrimaryButton(
                    "Kiểm tra kết quả",
                    onClick = {
                        val wasAlreadyDone = progress.any { (it.levelId == level.id) && it.completed }
                        val matched = board.indices.count { board[it] == level.target[it] }
                        val acc = (matched * 100) / level.target.size
                        lastAccuracy = acc
                        viewModel.saveCompletion(level, acc)
                        if (acc >= 80 && !wasAlreadyDone) {
                            val reward = when (level.difficulty) {
                                "Khó" -> 280
                                "Trung bình" -> 180
                                else -> 100
                            }
                            val got = onAwardCoins(reward)
                            onShowMessage(
                                if (got > 0) "Xuất sắc ($acc%)! Nhận +$got Xu Urii!" else "Xuất sắc! Bạn đạt $acc%"
                            )
                        } else {
                            onShowMessage(if (acc >= 80) "Xuất sắc! Bạn đạt $acc%" else "Bạn đạt $acc% — cố gắng thêm chút nhé!")
                        }
                    }
                )
                UriiSecondaryButton(
                    "Xếp lại từ đầu",
                    onClick = {
                        for (i in board.indices) board[i] = 0
                        lastAccuracy = null
                    }
                )
            }
        }
    }
}
