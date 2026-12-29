package com.urii.app.feature.maps

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.UriiImageDecoder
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
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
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

    fun loadSuggestedProducts(onLoaded: (List<com.urii.app.data.ProductDto>) -> Unit) {
        viewModelScope.launch {
            val res = repo.getProducts()
            if (res is ApiResult.Success) {
                val prioritized = res.data.sortedByDescending { p ->
                    val n = p.name.lowercase()
                    n.contains("hạt") || n.contains("kit") || n.contains("bảng") || n.contains("pegboard")
                }
                onLoaded(prioritized.take(8))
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
    var confirmUnsaveMap by remember { mutableStateOf<SampleMapDto?>(null) }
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
                                            .background(UriiColors.HeroCream)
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
                                                .clickable {
                                                    if (isSaved) confirmUnsaveMap = m
                                                    else viewModel.toggleSave(m.mapId, onNeedAuth)
                                                }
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
    confirmUnsaveMap?.let { target ->
        com.urii.app.core.designsystem.UriiConfirmWarningDialog(
            title = "Bỏ lưu map này?",
            message = "Map \"${target.mapName}\" sẽ bị xóa khỏi danh sách Map đã lưu của bạn. Bạn vẫn có thể tìm và lưu lại trong Thư viện map mẫu.",
            confirmLabel = "Bỏ lưu",
            onConfirm = {
                confirmUnsaveMap = null
                viewModel.toggleSave(target.mapId, onNeedAuth)
            },
            onDismiss = { confirmUnsaveMap = null }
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

    val estTime = remember(map) {
        when {
            map == null -> "15–20 phút"
            map.difficulty.equals("Khó", true) || map.totalBeads >= 600 -> "45–60 phút"
            map.difficulty.equals("Trung bình", true) || map.totalBeads >= 300 -> "25–40 phút"
            else -> "15–25 phút"
        }
    }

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
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = UriiColors.SurfaceCard,
                    border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    AsyncImage(
                        model = ImageUrlResolver.resolve(map.mainImage),
                        contentDescription = map.mapName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().background(UriiColors.HeroCream)
                    )
                }

                Text(map.mapName, style = MaterialTheme.typography.headlineMedium, color = UriiColors.PrimaryDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    map.difficulty?.let { UriiStatusBadge(it, UriiColors.Cream, UriiColors.OnCream) }
                    map.gridSize?.let { UriiStatusBadge(it) }
                    map.beadType?.let { UriiStatusBadge(it, UriiColors.SuccessContainer, UriiColors.OnSuccessContainer) }
                }
                Text(
                    "Tổng số hạt: ${map.totalBeads} • Tác giả: ${map.author ?: "Urii"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurfaceVariant
                )
                if (!map.description.isNullOrBlank()) {
                    Text(map.description, style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurfaceVariant)
                }

                // Requirements card (mirrors web sample-maps-detail)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UriiColors.HeroCream,
                    border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Yêu cầu chuẩn bị", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                        MapReqRow("Bàn ủi hạt (Pegboard):", map.gridSize ?: "32 x 32 ô")
                        MapReqRow("Ước lượng thời gian:", estTime)
                        MapReqRow("Tổng số lượng hạt:", if (map.totalBeads > 0) "${map.totalBeads} hạt" else "Khoảng 200–300 hạt")
                        MapReqRow("Loại hạt gợi ý:", map.beadType ?: "Perler / Artkal 2.6mm–5mm")
                        MapReqRow("Dụng cụ kèm theo:", "Giấy nến chịu nhiệt, nhíp gắp, bàn ủi")
                    }
                }

                UriiPrimaryButton(
                    if (isSaved) "Đã lưu trong bộ sưu tập" else "Lưu map mẫu",
                    onClick = { viewModel.toggleSave(map.mapId, onNeedAuth) }
                )
                UriiSecondaryButton("Đặt làm sản phẩm từ map này", onClick = onOpenCustomOrder)

                // Step-by-step guide card (mirrors web sample-maps-detail)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UriiColors.SurfaceCard,
                    border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Các bước thực hiện chi tiết", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                        MapStepItem(
                            number = 1,
                            title = "Chuẩn bị bảng pegboard và nguyên liệu",
                            body = "Chuẩn bị bảng pegboard kích thước ${map.gridSize ?: "32 x 32 ô"}, giấy nến chịu nhiệt chuyên dụng và khoảng ${if (map.totalBeads > 0) map.totalBeads else "200–300"} hạt nhựa tương ứng.",
                            tip = "Nên dùng nhíp gắp chuyên dụng để xếp các chi tiết nhỏ chuẩn xác hơn."
                        )
                        MapStepItem(
                            number = 2,
                            title = "Xếp hạt nhựa theo sơ đồ mẫu",
                            body = "Đặt các hạt theo đúng vị trí trên sơ đồ mẫu, ưu tiên xếp từ đường viền ngoài vào trong để cố định hình dạng chắc chắn.",
                            tip = "Kiểm tra lại từng hàng trước khi ủi để tránh lệch ô."
                        )
                        MapStepItem(
                            number = 3,
                            title = "Ủi và hoàn thiện tác phẩm",
                            body = "Phủ giấy nến lên mặt hạt, chỉnh bàn ủi nhiệt độ vừa (mức Cotton/Wool không hơi nước) và ủi tròn đều tay 10–20 giây mỗi mặt.",
                            tip = "Đặt vật phẳng nặng lên trên khi vừa ủi xong để tác phẩm phẳng đẹp, không cong vênh."
                        )
                    }
                }

                // Benefits card (mirrors web sample-maps-detail)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UriiColors.Cream.copy(alpha = 0.65f),
                    border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Lợi ích khi dùng Map Urii", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                        Text("• Tỷ lệ hạt 1:1 chuẩn xác với kích thước thực tế.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                        Text("• Mã màu đồng nhất với hệ hạt Perler / Artkal phổ biến.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                        Text("• Hướng dẫn PDF sắc nét, dễ in A4 hoặc xem trực tiếp khi làm.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                        Text("• Có thể chia sẻ thành phẩm cùng cộng đồng Urii Handmade.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun MapReqRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)
    }
}

