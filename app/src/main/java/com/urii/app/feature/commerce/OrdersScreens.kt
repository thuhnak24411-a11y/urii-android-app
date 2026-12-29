package com.urii.app.feature.commerce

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.datastore.AddressBookLocalStore
import com.urii.app.core.datastore.SavedAddress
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
import com.urii.app.data.EvidenceMediaDto
import com.urii.app.data.OrderAddressDto
import com.urii.app.data.OrderDto
import com.urii.app.data.OrderMetadataDto
import com.urii.app.data.ReturnOrderRequest
import com.urii.app.data.UriiRepository
import com.urii.app.feature.auth.UriiFormField
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val ORDER_TABS = listOf(
    "" to "Tất cả",
    "pending" to "Chờ xác nhận",
    "processing" to "Chờ lấy hàng",
    "shipping" to "Chờ giao",
    "completed" to "Đã giao",
    "cancelled" to "Đã hủy",
    "return_requested" to "Hoàn trả"
)

private fun orderStatusLabel(id: String, fallback: String?): String = when (id) {
    "pending" -> "Chờ xác nhận"
    "processing" -> "Chờ lấy hàng"
    "shipping" -> "Chờ giao hàng"
    "completed" -> "Đã giao"
    "cancelled" -> "Đã hủy"
    "cancel_requested" -> "Chờ duyệt hủy"
    "return_requested" -> "Chờ duyệt hoàn"
    "returned" -> "Đã trả hàng"
    else -> fallback ?: id
}

data class OrdersUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val orders: List<OrderDto> = emptyList(),
    val selectedTab: String = ""
)

@HiltViewModel
class OrdersViewModel @Inject constructor(private val repo: UriiRepository) : ViewModel() {
    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val res = repo.getMyOrders()) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, orders = res.data) }
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = res.message) }
            }
        }
    }

    fun selectTab(t: String) = _state.update { it.copy(selectedTab = t) }
}

