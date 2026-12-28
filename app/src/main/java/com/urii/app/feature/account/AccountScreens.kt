package com.urii.app.feature.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.urii.app.core.datastore.SessionUser
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiMonoStyle
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.AvailableVouchersResponse
import com.urii.app.data.CreateReviewRequest
import com.urii.app.data.EligibleReviewOrderDto
import com.urii.app.data.NotificationDto
import com.urii.app.data.ProvinceDto
import com.urii.app.data.ProvinceWardDto
import com.urii.app.data.ReviewDto
import com.urii.app.data.UpdateProfileRequest
import com.urii.app.data.UriiRepository
import com.urii.app.data.UserVoucherDto
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.feature.auth.GoogleCredentialHelper
import com.urii.app.feature.auth.MobileOAuthBus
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
import java.util.UUID
import javax.inject.Inject

// ==================== ACCOUNT HUB ====================
@Composable
fun AccountHubScreen(
    user: SessionUser?,
    onOpenOrders: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAddressBook: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSavedMaps: () -> Unit,
    onOpenCustomOrders: () -> Unit,
    onOpenVouchers: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMyBlogs: () -> Unit,
    onOpenSavedBlogs: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPixelStudio: () -> Unit,
    onLogout: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Tài khoản")
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(Color(0xFFFFF4F0), Color(0xFFFCE2E6))
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(2.dp, UriiColors.SurfaceCard),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(62.dp)
                    ) {
                        AsyncImage(
                            model = ImageUrlResolver.resolve(user?.avatar),
                            contentDescription = user?.name,
                            error = painterResource(R.drawable.img_avatar_default),
                            placeholder = painterResource(R.drawable.img_avatar_default),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(user?.name ?: "Thành viên Urii", style = MaterialTheme.typography.titleLarge, color = Color(0xFF410000))
                        Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = Color(0xFF5A3B3B))
                    }
                }
            }

            MenuCard(
                iconBg = Color(0xFFFCE8EA),
                iconTint = UriiColors.Primary,
                items = listOf(
                    Triple("Đơn hàng của tôi", Icons.AutoMirrored.Filled.ReceiptLong, onOpenOrders),
                    Triple("Hồ sơ cá nhân", Icons.Filled.Person, onOpenProfile),
                    Triple("Sổ địa chỉ (cục bộ + đồng bộ)", Icons.Filled.LocationOn, onOpenAddressBook),
                    Triple("Voucher của tôi", Icons.Filled.ConfirmationNumber, onOpenVouchers),
                    Triple("Thông báo", Icons.Filled.Notifications, onOpenNotifications)
                )
            )
            MenuCard(
                iconBg = Color(0xFFFDF3D7),
                iconTint = Color(0xFF7A4B00),
                items = listOf(
                    Triple("Sản phẩm yêu thích", Icons.Filled.Favorite, onOpenFavorites),
                    Triple("Map đã lưu", Icons.Filled.Bookmark, onOpenSavedMaps),
                    Triple("Lịch sử Custom Order", Icons.Filled.AutoAwesome, onOpenCustomOrders),
                    Triple("Đánh giá của tôi", Icons.Filled.RateReview, onOpenReviews)
                )
            )
            MenuCard(
                iconBg = Color(0xFFEFEAFD),
                iconTint = Color(0xFF4A3B7A),
                items = listOf(
                    Triple("Blog của tôi", Icons.AutoMirrored.Filled.MenuBook, onOpenMyBlogs),
                    Triple("Bài viết đã lưu", Icons.Filled.Bookmark, onOpenSavedBlogs),
                    Triple("Urii Pixel Studio (Offline)", Icons.Filled.VideogameAsset, onOpenPixelStudio)
                )
            )
            MenuCard(
                iconBg = Color(0xFFE5F1FD),
                iconTint = Color(0xFF1E5082),
                items = listOf(
                    Triple("Trung tâm hỗ trợ & Chat AI", Icons.Filled.Forum, onOpenSupport),
                    Triple("Giới thiệu & Chính sách", Icons.Filled.Info, onOpenAbout)
                )
            )

            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                color = Color(0xFFFCE8EA),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                    .clickable(onClick = onLogout)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = UriiColors.Primary, modifier = Modifier.size(20.dp))
                    Text("  Đăng xuất", style = MaterialTheme.typography.labelLarge, color = UriiColors.Primary)
                }
            }
        }
    }
}