@Composable
private fun MapStepItem(number: Int, title: String, body: String, tip: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(UriiColors.Primary),
            contentAlignment = Alignment.Center
        ) {
            Text(number.toString(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnPrimary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
            Text(body, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
            Text("Mẹo: $tip", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = UriiColors.Primary)
        }
    }
}

private fun cleanPdfFileName(title: String): String {
    val norm = Normalizer.normalize(title.ifBlank { "Huong-Dan-Map" }, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace('đ', 'd')
        .replace('Đ', 'D')
        .replace(Regex("[^a-zA-Z0-9]+"), "-")
        .trim('-')
    return norm.ifBlank { "Huong-Dan-Map" }
}

private fun drawWrappedText(
    canvas: AndroidCanvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    lineHeight: Float,
    paint: Paint
): Float {
    var y = startY
    val words = text.split(" ")
    var line = ""
    for (w in words) {
        val candidate = if (line.isEmpty()) w else "$line $w"
        if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
            canvas.drawText(line, x, y, paint)
            y += lineHeight
            line = w
        } else {
            line = candidate
        }
    }
    if (line.isNotEmpty()) {
        canvas.drawText(line, x, y, paint)
        y += lineHeight
    }
    return y
}

private suspend fun exportSampleMapGuidePdf(
    context: Context,
    map: SampleMapDto,
    estTime: String
): String = withContext(Dispatchers.IO) {
    val mapBitmap: Bitmap? = runCatching {
        val url = ImageUrlResolver.resolve(map.mainImage) ?: return@runCatching null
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
    }.getOrNull()

    val doc = PdfDocument()
    try {
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c: AndroidCanvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Cream brand header banner
        paint.color = 0xFFFFF0C2.toInt()
        c.drawRect(0f, 0f, 595f, 92f, paint)
        // Thin retro checkerboard accent strip
        val sq = 10f
        var col = 0
        while (col * sq < 595f) {
            paint.color = if (col % 2 == 0) 0xFFB20D16.toInt() else 0xFFFFFAF0.toInt()
            c.drawRect(col * sq, 92f, (col + 1) * sq, 102f, paint)
            col++
        }

        paint.color = 0xFF7D1018.toInt()
        paint.textSize = 22f
        paint.isFakeBoldText = true
        c.drawText("URII SHOPPING — Ủi cả thế giới", 32f, 44f, paint)
        paint.color = 0xFFB20D16.toInt()
        paint.textSize = 12f
        paint.isFakeBoldText = true
        c.drawText("HƯỚNG DẪN LÀM MAP HẠT ỦI CHUẨN", 32f, 68f, paint)

        // Title & meta
        paint.color = 0xFF54252A.toInt()
        paint.textSize = 18f
        paint.isFakeBoldText = true
        val titleY = drawWrappedText(c, "Map mẫu: ${map.mapName}", 32f, 134f, 531f, 22f, paint)
        paint.color = 0xFF7A5357.toInt()
        paint.textSize = 11f
        paint.isFakeBoldText = false
        val meta = "Thời gian: $estTime  |  Cấp độ: ${map.difficulty ?: "Dễ"}  |  Lưới: ${map.gridSize ?: "32 x 32 ô"}  |  Tổng hạt: ${if (map.totalBeads > 0) "${map.totalBeads} hạt" else "200–300 hạt"}"
        val afterMetaY = drawWrappedText(c, meta, 32f, titleY + 4f, 531f, 16f, paint) + 14f

        // Two-column layout matching web PDF: left = Map Image, right = Detailed Steps
        val leftX = 32f
        val leftW = 228f
        val rightX = 282f
        val rightW = 281f

        // Divider dashed-like line
        paint.color = 0xFFEAD2CC.toInt()
        paint.strokeWidth = 1.2f
        c.drawLine(270f, afterMetaY, 270f, 760f, paint)

        paint.color = 0xFFB20D16.toInt()
        paint.textSize = 11f
        paint.isFakeBoldText = true
        c.drawText("SƠ ĐỒ MAP MẪU", leftX, afterMetaY + 12f, paint)

        val boxTop = afterMetaY + 22f
        val boxRect = RectF(leftX, boxTop, leftX + leftW, boxTop + leftW)
        paint.color = 0xFFFFF8E8.toInt()
        c.drawRoundRect(boxRect, 12f, 12f, paint)
        paint.style = Paint.Style.STROKE
        paint.color = 0xFFEEDBD5.toInt()
        c.drawRoundRect(boxRect, 12f, 12f, paint)
        paint.style = Paint.Style.FILL

        if (mapBitmap != null) {
            val scale = minOf((leftW - 16f) / mapBitmap.width, (leftW - 16f) / mapBitmap.height)
            val dw = mapBitmap.width * scale
            val dh = mapBitmap.height * scale
            val dx = leftX + (leftW - dw) / 2f
            val dy = boxTop + (leftW - dh) / 2f
            c.drawBitmap(mapBitmap, null, RectF(dx, dy, dx + dw, dy + dh), null)
            mapBitmap.recycle()
        } else {
            paint.color = 0xFF7A5357.toInt()
            paint.textSize = 11f
            paint.isFakeBoldText = false
            c.drawText("(Mở ứng dụng Urii để xem ảnh gốc)", leftX + 20f, boxTop + leftW / 2f, paint)
        }

        // Requirements box below image
        var ly = boxTop + leftW + 24f
        paint.color = 0xFFB20D16.toInt()
        paint.textSize = 11f
        paint.isFakeBoldText = true
        c.drawText("YÊU CẦU CHUẨN BỊ", leftX, ly, paint)
        ly += 16f
        paint.color = 0xFF54252A.toInt()
        paint.textSize = 10.5f
        paint.isFakeBoldText = false
        listOf(
            "• Pegboard: ${map.gridSize ?: "32 x 32 ô"}",
            "• Loại hạt: ${map.beadType ?: "Perler / Artkal"}",
            "• Số lượng: ${if (map.totalBeads > 0) "${map.totalBeads} hạt" else "Khoảng 200–300 hạt"}",
            "• Giấy nến chịu nhiệt chuyên dụng",
            "• Nhíp gắp hạt & bàn ủi khô"
        ).forEach { req ->
            ly = drawWrappedText(c, req, leftX, ly, leftW, 15f, paint)
        }

        // Right column: 3 detailed steps
        var ry = afterMetaY + 12f
        paint.color = 0xFFB20D16.toInt()
        paint.textSize = 11f
        paint.isFakeBoldText = true
        c.drawText("CÁC BƯỚC THỰC HIỆN CHI TIẾT", rightX, ry, paint)
        ry += 20f

        val steps = listOf(
            Triple(
                "Bước 1: Chuẩn bị bảng pegboard và nguyên liệu",
                "Chuẩn bị bảng pegboard ${map.gridSize ?: "32 x 32 ô"}, giấy nến chịu nhiệt và đủ khoảng ${if (map.totalBeads > 0) map.totalBeads else "200–300"} hạt nhựa theo màu trong hình.",
                "Mẹo: Dùng nhíp gắp để xếp các chi tiết nhỏ chuẩn xác hơn."
            ),
            Triple(
                "Bước 2: Xếp hạt nhựa theo sơ đồ mẫu",
                "Đặt hạt theo đúng vị trí trên sơ đồ mẫu bên trái, xếp từ đường viền ngoài vào trong để cố định hình dạng tác phẩm.",
                "Mẹo: Kiểm tra lại từng hàng trước khi ủi để tránh lệch ô."
            ),
            Triple(
                "Bước 3: Ủi và hoàn thiện",
                "Phủ giấy nến lên mặt hạt, chỉnh bàn ủi nhiệt vừa (không bật hơi nước) và ủi tròn đều tay 10–20 giây mỗi mặt.",
                "Mẹo: Ép dưới sách phẳng 3–5 phút khi còn ấm để tác phẩm phẳng đẹp."
            )
        )
        steps.forEach { (st, body, tip) ->
            paint.color = 0xFF7D1018.toInt()
            paint.textSize = 12f
            paint.isFakeBoldText = true
            ry = drawWrappedText(c, st, rightX, ry, rightW, 16f, paint)
            paint.color = 0xFF54252A.toInt()
            paint.textSize = 10.5f
            paint.isFakeBoldText = false
            ry = drawWrappedText(c, body, rightX, ry + 2f, rightW, 15f, paint)
            paint.color = 0xFFB20D16.toInt()
            paint.textSize = 10f
            ry = drawWrappedText(c, tip, rightX, ry + 2f, rightW, 14f, paint) + 14f
        }

        // Footer
        paint.color = 0xFF7A5357.toInt()
        paint.textSize = 9.5f
        paint.isFakeBoldText = false
        c.drawText("© Urii Shopping — Ủi cả thế giới • uriishopping", 32f, 810f, paint)

        doc.finishPage(page)

        val fileName = "Urii-Map-${cleanPdfFileName(map.mapName)}.pdf"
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
                "Đã lưu hướng dẫn PDF: Downloads/$fileName"
            }
        } else {
            val f = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
            FileOutputStream(f).use { doc.writeTo(it) }
            "Đã lưu hướng dẫn PDF: ${f.name}"
        }
    } finally {
        doc.close()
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

private data class LabColor(val l: Double, val a: Double, val b: Double)

private fun rgbToLab(r: Int, g: Int, b: Int): LabColor {
    fun pivot(v: Double): Double {
        val n = v / 255.0
        return if (n > 0.04045) ((n + 0.055) / 1.055).let { kotlin.math.abs(it) }.let { Math.pow(it, 2.4) } else n / 12.92
    }
    val rl = pivot(r.toDouble())
    val gl = pivot(g.toDouble())
    val bl = pivot(b.toDouble())
    var x = (rl * 0.4124 + gl * 0.3576 + bl * 0.1805) / 0.95047
    var y = (rl * 0.2126 + gl * 0.7152 + bl * 0.0722) / 1.00000
    var z = (rl * 0.0193 + gl * 0.1192 + bl * 0.9505) / 1.08883
    fun f(t: Double): Double = if (t > 0.008856) Math.cbrt(t) else (7.787 * t) + 16.0 / 116.0
    x = f(x); y = f(y); z = f(z)
    return LabColor(116.0 * y - 16.0, 500.0 * (x - y), 200.0 * (y - z))
}

private suspend fun generateBeadMap(context: Context, uri: Uri, gridSize: Int): BeadMapResult = withContext(Dispatchers.Default) {
    val targetEdge = (gridSize * 8).coerceAtLeast(256)
    val raw = UriiImageDecoder.decodeSoftwareBitmap(context, uri, maxEdge = targetEdge)

    val paletteLab = BeadPaletteData.ALL.map { it to rgbToLab(it.r, it.g, it.b) }
    val scaled = raw.scale(gridSize, gridSize, true)
    val cells = ArrayList<BeadColor>(gridSize * gridSize)
    val countMap = LinkedHashMap<BeadColor, Int>()
    for (y in 0 until gridSize) {
        for (x in 0 until gridSize) {
            val px = scaled[x, y]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val lab = rgbToLab(r, g, b)
            var best = paletteLab.first().first
            var bestDist = Double.MAX_VALUE
            for ((c, cLab) in paletteLab) {
                val dl = lab.l - cLab.l
                val da = lab.a - cLab.a
                val db = lab.b - cLab.b
                val dist = dl * dl + da * da + db * db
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
    // Web parity: prioritize in-stock Urii bead colors first, then highest bead count
    val sorted = countMap.entries
        .sortedWith(compareByDescending<Map.Entry<BeadColor, Int>> { it.key.inStock }.thenByDescending { it.value })
        .map { it.key to it.value }
    BeadMapResult(gridSize, cells, sorted)
}

private suspend fun exportMapPdf(context: Context, map: BeadMapResult): Pair<String, Uri?> = withContext(Dispatchers.IO) {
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
            canvas.drawText("${c.code}: $cnt${if (c.inStock) " ★" else ""}", lx + 16f, ly, paint)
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
                ?: return@withContext "Không tạo được file PDF." to null
            val wrote = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) } != null
            }.getOrDefault(false)
            if (!wrote) {
                context.contentResolver.delete(uri, null, null)
                "Không ghi được file PDF." to null
            } else {
                "Đã lưu & mở PDF: Downloads/$fileName" to uri
            }
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
            val f = File(dir, fileName)
            FileOutputStream(f).use { doc.writeTo(it) }
            val uri = runCatching {
                androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            }.getOrNull()
            "Đã lưu & mở PDF: ${f.name}" to uri
        }
    } finally {
        doc.close()
    }
}

