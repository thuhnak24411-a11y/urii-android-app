package com.urii.app.feature.customorder

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiErrorView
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
    var size by remember { mutableStateOf("20x20cm") }
    var beadType by remember { mutableStateOf("Midi 5mm") }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }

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

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = "Đặt làm theo yêu cầu",
            onBack = onBack,
            actions = { TextButton(onClick = onOpenHistory) { Text("Lịch sử", color = UriiColors.Primary) } }
        )
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.error?.let { UriiBannerNotice(it, NoticeTone.ERROR) }
            UriiFormField(fullName, { fullName = it }, "Họ tên", "Nguyễn Minh Anh")
            UriiFormField(phone, { phone = it }, "Số điện thoại", "0901234567")
            UriiFormField(email, { email = it }, "Email", "ban@example.com")
            UriiFormField(requestName, { requestName = it }, "Tên mẫu đặt làm", "Móc khóa mèo thần tài...")
            UriiFormField(size, { size = it }, "Kích thước", "VD: 20x20cm")
            UriiFormField(beadType, { beadType = it }, "Loại hạt", "VD: Mini 2.6mm / Midi 5mm")
            UriiFormField(description, { description = it }, "Mô tả chi tiết", "Màu sắc, ghi chú riêng...")

            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageUrlResolver.resolve(imageUrl),
                    contentDescription = "Ảnh mẫu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(120.dp).background(UriiColors.SurfaceContainer, MaterialTheme.shapes.small)
                )
            }
            UriiSecondaryButton(
                text = if (uploading) "Đang tải ảnh..." else "Tải ảnh mẫu tham khảo",
                enabled = !uploading,
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            )
            UriiPrimaryButton(
                text = "Gửi yêu cầu báo giá",
                loading = state.submitting,
                enabled = requestName.isNotBlank() && fullName.isNotBlank() && phone.isNotBlank() && email.isNotBlank(),
                onClick = {
                    viewModel.submit(
                        CreateCustomOrderRequest(fullName, phone, email, requestName, size, beadType, description, imageUrl = imageUrl),
                        onDone = onOpenHistory
                    )
                }
            )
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
        UriiTopBar("Lịch sử Custom Order", onBack = onBack)
        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, viewModel::loadHistory)
            state.orders.isEmpty() -> UriiEmptyView("Bạn chưa có yêu cầu đặt làm riêng nào.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.orders, key = { it.id }) { item ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(item.id) }
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.id, style = UriiMonoStyle)
                                UriiStatusBadge(item.status)
                            }
                            Text(item.requestName, style = MaterialTheme.typography.titleMedium)
                            Text("${item.size} • ${item.beadType}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            item.quotedPrice?.let {
                                Text("Báo giá: ${CurrencyFormatter.formatVnd(it)}", style = MaterialTheme.typography.labelLarge, color = UriiColors.Primary)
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
        UriiTopBar("Chi tiết Custom Order", onBack = onBack)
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
