package com.urii.app.feature.maps

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.core.common.ApiResult
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiMonoStyle
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.SampleMapDto
import com.urii.app.data.SavedMapDto
import com.urii.app.data.UriiRepository
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

// ==================== SAMPLE MAPS & SAVED MAPS ====================
data class MapsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val maps: List<SampleMapDto> = emptyList(),
    val savedMaps: List<SavedMapDto> = emptyList(),
    val query: String = "",
    val difficulty: String = "Tất cả",
    val savedOnly: Boolean = false,
    val toast: String? = null
)

@HiltViewModel
class MapsViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(MapsUiState())
    val state: StateFlow<MapsUiState> = _state.asStateFlow()

    fun load(savedOnly: Boolean = false, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val cached = repo.peekCachedMaps()
            if (cached != null && !forceRefresh) {
                _state.update { it.copy(loading = false, error = null, maps = cached, savedOnly = savedOnly) }
            } else {
                _state.update { it.copy(loading = true, error = null, savedOnly = savedOnly) }
            }
            val mJob = async { repo.getSampleMaps(forceRefresh = forceRefresh) }
            val sJob = async { if (authRepository.isLoggedIn()) repo.getMySavedMaps() else ApiResult.Success(emptyList()) }
            val mRes = mJob.await()
            if (mRes is ApiResult.Error) {
                if (cached == null || forceRefresh) {
                    _state.update { it.copy(loading = false, error = mRes.message) }
                } else {
                    _state.update { it.copy(loading = false, toast = mRes.message) }
                }
                return@launch
            }
            _state.update {
                it.copy(
                    loading = false,
                    maps = (mRes as ApiResult.Success).data,
                    savedMaps = (sJob.await() as? ApiResult.Success)?.data.orEmpty()
                )
            }
        }
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun setDifficulty(d: String) = _state.update { it.copy(difficulty = d) }

    fun toggleSave(mapId: String, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        val isSaved = _state.value.savedMaps.any { it.mapId == mapId }
        viewModelScope.launch {
            val res = if (isSaved) repo.removeSavedMap(mapId) else repo.saveMap(mapId)
            when (res) {
                is ApiResult.Success -> {
                    val refreshed = (repo.getMySavedMaps() as? ApiResult.Success)?.data.orEmpty()
                    _state.update { it.copy(savedMaps = refreshed, toast = if (isSaved) "Đã bỏ lưu map" else "Đã lưu map mẫu!") }
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun renameMap(mapId: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            when (val res = repo.renameSavedMap(mapId, newTitle)) {
                is ApiResult.Success -> {
                    val refreshed = (repo.getMySavedMaps() as? ApiResult.Success)?.data.orEmpty()
                    _state.update { it.copy(savedMaps = refreshed, toast = "Đã đổi tên map!") }
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun SampleMapsScreen(
    savedOnly: Boolean = false,
    onBack: (() -> Unit)? = null,
    onNeedAuth: () -> Unit,
    onOpenMapDetail: (String) -> Unit,
    onOpenCreateMap: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: MapsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var renamingMap by remember { mutableStateOf<SavedMapDto?>(null) }
    var renameInput by remember { mutableStateOf("") }
    LaunchedEffect(savedOnly) { viewModel.load(savedOnly) }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    val savedIds = remember(state.savedMaps) { state.savedMaps.map { it.mapId }.toSet() }
    val filtered = remember(state.maps, savedIds, state.query, state.difficulty, state.savedOnly) {
        state.maps.filter { m ->
            (!state.savedOnly || savedIds.contains(m.mapId)) &&
                (state.difficulty == "Tất cả" || m.difficulty.equals(state.difficulty, true)) &&
                (state.query.isBlank() || m.mapName.lowercase().contains(state.query.trim().lowercase()))
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = if (savedOnly) "Map đã lưu" else "Thư viện map mẫu",
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenCreateMap) {
                    Icon(Icons.Filled.AutoFixHigh, "Tạo map từ ảnh", tint = UriiColors.Primary)
                }
            }
        )
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            placeholder = {
                Text(
                    "Tìm map mẫu...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    null,
                    tint = UriiColors.OnSurfaceVariant
                )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = UriiColors.OnSurface),
            shape = RoundedCornerShape(999.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = UriiColors.SurfaceCard,
                unfocusedContainerColor = UriiColors.SurfaceCard,
                focusedBorderColor = UriiColors.Primary,
                unfocusedBorderColor = UriiColors.OutlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UriiSpacing.PageMargin, vertical = 8.dp)
        )
        if (!savedOnly) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("Tất cả", "Dễ", "Trung bình", "Khó")) { d ->
                    val isSelected = state.difficulty == d
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) UriiColors.Primary else UriiColors.SurfaceCard,
                        border = if (isSelected) null else BorderStroke(1.dp, UriiColors.Outline),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clickable { viewModel.setDifficulty(d) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                d,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) UriiColors.OnPrimary else UriiColors.OnSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        when {
            state.loading -> UriiLoadingView(message = "Đang tải thư viện map mẫu...")
            state.error != null -> UriiErrorView(state.error!!, onRetry = { viewModel.load(savedOnly, forceRefresh = true) })
            filtered.isEmpty() -> UriiEmptyView(if (savedOnly) "Bạn chưa lưu map nào." else "Không tìm thấy map phù hợp.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { m ->
                            val isSaved = savedIds.contains(m.mapId)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = UriiColors.SurfaceCard,
                                shadowElevation = 1.dp,
                                border = BorderStroke(1.dp, UriiColors.OutlineVariant.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenMapDetail(m.mapId) }
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFFFF1EE))
                                    ) {
                                        AsyncImage(
                                            model = ImageUrlResolver.resolve(m.mainImage),
                                            contentDescription = m.mapName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = UriiColors.SurfaceCard.copy(alpha = 0.94f),
                                            shadowElevation = 1.dp,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.toggleSave(m.mapId, onNeedAuth) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                    "Lưu map",
                                                    tint = if (isSaved) UriiColors.Primary else UriiColors.OnSurface,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        val savedTitle = state.savedMaps.firstOrNull { it.mapId == m.mapId }?.title
                                        Text(savedTitle?.takeIf { it.isNotBlank() } ?: m.mapName, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(listOfNotNull(m.difficulty, m.gridSize).joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                        if (savedOnly) {
                                            val sm = state.savedMaps.firstOrNull { it.mapId == m.mapId }
                                            if (sm != null) {
                                                Text("Đổi tên", style = MaterialTheme.typography.labelSmall, color = UriiColors.Primary, modifier = Modifier.clickable { renamingMap = sm; renameInput = sm.title })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
    renamingMap?.let { sm ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renamingMap = null },
            title = { Text("Đổi tên map đã lưu") },
            text = { OutlinedTextField(value = renameInput, onValueChange = { renameInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { viewModel.renameMap(sm.mapId, renameInput); renamingMap = null }) {
                    Text("Lưu", color = UriiColors.Primary)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renamingMap = null }) { Text("Hủy") }
            }
        )
    }
}

@Composable
fun MapDetailScreen(
    mapId: String,
    onBack: () -> Unit,
    onNeedAuth: () -> Unit,
    onOpenCustomOrder: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: MapsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(mapId) { viewModel.load() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    val map = state.maps.firstOrNull { it.mapId == mapId || it.slug == mapId }
    val isSaved = map != null && state.savedMaps.any { it.mapId == map.mapId }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = "Chi tiết map mẫu",
            onBack = onBack,
            actions = {
                if (map != null) {
                    IconButton(onClick = { viewModel.toggleSave(map.mapId, onNeedAuth) }) {
                        Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "Lưu", tint = UriiColors.Primary)
                    }
                }
            }
        )
        when {
            state.loading -> UriiLoadingView()
            map == null -> UriiErrorView("Không tìm thấy map mẫu.", onRetry = { viewModel.load() })
            else -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = ImageUrlResolver.resolve(map.mainImage),
                    contentDescription = map.mapName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(UriiColors.SurfaceContainer, MaterialTheme.shapes.medium)
                )
                Text(map.mapName, style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    map.difficulty?.let { UriiStatusBadge(it, UriiColors.Cream, UriiColors.OnCream) }
                    map.gridSize?.let { UriiStatusBadge(it) }
                    map.beadType?.let { UriiStatusBadge(it, UriiColors.SuccessContainer, UriiColors.OnSuccessContainer) }
                }
                Text("Tổng số hạt: ${map.totalBeads} • Tác giả: ${map.author ?: "Urii"}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                if (!map.description.isNullOrBlank()) {
                    Text(map.description, style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurfaceVariant)
                }
                UriiPrimaryButton(if (isSaved) "Đã lưu trong bộ sưu tập" else "Lưu map mẫu", onClick = { viewModel.toggleSave(map.mapId, onNeedAuth) })
                UriiSecondaryButton("Đặt làm sản phẩm từ map này", onClick = onOpenCustomOrder)
            }
        }
    }
}

// ==================== CREATE MAP FROM IMAGE (79 PERLER COLORS + PDF) ====================
data class BeadMapResult(
    val gridSize: Int,
    val cells: List<BeadColor>,
    val counts: List<Pair<BeadColor, Int>>
) {
    val difficulty: String
        get() = when {
            counts.size <= 6 && gridSize <= 24 -> "Dễ"
            counts.size <= 14 && gridSize <= 36 -> "Trung bình"
            else -> "Khó"
        }
}

private suspend fun generateBeadMap(context: Context, uri: Uri, gridSize: Int): BeadMapResult? = withContext(Dispatchers.Default) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    } ?: return@withContext null

    var sampleSize = 1
    val targetEdge = (gridSize * 8).coerceAtLeast(256)
    while (bounds.outWidth / sampleSize > targetEdge * 2 || bounds.outHeight / sampleSize > targetEdge * 2) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val raw = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return@withContext null

    val scaled = raw.scale(gridSize, gridSize, true)
    val cells = ArrayList<BeadColor>(gridSize * gridSize)
    val countMap = LinkedHashMap<BeadColor, Int>()
    for (y in 0 until gridSize) {
        for (x in 0 until gridSize) {
            val px = scaled[x, y]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            var best = BeadPaletteData.ALL.first()
            var bestDist = Int.MAX_VALUE
            for (c in BeadPaletteData.ALL) {
                val dr = r - c.r
                val dg = g - c.g
                val db = b - c.b
                val dist = dr * dr * 2 + dg * dg * 4 + db * db * 3
                if (dist < bestDist) {
                    bestDist = dist
                    best = c
                }
            }
            cells.add(best)
            countMap[best] = (countMap[best] ?: 0) + 1
        }
    }
    if (scaled != raw) scaled.recycle()
    raw.recycle()
    BeadMapResult(gridSize, cells, countMap.entries.sortedByDescending { it.value }.map { it.key to it.value })
}

private suspend fun exportMapPdf(context: Context, map: BeadMapResult): String = withContext(Dispatchers.IO) {
    val doc = PdfDocument()
    try {
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: AndroidCanvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = 18f
        paint.isFakeBoldText = true
        canvas.drawText("Urii — Bản đồ hạt nhựa ủi (${map.gridSize}x${map.gridSize})", 32f, 44f, paint)
        paint.textSize = 12f
        paint.isFakeBoldText = false
        canvas.drawText("Độ khó: ${map.difficulty} • ${map.counts.size} màu • ${map.gridSize * map.gridSize} hạt", 32f, 64f, paint)

        val gridPx = 420f
        val cell = gridPx / map.gridSize
        val startX = 32f
        val startY = 82f
        val stroke = Paint().apply { style = Paint.Style.STROKE; color = 0xFFCCCCCC.toInt(); strokeWidth = 0.5f }
        for (y in 0 until map.gridSize) {
            for (x in 0 until map.gridSize) {
                paint.color = map.cells[y * map.gridSize + x].argb
                val l = startX + x * cell
                val t = startY + y * cell
                canvas.drawRect(l, t, l + cell, t + cell, paint)
                canvas.drawRect(l, t, l + cell, t + cell, stroke)
            }
        }

        var ly = startY + gridPx + 24f
        var lx = 32f
        paint.textSize = 10f
        map.counts.take(24).forEachIndexed { idx, (c, cnt) ->
            if (idx > 0 && idx % 3 == 0) { ly += 18f; lx = 32f }
            paint.color = c.argb
            canvas.drawRect(lx, ly - 9f, lx + 12f, ly + 3f, paint)
            paint.color = 0xFF222222.toInt()
            canvas.drawText("${c.code}: $cnt", lx + 16f, ly, paint)
            lx += 180f
        }
        doc.finishPage(page)

        val fileName = "urii_map_${map.gridSize}x${map.gridSize}_${System.currentTimeMillis()}.pdf"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext "Không tạo được file PDF."
            val wrote = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) } != null
            }.getOrDefault(false)
            if (!wrote) {
                context.contentResolver.delete(uri, null, null)
                "Không ghi được file PDF."
            } else {
                "Đã lưu PDF vào thư mục Downloads/$fileName"
            }
        } else {
            val f = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
            FileOutputStream(f).use { doc.writeTo(it) }
            "Đã lưu PDF: ${f.name}"
        }
    } finally {
        doc.close()
    }
}