@Composable
fun CreateMapScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenProduct: (String) -> Unit = {},
    viewModel: MapsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var gridSize by remember { mutableFloatStateOf(24f) }
    var beadMm by remember { mutableFloatStateOf(5.0f) } // Midi 5mm | Mini 2.6mm
    var generating by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<BeadMapResult?>(null) }
    var showRuler by remember { mutableStateOf(true) }
    var showBeadHoles by remember { mutableStateOf(true) }
    var suggestedProducts by remember { mutableStateOf<List<com.urii.app.data.ProductDto>>(emptyList()) }

    LaunchedEffect(Unit) {
        viewModel.loadSuggestedProducts { list -> suggestedProducts = list }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            scope.launch {
                generating = true
                runCatching { generateBeadMap(context, uri, gridSize.toInt()) }
                    .onSuccess { result = it }
                    .onFailure { err ->
                        onShowMessage(err.message ?: "Không đọc được ảnh đã chọn.")
                    }
                generating = false
            }
        }
    }

    val physicalCm = (gridSize.toInt() * beadMm) / 10f

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Tạo map từ ảnh", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Chọn ảnh bất kỳ để chuyển thành bản đồ hạt nhựa ủi theo bảng ${BeadPaletteData.ALL.size} mã màu chuẩn Urii/Perler, kèm thước đo & sản phẩm gợi ý.",
                style = MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurfaceVariant
            )

            UriiPrimaryButton(
                text = if (selectedUri == null) "Chọn ảnh từ thư viện" else "Chọn ảnh khác",
                loading = generating,
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )

            // Bead type selector + physical size estimate
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Loại hạt:", style = MaterialTheme.typography.labelLarge, color = UriiColors.PrimaryDark)
                listOf(5.0f to "Midi 5mm", 2.6f to "Mini 2.6mm").forEach { (mm, label) ->
                    val sel = beadMm == mm
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) UriiColors.Primary else UriiColors.SurfaceCard,
                        border = if (sel) null else BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { beadMm = mm }
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) UriiColors.OnPrimary else UriiColors.OnSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Kích thước lưới: ${gridSize.toInt()} × ${gridSize.toInt()} ô", style = MaterialTheme.typography.labelLarge)
                    Text("≈ ${"%.1f".format(physicalCm)} × ${"%.1f".format(physicalCm)} cm", style = MaterialTheme.typography.labelMedium, color = UriiColors.Primary)
                }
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
                                runCatching { generateBeadMap(context, u, gridSize.toInt()) }
                                    .onSuccess { result = it }
                                    .onFailure { err ->
                                        onShowMessage(err.message ?: "Không đọc được ảnh đã chọn.")
                                    }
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

                // Grid display toggles (mirrors web studio controls)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showRuler) UriiColors.Cream else UriiColors.SurfaceCard,
                        border = BorderStroke(0.9.dp, if (showRuler) UriiColors.Primary else UriiColors.SoftCardBorder),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { showRuler = !showRuler }
                    ) {
                        Text(if (showRuler) "Thước đo: BẬT" else "Thước đo: TẮT", style = MaterialTheme.typography.labelSmall, color = UriiColors.PrimaryDark, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showBeadHoles) UriiColors.Cream else UriiColors.SurfaceCard,
                        border = BorderStroke(0.9.dp, if (showBeadHoles) UriiColors.Primary else UriiColors.SoftCardBorder),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { showBeadHoles = !showBeadHoles }
                    ) {
                        Text(if (showBeadHoles) "Hạt tròn: BẬT" else "Ô vuông", style = MaterialTheme.typography.labelSmall, color = UriiColors.PrimaryDark, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }

                // Bead grid with rulers + hole dots
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = UriiColors.SurfaceCard,
                    border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    val rulerPad = if (showRuler) 20.dp else 6.dp
                    Column(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        if (showRuler) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = rulerPad),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(1, map.gridSize / 4, map.gridSize / 2, (map.gridSize * 3) / 4, map.gridSize).distinct().forEach { tick ->
                                    Text("$tick", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = UriiColors.PrimaryDark)
                                }
                            }
                        }
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (showRuler) {
                                Column(
                                    modifier = Modifier.width(rulerPad).fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    listOf(1, map.gridSize / 4, map.gridSize / 2, (map.gridSize * 3) / 4, map.gridSize).distinct().forEach { tick ->
                                        Text("$tick", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = UriiColors.PrimaryDark)
                                    }
                                }
                            }
                            Canvas(modifier = Modifier.weight(1f).fillMaxSize()) {
                                val cellW = size.width / map.gridSize
                                val cellH = size.height / map.gridSize
                                val radius = minOf(cellW, cellH) * 0.45f
                                val holeR = radius * 0.34f
                                for (y in 0 until map.gridSize) {
                                    for (x in 0 until map.gridSize) {
                                        val bead = map.cells[y * map.gridSize + x]
                                        val cx = x * cellW + cellW / 2f
                                        val cy = y * cellH + cellH / 2f
                                        if (showBeadHoles) {
                                            drawRect(color = Color(0xFFFFF8E8), topLeft = Offset(x * cellW, y * cellH), size = Size(cellW, cellH))
                                            drawCircle(color = Color(bead.argb), radius = radius, center = Offset(cx, cy))
                                            drawCircle(color = Color(0x88FFFFFF), radius = holeR, center = Offset(cx, cy))
                                        } else {
                                            drawRect(color = Color(bead.argb), topLeft = Offset(x * cellW, y * cellH), size = Size(cellW, cellH))
                                        }
                                        // Subtle major gridline every 5 cells
                                        val lineColor = if (x % 5 == 0) Color(0x557D1018) else Color(0x22000000)
                                        drawLine(lineColor, Offset(x * cellW, 0f), Offset(x * cellW, size.height), strokeWidth = if (x % 5 == 0) 1.2f else 0.5f)
                                    }
                                    val hLineColor = if (y % 5 == 0) Color(0x557D1018) else Color(0x22000000)
                                    drawLine(hLineColor, Offset(0f, y * cellH), Offset(size.width, y * cellH), strokeWidth = if (y % 5 == 0) 1.2f else 0.5f)
                                }
                            }
                        }
                    }
                }

                // Suggested matching products from Urii catalog (web parity)
                if (suggestedProducts.isNotEmpty()) {
                    Text("Sản phẩm gợi ý cho map này", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(suggestedProducts.take(6), key = { it.effectiveId }) { prod ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = UriiColors.SurfaceCard,
                                border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                modifier = Modifier.size(width = 136.dp, height = 166.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpenProduct(prod.effectiveId) }
                            ) {
                                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AsyncImage(
                                        model = ImageUrlResolver.resolve(prod.image),
                                        contentDescription = prod.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(10.dp)).background(UriiColors.HeroCream)
                                    )
                                    Text(prod.name, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(com.urii.app.core.common.CurrencyFormatter.formatVnd(prod.displayPrice), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UriiColors.Primary)
                                }
                            }
                        }
                    }
                }

                UriiSecondaryButton(
                    text = "Xuất & mở bản đồ hướng dẫn PDF",
                    onClick = {
                        scope.launch {
                            val (msg, pdfUri) = runCatching { exportMapPdf(context, map) }
                                .getOrElse { (it.message ?: "Lỗi xuất PDF") to null }
                            onShowMessage(msg)
                            if (pdfUri != null) {
                                val openIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                    setDataAndType(pdfUri, "application/pdf")
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(openIntent) }
                                    .onFailure { onShowMessage("Đã lưu PDF (máy chưa có ứng dụng đọc PDF).") }
                            }
                        }
                    }
                )

                Text(
                    "Bảng kê màu hạt (${map.counts.size} màu • ưu tiên màu có sẵn)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = UriiColors.PrimaryDark
                )
                map.counts.forEach { (color, count) ->
                    val matchedProduct = remember(suggestedProducts, color) {
                        findMatchingBeadProduct(suggestedProducts, color)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (color.inStock) Color.Transparent else UriiColors.SurfaceCard,
                        border = BorderStroke(
                            if (color.inStock) 1.2.dp else 0.7.dp,
                            if (color.inStock) UriiColors.Primary.copy(alpha = 0.45f) else UriiColors.OutlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (color.inStock) {
                                    Modifier.background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            colors = listOf(UriiColors.Cream, Color(0xFFFFFBF2), Color(0xFFFFF0EE))
                                        )
                                    )
                                } else Modifier
                            )
                            .clickable(enabled = matchedProduct != null || color.inStock) {
                                if (matchedProduct != null) {
                                    onOpenProduct(matchedProduct.effectiveId)
                                } else {
                                    onShowMessage("Màu ${color.code} thuộc nhóm hạt refill ${color.prefix} — hãy xem sản phẩm gợi ý phía trên!")
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .background(Color(color.argb), RoundedCornerShape(8.dp))
                                    .then(
                                        Modifier.clip(RoundedCornerShape(8.dp))
                                    )
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    "${color.code} — ${color.name}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (color.inStock) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (color.inStock) UriiColors.PrimaryDark else UriiColors.OnSurface
                                )
                                if (color.inStock) {
                                    Text(
                                        if (matchedProduct != null) "Chạm để mở sản phẩm hạt màu ${color.prefix} →" else "Sẵn kho Urii • Nhóm refill ${color.prefix}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = UriiColors.Primary
                                    )
                                }
                            }
                            if (color.inStock) {
                                UriiStatusBadge("Có sẵn", UriiColors.SuccessContainer, UriiColors.OnSuccessContainer)
                            }
                            Text("$count hạt", style = UriiMonoStyle, color = if (color.inStock) UriiColors.PrimaryDark else UriiColors.OnSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun findMatchingBeadProduct(
    products: List<com.urii.app.data.ProductDto>,
    color: BeadColor
): com.urii.app.data.ProductDto? {
    val slug = color.slug?.lowercase().orEmpty()
    if (slug.isNotBlank()) {
        products.firstOrNull {
            it.effectiveId.equals(slug, true) ||
                it.slug.equals(slug, true) ||
                it.effectiveId.lowercase().contains("refill-${color.prefix.lowercase()}") ||
                it.slug.lowercase().contains("refill-${color.prefix.lowercase()}")
        }?.let { return it }
    }
    return products.firstOrNull { p ->
        val n = p.name.lowercase()
        (n.contains("refill") || n.contains("hạt")) &&
            (n.contains("nhóm ${color.prefix.lowercase()}") || n.contains("mã ${color.prefix.lowercase()}") || n.contains(" ${color.prefix.lowercase()} "))
    } ?: if (color.inStock) products.firstOrNull { it.name.lowercase().contains("hạt") } else null
}
