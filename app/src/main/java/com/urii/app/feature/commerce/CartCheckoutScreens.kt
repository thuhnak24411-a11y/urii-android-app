package com.urii.app.feature.commerce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.ClipEntry
import android.content.ClipData
import androidx.compose.runtime.rememberCoroutineScope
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
import com.urii.app.core.network.NetworkConfig
import com.urii.app.data.CartItemDto
import com.urii.app.data.CreateOrderItemDto
import com.urii.app.data.CreateOrderRequest
import com.urii.app.data.OrderAddressDto
import com.urii.app.data.OrderPaymentInfoDto
import com.urii.app.data.OrderPaymentSummaryDto
import com.urii.app.data.OrderShippingDto
import com.urii.app.data.OrderVoucherAppliedDto
import com.urii.app.data.UriiRepository
import com.urii.app.data.VoucherDto
import com.urii.app.feature.auth.NoticeTone
import com.urii.app.feature.auth.UriiBannerNotice
import com.urii.app.feature.auth.UriiFormField
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

const val FREE_SHIPPING_THRESHOLD = 200_000L
const val STANDARD_SHIPPING_FEE = 30_000L

// ==================== CART ====================
data class CartUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val items: List<CartItemDto> = emptyList(),
    val toast: String? = null
)

@HiltViewModel
class CartViewModel @Inject constructor(private val repo: UriiRepository) : ViewModel() {
    private val _state = MutableStateFlow(CartUiState())
    val state: StateFlow<CartUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val res = repo.getCart()) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, items = res.data.items) }
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = res.message) }
            }
        }
    }

    fun updateItem(item: CartItemDto, quantity: Int? = null, selected: Boolean? = null) {
        viewModelScope.launch {
            when (val res = repo.updateCartItem(item.itemId, quantity, selected)) {
                is ApiResult.Success -> _state.update { it.copy(items = res.data.items) }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun removeItem(itemId: String) {
        viewModelScope.launch {
            when (val res = repo.removeCartItem(itemId)) {
                is ApiResult.Success -> _state.update { it.copy(items = res.data.items) }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun CartScreen(
    onBack: () -> Unit,
    onCheckout: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenProduct: (String) -> Unit = {},
    viewModel: CartViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    val selectedItems = state.items.filter { it.selected }
    val subtotal = selectedItems.sumOf { it.effectivePrice * it.quantity }
    val progress = (subtotal.toFloat() / FREE_SHIPPING_THRESHOLD.toFloat()).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(title = "Giỏ hàng (${state.items.sumOf { it.quantity }})", onBack = onBack)

        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, viewModel::load)
            state.items.isEmpty() -> UriiEmptyView("Giỏ hàng của bạn đang trống.", actionLabel = "Quay lại mua sắm", onAction = onBack)
            else -> {
                Surface(color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = UriiSpacing.PageMargin, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (subtotal >= FREE_SHIPPING_THRESHOLD) "Chúc mừng! Đơn hàng được miễn phí vận chuyển."
                            else "Mua thêm ${CurrencyFormatter.formatVnd(FREE_SHIPPING_THRESHOLD - subtotal)} để được Freeship!",
                            style = MaterialTheme.typography.labelMedium,
                            color = UriiColors.OnCream
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = UriiColors.Primary,
                            trackColor = UriiColors.SurfaceCard,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(UriiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.items, key = { it.itemId }) { item ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = UriiColors.SurfaceCard,
                            shadowElevation = 2.dp,
                            border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = item.selected,
                                    onCheckedChange = { viewModel.updateItem(item, selected = it) },
                                    colors = CheckboxDefaults.colors(checkedColor = UriiColors.Primary)
                                )
                                AsyncImage(
                                    model = ImageUrlResolver.resolve(item.image),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    error = painterResource(R.drawable.urii_logo_mark),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(UriiColors.SurfaceContainer, MaterialTheme.shapes.small)
                                        .clickable { onOpenProduct(item.productId) }
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable { onOpenProduct(item.productId) }
                                    )
                                    if (!item.variantName.isNullOrBlank()) {
                                        Text(item.variantName, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                    }
                                    Text(CurrencyFormatter.formatVnd(item.effectivePrice), style = MaterialTheme.typography.titleMedium, color = UriiColors.Primary)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { if (item.quantity > 1) viewModel.updateItem(item, quantity = item.quantity - 1) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Filled.Remove, "Giảm", modifier = Modifier.size(16.dp))
                                        }
                                        Text("${item.quantity}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 6.dp))
                                        IconButton(onClick = { viewModel.updateItem(item, quantity = item.quantity + 1) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Filled.Add, "Tăng", modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = { viewModel.removeItem(item.itemId) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Filled.DeleteOutline, "Xóa", tint = UriiColors.Error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(color = UriiColors.SurfaceCard, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(UriiSpacing.PageMargin),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Tạm tính (${selectedItems.sumOf { it.quantity }} sp)", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            Text(CurrencyFormatter.formatVnd(subtotal), style = MaterialTheme.typography.titleLarge, color = UriiColors.Primary)
                        }
                        UriiPrimaryButton(
                            text = "Thanh toán",
                            enabled = selectedItems.isNotEmpty(),
                            onClick = onCheckout,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// ==================== CHECKOUT ====================
data class CheckoutUiState(
    val loading: Boolean = true,
    val submitting: Boolean = false,
    val error: String? = null,
    val items: List<CartItemDto> = emptyList(),
    val vouchers: List<VoucherDto> = emptyList(),
    val savedAddresses: List<SavedAddress> = emptyList(),
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val paymentMethod: String = "cod", // cod | bank_transfer
    val selectedShippingVoucher: VoucherDto? = null,
    val selectedDiscountVoucher: VoucherDto? = null,
    val createdCodOrderSlug: String? = null,
    val createdQrOrderId: String? = null
)

@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val sessionStore: SessionStore,
    private val addressStore: AddressBookLocalStore
) : ViewModel() {
    private val _state = MutableStateFlow(CheckoutUiState())
    val state: StateFlow<CheckoutUiState> = _state.asStateFlow()
    private var codKey: String = UUID.randomUUID().toString()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val user = sessionStore.currentUser.value
            val cartRes = repo.getCart()
            if (cartRes is ApiResult.Error) {
                _state.update { it.copy(loading = false, error = cartRes.message) }
                return@launch
            }
            val selected = (cartRes as ApiResult.Success).data.items.filter { it.selected }
            val vRes = repo.getAvailableVouchersToUse()
            val vouchers = (vRes as? ApiResult.Success)?.data?.map { it.asVoucher }.orEmpty()
            val addrs = user?.id?.takeIf { it.isNotBlank() }?.let { addressStore.observeAddresses(it).first() }.orEmpty()
            val defAddr = addrs.firstOrNull { it.isDefault } ?: addrs.firstOrNull()
            _state.update {
                it.copy(
                    loading = false,
                    items = selected,
                    vouchers = vouchers,
                    savedAddresses = addrs,
                    name = defAddr?.receiverName ?: user?.name.orEmpty(),
                    phone = defAddr?.phone ?: user?.phone.orEmpty(),
                    address = defAddr?.fullAddress.orEmpty()
                )
            }
        }
    }

    fun onName(v: String) = _state.update { it.copy(name = v, error = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v, error = null) }
    fun onAddress(v: String) = _state.update { it.copy(address = v, error = null) }
    fun onNote(v: String) = _state.update { it.copy(note = v) }
    fun onPaymentMethod(m: String) = _state.update { it.copy(paymentMethod = m) }
    fun pickSavedAddress(a: SavedAddress) = _state.update { it.copy(name = a.receiverName, phone = a.phone, address = a.fullAddress, error = null) }

    fun toggleVoucher(v: VoucherDto) {
        _state.update { s ->
            if (v.type == "shipping") {
                s.copy(selectedShippingVoucher = if (s.selectedShippingVoucher?.id == v.id) null else v)
            } else {
                s.copy(selectedDiscountVoucher = if (s.selectedDiscountVoucher?.id == v.id) null else v)
            }
        }
    }

    fun calcDiscount(v: VoucherDto?, subtotal: Long, shippingFee: Long): Long {
        if (v == null || subtotal < v.minOrder) return 0L
        return when (v.type) {
            "shipping" -> minOf(v.discountValue, shippingFee)
            "percent" -> {
                val raw = (subtotal * v.discountValue) / 100L
                val maxD = v.maxDiscount ?: raw
                minOf(raw, maxD, subtotal)
            }
            else -> minOf(v.discountValue, subtotal)
        }
    }

    fun submitOrder() {
        val s = _state.value
        if (s.items.isEmpty()) { _state.update { it.copy(error = "Chưa có sản phẩm nào được chọn.") }; return }
        if (s.name.isBlank() || s.phone.isBlank() || s.address.isBlank()) {
            _state.update { it.copy(error = "Vui lòng điền đầy đủ họ tên, số điện thoại và địa chỉ giao hàng.") }
            return
        }
        val subtotal = s.items.sumOf { it.effectivePrice * it.quantity }
        val baseShip = if (subtotal >= FREE_SHIPPING_THRESHOLD) 0L else STANDARD_SHIPPING_FEE
        val shipDiscount = calcDiscount(s.selectedShippingVoucher, subtotal, baseShip)
        val prodDiscount = calcDiscount(s.selectedDiscountVoucher, subtotal, baseShip)
        val total = (subtotal + baseShip - shipDiscount - prodDiscount).coerceAtLeast(0L)

        val appliedList = buildList {
            s.selectedShippingVoucher?.takeIf { shipDiscount > 0 }?.let {
                add(OrderVoucherAppliedDto(it.id, shipDiscount, it.type))
            }
            s.selectedDiscountVoucher?.takeIf { prodDiscount > 0 }?.let {
                add(OrderVoucherAppliedDto(it.id, prodDiscount, it.type))
            }
        }

        val request = CreateOrderRequest(
            codCheckoutKey = if (s.paymentMethod == "cod" && appliedList.isNotEmpty()) codKey else null,
            userName = s.name.trim(),
            date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
            total = total.toString(),
            note = s.note.trim().ifBlank { null },
            voucher = appliedList.firstOrNull()?.let { OrderVoucherAppliedDto(it.voucherId, shipDiscount + prodDiscount) },
            vouchers = appliedList.takeIf { it.isNotEmpty() },
            items = s.items.map {
                CreateOrderItemDto(
                    productId = it.productId,
                    name = it.displayName,
                    price = it.effectivePrice,
                    quantity = it.quantity,
                    image = it.image.orEmpty(),
                    variantName = it.variantName,
                    variantIndex = it.variantIndex
                )
            },
            payment = OrderPaymentSummaryDto(
                method = s.paymentMethod,
                methodId = s.paymentMethod,
                status = if (s.paymentMethod == "bank_transfer") "Chờ thanh toán" else "Chưa thanh toán",
                statusId = if (s.paymentMethod == "bank_transfer") "awaiting_payment" else "unpaid"
            ),
            shipping = OrderShippingDto(method = "ghtk_standard", methodId = "ghtk_standard", fee = baseShip),
            address = OrderAddressDto(s.name.trim(), s.phone.trim(), s.address.trim())
        )

        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }
            when (val res = repo.createOrder(request)) {
                is ApiResult.Success -> {
                    // Remove ordered items from server cart
                    s.items.forEach { repo.removeCartItem(it.itemId) }
                    codKey = UUID.randomUUID().toString()
                    if (s.paymentMethod == "bank_transfer") {
                        _state.update { it.copy(submitting = false, createdQrOrderId = res.data.id) }
                    } else {
                        _state.update { it.copy(submitting = false, createdCodOrderSlug = res.data.routeSlug) }
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(submitting = false, error = res.message) }
            }
        }
    }
}

@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onOpenOrderDetail: (String) -> Unit,
    onOpenVietQr: (String) -> Unit,
    onOpenAddressBook: () -> Unit = {},
    viewModel: CheckoutViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var submitted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.createdCodOrderSlug) {
        state.createdCodOrderSlug?.let { onOpenOrderDetail(it) }
    }
    LaunchedEffect(state.createdQrOrderId) {
        state.createdQrOrderId?.let { onOpenVietQr(it) }
    }

    val subtotal = state.items.sumOf { it.effectivePrice * it.quantity }
    val baseShip = if (subtotal >= FREE_SHIPPING_THRESHOLD) 0L else STANDARD_SHIPPING_FEE
    val shipDiscount = viewModel.calcDiscount(state.selectedShippingVoucher, subtotal, baseShip)
    val prodDiscount = viewModel.calcDiscount(state.selectedDiscountVoucher, subtotal, baseShip)
    val finalTotal = (subtotal + baseShip - shipDiscount - prodDiscount).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Thanh toán", onBack = onBack)

        when {
            state.loading -> UriiLoadingView()
            state.items.isEmpty() -> UriiEmptyView("Không có sản phẩm nào được chọn để thanh toán.", actionLabel = "Quay lại", onAction = onBack)
            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(UriiSpacing.PageMargin),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    state.error?.let { UriiBannerNotice(it, NoticeTone.ERROR) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Thông tin nhận hàng", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onOpenAddressBook) {
                            Text("+ Quản lý / thêm địa chỉ", color = UriiColors.Primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (state.savedAddresses.isNotEmpty()) {
                        state.savedAddresses.forEach { addr ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (state.address == addr.fullAddress) UriiColors.PrimaryContainer else UriiColors.SurfaceCard,
                                border = BorderStroke(1.dp, if (state.address == addr.fullAddress) UriiColors.Primary else UriiColors.OutlineVariant),
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.pickSavedAddress(addr) }
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("${addr.receiverName} • ${addr.phone}", style = MaterialTheme.typography.labelLarge)
                                    Text(addr.fullAddress, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                }
                            }
                        }
                    }
                    UriiFormField(
                        state.name, viewModel::onName, "Họ tên người nhận *", "Nguyễn Minh Anh",
                        errorText = if (submitted && state.name.isBlank()) "Vui lòng nhập họ tên người nhận" else null
                    )
                    UriiFormField(
                        state.phone, viewModel::onPhone, "Số điện thoại *", "0901234567",
                        errorText = if (submitted && state.phone.isBlank()) "Vui lòng nhập số điện thoại" else null
                    )
                    UriiFormField(
                        state.address, viewModel::onAddress, "Địa chỉ giao hàng *", "Số nhà, đường, phường/xã, tỉnh/thành",
                        errorText = if (submitted && state.address.isBlank()) "Vui lòng nhập địa chỉ giao hàng" else null
                    )
                    UriiFormField(state.note, viewModel::onNote, "Ghi chú (tuỳ chọn)", "Giao giờ hành chính...")

                    if (state.vouchers.isNotEmpty()) {
                        HorizontalDivider(color = UriiColors.OutlineVariant)
                        Text("Voucher (chọn tối đa 1 Freeship + 1 Giảm giá)", style = MaterialTheme.typography.titleMedium)
                        state.vouchers.forEach { v ->
                            val selected = state.selectedShippingVoucher?.id == v.id || state.selectedDiscountVoucher?.id == v.id
                            val eligible = subtotal >= v.minOrder
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) UriiColors.Cream else UriiColors.SurfaceCard,
                                border = BorderStroke(1.dp, if (selected) UriiColors.Primary else UriiColors.OutlineVariant),
                                modifier = Modifier.fillMaxWidth().clickable(enabled = eligible) { viewModel.toggleVoucher(v) }
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${v.code} — ${v.name}", style = MaterialTheme.typography.labelLarge)
                                        Text("Đơn tối thiểu ${CurrencyFormatter.formatVnd(v.minOrder)}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                    }
                                    Checkbox(checked = selected, enabled = eligible, onCheckedChange = { viewModel.toggleVoucher(v) })
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = UriiColors.OutlineVariant)
                    Text("Phương thức thanh toán", style = MaterialTheme.typography.titleMedium)
                    PaymentOptionRow("Thanh toán khi nhận hàng (COD)", "Trả tiền mặt khi nhận đơn", state.paymentMethod == "cod") { viewModel.onPaymentMethod("cod") }
                    PaymentOptionRow("Chuyển khoản VietQR (SePay)", "Xác nhận tự động 24/7", state.paymentMethod == "bank_transfer") { viewModel.onPaymentMethod("bank_transfer") }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = UriiColors.SurfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ví điện tử MoMo", style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurfaceVariant)
                            UriiStatusBadge("Sắp ra mắt", UriiColors.Cream, UriiColors.OnCream)
                        }
                    }

                    HorizontalDivider(color = UriiColors.OutlineVariant)
                    SummaryLine("Tạm tính (${state.items.sumOf { it.quantity }} sp)", CurrencyFormatter.formatVnd(subtotal))
                    SummaryLine("Phí vận chuyển", CurrencyFormatter.formatVnd(baseShip))
                    if (shipDiscount > 0) SummaryLine("Giảm phí ship", "-${CurrencyFormatter.formatVnd(shipDiscount)}")
                    if (prodDiscount > 0) SummaryLine("Giảm giá voucher", "-${CurrencyFormatter.formatVnd(prodDiscount)}")
                    SummaryLine("Tổng thanh toán", CurrencyFormatter.formatVnd(finalTotal), bold = true)
                }

                Surface(color = UriiColors.SurfaceCard, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(UriiSpacing.PageMargin)) {
                        UriiPrimaryButton(
                            text = if (state.paymentMethod == "bank_transfer") "Đặt hàng & lấy mã VietQR" else "Xác nhận đặt hàng",
                            loading = state.submitting,
                            onClick = {
                                submitted = true
                                viewModel.submitOrder()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentOptionRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (selected) UriiColors.PrimaryContainer else UriiColors.SurfaceCard,
        border = BorderStroke(1.dp, if (selected) UriiColors.Primary else UriiColors.OutlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onClick, colors = RadioButtonDefaults.colors(selectedColor = UriiColors.Primary))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium, color = if (bold) UriiColors.Primary else UriiColors.OnSurface)
    }
}

// ==================== VIETQR PAYMENT ====================
data class VietQrUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val payment: OrderPaymentInfoDto? = null,
    val secondsLeft: Long = 0
)

@HiltViewModel
class VietQrViewModel @Inject constructor(private val repo: UriiRepository) : ViewModel() {
    private val _state = MutableStateFlow(VietQrUiState())
    val state: StateFlow<VietQrUiState> = _state.asStateFlow()
    private var pollJob: Job? = null
    private var countdownJob: Job? = null

    fun start(orderId: String) {
        pollJob?.cancel()
        countdownJob?.cancel()
        pollJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val created = repo.createOrderPayment(orderId)
            val info = when (created) {
                is ApiResult.Success -> created.data
                is ApiResult.Error -> {
                    val existing = repo.getOrderPaymentStatus(orderId)
                    if (existing is ApiResult.Success) existing.data
                    else { _state.update { it.copy(loading = false, error = created.message) }; return@launch }
                }
            }
            _state.update { it.copy(loading = false, payment = info, secondsLeft = calcLeft(info.expiresAt)) }

            countdownJob = launch {
                while (_state.value.payment?.statusId == "awaiting_payment") {
                    delay(1000)
                    val expiresAt = _state.value.payment?.expiresAt ?: break
                    _state.update { it.copy(secondsLeft = calcLeft(expiresAt)) }
                }
            }

            while (_state.value.payment?.statusId == "awaiting_payment") {
                delay(4000)
                val poll = repo.getOrderPaymentStatus(orderId)
                if (poll is ApiResult.Success) {
                    _state.update { it.copy(payment = poll.data, secondsLeft = calcLeft(poll.data.expiresAt)) }
                }
            }
            countdownJob?.cancel()
        }
    }

    private fun calcLeft(expiresAt: String): Long = runCatching {
        ((Instant.parse(expiresAt).toEpochMilli() - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
    }.getOrDefault(0L)
}

@Composable
fun VietQrPaymentScreen(
    orderId: String,
    onDoneToOrders: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: VietQrViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(orderId) { viewModel.start(orderId) }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Thanh toán VietQR", onBack = onDoneToOrders)
        when {
            state.loading -> UriiLoadingView(message = "Đang khởi tạo mã VietQR...")
            state.error != null -> {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UriiBannerNotice(
                        "Chưa tạo được mã QR động từ máy chủ (${state.error}). Bạn có thể thử lại hoặc chuyển khoản theo mã cố định bên dưới.",
                        NoticeTone.WARNING
                    )
                    UriiStatusBadge("Chuyển khoản VietQR dự phòng", UriiColors.Cream, UriiColors.OnCream)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = UriiColors.SurfaceCard,
                        shadowElevation = 3.dp,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.urii_fixed_qr),
                            contentDescription = "Mã QR chuyển khoản Urii",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(260.dp).padding(12.dp)
                        )
                    }
                    Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CopyRow("Đơn vị nhận", "URII SHOPPING", null, onShowMessage, clipboard, scope)
                            CopyRow("Nội dung CK (Mã đơn)", orderId, orderId, onShowMessage, clipboard, scope)
                            Text(
                                "Sau khi chuyển khoản ghi đúng nội dung mã đơn hàng, Urii sẽ xác nhận trong ít phút.",
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                        }
                    }
                    UriiPrimaryButton("Thử tải lại mã VietQR động", onClick = { viewModel.start(orderId) })
                    UriiSecondaryButton("Xem đơn hàng của tôi", onClick = onDoneToOrders)
                }
            }
            state.payment != null -> {
                val p = state.payment!!
                val resolvedQrUrl = remember(p) { buildWebVietQrUrl(p) }
                val resolvedBankLabel = remember(p) { resolveVietQrBankName(p.bankCode, p.bankName) }
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (p.statusId) {
                        "paid" -> {
                            Icon(Icons.Filled.CheckCircle, null, tint = UriiColors.Success, modifier = Modifier.size(64.dp))
                            Text("Thanh toán thành công!", style = MaterialTheme.typography.headlineMedium, color = UriiColors.Success)
                            UriiPrimaryButton("Xem đơn hàng của tôi", onClick = onDoneToOrders)
                        }
                        "expired", "cancelled" -> {
                            UriiBannerNotice("Mã thanh toán đã hết hạn hoặc bị hủy.", NoticeTone.WARNING)
                            UriiPrimaryButton("Tạo lại mã VietQR", onClick = { viewModel.start(orderId) })
                            UriiSecondaryButton("Quay lại đơn hàng", onClick = onDoneToOrders)
                        }
                        else -> {
                            val mins = state.secondsLeft / 60
                            val secs = state.secondsLeft % 60
                            UriiStatusBadge("VietQR · SePay • Tự kiểm tra 4s • Còn %02d:%02d".format(mins, secs), UriiColors.Cream, UriiColors.OnCream)
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = UriiColors.SurfaceCard,
                                shadowElevation = 3.dp,
                                border = BorderStroke(1.dp, UriiColors.SoftCardBorder)
                            ) {
                                if (resolvedQrUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = resolvedQrUrl,
                                        contentDescription = "Mã VietQR",
                                        placeholder = painterResource(R.drawable.urii_fixed_qr),
                                        error = painterResource(R.drawable.urii_fixed_qr),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(270.dp).padding(12.dp)
                                    )
                                } else {
                                    androidx.compose.foundation.Image(
                                        painter = painterResource(R.drawable.urii_fixed_qr),
                                        contentDescription = "Mã VietQR Urii",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(270.dp).padding(12.dp)
                                    )
                                }
                            }
                            Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CopyRow("Ngân hàng", resolvedBankLabel, null, onShowMessage, clipboard, scope)
                                    CopyRow(
                                        "Số tài khoản",
                                        p.accountNumber.ifBlank { "Tự động điền khi quét mã QR" },
                                        p.accountNumber.takeIf { it.isNotBlank() },
                                        onShowMessage,
                                        clipboard,
                                        scope
                                    )
                                    if (p.accountName.isNotBlank()) {
                                        CopyRow("Chủ tài khoản", p.accountName, null, onShowMessage, clipboard, scope)
                                    }
                                    CopyRow("Số tiền", CurrencyFormatter.formatVnd(p.amountDue), p.amountDue.toString(), onShowMessage, clipboard, scope)
                                    CopyRow("Nội dung CK", p.paymentCode, p.paymentCode, onShowMessage, clipboard, scope)
                                }
                            }
                            Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.HeroCream, border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Hướng dẫn thanh toán", style = MaterialTheme.typography.titleSmall, color = UriiColors.PrimaryDark)
                                    Text(
                                        "1. Mở ứng dụng Ngân hàng hoặc Ví điện tử hỗ trợ quét mã VietQR.\n" +
                                            "2. Quét mã QR phía trên (hoặc sao chép Số TK, Số tiền và Nội dung CK).\n" +
                                            "3. Giữ nguyên nội dung chuyển khoản để hệ thống tự động xác nhận đơn hàng 24/7.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = UriiColors.OnSurfaceVariant
                                    )
                                }
                            }
                            UriiPrimaryButton("Tôi đã chuyển khoản — Làm mới", onClick = { viewModel.start(orderId) })
                            UriiSecondaryButton("Kiểm tra đơn hàng", onClick = onDoneToOrders)
                        }
                    }
                }
            }
        }
    }
}

