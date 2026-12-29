package com.urii.app.feature.customorder

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiMonoStyle
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.CreateCustomOrderRequest
import com.urii.app.data.CustomOrderDto
import com.urii.app.data.QuoteResponseRequest
import com.urii.app.data.UriiRepository
import com.urii.app.feature.auth.NoticeTone
import com.urii.app.feature.auth.UriiBannerNotice
import com.urii.app.feature.auth.UriiFormField
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomOrderUiState(
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
    val orders: List<CustomOrderDto> = emptyList(),
    val selected: CustomOrderDto? = null,
    val toast: String? = null
)

@HiltViewModel
class CustomOrderViewModel @Inject constructor(
    private val repo: UriiRepository,
    val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(CustomOrderUiState())
    val state: StateFlow<CustomOrderUiState> = _state.asStateFlow()

    fun loadHistory() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val res = repo.getMyCustomOrders()) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, orders = res.data) }
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = res.message) }
            }
        }
    }

    fun loadDetail(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val res = repo.getMyCustomOrderDetail(id)) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, selected = res.data) }
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = res.message) }
            }
        }
    }

    fun submit(req: CreateCustomOrderRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }
            when (val res = repo.createCustomOrder(req)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(submitting = false, toast = "Đã gửi yêu cầu đặt làm thành công!") }
                    onDone()
                }
                is ApiResult.Error -> _state.update { it.copy(submitting = false, error = res.message) }
            }
        }
    }

    fun respondQuote(order: CustomOrderDto, decision: String, proposedPrice: Long?, note: String?) {
        val version = order.quoteVersion ?: 1
        viewModelScope.launch {
            _state.update { it.copy(submitting = true) }
            when (val res = repo.respondCustomOrderQuote(order.id, QuoteResponseRequest(decision, version, proposedPrice, note))) {
                is ApiResult.Success -> {
                    _state.update { it.copy(submitting = false, toast = "Đã gửi phản hồi báo giá.") }
                    loadDetail(order.id)
                }
                is ApiResult.Error -> _state.update { it.copy(submitting = false, toast = res.message) }
            }
        }
    }

    suspend fun uploadImage(context: android.content.Context, uri: Uri): ApiResult<String> =
        repo.uploadImageUri(context, uri)

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