@Composable
private fun MenuCard(
    iconBg: Color,
    iconTint: Color,
    items: List<Triple<String, ImageVector, () -> Unit>>
) {
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = UriiColors.SurfaceCard,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, UriiColors.OutlineVariant.copy(alpha = 0.85f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            items.forEachIndexed { idx, (label, icon, action) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = action)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                        color = iconBg,
                        modifier = Modifier.size(36.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(icon, null, tint = iconTint, modifier = Modifier.size(19.dp))
                        }
                    }
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurface, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = UriiColors.OnSurfaceVariant)
                }
                if (idx < items.lastIndex) HorizontalDivider(color = UriiColors.OutlineVariant.copy(alpha = 0.7f), modifier = Modifier.padding(horizontal = 14.dp))
            }
        }
    }
}

// ==================== SHARED ACCOUNT VIEWMODEL ====================
data class AccountState(
    val loading: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val addresses: List<SavedAddress> = emptyList(),
    val provinces: List<ProvinceDto> = emptyList(),
    val wards: List<ProvinceWardDto> = emptyList(),
    val myVouchers: List<UserVoucherDto> = emptyList(),
    val availableVouchers: AvailableVouchersResponse = AvailableVouchersResponse(),
    val myReviews: List<ReviewDto> = emptyList(),
    val eligibleOrders: List<EligibleReviewOrderDto> = emptyList(),
    val notifications: List<NotificationDto> = emptyList()
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository,
    val sessionStore: SessionStore,
    private val addressStore: AddressBookLocalStore
) : ViewModel() {
    private val _state = MutableStateFlow(AccountState())
    val state: StateFlow<AccountState> = _state.asStateFlow()

    fun exchangeFacebookLinkTicket(ticket: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            when (val res = authRepository.exchangeMobileOAuthTicket(ticket)) {
                is ApiResult.Success -> _state.update {
                    it.copy(loading = false, toast = "Liên kết tài khoản Facebook thành công!")
                }
                is ApiResult.Error -> _state.update {
                    it.copy(loading = false, toast = res.message)
                }
            }
        }
    }

    fun showToast(message: String) {
        _state.update { it.copy(toast = message) }
    }

    fun updateProfile(name: String, phone: String, birth: String, address: String, interests: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val req = UpdateProfileRequest(
                name = name.trim().ifBlank { null },
                phone = phone.trim().ifBlank { null },
                birth = birth.trim().ifBlank { null },
                address = address.trim().ifBlank { null },
                interests = interests.trim().ifBlank { null }
            )
            when (val res = repo.updateProfile(req)) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, toast = "Đã cập nhật hồ sơ!") }
                is ApiResult.Error -> _state.update { it.copy(loading = false, toast = res.message) }
            }
        }
    }

    fun loadAddresses() {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        if (uid.isBlank()) return
        viewModelScope.launch {
            val local = addressStore.observeAddresses(uid).first()
            val prov = (repo.getProvinces() as? ApiResult.Success)?.data.orEmpty()
            _state.update { it.copy(addresses = local, provinces = prov) }
        }
    }

    fun loadWards(provinceCode: Int) {
        viewModelScope.launch {
            val d = (repo.getProvinceDetail(provinceCode) as? ApiResult.Success)?.data
            _state.update { it.copy(wards = (d?.wards.orEmpty() + d?.districts.orEmpty())) }
        }
    }

    fun saveAddress(addr: SavedAddress) {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        if (uid.isBlank()) return
        viewModelScope.launch {
            addressStore.upsertAddress(uid, addr)
            val updated = addressStore.observeAddresses(uid).first()
            _state.update { it.copy(addresses = updated, toast = "Đã lưu địa chỉ!") }
            val def = updated.firstOrNull { it.isDefault }
            if (def != null) {
                repo.updateProfile(UpdateProfileRequest(address = def.fullAddress))
            }
        }
    }

    fun deleteAddress(id: String) {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        if (uid.isBlank()) return
        viewModelScope.launch {
            addressStore.deleteAddress(uid, id)
            _state.update { it.copy(addresses = addressStore.observeAddresses(uid).first()) }
        }
    }

    fun loadVouchers() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val mineJob = async { repo.getMyVouchers() }
            val availJob = async { repo.getAvailableVouchers() }
            _state.update {
                it.copy(
                    loading = false,
                    myVouchers = (mineJob.await() as? ApiResult.Success)?.data.orEmpty(),
                    availableVouchers = (availJob.await() as? ApiResult.Success)?.data ?: AvailableVouchersResponse()
                )
            }
        }
    }

    fun claimVoucher(id: String) {
        viewModelScope.launch {
            when (val r = repo.claimVoucher(id)) {
                is ApiResult.Success -> { _state.update { it.copy(toast = r.data) }; loadVouchers() }
                is ApiResult.Error -> _state.update { it.copy(toast = r.message) }
            }
        }
    }

    fun claimAllVouchers() {
        viewModelScope.launch {
            when (val r = repo.claimAllVouchers()) {
                is ApiResult.Success -> { _state.update { it.copy(toast = r.data) }; loadVouchers() }
                is ApiResult.Error -> _state.update { it.copy(toast = r.message) }
            }
        }
    }

    fun loadReviews() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val mJob = async { repo.getMyReviews() }
            val eJob = async { repo.getEligibleReviewOrders() }
            _state.update {
                it.copy(
                    loading = false,
                    myReviews = (mJob.await() as? ApiResult.Success)?.data.orEmpty(),
                    eligibleOrders = (eJob.await() as? ApiResult.Success)?.data.orEmpty()
                )
            }
        }
    }

    fun submitReview(orderId: String, productId: String, rating: Int, content: String) {
        viewModelScope.launch {
            when (val r = repo.createReview(CreateReviewRequest(orderId, productId, rating, content))) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Cảm ơn bạn đã đánh giá!") }; loadReviews() }
                is ApiResult.Error -> _state.update { it.copy(toast = r.message) }
            }
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val r = repo.getMyNotifications()) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, notifications = r.data) }
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = r.message) }
            }
        }
    }

    fun markRead(id: String) {
        viewModelScope.launch {
            repo.markNotificationRead(id)
            loadNotifications()
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repo.markAllNotificationsRead()
            loadNotifications()
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun ProfileEditScreen(onBack: () -> Unit, onShowMessage: (String) -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by viewModel.sessionStore.currentUser.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val pendingOAuthEvent by MobileOAuthBus.pendingEvent.collectAsStateWithLifecycle()
    var name by remember(user?.id) { mutableStateOf(user?.name.orEmpty()) }
    var phone by remember(user?.id) { mutableStateOf(user?.phone.orEmpty()) }
    var birth by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var interests by remember { mutableStateOf("") }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }
    LaunchedEffect(pendingOAuthEvent) {
        val event = pendingOAuthEvent ?: return@LaunchedEffect
        if (event.provider == "facebook") {
            MobileOAuthBus.consume()
            viewModel.exchangeFacebookLinkTicket(event.ticket)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Hồ sơ cá nhân", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            UriiFormField(name, { name = it }, "Họ và tên", "Nguyễn Minh Anh")
            UriiFormField(phone, { phone = it }, "Số điện thoại", "0901234567")
            UriiFormField(birth, { birth = it }, "Ngày sinh (DD/MM/YYYY)", "20/05/2003")
            UriiFormField(address, { address = it }, "Địa chỉ mặc định", "Số nhà, đường, phường/xã, tỉnh/thành")
            UriiFormField(interests, { interests = it }, "Sở thích sáng tạo", "Perler beads, anime, pixel art...")
            UriiPrimaryButton("Lưu thay đổi", onClick = {
                viewModel.updateProfile(name, phone, birth, address, interests)
            }, loading = state.loading)

            Spacer(Modifier.height(4.dp))
            Text("Tài khoản liên kết", style = MaterialTheme.typography.titleMedium, color = UriiColors.OnSurface)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = UriiColors.SurfaceCard,
                shadowElevation = 2.dp,
                border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !state.loading) {
                            val token = viewModel.sessionStore.getToken()
                            if (token.isNullOrBlank()) {
                                viewModel.showToast("Vui lòng đăng nhập lại để liên kết Facebook.")
                            } else if (!GoogleCredentialHelper.launchFacebookLinkBrowserOAuth(context, token)) {
                                viewModel.showToast("Không tìm thấy trình duyệt để liên kết Facebook.")
                            }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_facebook_logo),
                        contentDescription = "Facebook",
                        modifier = Modifier.size(26.dp)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Liên kết Facebook", style = MaterialTheme.typography.titleSmall, color = UriiColors.OnSurface)
                        Text(
                            "Liên kết để đăng nhập nhanh bằng Facebook lần sau",
                            style = MaterialTheme.typography.bodySmall,
                            color = UriiColors.OnSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = UriiColors.OnSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressBookScreen(onBack: () -> Unit, onShowMessage: (String) -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by viewModel.sessionStore.currentUser.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadAddresses() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Sổ địa chỉ", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            if (state.addresses.isEmpty()) {
                item { UriiEmptyView("Chưa có địa chỉ nào được lưu. Địa chỉ mặc định sẽ đồng bộ với hồ sơ Backend.") }
            }
            items(state.addresses, key = { it.id }) { a ->
                Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, border = BorderStroke(1.dp, if (a.isDefault) UriiColors.Primary else UriiColors.OutlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(a.receiverName, style = MaterialTheme.typography.titleMedium)
                                if (a.isDefault) UriiStatusBadge("Mặc định")
                            }
                            Text(a.phone, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            Text(a.fullAddress, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { viewModel.deleteAddress(a.id) }) {
                            Icon(Icons.Filled.DeleteOutline, "Xóa", tint = UriiColors.Error)
                        }
                    }
                }
            }
            item {
                UriiPrimaryButton("+ Thêm địa chỉ mới", onClick = { showAdd = true })
            }
        }
    }

    if (showAdd) {
        var rName by remember { mutableStateOf(user?.name.orEmpty()) }
        var rPhone by remember { mutableStateOf(user?.phone.orEmpty()) }
        var detail by remember { mutableStateOf("") }
        var selectedProv by remember { mutableStateOf<ProvinceDto?>(null) }
        var selectedWard by remember { mutableStateOf<ProvinceWardDto?>(null) }
        var provExpanded by remember { mutableStateOf(false) }
        var wardExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Thêm địa chỉ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    UriiFormField(rName, { rName = it }, "Người nhận", "")
                    UriiFormField(rPhone, { rPhone = it }, "Số điện thoại", "")
                    ExposedDropdownMenuBox(expanded = provExpanded, onExpandedChange = { provExpanded = it }) {
                        OutlinedTextField(
                            value = selectedProv?.name ?: "Chọn Tỉnh / Thành",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(provExpanded) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = provExpanded, onDismissRequest = { provExpanded = false }) {
                            state.provinces.forEach { p ->
                                DropdownMenuItem(text = { Text(p.name) }, onClick = {
                                    selectedProv = p; selectedWard = null; provExpanded = false; viewModel.loadWards(p.code)
                                })
                            }
                        }
                    }
                    if (state.wards.isNotEmpty()) {
                        ExposedDropdownMenuBox(expanded = wardExpanded, onExpandedChange = { wardExpanded = it }) {
                            OutlinedTextField(
                                value = selectedWard?.name ?: "Chọn Phường / Xã / Quận",
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(wardExpanded) },
                                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = wardExpanded, onDismissRequest = { wardExpanded = false }) {
                                state.wards.forEach { w ->
                                    DropdownMenuItem(text = { Text(w.name) }, onClick = { selectedWard = w; wardExpanded = false })
                                }
                            }
                        }
                    }
                    UriiFormField(detail, { detail = it }, "Số nhà, tên đường", "")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = rName.isNotBlank() && rPhone.isNotBlank() && detail.isNotBlank(),
                    onClick = {
                        val full = listOfNotNull(detail.trim(), selectedWard?.name, selectedProv?.name).joinToString(", ")
                        viewModel.saveAddress(SavedAddress(UUID.randomUUID().toString(), rName.trim(), rPhone.trim(), detail.trim(), selectedWard?.name.orEmpty(), selectedProv?.name.orEmpty(), full, isDefault = state.addresses.isEmpty()))
                        showAdd = false
                    }
                ) { Text("Lưu", color = UriiColors.Primary) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } }
        )
    }
}