@Composable
fun OrdersScreen(
    onOpenOrderDetail: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenProduct: (String) -> Unit = {},
    viewModel: OrdersViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    val filtered = remember(state.orders, state.selectedTab) {
        when (state.selectedTab) {
            "" -> state.orders
            "return_requested" -> state.orders.filter { it.statusId == "return_requested" || it.statusId == "returned" }
            else -> state.orders.filter { it.statusId == state.selectedTab }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Đơn hàng của tôi", onBack = onBack)
        LazyRow(
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ORDER_TABS) { (id, label) ->
                val isSelected = state.selectedTab == id
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) UriiColors.Primary else UriiColors.SurfaceCard,
                    border = if (isSelected) null else BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.clickable { viewModel.selectTab(id) }
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) UriiColors.OnPrimary else UriiColors.OnSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        when {
            state.loading -> UriiLoadingView(message = "Đang tải đơn hàng...")
            state.error != null -> UriiErrorView(state.error!!, viewModel::load)
            filtered.isEmpty() -> UriiEmptyView("Chưa có đơn hàng nào ở trạng thái này.")
            else -> LazyColumn(
                contentPadding = PaddingValues(UriiSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(filtered, key = { idx, it -> it.id.ifBlank { it.mongoId ?: "order_$idx" } }) { _, order ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = UriiColors.SurfaceCard,
                        shadowElevation = 1.dp,
                        border = BorderStroke(1.dp, UriiColors.OutlineVariant.copy(alpha = 0.85f)),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenOrderDetail(order.routeSlug) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(order.id, style = UriiMonoStyle, color = UriiColors.OnSurface)
                                UriiStatusBadge(orderStatusLabel(order.statusId, order.status))
                            }
                            val firstItem = order.items.firstOrNull()
                            if (firstItem != null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { if (firstItem.productId.isNotBlank()) onOpenProduct(firstItem.productId) }
                                ) {
                                    AsyncImage(
                                        model = ImageUrlResolver.resolve(firstItem.image),
                                        contentDescription = firstItem.name,
                                        contentScale = ContentScale.Crop,
                                        error = painterResource(R.drawable.urii_logo_mark),
                                        modifier = Modifier
                                            .size(56.dp)
                                            .background(UriiColors.HeroCream, RoundedCornerShape(12.dp))
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Text(
                                                firstItem.name.ifBlank { firstItem.productId },
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                                            )
                                            Surface(shape = RoundedCornerShape(8.dp), color = UriiColors.Cream) {
                                                Text(
                                                    "x${firstItem.quantity}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = UriiColors.PrimaryDark,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text("${order.items.sumOf { it.quantity }} sản phẩm • ${order.date.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (order.payment?.methodId == "bank_transfer") "VietQR" else "COD", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                                Text(CurrencyFormatter.formatVnd(order.displayTotal), style = MaterialTheme.typography.titleMedium, color = UriiColors.Primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== ORDER DETAIL ====================
data class OrderDetailUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val order: OrderDto? = null,
    val metadata: OrderMetadataDto = OrderMetadataDto(),
    val savedAddresses: List<SavedAddress> = emptyList(),
    val working: Boolean = false,
    val toast: String? = null
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val addressStore: AddressBookLocalStore,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(OrderDetailUiState())
    val state: StateFlow<OrderDetailUiState> = _state.asStateFlow()

    fun load(slug: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val uid = sessionStore.currentUser.value?.id.orEmpty()
            val oJob = async { repo.getMyOrderDetail(slug) }
            val mJob = async { repo.getOrderMetadata() }
            val aJob = async { if (uid.isNotBlank()) addressStore.observeAddresses(uid).first() else emptyList() }
            val oRes = oJob.await()
            if (oRes is ApiResult.Error) {
                _state.update { it.copy(loading = false, error = oRes.message) }
                return@launch
            }
            _state.update {
                it.copy(
                    loading = false,
                    order = (oRes as ApiResult.Success).data,
                    metadata = (mJob.await() as? ApiResult.Success)?.data ?: OrderMetadataDto(),
                    savedAddresses = aJob.await()
                )
            }
        }
    }

    fun cancelOrder(reasonId: String?, note: String) {
        val o = _state.value.order ?: return
        viewModelScope.launch {
            _state.update { it.copy(working = true) }
            val res = if (o.statusId == "pending") repo.cancelPendingOrder(o.routeSlug, reasonId, note)
            else repo.requestCancelOrder(o.id, reasonId, note)
            when (res) {
                is ApiResult.Success -> {
                    _state.update { it.copy(working = false, toast = "Đã gửi yêu cầu hủy đơn.") }
                    load(o.routeSlug)
                }
                is ApiResult.Error -> _state.update { it.copy(working = false, toast = res.message) }
            }
        }
    }

    fun requestReturn(reasonId: String, note: String, uploadedUrls: List<String>) {
        val o = _state.value.order ?: return
        viewModelScope.launch {
            _state.update { it.copy(working = true) }
            val req = ReturnOrderRequest(
                reasonId = reasonId,
                note = note,
                evidence = uploadedUrls.map { EvidenceMediaDto("image", it) }
            )
            when (val res = repo.requestReturnOrder(o.id, req)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(working = false, toast = "Đã gửi yêu cầu trả hàng/hoàn tiền.") }
                    load(o.routeSlug)
                }
                is ApiResult.Error -> _state.update { it.copy(working = false, toast = res.message) }
            }
        }
    }

    fun updateAddress(name: String, phone: String, address: String) {
        val o = _state.value.order ?: return
        viewModelScope.launch {
            _state.update { it.copy(working = true) }
            when (val res = repo.updateOrderAddress(o.routeSlug, OrderAddressDto(name, phone, address))) {
                is ApiResult.Success -> _state.update { it.copy(working = false, order = res.data, toast = "Đã cập nhật địa chỉ giao hàng.") }
                is ApiResult.Error -> _state.update { it.copy(working = false, toast = res.message) }
            }
        }
    }

    suspend fun uploadEvidence(context: android.content.Context, uri: Uri): ApiResult<String> =
        repo.uploadImageUri(context, uri)

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun OrderDetailScreen(
    slug: String,
    onBack: () -> Unit,
    onOpenVietQr: (String) -> Unit,
    onOpenReviews: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenProduct: (String) -> Unit = {},
    onOpenAddressBook: () -> Unit = {},
    viewModel: OrderDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCancelDialog by remember { mutableStateOf(false) }
    var showReturnDialog by remember { mutableStateOf(false) }
    var showAddressDialog by remember { mutableStateOf(false) }

    LaunchedEffect(slug) { viewModel.load(slug) }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Chi tiết đơn hàng", onBack = onBack)
        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, onRetry = { viewModel.load(slug) })
            state.order != null -> {
                val o = state.order!!
                val canCancel = o.statusId == "pending" || o.statusId == "processing"
                val canReturn = o.statusId == "completed" && o.returnStatusId == null
                val awaitingQr = o.payment?.methodId == "bank_transfer" && o.payment.statusId == "awaiting_payment" && o.statusId != "cancelled"

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(o.id, style = UriiMonoStyle)
                                UriiStatusBadge(orderStatusLabel(o.statusId, o.status))
                            }
                            Text("Tổng cộng: ${CurrencyFormatter.formatVnd(o.displayTotal)}", style = MaterialTheme.typography.titleMedium, color = UriiColors.Primary)
                            Text("Thanh toán: ${if (o.payment?.methodId == "bank_transfer") "Chuyển khoản VietQR" else "COD"} (${o.payment?.statusId.orEmpty()})", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            o.shipping?.trackingNumber?.takeIf { it.isNotBlank() }?.let {
                                Text("Mã vận đơn: $it", style = UriiMonoStyle, color = UriiColors.OnSurfaceVariant)
                            }
                        }
                    }

                    o.address?.let { addr ->
                        Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Địa chỉ nhận hàng", style = MaterialTheme.typography.titleMedium)
                                    if (o.statusId == "pending") {
                                        TextButton(onClick = { showAddressDialog = true }) { Text("Sửa", color = UriiColors.Primary) }
                                    }
                                }
                                Text("${addr.name} • ${addr.phone}", style = MaterialTheme.typography.labelLarge)
                                Text(addr.address, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            }
                        }
                    }

                    Text("Sản phẩm (${o.items.size})", style = MaterialTheme.typography.titleMedium)
                    o.items.forEach { item ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = UriiColors.SurfaceCard,
                            border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (item.productId.isNotBlank()) onOpenProduct(item.productId) }
                        ) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                AsyncImage(
                                    model = ImageUrlResolver.resolve(item.image),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    error = painterResource(R.drawable.urii_logo_mark),
                                    modifier = Modifier.size(56.dp).background(UriiColors.HeroCream, MaterialTheme.shapes.small)
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                        Text(
                                            item.name.ifBlank { item.productId },
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Surface(shape = RoundedCornerShape(8.dp), color = UriiColors.Cream) {
                                            Text(
                                                "x${item.quantity}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = UriiColors.PrimaryDark,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (!item.variantName.isNullOrBlank()) Text(item.variantName, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                    Text(CurrencyFormatter.formatVnd(item.effectivePrice), style = MaterialTheme.typography.bodySmall, color = UriiColors.Primary)
                                }
                            }
                        }
                    }

                    if (o.timeline.isNotEmpty()) {
                        HorizontalDivider(color = UriiColors.OutlineVariant)
                        Text("Lịch sử trạng thái", style = MaterialTheme.typography.titleMedium)
                        o.timeline.forEach { t ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(t.status ?: t.statusId.orEmpty(), style = MaterialTheme.typography.labelLarge)
                                Text(listOfNotNull(t.time, t.note).joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            }
                        }
                    }

                    if (awaitingQr) {
                        UriiPrimaryButton("Thanh toán VietQR ngay", onClick = { onOpenVietQr(o.id) })
                    }
                    if (o.statusId == "completed") {
                        UriiPrimaryButton("Đánh giá sản phẩm", onClick = onOpenReviews)
                    }
                    if (canCancel) {
                        UriiSecondaryButton("Hủy đơn hàng", onClick = { showCancelDialog = true }, enabled = !state.working)
                    }
                    if (canReturn) {
                        UriiSecondaryButton("Yêu cầu trả hàng / hoàn tiền", onClick = { showReturnDialog = true }, enabled = !state.working)
                    }
                }

                if (showCancelDialog) {
                    val webCancelReasons = state.metadata.cancelReasons.ifEmpty {
                        listOf(
                            com.urii.app.data.ReasonMetaDto("CANCEL_WRONG_ADDRESS", "Tôi muốn thay đổi địa chỉ giao hàng"),
                            com.urii.app.data.ReasonMetaDto("CANCEL_VOUCHER", "Tôi muốn nhập / thay đổi mã Voucher giảm giá"),
                            com.urii.app.data.ReasonMetaDto("CANCEL_WRONG_INFO", "Tôi muốn thay đổi sản phẩm trong đơn hàng"),
                            com.urii.app.data.ReasonMetaDto("CANCEL_PAYMENT_ISSUE", "Thủ tục thanh toán quá rắc rối"),
                            com.urii.app.data.ReasonMetaDto("CANCEL_FIND_CHEAPER", "Tìm thấy giá rẻ hơn ở nơi khác"),
                            com.urii.app.data.ReasonMetaDto("CANCEL_CHANGE_MIND", "Tôi đổi ý, không muốn mua nữa"),
                            com.urii.app.data.ReasonMetaDto("CANCEL_OTHER", "Lý do khác (vui lòng nêu rõ lý do)", requiresNote = true),
                        )
                    }
                    var selectedReason by remember { mutableStateOf(webCancelReasons.firstOrNull()?.id) }
                    var note by remember { mutableStateOf("") }
                    val selectedMeta = webCancelReasons.firstOrNull { it.id == selectedReason }
                    val noteRequired = selectedMeta?.requiresNote == true || selectedReason == "CANCEL_OTHER"
                    AlertDialog(
                        onDismissRequest = { showCancelDialog = false },
                        containerColor = UriiColors.SurfaceCard,
                        title = { Text("Chọn lý do hủy đơn hàng", style = MaterialTheme.typography.titleMedium, color = UriiColors.PrimaryDark) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                                Text(
                                    "Vui lòng chọn lý do hủy đơn. Nếu chọn \"Lý do khác\", vui lòng nhập chi tiết.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UriiColors.OnSurfaceVariant
                                )
                                webCancelReasons.forEach { r ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selectedReason == r.id) UriiColors.Cream else UriiColors.SurfaceContainer,
                                        border = BorderStroke(0.9.dp, if (selectedReason == r.id) UriiColors.Primary else UriiColors.OutlineVariant),
                                        modifier = Modifier.fillMaxWidth().clickable { selectedReason = r.id }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                            RadioButton(selected = selectedReason == r.id, onClick = { selectedReason = r.id })
                                            Text(r.label, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                                        }
                                    }
                                }
                                UriiFormField(
                                    note,
                                    { note = it },
                                    if (noteRequired) "Ghi chú chi tiết *" else "Ghi chú thêm (tùy chọn)",
                                    "Nhập lý do hủy đơn..."
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                enabled = !noteRequired || note.isNotBlank(),
                                onClick = { showCancelDialog = false; viewModel.cancelOrder(selectedReason, note) }
                            ) {
                                Text("Xác nhận hủy đơn", color = UriiColors.Error)
                            }
                        },
                        dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text("Giữ lại đơn") } }
                    )
                }

                if (showReturnDialog) {
                    val webReturnReasons = state.metadata.returnReasons.ifEmpty {
                        listOf(
                            com.urii.app.data.ReasonMetaDto("MISSING_QUANTITY", "Thiếu hàng"),
                            com.urii.app.data.ReasonMetaDto("WRONG_ITEM", "Người bán gửi sai hàng"),
                            com.urii.app.data.ReasonMetaDto("DAMAGED", "Hàng bể vỡ"),
                            com.urii.app.data.ReasonMetaDto("DEFECTIVE", "Hàng lỗi, không hoạt động"),
                            com.urii.app.data.ReasonMetaDto("EXPIRED", "Hàng hết hạn sử dụng"),
                            com.urii.app.data.ReasonMetaDto("NOT_AS_DESCRIBED", "Khác với mô tả", requiresNote = true),
                        )
                    }
                    var step by remember { mutableStateOf("situation") } // situation | form
                    var situation by remember { mutableStateOf("damaged") } // damaged | not_received
                    var selectedReason by remember { mutableStateOf(webReturnReasons.firstOrNull()?.id.orEmpty()) }
                    var note by remember { mutableStateOf("") }
                    var uploadedUrls by remember { mutableStateOf<List<String>>(emptyList()) }
                    var uploading by remember { mutableStateOf(false) }
                    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                        if (uri != null) {
                            scope.launch {
                                uploading = true
                                when (val res = viewModel.uploadEvidence(context, uri)) {
                                    is ApiResult.Success -> uploadedUrls = uploadedUrls + res.data
                                    is ApiResult.Error -> onShowMessage(res.message)
                                }
                                uploading = false
                            }
                        }
                    }
                    val selectedMeta = webReturnReasons.firstOrNull { it.id == selectedReason }
                    val noteRequired = selectedMeta?.requiresNote == true
                    AlertDialog(
                        onDismissRequest = { showReturnDialog = false },
                        containerColor = UriiColors.SurfaceCard,
                        title = {
                            Text(
                                if (step == "situation") "Chọn tình huống gặp phải" else "Yêu cầu Trả hàng / Hoàn tiền",
                                style = MaterialTheme.typography.titleMedium,
                                color = UriiColors.PrimaryDark
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                                if (step == "situation") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (situation == "damaged") UriiColors.Cream else UriiColors.SurfaceContainer,
                                        border = BorderStroke(1.dp, if (situation == "damaged") UriiColors.Primary else UriiColors.OutlineVariant),
                                        modifier = Modifier.fillMaxWidth().clickable { situation = "damaged"; step = "form" }
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Tôi đã nhận hàng nhưng hàng có vấn đề", style = MaterialTheme.typography.labelLarge, color = UriiColors.PrimaryDark)
                                            Text("Thiếu hàng, giao sai, bể vỡ, lỗi hoặc khác mô tả.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (situation == "not_received") UriiColors.Cream else UriiColors.SurfaceContainer,
                                        border = BorderStroke(1.dp, if (situation == "not_received") UriiColors.Primary else UriiColors.OutlineVariant),
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            situation = "not_received"
                                            selectedReason = "MISSING_QUANTITY"
                                            step = "form"
                                        }
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Tôi chưa nhận được hàng", style = MaterialTheme.typography.labelLarge, color = UriiColors.PrimaryDark)
                                            Text("Đơn báo đã giao nhưng bạn chưa nhận được kiện hàng.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                        }
                                    }
                                } else {
                                    webReturnReasons.forEach { r ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selectedReason == r.id) UriiColors.Cream else UriiColors.SurfaceContainer,
                                            border = BorderStroke(0.9.dp, if (selectedReason == r.id) UriiColors.Primary else UriiColors.OutlineVariant),
                                            modifier = Modifier.fillMaxWidth().clickable { selectedReason = r.id }
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                                RadioButton(selected = selectedReason == r.id, onClick = { selectedReason = r.id })
                                                Text(r.label, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                                            }
                                        }
                                    }
                                    UriiFormField(
                                        note, { note = it },
                                        if (noteRequired) "Mô tả chi tiết *" else "Mô tả tình trạng sản phẩm",
                                        "Nhập thông tin chi tiết để Urii xử lý nhanh..."
                                    )
                                    if (uploadedUrls.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            uploadedUrls.take(4).forEach { u ->
                                                AsyncImage(
                                                    model = ImageUrlResolver.resolve(u),
                                                    contentDescription = "Ảnh minh chứng",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(56.dp).background(UriiColors.HeroCream, RoundedCornerShape(8.dp))
                                                )
                                            }
                                        }
                                    }
                                    TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !uploading) {
                                        Text(if (uploading) "Đang tải ảnh..." else "+ Đính kèm ảnh minh chứng (${uploadedUrls.size})", color = UriiColors.Primary)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            if (step == "form") {
                                TextButton(
                                    enabled = selectedReason.isNotBlank() && (!noteRequired || note.isNotBlank()) && !uploading,
                                    onClick = { showReturnDialog = false; viewModel.requestReturn(selectedReason, note, uploadedUrls) }
                                ) { Text("Gửi yêu cầu hoàn tiền", color = UriiColors.Primary) }
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { if (step == "form") step = "situation" else showReturnDialog = false }) {
                                Text(if (step == "form") "Quay lại" else "Đóng")
                            }
                        }
                    )
                }

                if (showAddressDialog) {
                    var n by remember { mutableStateOf(o.address?.name.orEmpty()) }
                    var p by remember { mutableStateOf(o.address?.phone.orEmpty()) }
                    var a by remember { mutableStateOf(o.address?.address.orEmpty()) }
                    var addrSubmitted by remember { mutableStateOf(false) }
                    AlertDialog(
                        onDismissRequest = { showAddressDialog = false },
                        title = { Text("Cập nhật địa chỉ") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                                if (state.savedAddresses.isNotEmpty()) {
                                    Text("Chọn từ sổ địa chỉ:", style = MaterialTheme.typography.labelMedium, color = UriiColors.PrimaryDark)
                                    state.savedAddresses.forEach { sa ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (a == sa.fullAddress) UriiColors.Cream else UriiColors.HeroCream,
                                            border = BorderStroke(0.9.dp, if (a == sa.fullAddress) UriiColors.Primary else UriiColors.SoftCardBorder),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                n = sa.receiverName
                                                p = sa.phone
                                                a = sa.fullAddress
                                            }
                                        ) {
                                            Column(Modifier.padding(8.dp)) {
                                                Text("${sa.receiverName} • ${sa.phone}", style = MaterialTheme.typography.labelSmall, color = UriiColors.PrimaryDark)
                                                Text(sa.fullAddress, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                                TextButton(onClick = { showAddressDialog = false; onOpenAddressBook() }) {
                                    Text("+ Thêm địa chỉ mới trong Sổ địa chỉ", color = UriiColors.Primary)
                                }
                                UriiFormField(
                                    n, { n = it }, "Họ tên *", "",
                                    errorText = if (addrSubmitted && n.isBlank()) "Vui lòng nhập họ tên" else null
                                )
                                UriiFormField(
                                    p, { p = it }, "Số điện thoại *", "",
                                    errorText = if (addrSubmitted && p.isBlank()) "Vui lòng nhập số điện thoại" else null
                                )
                                UriiFormField(
                                    a, { a = it }, "Địa chỉ *", "",
                                    errorText = if (addrSubmitted && a.isBlank()) "Vui lòng nhập địa chỉ" else null
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                addrSubmitted = true
                                if (n.isNotBlank() && p.isNotBlank() && a.isNotBlank()) {
                                    showAddressDialog = false
                                    viewModel.updateAddress(n, p, a)
                                }
                            }) {
                                Text("Lưu", color = UriiColors.Primary)
                            }
                        },
                        dismissButton = { TextButton(onClick = { showAddressDialog = false }) { Text("Hủy") } }
                    )
                }
            }
        }
    }
}