private val BEAD_TYPE_OPTIONS: List<String> = listOf(
    "2.6mm (Mini) — MARD",
    "2.6mm (Mini) — Artkal",
    "2.6mm (Mini) — Perler",
    "2.6mm (Mini) — Hama",
    "5mm (Midi) — Perler",
    "5mm (Midi) — Artkal",
    "5mm (Midi) — Hama",
    "5mm (Midi) — MARD",
    "10mm (Maxi) — Hama",
    "10mm (Maxi) — Perler",
    "10mm (Maxi) — Artkal",
    "10mm (Maxi) — MARD",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomOrderFormScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: CustomOrderViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by viewModel.sessionStore.currentUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(user?.id) { mutableStateOf(user?.name.orEmpty()) }
    var phone by remember(user?.id) { mutableStateOf(user?.phone.orEmpty()) }
    var email by remember(user?.id) { mutableStateOf(user?.email.orEmpty()) }
    var requestName by remember { mutableStateOf("") }
    var widthValue by remember { mutableStateOf("20") }
    var heightValue by remember { mutableStateOf("20") }
    var sizeUnit by remember { mutableStateOf("cm") }
    var beadType by remember { mutableStateOf("5mm (Midi) — Perler") }
    var beadDropdownExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var showIntroDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                uploading = true
                when (val res = viewModel.uploadImage(context, uri)) {
                    is ApiResult.Success -> { imageUrl = res.data; onShowMessage("Đã tải ảnh mẫu lên!") }
                    is ApiResult.Error -> onShowMessage(res.message)
                }
                uploading = false
            }
        }
    }

    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    if (showIntroDialog) {
        AlertDialog(
            onDismissRequest = { showIntroDialog = false },
            containerColor = UriiColors.SurfaceCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = UriiColors.Primary)
                    Text("Đặt làm theo yêu cầu là gì?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Bạn có ý tưởng riêng, ảnh thú cưng, idol hay logo thương hiệu? Đội ngũ handmade Urii sẽ thiết kế sơ đồ hạt và gia công thành phẩm tỉ mỉ cho riêng bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = UriiColors.OnSurface
                    )
                    CustomOrderIntroStep("1", "Gửi yêu cầu & ảnh mẫu", "Điền tên mẫu, kích thước (cm/mm/ô), chọn loại hạt 2.6mm/5mm/10mm và hãng hạt.")
                    CustomOrderIntroStep("2", "Urii tư vấn & báo giá", "Urii kiểm tra độ chi tiết, dựng map màu và gửi báo giá chi tiết qua lịch sử đơn.")
                    CustomOrderIntroStep("3", "Xác nhận & giao hàng", "Sau khi bạn đồng ý báo giá, Urii xếp hạt, ủi phẳng, đóng gói chống sốc và giao tận nơi.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntroDialog = false }) {
                    Text("Đã hiểu", color = UriiColors.Primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = "Đặt làm theo yêu cầu",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showIntroDialog = true }) {
                    Icon(Icons.Filled.Info, "Hướng dẫn", tint = UriiColors.Primary)
                }
                TextButton(onClick = onOpenHistory) { Text("Lịch sử", color = UriiColors.Primary) }
            }
        )
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero intro card
            Surface(
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().background(UriiGradients.WarmCream)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(CircleShape).background(UriiGradients.BrandRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Thiết kế riêng từ ý tưởng của bạn",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = UriiColors.PrimaryDark
                            )
                            Text(
                                "Urii nhận làm móc khóa, tranh treo, charm & quà tặng hạt nhựa ủi theo yêu cầu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                            Text(
                                "Xem cách đặt & quy trình →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = UriiColors.Primary,
                                modifier = Modifier.clickable { showIntroDialog = true }
                            )
                        }
                    }
                    UriiCheckerboardStrip(rows = 1, squareSize = 7.dp, primaryColor = UriiColors.Primary, secondaryColor = UriiColors.Cream)
                }
            }

            state.error?.let { UriiBannerNotice(it, NoticeTone.ERROR) }

            // Section 1: Contact info
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = UriiColors.SurfaceCard,
                border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Thông tin liên hệ", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                    UriiFormField(
                        fullName, { fullName = it }, "Họ tên *", "Nguyễn Minh Anh",
                        errorText = if (submitted && fullName.isBlank()) "Vui lòng nhập họ tên" else null
                    )
                    UriiFormField(
                        phone, { phone = it }, "Số điện thoại *", "0901234567",
                        errorText = if (submitted && phone.isBlank()) "Vui lòng nhập số điện thoại" else null
                    )
                    UriiFormField(
                        email, { email = it }, "Email *", "ban@example.com",
                        errorText = if (submitted && email.isBlank()) "Vui lòng nhập email" else null
                    )
                }
            }

            // Section 2: Specification
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = UriiColors.SurfaceCard,
                border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Chi tiết sản phẩm đặt làm", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                    UriiFormField(
                        requestName, { requestName = it }, "Tên mẫu đặt làm *", "Móc khóa mèo thần tài...",
                        errorText = if (submitted && requestName.isBlank()) "Vui lòng nhập tên mẫu đặt làm" else null
                    )

                    // Size: Unit chips + Width & Height side-by-side on 1 row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Kích thước *",
                                style = MaterialTheme.typography.labelMedium,
                                color = UriiColors.OnSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("cm", "mm", "ô").forEach { unit ->
                                    val selected = sizeUnit == unit
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) UriiColors.Primary else UriiColors.SurfaceContainer,
                                        border = if (selected) null else BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                                        modifier = Modifier.clickable { sizeUnit = unit }
                                    ) {
                                        Text(
                                            text = unit,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) UriiColors.OnPrimary else UriiColors.OnSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            UriiFormField(
                                value = widthValue,
                                onValueChange = { widthValue = it },
                                label = "Chiều rộng ($sizeUnit)",
                                placeholder = "VD: 20",
                                errorText = if (submitted && widthValue.isBlank()) "Nhập chiều rộng" else null,
                                modifier = Modifier.weight(1f)
                            )
                            UriiFormField(
                                value = heightValue,
                                onValueChange = { heightValue = it },
                                label = "Chiều cao ($sizeUnit)",
                                placeholder = "VD: 20",
                                errorText = if (submitted && heightValue.isBlank()) "Nhập chiều cao" else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Bead type dropdown: 3 sizes (2.6mm, 5mm, 10mm) x 4 brands (MARD, Artkal, Perler, Hama)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "Loại hạt & thương hiệu *",
                            style = MaterialTheme.typography.labelMedium,
                            color = UriiColors.OnSurface
                        )
                        ExposedDropdownMenuBox(
                            expanded = beadDropdownExpanded,
                            onExpandedChange = { beadDropdownExpanded = !beadDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = beadType,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = beadDropdownExpanded) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = UriiColors.OnSurface),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = UriiColors.SurfaceContainer,
                                    unfocusedContainerColor = UriiColors.SurfaceContainer,
                                    focusedBorderColor = UriiColors.Primary,
                                    unfocusedBorderColor = UriiColors.OutlineVariant
                                ),
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = beadDropdownExpanded,
                                onDismissRequest = { beadDropdownExpanded = false },
                                containerColor = UriiColors.SurfaceCard
                            ) {
                                BEAD_TYPE_OPTIONS.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                option,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (option == beadType) UriiColors.Primary else UriiColors.OnSurface,
                                                fontWeight = if (option == beadType) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            beadType = option
                                            beadDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            "Gồm 3 kích thước chuẩn (2.6mm, 5mm, 10mm) và 4 hãng (MARD, Artkal, Perler, Hama).",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = UriiColors.OnSurfaceVariant
                        )
                    }

                    UriiFormField(description, { description = it }, "Mô tả chi tiết", "Màu sắc, phụ kiện móc khóa, ghi chú riêng...")

                    if (imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageUrlResolver.resolve(imageUrl),
                            contentDescription = "Ảnh mẫu",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(120.dp).clip(RoundedCornerShape(14.dp)).background(UriiColors.SurfaceContainer)
                        )
                    }
                    UriiSecondaryButton(
                        text = if (uploading) "Đang tải ảnh..." else "Tải ảnh mẫu tham khảo",
                        enabled = !uploading,
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    )
                }
            }

            UriiPrimaryButton(
                text = "Gửi yêu cầu báo giá",
                loading = state.submitting,
                onClick = {
                    submitted = true
                    if (fullName.isBlank() || phone.isBlank() || email.isBlank() || requestName.isBlank() || widthValue.isBlank() || heightValue.isBlank()) {
                        onShowMessage("Vui lòng điền đầy đủ các trường bắt buộc (*).")
                        return@UriiPrimaryButton
                    }
                    val combinedSize = "${widthValue.trim()}x${heightValue.trim()}$sizeUnit"
                    viewModel.submit(
                        CreateCustomOrderRequest(fullName, phone, email, requestName, combinedSize, beadType, description, imageUrl = imageUrl),
                        onDone = onOpenHistory
                    )
                }
            )
        }
    }
}