@Composable
fun VouchersScreen(onBack: () -> Unit, onShowMessage: (String) -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadVouchers() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Voucher của tôi", onBack = onBack)
        if (state.loading) UriiLoadingView()
        else LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val unclaimed = state.availableVouchers.unclaimedVouchers.ifEmpty { state.availableVouchers.vouchers }
            if (unclaimed.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Voucher có thể nhận", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = viewModel::claimAllVouchers) { Text("Nhận tất cả", color = UriiColors.Primary) }
                    }
                }
                items(unclaimed, key = { "u_${it.id}" }) { v ->
                    Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${v.code} • ${v.name}", style = MaterialTheme.typography.labelLarge, color = UriiColors.OnCream)
                                Text(v.description ?: "Đơn tối thiểu ${CurrencyFormatter.formatVnd(v.minOrder)}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnCream.copy(alpha = 0.8f))
                            }
                            TextButton(onClick = { viewModel.claimVoucher(v.id) }) { Text("Lưu", color = UriiColors.Primary) }
                        }
                    }
                }
            }
            item { Text("Kho voucher của bạn (${state.myVouchers.size})", style = MaterialTheme.typography.titleMedium) }
            if (state.myVouchers.isEmpty()) item { UriiEmptyView("Bạn chưa lưu voucher nào.") }
            itemsIndexed(state.myVouchers, key = { idx, it -> "m_${idx}_${it.id.orEmpty()}_${it.voucherId}_${it.code}" }) { _, uv ->
                val v = uv.asVoucher
                Surface(shape = RoundedCornerShape(20.dp), color = UriiColors.SurfaceCard, shadowElevation = 2.dp, border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(v.code, style = UriiMonoStyle, color = UriiColors.Primary)
                            Text(v.name, style = MaterialTheme.typography.labelLarge)
                            Text("Đơn từ ${CurrencyFormatter.formatVnd(v.minOrder)}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                        }
                        UriiStatusBadge(
                            if (uv.isUsed) "Đã dùng" else "Sẵn sàng",
                            if (uv.isUsed) UriiColors.SurfaceContainer else UriiColors.SuccessContainer,
                            if (uv.isUsed) UriiColors.OnSurfaceVariant else UriiColors.OnSuccessContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MyReviewsScreen(onBack: () -> Unit, onShowMessage: (String) -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var reviewing by remember { mutableStateOf<EligibleReviewOrderDto?>(null) }
    LaunchedEffect(Unit) { viewModel.loadReviews() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Đánh giá của tôi", onBack = onBack)
        if (state.loading) UriiLoadingView()
        else LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.eligibleOrders.isNotEmpty()) {
                item { Text("Chờ đánh giá (${state.eligibleOrders.size})", style = MaterialTheme.typography.titleMedium) }
                itemsIndexed(state.eligibleOrders, key = { idx, it -> "e_${idx}_${it.orderId}_${it.productId}_${it.variantName.orEmpty()}" }) { _, e ->
                    Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.productName.ifBlank { e.productId }, style = MaterialTheme.typography.labelLarge)
                                Text("Đơn ${e.orderId}", style = UriiMonoStyle)
                            }
                            TextButton(onClick = { reviewing = e }) { Text("Đánh giá", color = UriiColors.Primary) }
                        }
                    }
                }
            }
            item { Text("Đã đánh giá (${state.myReviews.size})", style = MaterialTheme.typography.titleMedium) }
            if (state.myReviews.isEmpty()) item { UriiEmptyView("Bạn chưa có đánh giá nào.") }
            items(state.myReviews, key = { it.id }) { r ->
                Surface(shape = RoundedCornerShape(20.dp), color = UriiColors.SurfaceCard, shadowElevation = 2.dp, border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(r.productName ?: r.productId, style = MaterialTheme.typography.labelLarge)
                        Text("★".repeat(r.rating.coerceIn(1, 5)), color = Color(0xFFE6A100))
                        Text(r.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    reviewing?.let { target ->
        var rating by remember { mutableIntStateOf(5) }
        var content by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reviewing = null },
            title = { Text("Đánh giá ${target.productName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            Text(if (star <= rating) "★" else "☆", color = Color(0xFFE6A100), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.clickable { rating = star })
                        }
                    }
                    UriiFormField(content, { content = it }, "Nhận xét", "Chia sẻ cảm nhận về sản phẩm...")
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.submitReview(target.orderId, target.productId, rating, content); reviewing = null }) {
                    Text("Gửi đánh giá", color = UriiColors.Primary)
                }
            },
            dismissButton = { TextButton(onClick = { reviewing = null }) { Text("Đóng") } }
        )
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadNotifications() }
    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Thông báo", onBack = onBack, actions = {
            TextButton(onClick = viewModel::markAllRead) { Text("Đọc hết", color = UriiColors.Primary) }
        })
        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, viewModel::loadNotifications)
            state.notifications.isEmpty() -> UriiEmptyView("Bạn chưa có thông báo nào.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.notifications, key = { it.id }) { n ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (n.isRead) UriiColors.SurfaceCard else UriiColors.PrimaryContainer,
                        shadowElevation = 2.dp,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clickable { if (!n.isRead) viewModel.markRead(n.id) }
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title ?: n.typeId, style = MaterialTheme.typography.labelLarge)
                            Text(n.message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutPoliciesScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Giới thiệu & Chính sách", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = painterResource(R.drawable.urii_logo_full),
                contentDescription = "Urii",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 200.dp)
                    .fillMaxWidth()
                    .height(118.dp)
                    .align(Alignment.CenterHorizontally)
            )
            Text("Urii — Ủi cả thế giới", style = MaterialTheme.typography.headlineMedium, color = UriiColors.Primary)
            Text("Nền tảng thương mại điện tử hạt nhựa ủi Perler Beads, kit DIY thủ công, thư viện map mẫu và công cụ tạo bản đồ hạt từ ảnh dành cho người yêu sáng tạo tại Việt Nam.", style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(color = UriiColors.OutlineVariant)
            Text("Chính sách quyền riêng tư & Dữ liệu", style = MaterialTheme.typography.titleMedium)
            Text("• Mọi thông tin tài khoản, đơn hàng và lịch sử tương tác được bảo mật qua HTTPS/JWT.\n• Yêu cầu xóa tài khoản/dữ liệu cá nhân: gửi email tới uriiuicathegioi@gmail.com (xử lý trong 7 ngày làm việc).", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
            Text("Chính sách vận chuyển & đổi trả", style = MaterialTheme.typography.titleMedium)
            Text("• Miễn phí vận chuyển cho đơn từ 200.000₫.\n• Phí ship tiêu chuẩn: 30.000₫.\n• Hỗ trợ hủy đơn khi đang chờ xác nhận/lấy hàng và trả hàng hoàn tiền khi đơn đã giao thành công kèm ảnh/video minh chứng.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
        }
    }
}