private val VIETQR_BANK_NAMES: Map<String, String> = mapOf(
    "970422" to "MB Bank (Ngân hàng Quân Đội)",
    "970436" to "Vietcombank",
    "970415" to "VietinBank",
    "970418" to "BIDV",
    "970405" to "Agribank",
    "970407" to "Techcombank",
    "970432" to "VPBank",
    "970416" to "ACB",
    "970423" to "TPBank",
    "970403" to "Sacombank"
)

private fun resolveVietQrBankName(bankCode: String, bankName: String): String {
    if (bankName.isNotBlank()) return bankName
    val code = bankCode.trim()
    val known = VIETQR_BANK_NAMES[code]
    return when {
        known != null -> "$known ($code)"
        code.isNotBlank() -> code
        else -> "Ngân hàng nội địa (VietQR)"
    }
}

private fun buildWebVietQrUrl(p: OrderPaymentInfoDto): String {
    if (p.qrCodeUrl.isNotBlank()) return p.qrCodeUrl
    val bank = p.bankCode.trim()
    val acc = p.accountNumber.trim()
    if (bank.isBlank() || acc.isBlank()) return ""
    val addInfo = java.net.URLEncoder.encode(p.paymentCode, "UTF-8")
    val accountName = java.net.URLEncoder.encode(p.accountName.trim(), "UTF-8")
    val namePart = if (accountName.isNotBlank()) "&accountName=$accountName" else ""
    return "https://img.vietqr.io/image/$bank-$acc-compact2.png?amount=${p.amountDue}&addInfo=$addInfo$namePart"
}

@Composable
private fun CopyRow(
    label: String,
    value: String,
    copyValue: String?,
    onCopied: (String) -> Unit,
    clipboard: androidx.compose.ui.platform.Clipboard,
    scope: kotlinx.coroutines.CoroutineScope
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
            Text(value, style = UriiMonoStyle, color = UriiColors.OnSurface)
        }
        if (!copyValue.isNullOrBlank()) {
            TextButton(onClick = {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, copyValue)))
                    onCopied("Đã sao chép $label")
                }
            }) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp), tint = UriiColors.Primary)
                Spacer(Modifier.size(4.dp))
                Text("Sao chép", color = UriiColors.Primary)
            }
        }
    }
}