@Composable
private fun CustomOrderIntroStep(num: String, title: String, desc: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(22.dp).clip(CircleShape).background(UriiColors.Primary),
            contentAlignment = Alignment.Center
        ) {
            Text(num, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
        }
    }
}

@Composable
fun CustomOrderHistoryScreen(
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
    viewModel: CustomOrderViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadHistory() }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Lịch sử đặt theo yêu cầu", onBack = onBack)
        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, viewModel::loadHistory)
            state.orders.isEmpty() -> UriiEmptyView("Bạn chưa có yêu cầu đặt làm riêng nào.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.orders, key = { it.id }) { item ->
                    val thumb = ImageUrlResolver.resolve(item.imageUrl)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onOpenDetail(item.id) }
                    ) {
                        Row(
                            Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(UriiColors.HeroCream),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!thumb.isNullOrBlank()) {
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = item.requestName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = UriiColors.Primary.copy(alpha = 0.65f),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.id, style = UriiMonoStyle.copy(fontSize = 11.sp), color = UriiColors.OnSurfaceVariant)
                                    UriiStatusBadge(item.status)
                                }
                                Text(item.requestName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark, maxLines = 1)
                                Text("${item.size} • ${item.beadType}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant, maxLines = 1)
                                item.quotedPrice?.let {
                                    Text("Báo giá: ${CurrencyFormatter.formatVnd(it)}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.Primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomOrderDetailScreen(
    id: String,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: CustomOrderViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showNegotiate by remember { mutableStateOf(false) }

    LaunchedEffect(id) { viewModel.loadDetail(id) }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Chi tiết đặt theo yêu cầu", onBack = onBack)
        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, onRetry = { viewModel.loadDetail(id) })
            state.selected != null -> {
                val o = state.selected!!
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (o.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageUrlResolver.resolve(o.imageUrl),
                            contentDescription = o.requestName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().size(220.dp).background(UriiColors.SurfaceContainer, MaterialTheme.shapes.medium)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(o.id, style = UriiMonoStyle)
                        UriiStatusBadge(o.status)
                    }
                    Text(o.requestName, style = MaterialTheme.typography.headlineMedium)
                    Text("${o.size} • ${o.beadType}", style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurfaceVariant)
                    if (o.description.isNotBlank()) Text(o.description, style = MaterialTheme.typography.bodyMedium)

                    o.quotedPrice?.let { price ->
                        Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Báo giá từ Urii (v${o.quoteVersion ?: 1})", style = MaterialTheme.typography.labelLarge, color = UriiColors.OnCream)
                                Text(CurrencyFormatter.formatVnd(price), style = MaterialTheme.typography.headlineMedium, color = UriiColors.Primary)
                                if (!o.quoteNote.isNullOrBlank()) Text(o.quoteNote, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnCream)
                                o.quoteDecision?.let { Text("Trạng thái phản hồi: $it", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                        if (o.status == "quoted" && o.quoteDecision == "pending") {
                            UriiPrimaryButton("Chấp nhận báo giá", loading = state.submitting, onClick = { viewModel.respondQuote(o, "accepted", null, null) })
                            UriiSecondaryButton("Thương lượng giá", onClick = { showNegotiate = true })
                            TextButton(onClick = { viewModel.respondQuote(o, "rejected", null, "Từ chối báo giá") }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text("Từ chối báo giá", color = UriiColors.Error)
                            }
                        }
                    }

                    if (showNegotiate) {
                        var priceText by remember { mutableStateOf("") }
                        var note by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showNegotiate = false },
                            title = { Text("Thương lượng báo giá") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    UriiFormField(priceText, { priceText = it.filter { ch -> ch.isDigit() } }, "Giá đề xuất (₫)", "120000")
                                    UriiFormField(note, { note = it }, "Ghi chú", "Mong muốn điều chỉnh...")
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    enabled = (priceText.toLongOrNull() ?: 0L) > 0,
                                    onClick = {
                                        showNegotiate = false
                                        viewModel.respondQuote(o, "negotiating", priceText.toLongOrNull(), note)
                                    }
                                ) { Text("Gửi đề xuất", color = UriiColors.Primary) }
                            },
                            dismissButton = { TextButton(onClick = { showNegotiate = false }) { Text("Đóng") } }
                        )
                    }
                }
            }
        }
    }
}