@Composable
fun CreateMapScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var gridSize by remember { mutableFloatStateOf(24f) }
    var generating by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<BeadMapResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            scope.launch {
                generating = true
                result = generateBeadMap(context, uri, gridSize.toInt())
                generating = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Tạo map từ ảnh", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Chọn ảnh bất kỳ để chuyển thành bản đồ hạt nhựa ủi theo bảng ${BeadPaletteData.ALL.size} mã màu chuẩn Urii/Perler.",
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )

            UriiPrimaryButton(
                text = if (selectedUri == null) "Chọn ảnh từ thư viện" else "Chọn ảnh khác",
                loading = generating,
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )

            Column {
                Text("Kích thước lưới: ${gridSize.toInt()} x ${gridSize.toInt()} ô", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = gridSize,
                    onValueChange = { gridSize = it },
                    valueRange = 16f..40f,
                    steps = 5,
                    colors = SliderDefaults.colors(thumbColor = UriiColors.Primary, activeTrackColor = UriiColors.Primary),
                    onValueChangeFinished = {
                        selectedUri?.let { u ->
                            scope.launch {
                                generating = true
                                result = generateBeadMap(context, u, gridSize.toInt())
                                generating = false
                            }
                        }
                    }
                )
            }

            result?.let { map ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UriiStatusBadge("Độ khó: ${map.difficulty}", UriiColors.Cream, UriiColors.OnCream)
                    UriiStatusBadge("${map.counts.size} màu")
                    UriiStatusBadge("${map.gridSize * map.gridSize} hạt", UriiColors.SuccessContainer, UriiColors.OnSuccessContainer)
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = UriiColors.SurfaceCard,
                    border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val cellW = size.width / map.gridSize
                        val cellH = size.height / map.gridSize
                        for (y in 0 until map.gridSize) {
                            for (x in 0 until map.gridSize) {
                                val bead = map.cells[y * map.gridSize + x]
                                drawRect(
                                    color = Color(bead.argb),
                                    topLeft = Offset(x * cellW, y * cellH),
                                    size = Size(cellW, cellH)
                                )
                            }
                        }
                    }
                }

                UriiSecondaryButton(
                    text = "Xuất bản đồ hướng dẫn PDF",
                    onClick = {
                        scope.launch {
                            val msg = runCatching { exportMapPdf(context, map) }.getOrElse { it.message ?: "Lỗi xuất PDF" }
                            onShowMessage(msg)
                        }
                    }
                )

                Text("Bảng kê màu hạt (${map.counts.size} màu)", style = MaterialTheme.typography.titleMedium)
                map.counts.forEach { (color, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.size(22.dp).background(Color(color.argb), RoundedCornerShape(6.dp)))
                        Text("${color.code} — ${color.name}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (color.inStock) UriiStatusBadge("Có sẵn", UriiColors.SuccessContainer, UriiColors.OnSuccessContainer)
                        Text("$count hạt", style = UriiMonoStyle)
                    }
                }
            }
        }
    }
}
