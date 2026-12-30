package com.urii.app.feature.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import android.content.Intent
import androidx.core.net.toUri
import com.urii.app.core.datastore.UriiSettingsStore
import com.urii.app.core.designsystem.UriiConfirmWarningDialog
import com.urii.app.core.designsystem.UriiStrings
import com.urii.app.core.designsystem.UriiZoomableImageDialog
import com.urii.app.data.VoucherDto
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.graphics.graphicsLayer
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
import com.urii.app.core.datastore.AddressBookLocalStore
import com.urii.app.core.datastore.SavedAddress
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.datastore.SessionUser
import com.urii.app.core.datastore.UriiRewardsStore
import com.urii.app.core.designsystem.DailyCheckInDialog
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
    onOpenPolicies: () -> Unit = {},
    onOpenPixelStudio: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onLogout: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel()
) {
    val rewards by viewModel.rewardsStore.state.collectAsStateWithLifecycle()
    var showCheckIn by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(user?.id) {
        viewModel.rewardsStore.refresh(user?.id)
        if (!user?.id.isNullOrBlank()) {
            viewModel.loadProfileDetails()
            viewModel.syncRewardsFromServer()
        }
    }

    if (showLogoutConfirm) {
        UriiConfirmWarningDialog(
            title = "Đăng xuất khỏi Urii?",
            message = "Bạn sẽ cần đăng nhập lại để xem đơn hàng, giỏ hàng và đồng bộ Xu Urii. Dữ liệu đã lưu trên tài khoản của bạn vẫn an toàn.",
            confirmLabel = "Đăng xuất",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }

    if (showCheckIn) {
        DailyCheckInDialog(
            rewards = rewards,
            rewardForDay = viewModel.rewardsStore::rewardForDay,
            onCheckIn = { viewModel.performDailyCheckIn() },
            onDismiss = { showCheckIn = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(UriiStrings.t("Tài khoản", "Account"))
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clickable gradient member card -> opens ProfileEditScreen
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenProfile)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UriiGradients.WarmCream)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 102.dp)) {
                        // Transparent RGBA character art anchored neatly at bottom-right (no gray box, generous size!)
                        Image(
                            painter = painterResource(R.drawable.bg_character_4),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomEnd,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .height(80.dp)
                                .padding(end = 6.dp)
                                .graphicsLayer(alpha = 0.56f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = UriiColors.SurfaceCard,
                                border = BorderStroke(2.dp, UriiColors.SurfaceCard),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(60.dp)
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
                                Text(user?.name ?: UriiStrings.t("Thành viên Urii", "Urii Member"), style = MaterialTheme.typography.titleLarge, color = UriiColors.PrimaryDark)
                                Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                Text(UriiStrings.t("Xem & sửa hồ sơ →", "View & edit profile →"), style = MaterialTheme.typography.labelSmall, color = UriiColors.Primary)
                            }
                        }
                    }
                    UriiCheckerboardStrip(
                        rows = 1,
                        squareSize = 8.dp,
                        primaryColor = UriiColors.Primary,
                        secondaryColor = UriiColors.Surface
                    )
                }
            }

            // Prominent Xu Urii Card right above "Đơn hàng của tôi" (peeked coin decoration at bottom-right!)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = UriiColors.Cream,
                shadowElevation = 2.dp,
                border = BorderStroke(1.4.dp, UriiColors.Primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { showCheckIn = true }
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.ic_urii_coin),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(92.dp)
                            .graphicsLayer(
                                translationX = 24f,
                                translationY = 26f,
                                alpha = 0.22f
                            )
                    )
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = UriiColors.SurfaceCard,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(R.drawable.ic_urii_coin),
                                    contentDescription = "Xu Urii",
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${rewards.coins} ${UriiStrings.t("Xu Urii", "Urii Coins")}",
                                style = MaterialTheme.typography.titleMedium,
                                color = UriiColors.PrimaryDark
                            )
                            Text(
                                UriiStrings.t("1 xu = 1₫", "1 coin = 1₫"),
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                            Text(
                                UriiStrings.t("Chuỗi điểm danh ${rewards.streak} ngày", "${rewards.streak}-day check-in streak"),
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (rewards.checkedInToday) UriiColors.SuccessContainer else UriiColors.Primary,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { showCheckIn = true }
                        ) {
                            Text(
                                if (rewards.checkedInToday) UriiStrings.t("Đã điểm danh", "Checked in") else UriiStrings.t("Điểm danh", "Check in"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (rewards.checkedInToday) UriiColors.OnSuccessContainer else UriiColors.OnPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            MenuCard(
                iconBg = UriiColors.SoftProductsTile,
                iconTint = UriiColors.Primary,
                items = listOf(
                    Triple(UriiStrings.t("Đơn hàng của tôi", "My Orders"), Icons.AutoMirrored.Filled.ReceiptLong, onOpenOrders),
                    Triple(UriiStrings.t("Hồ sơ cá nhân", "Profile"), Icons.Filled.Person, onOpenProfile),
                    Triple(UriiStrings.t("Sổ địa chỉ", "Address Book"), Icons.Filled.LocationOn, onOpenAddressBook),
                    Triple(UriiStrings.t("Voucher của tôi", "My Vouchers"), Icons.Filled.ConfirmationNumber, onOpenVouchers),
                    Triple(UriiStrings.t("Thông báo", "Notifications"), Icons.Filled.Notifications, onOpenNotifications)
                )
            )
            MenuCard(
                iconBg = UriiColors.SoftMapsTile,
                iconTint = UriiColors.Warning,
                items = listOf(
                    Triple(UriiStrings.t("Sản phẩm yêu thích", "Wishlist"), Icons.Filled.Favorite, onOpenFavorites),
                    Triple(UriiStrings.t("Map đã lưu", "Saved Maps"), Icons.Filled.Bookmark, onOpenSavedMaps),
                    Triple(UriiStrings.t("Lịch sử đặt theo yêu cầu", "Custom Orders"), Icons.Filled.AutoAwesome, onOpenCustomOrders),
                    Triple(UriiStrings.t("Đánh giá của tôi", "My Reviews"), Icons.Filled.RateReview, onOpenReviews)
                )
            )
            MenuCard(
                iconBg = UriiColors.SoftOrderTile,
                iconTint = UriiColors.PrimaryDark,
                items = listOf(
                    Triple(UriiStrings.t("Blog của tôi", "My Blogs"), Icons.AutoMirrored.Filled.MenuBook, onOpenMyBlogs),
                    Triple(UriiStrings.t("Bài viết đã lưu", "Saved Posts"), Icons.Filled.Bookmark, onOpenSavedBlogs),
                    Triple("Urii Game", Icons.Filled.VideogameAsset, onOpenPixelStudio)
                )
            )
            MenuCard(
                iconBg = UriiColors.Cream,
                iconTint = UriiColors.OnSurface,
                items = listOf(
                    Triple(UriiStrings.t("Trung tâm hỗ trợ & Chat AI", "Support & AI Chat"), Icons.Filled.Forum, onOpenSupport),
                    Triple(UriiStrings.t("Giới thiệu về Urii", "About Urii"), Icons.Filled.Info, onOpenAbout),
                    Triple(UriiStrings.t("Chính sách & Điều khoản", "Policies & Terms"), Icons.Filled.VerifiedUser, onOpenPolicies),
                    Triple(UriiStrings.t("Cài đặt", "Settings"), Icons.Filled.Settings, onOpenSettings)
                )
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = UriiColors.PrimaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { showLogoutConfirm = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = UriiColors.Primary, modifier = Modifier.size(20.dp))
                    Text("  ${UriiStrings.t("Đăng xuất", "Log out")}", style = MaterialTheme.typography.labelLarge, color = UriiColors.Primary)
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
                        Box(contentAlignment = Alignment.Center) {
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
    val notifications: List<NotificationDto> = emptyList(),
    val remoteProfile: com.urii.app.data.remote.dto.AuthUserDto? = null
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository,
    val sessionStore: SessionStore,
    private val addressStore: AddressBookLocalStore,
    val rewardsStore: UriiRewardsStore,
    val settingsStore: UriiSettingsStore
) : ViewModel() {
    private val _state = MutableStateFlow(AccountState())
    val state: StateFlow<AccountState> = _state.asStateFlow()

    fun syncRewardsFromServer() {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        if (uid.isBlank()) return
        viewModelScope.launch {
            val res = repo.getMyRewards()
            if (res is ApiResult.Success) {
                val r = res.data
                rewardsStore.applyServerSnapshot(
                    userId = uid,
                    coins = r.coins,
                    streak = r.streak,
                    checkedInToday = r.checkedInToday,
                    nextCheckInReward = r.nextCheckInReward,
                    dailyGameCoinsEarned = r.dailyGameCoinsEarned,
                    dailyGameCoinsCap = r.dailyGameCoinsCap
                )
            }
        }
    }

    fun performDailyCheckIn() {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        viewModelScope.launch {
            when (val res = repo.dailyCheckIn()) {
                is ApiResult.Success -> {
                    val r = res.data
                    rewardsStore.applyServerSnapshot(
                        userId = uid,
                        coins = r.coins,
                        streak = r.streak,
                        checkedInToday = r.checkedInToday,
                        nextCheckInReward = r.nextCheckInReward,
                        dailyGameCoinsEarned = r.dailyGameCoinsEarned,
                        dailyGameCoinsCap = r.dailyGameCoinsCap
                    )
                    _state.update { it.copy(toast = r.message.ifBlank { "Điểm danh thành công!" }) }
                }
                is ApiResult.Error -> {
                    // Fallback to local check-in if backend endpoint isn't deployed yet
                    val got = rewardsStore.checkIn(uid)
                    if (got > 0) _state.update { it.copy(toast = "Điểm danh thành công! +$got Xu Urii") }
                }
            }
        }
    }

    fun loadProfileDetails() {
        viewModelScope.launch {
            val res = repo.getMe()
            if (res is ApiResult.Success) {
                val u = res.data
                sessionStore.updateUser(
                    SessionUser(
                        id = (u.id ?: u.mongoId).orEmpty(),
                        name = u.name,
                        email = u.email,
                        role = u.role,
                        phone = u.phone?.takeIf { it.isNotBlank() },
                        avatar = u.avatar?.takeIf { it.isNotBlank() }
                    )
                )
                u.cover?.takeIf { it.isNotBlank() }?.let { settingsStore.setCoverUrlFor(u.id ?: u.mongoId, it) }
                u.bio?.takeIf { it.isNotBlank() }?.let { settingsStore.setBioFor(u.id ?: u.mongoId, it) }
                _state.update { it.copy(remoteProfile = u) }
            }
        }
    }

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

    suspend fun uploadAvatar(context: android.content.Context, uri: android.net.Uri): ApiResult<String> =
        repo.uploadImageUri(context, uri, maxEdge = 800)

    suspend fun uploadCover(context: android.content.Context, uri: android.net.Uri): ApiResult<String> =
        repo.uploadImageUri(context, uri, maxEdge = 1280)

    fun updateAvatarOnly(avatarUrl: String, onFailed: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            when (val res = repo.updateProfile(UpdateProfileRequest(avatar = avatarUrl.trim()))) {
                is ApiResult.Success -> _state.update {
                    it.copy(loading = false, remoteProfile = res.data, toast = "Đã lưu ảnh đại diện!")
                }
                is ApiResult.Error -> {
                    onFailed()
                    _state.update { it.copy(loading = false, toast = res.message) }
                }
            }
        }
    }

    fun updateCoverOnly(coverUrl: String) {
        val cleaned = coverUrl.trim()
        val uid = sessionStore.currentUser.value?.id
        settingsStore.setCoverUrlFor(uid, cleaned)
        viewModelScope.launch {
            when (val res = repo.updateProfile(UpdateProfileRequest(cover = cleaned))) {
                is ApiResult.Success -> {
                    val savedUid = (res.data.id ?: res.data.mongoId ?: uid).orEmpty()
                    val savedCover = res.data.cover?.takeIf { it.isNotBlank() } ?: cleaned
                    settingsStore.setCoverUrlFor(savedUid, savedCover)
                    _state.update { it.copy(remoteProfile = res.data, toast = UriiStrings.t("Đã lưu ảnh bìa vào tài khoản!", "Cover photo saved to account!")) }
                }
                is ApiResult.Error -> _state.update { it.copy(toast = UriiStrings.t("Đã lưu tạm trên máy (${res.message})", "Saved locally (${res.message})")) }
            }
        }
    }

    fun updateProfile(
        name: String,
        phone: String,
        birth: String,
        address: String,
        interests: String,
        gender: String? = null,
        avatar: String? = null,
        bio: String? = null,
        cover: String? = null
    ) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val normalizedBirth = normalizeBirthInput(birth)
            val normalizedGender = gender?.let { normalizeGenderToApi(it) }
            val req = UpdateProfileRequest(
                name = name.trim().ifBlank { null },
                phone = phone.trim().ifBlank { null },
                birth = normalizedBirth.ifBlank { null },
                address = address.trim().ifBlank { null },
                interests = interests.trim().ifBlank { null },
                gender = normalizedGender?.takeIf { it.isNotBlank() },
                avatar = avatar?.trim()?.ifBlank { null },
                bio = bio?.trim()?.ifBlank { null },
                cover = cover?.trim()?.ifBlank { null }
            )
            when (val res = repo.updateProfile(req)) {
                is ApiResult.Success -> {
                    val savedUid = (res.data.id ?: res.data.mongoId ?: sessionStore.currentUser.value?.id).orEmpty()
                    val savedCover = res.data.cover?.takeIf { it.isNotBlank() } ?: cover?.trim().orEmpty()
                    if (savedCover.isNotBlank()) settingsStore.setCoverUrlFor(savedUid, savedCover)
                    res.data.bio?.takeIf { it.isNotBlank() }?.let { settingsStore.setBioFor(savedUid, it) }
                    _state.update {
                        it.copy(loading = false, remoteProfile = res.data, toast = UriiStrings.t("Đã cập nhật hồ sơ thành công!", "Profile updated successfully!"))
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(loading = false, toast = res.message) }
            }
        }
    }

    fun loadAddresses() {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        if (uid.isBlank()) return
        viewModelScope.launch {
            val provJob = async { repo.getProvinces() }
            val remoteRes = repo.getMyAddresses()
            val list = if (remoteRes is ApiResult.Success && remoteRes.data.addresses.isNotEmpty()) {
                val mapped = remoteRes.data.addresses.map {
                    SavedAddress(
                        id = it.id,
                        receiverName = it.receiverName,
                        phone = it.phone,
                        detail = it.detail,
                        ward = it.ward,
                        province = it.province,
                        fullAddress = it.fullAddress,
                        isDefault = it.isDefault
                    )
                }
                addressStore.saveAddresses(uid, mapped)
                mapped
            } else {
                val local = addressStore.observeAddresses(uid).first().toMutableList()
                if (local.isEmpty()) {
                    val meRes = repo.getMe()
                    if (meRes is ApiResult.Success) {
                        val me = meRes.data
                        _state.update { it.copy(remoteProfile = me) }
                        val remoteAddr = me.address?.trim().orEmpty()
                        if (remoteAddr.isNotBlank()) {
                            val seeded = SavedAddress(
                                id = "backend-default-$uid",
                                receiverName = me.name.ifBlank { sessionStore.currentUser.value?.name.orEmpty() },
                                phone = me.phone.orEmpty(),
                                detail = remoteAddr,
                                ward = "",
                                province = "",
                                fullAddress = remoteAddr,
                                isDefault = true
                            )
                            addressStore.upsertAddress(uid, seeded)
                            local.add(seeded)
                        }
                    }
                    // Also seed unique addresses already used in past orders (checkout addresses!)
                    val ordersRes = repo.getMyOrders()
                    if (ordersRes is ApiResult.Success) {
                        val existingFulls = local.map { it.fullAddress.trim().lowercase() }.toMutableSet()
                        ordersRes.data.mapNotNull { it.address }.forEachIndexed { idx, oa ->
                            val full = oa.address.trim()
                            if (full.isNotBlank() && existingFulls.add(full.lowercase())) {
                                val seeded = SavedAddress(
                                    id = "order-addr-$uid-$idx",
                                    receiverName = oa.name.ifBlank { sessionStore.currentUser.value?.name.orEmpty() },
                                    phone = oa.phone,
                                    detail = full,
                                    ward = "",
                                    province = "",
                                    fullAddress = full,
                                    isDefault = local.isEmpty()
                                )
                                addressStore.upsertAddress(uid, seeded)
                                local.add(seeded)
                            }
                        }
                    }
                }
                local
            }
            val prov = (provJob.await() as? ApiResult.Success)?.data.orEmpty()
            _state.update { it.copy(addresses = list, provinces = prov) }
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
            val dto = com.urii.app.data.ServerSavedAddressDto(
                id = addr.id,
                receiverName = addr.receiverName,
                phone = addr.phone,
                detail = addr.detail,
                ward = addr.ward,
                province = addr.province,
                fullAddress = addr.fullAddress,
                isDefault = addr.isDefault
            )
            val remote = repo.upsertMyAddress(dto)
            if (remote is ApiResult.Error) {
                val def = updated.firstOrNull { it.isDefault }
                if (def != null) repo.updateProfile(UpdateProfileRequest(address = def.fullAddress))
            }
        }
    }

    fun deleteAddress(id: String) {
        val uid = sessionStore.currentUser.value?.id.orEmpty()
        if (uid.isBlank()) return
        viewModelScope.launch {
            addressStore.deleteAddress(uid, id)
            _state.update { it.copy(addresses = addressStore.observeAddresses(uid).first()) }
            repo.deleteMyAddress(id)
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
    val rewards by viewModel.rewardsStore.state.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pendingOAuthEvent by MobileOAuthBus.pendingEvent.collectAsStateWithLifecycle()

    var name by remember(user?.id) { mutableStateOf(user?.name.orEmpty()) }
    var phone by remember(user?.id) { mutableStateOf(user?.phone.orEmpty()) }
    var birth by remember(user?.id) { mutableStateOf("") }
    var address by remember(user?.id) { mutableStateOf("") }
    var interests by remember(user?.id) { mutableStateOf("") }
    var gender by remember(user?.id) { mutableStateOf("other") }
    var bio by remember(user?.id) { mutableStateOf(viewModel.settingsStore.bioFor(user?.id)) }
    var coverUrl by remember(user?.id) { mutableStateOf(viewModel.settingsStore.coverUrlFor(user?.id)) }
    var initialCoverUrl by remember(user?.id) { mutableStateOf(viewModel.settingsStore.coverUrlFor(user?.id)) }
    var avatarUrl by remember(user?.id) { mutableStateOf(user?.avatar.orEmpty()) }
    var initialAvatarUrl by remember(user?.id) { mutableStateOf(user?.avatar.orEmpty()) }
    var uploadingAvatar by remember { mutableStateOf(false) }
    var uploadingCover by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var zoomImageUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(user?.id) {
        viewModel.loadProfileDetails()
        viewModel.rewardsStore.refresh(user?.id)
    }
    LaunchedEffect(state.remoteProfile) {
        val rp = state.remoteProfile ?: return@LaunchedEffect
        if (rp.name.isNotBlank()) name = rp.name
        if (!rp.phone.isNullOrBlank()) phone = rp.phone
        if (!rp.birth.isNullOrBlank()) birth = rp.birth
        if (!rp.address.isNullOrBlank()) address = rp.address
        if (!rp.interests.isNullOrBlank()) interests = rp.interests
        if (!rp.gender.isNullOrBlank()) gender = normalizeGenderToApi(rp.gender)
        if (!rp.avatar.isNullOrBlank()) { avatarUrl = rp.avatar; initialAvatarUrl = rp.avatar }
        if (!rp.cover.isNullOrBlank()) { coverUrl = rp.cover; initialCoverUrl = rp.cover }
        if (!rp.bio.isNullOrBlank()) bio = rp.bio
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val previousAvatar = avatarUrl
                uploadingAvatar = true
                when (val res = viewModel.uploadAvatar(context, uri)) {
                    is ApiResult.Success -> {
                        avatarUrl = res.data
                        viewModel.updateAvatarOnly(res.data, onFailed = { avatarUrl = previousAvatar })
                    }
                    is ApiResult.Error -> viewModel.showToast(res.message)
                }
                uploadingAvatar = false
            }
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                uploadingCover = true
                when (val res = viewModel.uploadCover(context, uri)) {
                    is ApiResult.Success -> {
                        coverUrl = res.data
                        viewModel.updateCoverOnly(res.data)
                    }
                    is ApiResult.Error -> viewModel.showToast(res.message)
                }
                uploadingCover = false
            }
        }
    }

    zoomImageUrl?.let { url ->
        UriiZoomableImageDialog(imageUrl = url, onDismiss = { zoomImageUrl = null })
    }

    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }
    LaunchedEffect(pendingOAuthEvent) {
        val event = pendingOAuthEvent ?: return@LaunchedEffect
        if (event.provider == "facebook") {
            MobileOAuthBus.consume()
            viewModel.exchangeFacebookLinkTicket(event.ticket)
        }
    }

    val resolvedAvatar = ImageUrlResolver.resolve(avatarUrl.ifBlank { user?.avatar })
    val resolvedCover = ImageUrlResolver.resolve(coverUrl.takeIf { it.isNotBlank() })

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UriiTopBar(UriiStrings.t("Trang cá nhân", "My Profile"), onBack = onBack)
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Social-Media Style Cover + Overlapping Circular Avatar
            Box(modifier = Modifier.fillMaxWidth().height(214.dp)) {
                // Full-width Cover Banner (per-user cover, defaults to bg_cover_default)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(162.dp)
                        .clickable {
                            if (!resolvedCover.isNullOrBlank()) zoomImageUrl = resolvedCover
                        }
                ) {
                    if (!resolvedCover.isNullOrBlank()) {
                        AsyncImage(
                            model = resolvedCover,
                            contentDescription = UriiStrings.t("Ảnh bìa", "Cover photo"),
                            placeholder = painterResource(R.drawable.bg_cover_default),
                            error = painterResource(R.drawable.bg_cover_default),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.bg_cover_default),
                            contentDescription = UriiStrings.t("Ảnh bìa mặc định", "Default cover photo"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Cover buttons (Zoom / Change)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!resolvedCover.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.52f),
                                modifier = Modifier.size(32.dp).clip(CircleShape).clickable { zoomImageUrl = resolvedCover }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.ZoomIn, "Xem ảnh bìa", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !uploadingCover) {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.CameraAlt, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    if (uploadingCover) "Đang tải..." else "Đổi ảnh bìa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Overlapping Avatar with Camera badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(100.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(3.5.dp, MaterialTheme.colorScheme.background),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (!resolvedAvatar.isNullOrBlank()) zoomImageUrl = resolvedAvatar
                            }
                    ) {
                        AsyncImage(
                            model = resolvedAvatar,
                            contentDescription = "Ảnh đại diện",
                            placeholder = painterResource(R.drawable.img_avatar_default),
                            error = painterResource(R.drawable.img_avatar_default),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.Primary,
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !uploadingAvatar) {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CameraAlt, "Đổi ảnh đại diện", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            // Profile identity + Bio + Stats Row
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = UriiSpacing.PageMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    name.ifBlank { user?.name ?: "Thành viên Urii" },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (bio.isNotBlank()) {
                    Text(
                        bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                // Social Stats Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UriiColors.HeroCream,
                    border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatColumn("${state.remoteProfile?.orders ?: 0}", "Đơn hàng")
                        ProfileStatColumn("${state.remoteProfile?.maps ?: 0}", "Map mẫu")
                        ProfileStatColumn("${rewards.coins}", "Xu Urii")
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(UriiSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Chỉnh sửa thông tin", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.onSurface)
                UriiFormField(
                    bio,
                    { bio = it },
                    "Tiểu sử (Bio)",
                    "Giới thiệu ngắn về sở thích hạt ủi của bạn..."
                )
                UriiFormField(
                    name, { name = it }, "Họ và tên *", "Nguyễn Minh Anh",
                    errorText = if (submitted && name.isBlank()) "Vui lòng nhập họ và tên" else null
                )
                UriiFormField(
                    phone, { phone = it }, "Số điện thoại *", "0901234567",
                    errorText = if (submitted && phone.isBlank()) "Vui lòng nhập số điện thoại" else null
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Giới tính:", style = MaterialTheme.typography.labelLarge, color = UriiColors.OnSurface)
                listOf("male" to "Nam", "female" to "Nữ", "other" to "Khác").forEach { (code, label) ->
                    val sel = normalizeGenderToApi(gender) == code
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) UriiColors.Primary else UriiColors.SurfaceCard,
                        border = if (sel) null else BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { gender = code }
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) UriiColors.OnPrimary else UriiColors.OnSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
            UriiFormField(
                birth, { birth = it }, "Ngày sinh (DD/MM/YYYY)", "20/05/2003",
                errorText = if (submitted && birth.isNotBlank() && !isValidBirthInput(birth)) "Định dạng hợp lệ: DD/MM/YYYY (không ở tương lai)" else null
            )
            UriiFormField(address, { address = it }, "Địa chỉ mặc định", "Số nhà, đường, phường/xã, tỉnh/thành")
            UriiFormField(interests, { interests = it }, "Sở thích sáng tạo", "Perler beads, anime, pixel art...")
            UriiPrimaryButton("Lưu thay đổi", onClick = {
                submitted = true
                if (name.isBlank() || phone.isBlank()) {
                    viewModel.showToast("Vui lòng nhập đầy đủ Họ tên và Số điện thoại.")
                    return@UriiPrimaryButton
                }
                if (!Regex("^\\+?[\\d\\s().-]{7,20}$").matches(phone.trim())) {
                    viewModel.showToast("Số điện thoại không hợp lệ.")
                    return@UriiPrimaryButton
                }
                if (birth.isNotBlank() && !isValidBirthInput(birth)) {
                    viewModel.showToast("Ngày sinh chưa hợp lệ (định dạng DD/MM/YYYY).")
                    return@UriiPrimaryButton
                }
                viewModel.settingsStore.setBioFor(user?.id, bio)
                val changedAvatar = avatarUrl.takeIf { it.isNotBlank() && it != initialAvatarUrl }
                val changedCover = coverUrl.takeIf { it != initialCoverUrl }
                viewModel.updateProfile(
                    name, phone, birth, address, interests,
                    normalizeGenderToApi(gender),
                    changedAvatar,
                    bio = bio,
                    cover = changedCover
                )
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
}

@Composable
private fun ProfileStatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.Primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
    }
}

private fun normalizeGenderToApi(raw: String): String = when (raw.trim().lowercase()) {
    "male", "nam" -> "male"
    "female", "nữ", "nu" -> "female"
    "prefer_not_to_say" -> "prefer_not_to_say"
    "other", "khác", "khac" -> "other"
    else -> "other"
}

private fun normalizeBirthInput(raw: String): String {
    val t = raw.trim()
    val m = Regex("^(\\d{1,2})-(\\d{1,2})-(\\d{4})$").matchEntire(t)
    return if (m != null) {
        "${m.groupValues[1].padStart(2, '0')}/${m.groupValues[2].padStart(2, '0')}/${m.groupValues[3]}"
    } else t
}

private fun isValidBirthInput(raw: String): Boolean {
    val norm = normalizeBirthInput(raw)
    val vn = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$").matchEntire(norm)
    val iso = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(norm)
    val d: Int
    val mo: Int
    val y: Int
    when {
        vn != null -> { d = vn.groupValues[1].toInt(); mo = vn.groupValues[2].toInt(); y = vn.groupValues[3].toInt() }
        iso != null -> { y = iso.groupValues[1].toInt(); mo = iso.groupValues[2].toInt(); d = iso.groupValues[3].toInt() }
        else -> return false
    }
    return if (y !in 1900..2100 || mo !in 1..12 || d !in 1..31) {
        false
    } else {
        runCatching {
            val ld = java.time.LocalDate.of(y, mo, d)
            !ld.isAfter(java.time.LocalDate.now())
        }.getOrDefault(false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressBookScreen(onBack: () -> Unit, onShowMessage: (String) -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by viewModel.sessionStore.currentUser.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var deletingAddr by remember { mutableStateOf<SavedAddress?>(null) }
    LaunchedEffect(Unit) { viewModel.loadAddresses() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    deletingAddr?.let { addr ->
        UriiConfirmWarningDialog(
            title = "Xóa địa chỉ này?",
            message = "Địa chỉ của \"${addr.receiverName}\" (${addr.fullAddress}) sẽ bị xóa khỏi sổ địa chỉ của bạn.",
            confirmLabel = "Xóa địa chỉ",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteAddress(addr.id)
                deletingAddr = null
            },
            onDismiss = { deletingAddr = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UriiTopBar(UriiStrings.t("Sổ địa chỉ", "Address Book"), onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            if (state.addresses.isEmpty()) {
                item {
                    UriiEmptyView(
                        UriiStrings.t(
                            "Bạn chưa có địa chỉ nào được lưu. Nhấn \"+ Thêm địa chỉ mới\" để tạo địa chỉ giao hàng.",
                            "You have no saved addresses yet. Tap \"+ Add New Address\" to create one."
                        )
                    )
                }
            }
            items(state.addresses, key = { it.id }) { a ->
                Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, border = BorderStroke(1.dp, if (a.isDefault) UriiColors.Primary else UriiColors.OutlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(a.receiverName, style = MaterialTheme.typography.titleMedium)
                                if (a.isDefault) UriiStatusBadge(UriiStrings.t("Mặc định", "Default"))
                            }
                            Text(a.phone, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            Text(a.fullAddress, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { deletingAddr = a }) {
                            Icon(Icons.Filled.DeleteOutline, UriiStrings.t("Xóa", "Delete"), tint = UriiColors.Error)
                        }
                    }
                }
            }
            item {
                UriiPrimaryButton(UriiStrings.t("+ Thêm địa chỉ mới", "+ Add New Address"), onClick = { showAdd = true })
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
    var inspecting by remember { mutableStateOf<Triple<VoucherDto, Boolean, String?>?>(null) }
    LaunchedEffect(Unit) { viewModel.loadVouchers() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    inspecting?.let { (voucher, isUsed, actionLabel) ->
        VoucherPolicyDialog(
            voucher = voucher,
            isUsed = isUsed,
            onDismiss = { inspecting = null },
            actionLabel = actionLabel,
            onAction = if (actionLabel != null) ({ viewModel.claimVoucher(voucher.id) }) else null
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UriiTopBar(UriiStrings.t("Voucher của tôi", "My Vouchers"), onBack = onBack)
        if (state.loading) UriiLoadingView()
        else LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 1. User's claimed voucher wallet ALWAYS on TOP
            item {
                Text(
                    UriiStrings.t("Kho voucher của bạn (${state.myVouchers.size})", "Your voucher wallet (${state.myVouchers.size})"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (state.myVouchers.isEmpty()) item { UriiEmptyView("Bạn chưa lưu voucher nào.") }
            itemsIndexed(state.myVouchers, key = { idx, it -> "m_${idx}_${it.id.orEmpty()}_${it.voucherId}_${it.code}" }) { _, uv ->
                val v = uv.asVoucher
                VoucherTicketCard(
                    voucher = v,
                    badgeLabel = if (uv.isUsed) "Đã dùng" else "Sẵn sàng",
                    isUsed = uv.isUsed,
                    isClaimed = true,
                    onClick = { inspecting = Triple(v, uv.isUsed, null) }
                )
            }

            // 2. Unclaimed vouchers BELOW with distinct warm amber color
            val unclaimed = state.availableVouchers.unclaimedVouchers.ifEmpty { state.availableVouchers.vouchers }
            if (unclaimed.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            UriiStrings.t("Voucher chưa nhận (${unclaimed.size})", "Unclaimed vouchers (${unclaimed.size})"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFB55C00)
                        )
                        TextButton(onClick = viewModel::claimAllVouchers) { Text("Nhận tất cả", color = Color(0xFFC96F00), fontWeight = FontWeight.Bold) }
                    }
                }
                items(unclaimed, key = { "u_${it.id}" }) { v ->
                    VoucherTicketCard(
                        voucher = v,
                        isClaimed = false,
                        actionLabel = "Lưu",
                        onActionClick = { viewModel.claimVoucher(v.id) },
                        onClick = { inspecting = Triple(v, false, "Lưu voucher ngay") }
                    )
                }
            }
        }
    }
}

@Composable
fun MyReviewsScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenOrderDetail: (String) -> Unit = {},
    viewModel: AccountViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var reviewing by remember { mutableStateOf<EligibleReviewOrderDto?>(null) }
    var selectedReview by remember { mutableStateOf<ReviewDto?>(null) }
    LaunchedEffect(Unit) { viewModel.loadReviews() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UriiTopBar(UriiStrings.t("Đánh giá của tôi", "My Reviews"), onBack = onBack)
        if (state.loading) UriiLoadingView()
        else LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.eligibleOrders.isNotEmpty()) {
                item {
                    Text(
                        UriiStrings.t(
                            "Sản phẩm đã mua chờ đánh giá (${state.eligibleOrders.size})",
                            "Pending reviews (${state.eligibleOrders.size})"
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                itemsIndexed(state.eligibleOrders, key = { idx, it -> "e_${idx}_${it.orderId}_${it.productId}_${it.variantName.orEmpty()}" }) { _, e ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.Cream,
                        border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenOrderDetail(e.orderId) }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AsyncImage(
                                model = ImageUrlResolver.resolve(e.productImage),
                                contentDescription = e.productName,
                                error = painterResource(R.drawable.urii_logo_mark),
                                placeholder = painterResource(R.drawable.urii_logo_mark),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(UriiColors.SurfaceCard)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(e.productName.ifBlank { e.productId }, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, color = UriiColors.PrimaryDark)
                                if (!e.variantName.isNullOrBlank()) {
                                    Text("Phân loại: ${e.variantName}", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                                }
                                Text("Đơn ${e.orderId}", style = UriiMonoStyle.copy(fontSize = 11.sp), color = UriiColors.OnSurfaceVariant)
                            }
                            TextButton(onClick = { reviewing = e }) { Text("Đánh giá", color = UriiColors.Primary, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
            item {
                Text(
                    UriiStrings.t("Đã đánh giá (${state.myReviews.size})", "Reviewed (${state.myReviews.size})"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (state.myReviews.isEmpty()) item { UriiEmptyView("Bạn chưa có đánh giá nào.") }
            items(state.myReviews, key = { it.id }) { r ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UriiColors.SurfaceCard,
                    shadowElevation = 2.dp,
                    border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedReview = r }
                ) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        AsyncImage(
                            model = ImageUrlResolver.resolve(r.resolvedProductImage),
                            contentDescription = r.resolvedProductName,
                            error = painterResource(R.drawable.urii_logo_mark),
                            placeholder = painterResource(R.drawable.urii_logo_mark),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(UriiColors.HeroCream)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(r.resolvedProductName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("★".repeat(r.rating.coerceIn(1, 5)), color = Color(0xFFE6A100))
                                r.createdAt?.take(10)?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant) }
                            }
                            Text(r.content, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (r.replies.isNotEmpty()) {
                                UriiStatusBadge("${r.replies.size} phản hồi từ Urii", UriiColors.Cream, UriiColors.PrimaryDark)
                            }
                            Text("Chạm để xem chi tiết & phản hồi →", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.Primary)
                        }
                    }
                }
            }
        }
    }

    selectedReview?.let { r ->
        AlertDialog(
            onDismissRequest = { selectedReview = null },
            containerColor = UriiColors.SurfaceCard,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(r.resolvedProductName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!r.resolvedProductImage.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageUrlResolver.resolve(r.resolvedProductImage),
                                contentDescription = r.resolvedProductName,
                                error = painterResource(R.drawable.urii_logo_mark),
                                placeholder = painterResource(R.drawable.urii_logo_mark),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("★".repeat(r.rating.coerceIn(1, 5)) + "☆".repeat((5 - r.rating).coerceIn(0, 4)), color = Color(0xFFE6A100), style = MaterialTheme.typography.titleMedium)
                            r.variantName?.takeIf(String::isNotBlank)?.let {
                                Text("Phân loại: $it", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                            }
                            r.createdAt?.take(16)?.replace("T", " ")?.let {
                                Text("Gửi lúc: $it", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                            }
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = UriiColors.HeroCream, modifier = Modifier.fillMaxWidth()) {
                        Text(r.content.ifBlank { "(Không có nội dung nhận xét)" }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                    }
                    if (r.media.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(r.media) { m ->
                                AsyncImage(
                                    model = ImageUrlResolver.resolve(m.url),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = UriiColors.OutlineVariant)
                    Text("Phản hồi (${r.replies.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                    if (r.replies.isEmpty()) {
                        Text("Chưa có phản hồi nào từ cửa hàng.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                    } else {
                        r.replies.forEach { rep ->
                            Surface(shape = RoundedCornerShape(12.dp), color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${rep.author ?: "Urii Shop"}${if (rep.role == "admin") " • Quản trị viên" else ""}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = UriiColors.Primary
                                    )
                                    Text(rep.content, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                                    rep.createdAt?.take(16)?.replace("T", " ")?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedReview = null }) { Text("Đóng", color = UriiColors.Primary, fontWeight = FontWeight.Bold) }
            }
        )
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
fun NotificationsScreen(
    onBack: () -> Unit,
    onNavigateUrl: (String?, String?) -> Unit = { _, _ -> },
    viewModel: AccountViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf("all") }
    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    val categories = listOf(
        "all" to UriiStrings.t("Tất cả", "All"),
        "order" to UriiStrings.t("Đơn hàng", "Orders"),
        "custom_order" to UriiStrings.t("Đặt riêng", "Custom"),
        "community" to UriiStrings.t("Cộng đồng", "Community"),
        "promotion" to UriiStrings.t("Voucher", "Vouchers"),
        "support" to UriiStrings.t("Hỗ trợ", "Support"),
        "account" to UriiStrings.t("Tài khoản", "Account")
    )
    val filtered = remember(state.notifications, selectedCategory) {
        if (selectedCategory == "all") state.notifications
        else state.notifications.filter { it.categoryId == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(UriiStrings.t("Thông báo", "Notifications"), onBack = onBack, actions = {
            TextButton(onClick = viewModel::markAllRead) { Text(UriiStrings.t("Đọc hết", "Read all"), color = UriiColors.Primary) }
        })

        LazyRow(
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { (id, label) ->
                val active = selectedCategory == id
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) UriiColors.Primary else UriiColors.SurfaceCard,
                    border = if (active) null else BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { selectedCategory = id }
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) UriiColors.OnPrimary else UriiColors.OnSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, viewModel::loadNotifications)
            filtered.isEmpty() -> UriiEmptyView("Chưa có thông báo nào trong mục này.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { n ->
                    val (catIcon, catBg, catTint) = when (n.categoryId) {
                        "order" -> Triple(Icons.Filled.ShoppingBag, UriiColors.SoftProductsTile, UriiColors.Primary)
                        "custom_order" -> Triple(Icons.Filled.Palette, UriiColors.SoftOrderTile, UriiColors.PrimaryDark)
                        "community" -> Triple(Icons.Filled.Forum, UriiColors.Cream, UriiColors.OnSurface)
                        "promotion" -> Triple(Icons.Filled.LocalOffer, UriiColors.SoftMapsTile, UriiColors.Warning)
                        "support" -> Triple(Icons.Filled.SupportAgent, UriiColors.PrimaryContainer, UriiColors.PrimaryDark)
                        "account" -> Triple(Icons.Filled.VerifiedUser, UriiColors.SuccessContainer, UriiColors.Success)
                        "catalog" -> Triple(Icons.Filled.Inventory2, UriiColors.HeroCream, UriiColors.PrimaryDark)
                        else -> Triple(Icons.Filled.Notifications, UriiColors.Cream, UriiColors.Primary)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (n.isRead) UriiColors.SurfaceCard else UriiColors.HeroCream,
                        shadowElevation = if (n.isRead) 1.dp else 2.dp,
                        border = BorderStroke(
                            if (n.isRead) 0.8.dp else 1.2.dp,
                            if (n.isRead) UriiColors.SoftCardBorder else UriiColors.Primary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (!n.isRead) viewModel.markRead(n.id)
                                onNavigateUrl(n.actionUrl, n.categoryId)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = catBg,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(catIcon, null, tint = catTint, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!n.categoryLabel.isNullOrBlank()) {
                                        UriiStatusBadge(n.categoryLabel, catBg, catTint)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (!n.isRead) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(UriiColors.Primary))
                                    }
                                }
                                Text(
                                    n.title ?: n.typeId,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = UriiColors.PrimaryDark
                                )
                                Text(
                                    n.message.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UriiColors.OnSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                null,
                                tint = UriiColors.Primary.copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenSupport: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    fun openExternal(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UriiTopBar(UriiStrings.t("Giới thiệu về Urii", "About Urii"), onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero with new bg_character_2 backdrop
            Surface(shape = RoundedCornerShape(22.dp), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().background(UriiGradients.BrandRed)) {
                    Image(
                        painter = painterResource(R.drawable.bg_character_2),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.matchParentSize().graphicsLayer(alpha = 0.34f)
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFFFFAF0).copy(alpha = 0.94f),
                            shadowElevation = 2.dp
                        ) {
                            Image(
                                painter = painterResource(R.drawable.urii_logo_brand),
                                contentDescription = "Urii",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp).widthIn(max = 150.dp).height(70.dp)
                            )
                        }
                        Text(
                            UriiStrings.t("Urii — Ủi cả thế giới", "Urii — Iron the whole world"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            UriiStrings.t(
                                "Nơi những hạt nhựa nhỏ bé kết nối đam mê và sáng tạo. Truyền cảm hứng thủ công đến hơn 500+ khách hàng yêu nghệ thuật Pixel Art.",
                                "Where tiny Perler beads spark creativity and connect over 500+ handmade Pixel Art lovers."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFF0C2),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            // Redesigned Ý nghĩa tên gọi "Urii" (3 gorgeous visual badge cards)
            AboutInfoCard(UriiStrings.t("Ý nghĩa tên gọi \"Urii\"", "Meaning of \"Urii\"")) {
                AboutMeaningCard(
                    badgeText = "Ủi",
                    badgeBg = UriiColors.Primary,
                    title = UriiStrings.t("Công đoạn “Ủi” hoàn thiện", "The Art of Ironing"),
                    body = UriiStrings.t(
                        "Bắt nguồn từ từ “ủi” — bước quan trọng kết nối từng hạt nhựa thành tác phẩm, viết cách điệu thành “Urii” như một nụ cười vui vẻ và gần gũi.",
                        "Inspired by “ủi” (ironing) — the magical step fusing beads into art, stylized as “Urii” like a warm smile."
                    )
                )
                AboutMeaningCard(
                    badgeText = "우리",
                    badgeBg = Color(0xFFC96F00),
                    title = UriiStrings.t("“Uri” — Chúng ta", "“Uri” — We / Together"),
                    body = UriiStrings.t(
                        "Trong tiếng Hàn, “Uri” nghĩa là “chúng ta” — thể hiện tinh thần gắn kết cộng đồng, cùng sáng tạo, chia sẻ map mẫu và niềm vui thủ công.",
                        "In Korean, “Uri” means “we/us” — celebrating community, shared patterns, and creative joy together."
                    )
                )
                AboutMeaningCard(
                    badgeText = "♥",
                    badgeBg = Color(0xFF7D1018),
                    title = UriiStrings.t("Kiên nhẫn & Sáng tạo", "Patience & Creativity"),
                    body = UriiStrings.t(
                        "Mỗi hạt nhựa đều góp phần tạo nên câu chuyện riêng — lan tỏa sự tỉ mỉ, kiên nhẫn và niềm tự hào khi tự tay làm nên món quà độc nhất.",
                        "Every tiny bead tells a story — celebrating mindfulness, patience, and pride in handmade gifts."
                    )
                )
            }

            // Câu chuyện Urii (from web about.html)
            AboutInfoCard(UriiStrings.t("Câu chuyện của Urii", "Our Story")) {
                Text(
                    UriiStrings.t(
                        "Urii bắt đầu từ tình yêu giản dị với những hạt nhựa ủi Perler Beads nhỏ bé. Từ một cửa hàng thủ công nhỏ, Urii phát triển thành không gian cộng đồng nơi mọi người có thể mua nguyên liệu chất lượng, tạo sơ đồ từ ảnh yêu thích, đặt làm quà tặng theo yêu cầu và chia sẻ tác phẩm mỗi ngày.",
                        "Urii began with a simple love for tiny Perler fuse beads. From a small craft shop, Urii grew into a creative community where everyone can shop quality supplies, turn favorite photos into patterns, order custom gifts, and share handmade creations every day."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurface
                )
            }

            // Giá trị & Cam kết (from web about.html)
            AboutInfoCard(UriiStrings.t("Giá trị cốt lõi & Cam kết", "Core Values & Commitments")) {
                AboutBulletBlock(
                    UriiStrings.t("Tận tâm & Chất lượng", "Care & Quality"),
                    UriiStrings.t(
                        "Hạt nhựa an toàn, bền màu, chuẩn kích thước 2.6mm / 5mm / 10mm được tuyển chọn kỹ.",
                        "Safe, colorfast beads in carefully selected standard 2.6mm / 5mm / 10mm sizes."
                    )
                )
                AboutBulletBlock(
                    UriiStrings.t("Sáng tạo & Cộng đồng", "Creativity & Community"),
                    UriiStrings.t(
                        "Xây dựng không gian kết nối, học hỏi, chia sẻ map mẫu và kinh nghiệm handmade.",
                        "Building a welcoming space to connect, learn, share patterns, and celebrate handmade craft."
                    )
                )
                AboutBulletBlock(
                    UriiStrings.t("Giao hàng cẩn thận", "Careful Packaging & Delivery"),
                    UriiStrings.t(
                        "Đóng gói chống va đập kỹ càng, chuẩn bị chỉn chu trước khi gửi đến bạn.",
                        "Shock-proof protective packaging, carefully prepared before shipping to your door."
                    )
                )
                AboutBulletBlock(
                    UriiStrings.t("Bền vững & Hỗ trợ", "Sustainability & Support"),
                    UriiStrings.t(
                        "Đội ngũ tư vấn tận tình, chính sách đổi trả minh bạch và khuyến khích tái sử dụng.",
                        "Friendly customer care, transparent return policies, and mindful craft reuse."
                    )
                )
            }

            // Kênh liên hệ chính thức
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = UriiColors.HeroCream,
                border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        UriiStrings.t("Thông tin liên hệ & Kênh chính thức", "Contact & Official Channels"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = UriiColors.PrimaryDark
                    )
                    AboutLinkRow(Icons.Filled.Storefront, UriiStrings.t("669 Đỗ Mười, KP3, Thủ Đức, TP. Hồ Chí Minh", "669 Do Muoi, Thu Duc, Ho Chi Minh City")) {}
                    AboutLinkRow(Icons.Filled.Call, UriiStrings.t("Hotline: 0123 456 789 (8:00 - 21:00)", "Hotline: 0123 456 789 (8:00 AM - 9:00 PM)")) { openExternal("tel:0123456789") }
                    AboutLinkRow(Icons.Filled.Email, "uriiuicathegioi@gmail.com") { openExternal("mailto:uriiuicathegioi@gmail.com") }
                    HorizontalDivider(color = UriiColors.OutlineVariant.copy(alpha = 0.7f))
                    AboutLinkRow(Icons.Filled.Language, "Facebook: Urii - Ủi cả thế giới") { openExternal("https://www.facebook.com/UriiUicathegioi") }
                    AboutLinkRow(Icons.Filled.Language, "TikTok: @urii.uicathegioii") { openExternal("https://www.tiktok.com/@urii.uicathegioii") }
                    AboutLinkRow(Icons.Filled.Language, "Instagram: @uriiuicathegioi") { openExternal("https://www.instagram.com/uriiuicathegioi") }
                }
            }

            UriiPrimaryButton(UriiStrings.t("Mở Trung tâm hỗ trợ & Chat AI", "Open Support Center & AI Chat"), onClick = onOpenSupport)
        }
    }
}

@Composable
fun PoliciesScreen(
    onBack: () -> Unit,
    onOpenSupport: () -> Unit = {}
) {
    var activeTab by remember { mutableStateOf("return") }
    val tabs = listOf(
        "return" to UriiStrings.t("Đổi trả", "Returns"),
        "shipping" to UriiStrings.t("Vận chuyển", "Shipping"),
        "privacy" to UriiStrings.t("Bảo mật", "Privacy"),
        "terms" to UriiStrings.t("Điều khoản", "Terms"),
        "community" to UriiStrings.t("Cộng đồng", "Community"),
        "faq" to "FAQ"
    )

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UriiTopBar(UriiStrings.t("Chính sách & Điều khoản", "Policies & Terms"), onBack = onBack)
        LazyRow(
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs) { (id, label) ->
                val sel = activeTab == id
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (sel) UriiColors.Primary else UriiColors.SurfaceCard,
                    border = if (sel) null else BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { activeTab = id }
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (sel) Color.White else UriiColors.OnSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                "return" -> AboutInfoCard(UriiStrings.t("Chính sách đổi trả & hoàn tiền", "Return & Refund Policy")) {
                    AboutBulletBlock(
                        UriiStrings.t("Thời gian hỗ trợ", "Support Window"),
                        UriiStrings.t(
                            "Hỗ trợ đổi/trả hoặc hoàn tiền trong vòng 7 ngày kể từ khi đơn hàng được giao thành công.",
                            "Returns, exchanges, or refunds are supported within 7 days after successful delivery."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Điều kiện đổi trả", "Return Eligibility"),
                        UriiStrings.t(
                            "Sản phẩm lỗi do nhà sản xuất, giao nhầm mẫu/màu hoặc hư hại trong quá trình vận chuyển (kèm ảnh/video mở hộp).",
                            "Manufacturing defects, wrong item/color shipped, or transit damage (with unboxing photo/video evidence)."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Hủy đơn hàng", "Order Cancellation"),
                        UriiStrings.t(
                            "Bạn có thể chủ động hủy đơn khi đơn còn ở trạng thái Chờ xác nhận hoặc Chờ lấy hàng.",
                            "You can cancel your order while it is in Pending Confirmation or Ready to Ship status."
                        )
                    )
                }
                "shipping" -> AboutInfoCard(UriiStrings.t("Chính sách vận chuyển & thanh toán", "Shipping & Payment Policy")) {
                    AboutBulletBlock(
                        UriiStrings.t("Phí vận chuyển", "Shipping Fee"),
                        UriiStrings.t(
                            "Phí giao hàng tiêu chuẩn 30.000₫ toàn quốc. Miễn phí vận chuyển cho đơn từ 200.000₫.",
                            "Standard nationwide shipping is 30,000₫. Free shipping on orders from 200,000₫."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Thời gian giao hàng", "Delivery Time"),
                        UriiStrings.t(
                            "Nội thành TP.HCM: 1–2 ngày làm việc. Các tỉnh thành khác: 3–5 ngày làm việc.",
                            "Ho Chi Minh City: 1–2 business days. Other provinces: 3–5 business days."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Phương thức thanh toán", "Payment Methods"),
                        UriiStrings.t(
                            "Hỗ trợ thanh toán khi nhận hàng (COD) và chuyển khoản tự động qua mã VietQR.",
                            "Supports Cash on Delivery (COD) and bank transfer via VietQR."
                        )
                    )
                }
                "privacy" -> AboutInfoCard(UriiStrings.t("Chính sách bảo mật & quyền riêng tư", "Privacy Policy")) {
                    AboutBulletBlock(
                        UriiStrings.t("Bảo mật dữ liệu", "Data Protection"),
                        UriiStrings.t(
                            "Thông tin tài khoản, đơn hàng và địa chỉ được mã hóa truyền tải qua HTTPS và xác thực JWT an toàn.",
                            "Account, order, and address details are encrypted in transit over HTTPS and protected with JWT authentication."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Quyền của bạn", "Your Rights"),
                        UriiStrings.t(
                            "Bạn có quyền xem, chỉnh sửa, xuất hoặc yêu cầu xóa vĩnh viễn tài khoản/dữ liệu cá nhân.",
                            "You have the right to view, edit, export, or permanently delete your account and personal data."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Liên hệ bảo mật", "Privacy Contact"),
                        UriiStrings.t(
                            "Gửi yêu cầu tới uriiuicathegioi@gmail.com (xử lý tối đa trong 7 ngày làm việc).",
                            "Send requests to uriiuicathegioi@gmail.com (processed within 7 business days)."
                        )
                    )
                }
                "terms" -> AboutInfoCard(UriiStrings.t("Điều khoản sử dụng (Hiệu lực 01/01/2024)", "Terms of Service (Effective Jan 1, 2024)")) {
                    AboutBulletBlock(
                        UriiStrings.t("Tài khoản người dùng", "User Account"),
                        UriiStrings.t(
                            "Bạn chịu trách nhiệm bảo mật mật khẩu và cung cấp thông tin liên hệ chính xác khi đặt hàng.",
                            "You are responsible for keeping your password secure and providing accurate contact details when ordering."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Đặt hàng & giá bán", "Orders & Pricing"),
                        UriiStrings.t(
                            "Giá sản phẩm được hiển thị rõ ràng tại thời điểm đặt; Urii có quyền từ chối đơn gian lận.",
                            "Prices are shown clearly at checkout; Urii reserves the right to decline fraudulent orders."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Sở hữu trí tuệ", "Intellectual Property"),
                        UriiStrings.t(
                            "Logo, hình ảnh mascot, map mẫu và nội dung trên ứng dụng thuộc bản quyền của Urii Shopping.",
                            "Logos, mascot artwork, sample patterns, and app content belong to Urii Shopping."
                        )
                    )
                }
                "community" -> AboutInfoCard(UriiStrings.t("Tiêu chuẩn cộng đồng & quy chuẩn ứng xử", "Community Guidelines")) {
                    AboutBulletBlock(
                        UriiStrings.t("1. Văn minh & Tôn trọng", "1. Kindness & Respect"),
                        UriiStrings.t(
                            "Sử dụng ngôn từ hòa nhã, không công kích, quấy rối hay sử dụng từ ngữ nhạy cảm.",
                            "Communicate politely; harassment, hate speech, and offensive language are not allowed."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("2. Tôn trọng tác quyền", "2. Respect Original Work"),
                        UriiStrings.t(
                            "Không mạo danh tác phẩm DIY của người khác; ghi nguồn rõ ràng khi chia sẻ mẫu sưu tầm.",
                            "Do not claim others' DIY creations as your own; always credit sources when resharing patterns."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("3. An toàn nhiệt điện", "3. Ironing Safety"),
                        UriiStrings.t(
                            "Chia sẻ kinh nghiệm ủi hạt an toàn, đặc biệt nhắc trẻ nhỏ có người lớn giám sát khi dùng bàn ủi.",
                            "Promote safe ironing tips and remind young crafters to have adult supervision when using an iron."
                        )
                    )
                }
                else -> AboutInfoCard(UriiStrings.t("Câu hỏi thường gặp (FAQ)", "Frequently Asked Questions (FAQ)")) {
                    AboutBulletBlock(
                        UriiStrings.t("Hạt nhựa ủi Urii có an toàn không?", "Are Urii fuse beads safe?"),
                        UriiStrings.t(
                            "Có. Hạt nhựa chuẩn EVA/ABS bền màu, không mùi hắc, phù hợp cho cả người mới bắt đầu.",
                            "Yes. Colorfast EVA/ABS beads with no harsh odor, suitable for beginners and makers alike."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Xu Urii dùng để làm gì?", "What are Urii Coins used for?"),
                        UriiStrings.t(
                            "Quy ước 1 xu = 1₫, tích lũy qua điểm danh hằng ngày và mini-game Urii Game.",
                            "1 coin = 1₫, earned through daily check-ins and Urii Game mini-games."
                        )
                    )
                    AboutBulletBlock(
                        UriiStrings.t("Tôi có thể đặt làm mẫu theo ảnh riêng?", "Can I order a custom piece from my photo?"),
                        UriiStrings.t(
                            "Có! Vào mục Đặt làm theo yêu cầu, chọn kích thước, hãng hạt và tải ảnh mẫu để Urii báo giá.",
                            "Yes! Open Custom Order, choose bead size and brand, and upload your image for a quote."
                        )
                    )
                }
            }
            UriiPrimaryButton(UriiStrings.t("Liên hệ Trung tâm hỗ trợ & Chat AI", "Contact Support Center & AI Chat"), onClick = onOpenSupport)
        }
    }
}

@Composable
private fun AboutInfoCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = UriiColors.SurfaceCard,
        border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
            content()
        }
    }
}

@Composable
private fun AboutMeaningCard(badgeText: String, badgeBg: Color, title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = UriiColors.HeroCream,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    badgeText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                Text(body, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AboutBulletBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("• $title", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.Primary)
        Text(body, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = UriiColors.Primary, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = UriiColors.OnSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}
