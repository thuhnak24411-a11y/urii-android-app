package com.urii.app.feature.pixelstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Phase 5: Offline Pixel Studio bead-placing game persisted locally with Room DB.
 * No fake Backend or community APIs.
 */
@Entity(tableName = "pixel_studio_progress")
data class StudioProgressEntity(
    @PrimaryKey val levelId: Int,
    val title: String,
    val completed: Boolean,
    val accuracyPercent: Int,
    val completedAt: Long
)

@Dao
interface StudioProgressDao {
    @Query("SELECT * FROM pixel_studio_progress ORDER BY levelId ASC")
    fun observeAll(): Flow<List<StudioProgressEntity>>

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
    val size: Int,
    val palette: List<Color>,
    val target: List<Int>
)

private val STUDIO_LEVELS = listOf(
    StudioLevel(
        id = 1,
        title = "Trái tim Urii",
        size = 5,
        palette = listOf(Color(0xFFFFFAF8), Color(0xFFD32F2F)),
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
        size = 5,
        palette = listOf(Color(0xFFFFFAF8), Color(0xFFFFB300), Color(0xFF222222)),
        target = listOf(
            1, 0, 0, 0, 1,
            1, 1, 1, 1, 1,
            1, 2, 1, 2, 1,
            1, 1, 2, 1, 1,
            0, 1, 1, 1, 0
        )
    )
)

@HiltViewModel
class PixelStudioViewModel @Inject constructor(
    private val db: PixelStudioDatabase
) : ViewModel() {
    private val _progress = MutableStateFlow<List<StudioProgressEntity>>(emptyList())
    val progress: StateFlow<List<StudioProgressEntity>> = _progress.asStateFlow()

    init {
        viewModelScope.launch {
            db.dao().observeAll().collect { _progress.value = it }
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
}

@Composable
fun PixelStudioScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: PixelStudioViewModel = hiltViewModel()
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    var levelIdx by remember { mutableIntStateOf(0) }
    val level = STUDIO_LEVELS[levelIdx]
    val board = remember(level.id) { mutableStateListOf(*Array(level.size * level.size) { 0 }) }
    var selectedColorIdx by remember(level.id) { mutableIntStateOf(1) }
    var lastAccuracy by remember(level.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(level.id) { lastAccuracy = null }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Urii Pixel Studio (Offline)", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UriiStatusBadge("Chế độ Offline • Lưu tiến trình bằng Room DB", UriiColors.Cream, UriiColors.OnCream)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STUDIO_LEVELS.forEachIndexed { idx, lv ->
                    val done = progress.any { it.levelId == lv.id && it.completed }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (levelIdx == idx) UriiColors.Primary else UriiColors.SurfaceCard,
                        border = if (levelIdx == idx) null else BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.clickable { levelIdx = idx }
                    ) {
                        Text(
                            "${lv.title}${if (done) " ✓" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (levelIdx == idx) UriiColors.OnPrimary else UriiColors.OnSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Color selector
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Màu hạt:", style = MaterialTheme.typography.labelLarge)
                level.palette.forEachIndexed { idx, color ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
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

            // Mini target preview + interactive board
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Mẫu gợi ý", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                    Column(Modifier.size(72.dp).border(1.dp, UriiColors.OutlineVariant)) {
                        for (y in 0 until level.size) {
                            Row(Modifier.weight(1f)) {
                                for (x in 0 until level.size) {
                                    Box(Modifier.weight(1f).aspectRatio(1f).background(level.palette[level.target[y * level.size + x]]))
                                }
                            }
                        }
                    }
                }
                Text("Chạm vào ô để xếp hạt theo mẫu!", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(UriiColors.SurfaceCard, MaterialTheme.shapes.medium)
                    .border(1.dp, UriiColors.OutlineVariant, MaterialTheme.shapes.medium)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (y in 0 until level.size) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (x in 0 until level.size) {
                            val idx = y * level.size + x
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(level.palette[board[idx]], CircleShape)
                                    .border(1.dp, UriiColors.OutlineVariant, CircleShape)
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

            UriiPrimaryButton("Kiểm tra & lưu kết quả", onClick = {
                val matched = board.indices.count { board[it] == level.target[it] }
                val acc = (matched * 100) / level.target.size
                lastAccuracy = acc
                viewModel.saveCompletion(level, acc)
                onShowMessage("Độ chính xác: $acc% (đã lưu cục bộ)")
            })
            UriiSecondaryButton("Xếp lại từ đầu", onClick = {
                for (i in board.indices) board[i] = 0
                lastAccuracy = null
            })
            val badgesEarned = progress.count { it.completed }
            Text("Huy hiệu đạt được: $badgesEarned / ${STUDIO_LEVELS.size}", style = MaterialTheme.typography.titleMedium, color = UriiColors.Primary)
        }
    }
}
