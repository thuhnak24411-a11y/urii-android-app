package com.urii.app.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.datastore.UriiRewardsStore
import com.urii.app.core.designsystem.DailyCheckInDialog
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTheme
import com.urii.app.core.navigation.BottomNavTab
import com.urii.app.core.navigation.UriiFloatingBottomBar
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.BlogDto
import com.urii.app.data.CategoryDto
import com.urii.app.data.ProductDto
import com.urii.app.data.SampleMapDto
import com.urii.app.data.UriiRepository
import com.urii.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val searchQuery: String = "",
    val categories: List<CategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val maps: List<SampleMapDto> = emptyList(),
    val blogs: List<BlogDto> = emptyList(),
    val likedProductIds: Set<String> = emptySet(),
    val cartCount: Int = 0,
    val unreadNotifCount: Int = 0,
    val toast: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository,
    val rewardsStore: UriiRewardsStore,
    val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val cachedProducts = repo.peekCachedProducts()
            if (cachedProducts != null && !forceRefresh) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = null,
                        products = cachedProducts,
                        categories = repo.peekCachedCategories().orEmpty(),
                        maps = repo.peekCachedMaps().orEmpty(),
                        blogs = repo.peekCachedBlogs().orEmpty()
                    )
                }
            } else {
                _state.update { it.copy(loading = true, error = null) }
            }
            val productsJob = async { repo.getProducts(forceRefresh = forceRefresh) }
            val categoriesJob = async { repo.getCategories(forceRefresh = forceRefresh) }
            val mapsJob = async { repo.getSampleMaps(forceRefresh = forceRefresh) }
            val blogsJob = async { repo.getBlogs(forceRefresh = forceRefresh) }

            val prodRes = productsJob.await()
            if (prodRes is ApiResult.Error) {
                if (cachedProducts == null || forceRefresh) {
                    _state.update { it.copy(loading = false, error = prodRes.message) }
                } else {
                    _state.update { it.copy(loading = false, toast = prodRes.message) }
                }
                return@launch
            }

            _state.update {
                it.copy(
                    loading = false,
                    products = (prodRes as ApiResult.Success).data,
                    categories = (categoriesJob.await() as? ApiResult.Success)?.data.orEmpty(),
                    maps = (mapsJob.await() as? ApiResult.Success)?.data.orEmpty(),
                    blogs = (blogsJob.await() as? ApiResult.Success)?.data.orEmpty()
                )
            }
            refreshUserBadges()
        }
    }

    fun refreshUserBadges() {
        if (!authRepository.isLoggedIn()) {
            _state.update { it.copy(likedProductIds = emptySet(), cartCount = 0, unreadNotifCount = 0) }
            return
        }
        viewModelScope.launch {
            val likedJob = async { repo.getLikedProductIds() }
            val cartJob = async { repo.getCart() }
            val notifJob = async { repo.getMyNotifications() }
            val liked = (likedJob.await() as? ApiResult.Success)?.data.orEmpty()
            val cartCount = (cartJob.await() as? ApiResult.Success)?.data?.items?.sumOf { it.quantity } ?: 0
            val unread = (notifJob.await() as? ApiResult.Success)?.data?.count { !it.isRead } ?: 0
            _state.update { it.copy(likedProductIds = liked, cartCount = cartCount, unreadNotifCount = unread) }
        }
    }

    fun onSearchChange(q: String) {
        _state.update { it.copy(searchQuery = q) }
    }

    fun toggleLike(productId: String, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) {
            onNeedAuth()
            return
        }
        val liked = _state.value.likedProductIds.contains(productId)
        viewModelScope.launch {
            when (val res = repo.toggleLikeProduct(productId, liked)) {
                is ApiResult.Success -> _state.update { s ->
                    val next = if (res.data) s.likedProductIds + productId else s.likedProductIds - productId
                    s.copy(likedProductIds = next)
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun quickAddToCart(product: ProductDto, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) {
            onNeedAuth()
            return
        }
        val variantIndex = if (product.variants.isNotEmpty()) 0 else null
        val variantName = product.variants.firstOrNull()?.name
        viewModelScope.launch {
            when (val res = repo.addToCart(product.effectiveId, variantIndex, variantName, 1)) {
                is ApiResult.Success -> _state.update {
                    it.copy(
                        cartCount = res.data.items.sumOf { i -> i.quantity },
                        toast = "Đã thêm \"${product.name}\" vào giỏ hàng"
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun performDailyCheckIn(onDone: (Int) -> Unit) {
        val uid = sessionStore.currentUser.value?.id
        val localReward = rewardsStore.checkIn(uid)
        if (localReward > 0) {
            onDone(localReward)
        }
        if (authRepository.isLoggedIn() && !uid.isNullOrBlank() && localReward > 0) {
            viewModelScope.launch {
                val res = repo.dailyCheckIn()
                if (res is ApiResult.Success) {
                    val r = res.data
                    rewardsStore.applyServerSnapshot(
                        userId = uid,
                        coins = r.coins,
                        streak = r.streak,
                        checkedInToday = r.checkedInToday,
                        nextCheckInReward = r.nextCheckInReward,
                        dailyGameCoinsEarned = r.dailyGameCoinsEarned,
                        dailyGameCoinsCap = r.dailyGameCoinsCap,
                    )
                }
            }
        }
    }

    fun syncRewardsFromServer() {
        val uid = sessionStore.currentUser.value?.id
        rewardsStore.refresh(uid)
        if (!authRepository.isLoggedIn() || uid.isNullOrBlank()) return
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
                    dailyGameCoinsCap = r.dailyGameCoinsCap,
                )
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun HomeScreen(
    isLoggedIn: Boolean,
    onNeedAuth: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCategory: (String?) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenMapDetail: (String) -> Unit,
    onOpenMaps: () -> Unit,
    onOpenCreateMap: () -> Unit,
    onOpenCustomOrder: () -> Unit,
    onOpenBlogList: () -> Unit,
    onOpenBlogDetail: (String) -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenPixelStudio: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenSearch: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rewards by viewModel.rewardsStore.state.collectAsStateWithLifecycle()
    val currentUser by viewModel.sessionStore.currentUser.collectAsStateWithLifecycle()
    var showCheckInPopup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Task 10: reset Create Map draft when returning to Home
        com.urii.app.feature.maps.CreateMapSessionCache.clear()
    }
    LaunchedEffect(isLoggedIn) {
        viewModel.refreshUserBadges()
        viewModel.syncRewardsFromServer()
    }
    LaunchedEffect(currentUser?.id) {
        viewModel.syncRewardsFromServer()
        if (viewModel.rewardsStore.shouldAutoShowCheckIn(currentUser?.id)) {
            showCheckInPopup = true
            viewModel.rewardsStore.markCheckInPopupShownToday(currentUser?.id)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshUserBadges()
        viewModel.syncRewardsFromServer()
    }

    if (showCheckInPopup) {
        DailyCheckInDialog(
            rewards = rewards,
            rewardForDay = viewModel.rewardsStore::rewardForDay,
            onCheckIn = {
                viewModel.performDailyCheckIn { got ->
                    onShowMessage("Điểm danh thành công! +$got Xu Urii")
                }
            },
            onDismiss = { showCheckInPopup = false },
        )
    }
    LaunchedEffect(state.toast) {
        state.toast?.let {
            onShowMessage(it)
            viewModel.consumeToast()
        }
    }

    HomeScreenContent(
        state = state,
        onSearchChange = viewModel::onSearchChange,
        onRetry = { viewModel.load(forceRefresh = true) },
        onOpenNotifications = { if (isLoggedIn) onOpenNotifications() else onNeedAuth() },
        onOpenCart = { if (isLoggedIn) onOpenCart() else onNeedAuth() },
        onOpenCategory = onOpenCategory,
        onOpenProduct = onOpenProduct,
        onToggleLike = { id -> viewModel.toggleLike(id, onNeedAuth) },
        onAddToCart = { product -> viewModel.quickAddToCart(product, onNeedAuth) },
        onOpenMapDetail = onOpenMapDetail,
        onOpenMaps = onOpenMaps,
        onOpenCreateMap = onOpenCreateMap,
        onOpenCustomOrder = onOpenCustomOrder,
        onOpenBlogList = onOpenBlogList,
        onOpenBlogDetail = onOpenBlogDetail,
        onOpenPixelStudio = onOpenPixelStudio,
        onOpenSearch = onOpenSearch
    )
}

@Composable
internal fun HomeScreenContent(
    state: HomeUiState,
    onSearchChange: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenCategory: (String?) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToCart: (ProductDto) -> Unit,
    onOpenMapDetail: (String) -> Unit,
    onOpenMaps: () -> Unit,
    onOpenCreateMap: () -> Unit,
    onOpenCustomOrder: () -> Unit,
    onOpenBlogList: () -> Unit,
    onOpenBlogDetail: (String) -> Unit,
    onOpenPixelStudio: () -> Unit,
    onOpenSearch: (() -> Unit)? = null
) {
    val query = state.searchQuery.trim().lowercase()
    val filteredProducts = if (query.isEmpty()) state.products else state.products.filter {
        it.name.lowercase().contains(query) || it.category.lowercase().contains(query)
    }
    val filteredMaps = if (query.isEmpty()) state.maps else state.maps.filter {
        it.mapName.lowercase().contains(query)
    }
    val filteredBlogs = if (query.isEmpty()) state.blogs else state.blogs.filter {
        it.title.lowercase().contains(query)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UriiColors.Surface)
    ) {
        // Header: Logo | Slogan — Notifications & Cart
        HomeHeader(
            unreadNotifCount = state.unreadNotifCount,
            cartCount = state.cartCount,
            onOpenNotifications = onOpenNotifications,
            onOpenCart = onOpenCart
        )

        // Search pill bar (tapping opens dedicated GlobalSearchScreen when wired)
        if (onOpenSearch != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = UriiColors.SurfaceCard,
                border = BorderStroke(1.dp, UriiColors.OutlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UriiSpacing.PageMargin, vertical = 4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenSearch)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = UriiColors.OnSurfaceVariant
                    )
                    Text(
                        "Tìm hạt ủi, kit DIY, map mẫu...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UriiColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        "Tìm hạt ủi, kit DIY, map...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = UriiColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = UriiColors.OnSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Xóa tìm kiếm",
                                tint = UriiColors.OnSurfaceVariant
                            )
                        }
                    }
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
                    .padding(horizontal = UriiSpacing.PageMargin, vertical = 4.dp)
            )
        }

        when {
            state.loading -> UriiLoadingView(message = "Đang tải trang chủ...")
            state.error != null -> UriiErrorView(state.error, onRetry = onRetry)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (query.isEmpty()) {
                    // 1. Hero Banner Carousel
                    item {
                        HeroBannerCarousel(
                            products = state.products,
                            sampleMaps = state.maps,
                            onOpenCreateMap = onOpenCreateMap,
                            onOpenMaps = onOpenMaps,
                            onOpenCustomOrder = onOpenCustomOrder
                        )
                    }

                    // 2. Quick Actions (4 pastel square cards)
                    item {
                        HomeQuickActionsRow(
                            onOpenMaps = onOpenMaps,
                            onOpenCreateMap = onOpenCreateMap,
                            onOpenCustomOrder = onOpenCustomOrder,
                            onOpenPixelStudio = onOpenPixelStudio
                        )
                    }

                    // 3. Categories horizontal chip row
                    if (state.categories.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HomeSectionHeader(
                                    title = "Danh mục sản phẩm",
                                    showChevron = false,
                                    onSeeAll = { onOpenCategory(null) }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item {
                                        CategoryIconChip(
                                            label = "Tất cả",
                                            icon = Icons.Filled.GridView,
                                            selected = true,
                                            onClick = { onOpenCategory(null) }
                                        )
                                    }
                                    items(state.categories, key = { it.id }) { cat ->
                                        CategoryIconChip(
                                            label = cat.name,
                                            icon = categoryIconFor(cat.name),
                                            selected = false,
                                            onClick = { onOpenCategory(cat.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Featured Products horizontal LazyRow
                    if (filteredProducts.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HomeSectionHeader(
                                    title = "Sản phẩm nổi bật",
                                    showChevron = true,
                                    onSeeAll = { onOpenCategory(null) }
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredProducts.take(10), key = { it.effectiveId }) { product ->
                                        HomeProductCard(
                                            product = product,
                                            isLiked = state.likedProductIds.contains(product.effectiveId),
                                            onClick = { onOpenProduct(product.effectiveId) },
                                            onToggleLike = { onToggleLike(product.effectiveId) },
                                            onAddToCart = { onAddToCart(product) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Featured Sample Maps (compact image tiles row matching reference)
                    if (filteredMaps.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HomeSectionHeader(
                                    title = "Map mẫu nổi bật",
                                    showChevron = true,
                                    onSeeAll = onOpenMaps
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(filteredMaps.take(10), key = { it.mapId }) { map ->
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = UriiColors.HeroCream,
                                            border = BorderStroke(1.dp, UriiColors.OutlineVariant.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .size(86.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable { onOpenMapDetail(map.mapId) }
                                        ) {
                                            AsyncImage(
                                                model = ImageUrlResolver.resolve(map.mainImage),
                                                contentDescription = map.mapName,
                                                placeholder = painterResource(R.drawable.urii_logo_mark),
                                                error = painterResource(R.drawable.urii_logo_mark),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Search results mode
                    item {
                        HomeSectionHeader(
                            title = "Sản phẩm (${filteredProducts.size})",
                            showChevron = true,
                            onSeeAll = { onOpenCategory(null) }
                        )
                    }
                    items(filteredProducts.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UriiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { product ->
                                HomeProductCard(
                                    product = product,
                                    isLiked = state.likedProductIds.contains(product.effectiveId),
                                    onClick = { onOpenProduct(product.effectiveId) },
                                    onToggleLike = { onToggleLike(product.effectiveId) },
                                    onAddToCart = { onAddToCart(product) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    if (filteredMaps.isNotEmpty()) {
                        item {
                            HomeSectionHeader(
                                title = "Map mẫu (${filteredMaps.size})",
                                showChevron = true,
                                onSeeAll = onOpenMaps
                            )
                        }
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filteredMaps, key = { it.mapId }) { map ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = UriiColors.SurfaceCard,
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                        modifier = Modifier
                                            .width(120.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { onOpenMapDetail(map.mapId) }
                                    ) {
                                        Column {
                                            AsyncImage(
                                                model = ImageUrlResolver.resolve(map.mainImage),
                                                contentDescription = map.mapName,
                                                placeholder = painterResource(R.drawable.urii_logo_mark),
                                                error = painterResource(R.drawable.urii_logo_mark),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .background(UriiColors.HeroCream)
                                            )
                                            Text(
                                                text = map.mapName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = UriiColors.OnSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredBlogs.isNotEmpty()) {
                        item {
                            HomeSectionHeader(
                                title = "Bài viết (${filteredBlogs.size})",
                                showChevron = true,
                                onSeeAll = onOpenBlogList
                            )
                        }
                        items(filteredBlogs.take(4), key = { it.id }) { blog ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = UriiColors.SurfaceCard,
                                shadowElevation = 2.dp,
                                border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = UriiSpacing.PageMargin)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onOpenBlogDetail(blog.slug) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = ImageUrlResolver.resolve(blog.image ?: blog.thumbnail),
                                        contentDescription = blog.title,
                                        placeholder = painterResource(R.drawable.urii_logo_mark),
                                        error = painterResource(R.drawable.urii_logo_mark),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(UriiColors.SurfaceContainer)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            blog.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            blog.excerpt.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = UriiColors.OnSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
private fun HomeHeader(
    unreadNotifCount: Int,
    cartCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenCart: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = UriiSpacing.PageMargin, end = 12.dp, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.urii_logo_brand),
            contentDescription = "Urii",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(74.dp)
                .height(42.dp)
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .width(1.dp)
                .height(20.dp)
                .background(UriiColors.Outline)
        )
        Text(
            text = "Ủi cả thế giới",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = UriiColors.OnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderBadgeIconButton(
                icon = Icons.Filled.Notifications,
                contentDescription = "Thông báo",
                count = unreadNotifCount,
                onClick = onOpenNotifications
            )
            HeaderBadgeIconButton(
                icon = Icons.Filled.ShoppingCart,
                contentDescription = "Giỏ hàng",
                count = cartCount,
                onClick = onOpenCart
            )
        }
    }
}

/**
 * Custom unclipped header icon button with a top-end pill badge supporting 1..99 and 99+
 * without covering the center of the icon or clipping on screen edges.
 */
@Composable
private fun HeaderBadgeIconButton(
    icon: ImageVector,
    contentDescription: String,
    count: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = UriiColors.OnSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        if (count > 0) {
            val badgeText = if (count > 99) "99+" else count.toString()
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = UriiColors.Primary,
                border = BorderStroke(1.5.dp, UriiColors.Surface),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 0.dp)
                    .heightIn(min = 18.dp)
                    .widthIn(min = 18.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = UriiColors.OnPrimary,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private data class HeroSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val cta: String,
    val useBeadsPhoto: Boolean,
    val remoteImageUrl: String? = null,
    val gradientStart: Color,
    val gradientEnd: Color
)

@Composable
private fun HeroBannerCarousel(
    products: List<ProductDto>,
    sampleMaps: List<SampleMapDto>,
    onOpenCreateMap: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenCustomOrder: () -> Unit
) {
    val mapImg = remember(sampleMaps) { sampleMaps.firstOrNull { !it.mainImage.isNullOrBlank() }?.mainImage }
    val productImg = remember(products) { products.firstOrNull { !it.image.isNullOrBlank() }?.image }
    val slides = listOf(
        HeroSlide(
            badge = "Sáng tạo cùng Urii",
            title = "Tự tay tạo nên\nnhững mẫu ủi độc đáo",
            subtitle = "Từ hạt nhựa nhỏ, tạo nên thế giới của riêng bạn.",
            cta = "Khám phá ngay",
            useBeadsPhoto = true,
            gradientStart = UriiColors.HeroCream,
            gradientEnd = UriiColors.PrimaryContainer
        ),
        HeroSlide(
            badge = "Thư viện Map mẫu",
            title = "60+ mẫu Perler Beads\nsẵn sàng để bắt đầu",
            subtitle = "Phân theo độ khó Dễ, Trung bình, Khó — lưu ngay.",
            cta = "Xem thư viện",
            useBeadsPhoto = false,
            remoteImageUrl = mapImg,
            gradientStart = UriiColors.Cream,
            gradientEnd = UriiColors.SurfaceContainer
        ),
        HeroSlide(
            badge = "Sản phẩm & Đặt riêng",
            title = "Biến ý tưởng thành\nmón quà có một không hai",
            subtitle = "Gửi ảnh tham khảo để Urii thiết kế & báo giá.",
            cta = "Đặt riêng ngay",
            useBeadsPhoto = false,
            remoteImageUrl = productImg,
            gradientStart = UriiColors.SoftBlushTint,
            gradientEnd = UriiColors.Cream
        )
    )
    val pagerState = rememberPagerState(pageCount = { slides.size })

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val slide = slides[page]
            val onClick = when (page) {
                0 -> onOpenCreateMap
                1 -> onOpenMaps
                else -> onOpenCustomOrder
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .heightIn(min = 196.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onClick)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .background(Brush.horizontalGradient(listOf(slide.gradientStart, slide.gradientEnd)))
                ) {
                    if (slide.useBeadsPhoto) {
                        Image(
                            painter = painterResource(R.drawable.home_hero_beads),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.CenterEnd,
                            modifier = Modifier.matchParentSize()
                        )
                        // Left scrim keeps Vietnamese copy legible on every width & font scale
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xF5FFFAF0),
                                        0.56f to Color(0xDCFFF0C2),
                                        0.78f to Color.Transparent,
                                        1.0f to Color.Transparent
                                    )
                                )
                        )
                    } else if (page == 2) {
                        Image(
                            painter = painterResource(R.drawable.home_hero_slide3),
                            contentDescription = slide.title,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.CenterEnd,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color(0xF5FFFAF0),
                                        0.56f to Color(0xD8FBEAE6),
                                        0.80f to Color.Transparent,
                                        1.0f to Color.Transparent
                                    )
                                )
                        )
                    } else if (!slide.remoteImageUrl.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = UriiColors.SurfaceCard,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.5.dp, UriiColors.SurfaceCard),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 14.dp, bottom = 10.dp)
                                .size(96.dp)
                        ) {
                            AsyncImage(
                                model = ImageUrlResolver.resolve(slide.remoteImageUrl),
                                contentDescription = slide.title,
                                contentScale = ContentScale.Crop,
                                placeholder = painterResource(
                                    if (page == 1) R.drawable.sticker_cat_brown else R.drawable.urii_logo_mark
                                ),
                                error = painterResource(
                                    if (page == 1) R.drawable.sticker_cat_brown else R.drawable.urii_logo_mark
                                ),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(
                                if (page == 1) R.drawable.sticker_cat_brown else R.drawable.urii_logo_mark
                            ),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 18.dp, bottom = 8.dp)
                                .size(if (page == 1) 88.dp else 108.dp)
                        )
                    }

                    // Natural height layout — never squishes CTA even at large system font scale
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.67f)
                            .padding(start = 18.dp, end = 6.dp, top = 16.dp, bottom = 22.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = UriiColors.SurfaceCard.copy(alpha = 0.9f),
                            border = BorderStroke(0.8.dp, UriiColors.Primary.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = slide.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = UriiColors.Primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                lineHeight = 22.sp
                            ),
                            color = UriiColors.PrimaryDark,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = UriiColors.OnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = UriiColors.Primary,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onClick)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = slide.cta,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = UriiColors.OnPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = UriiColors.OnPrimary,
                                    modifier = Modifier.requiredSize(16.dp)
                                )
                            }
                        }
                    }
                    UriiCheckerboardStrip(
                        rows = 1,
                        squareSize = 8.dp,
                        primaryColor = UriiColors.Primary,
                        secondaryColor = UriiColors.Surface,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Carousel indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slides.size) { idx ->
                val isActive = pagerState.currentPage == idx
                val dotColor by animateColorAsState(
                    targetValue = if (isActive) UriiColors.Primary else UriiColors.Outline,
                    animationSpec = tween(180),
                    label = "heroDot"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (isActive) 18.dp else 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun HomeQuickActionsRow(
    onOpenMaps: () -> Unit,
    onOpenCreateMap: () -> Unit,
    onOpenCustomOrder: () -> Unit,
    onOpenPixelStudio: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = UriiSpacing.PageMargin),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeQuickActionCard(
            label = "Thư viện\nMap mẫu",
            icon = Icons.Outlined.Image,
            bgColor = UriiColors.SoftProductsTile,
            iconTint = UriiColors.Primary,
            onClick = onOpenMaps,
            modifier = Modifier.weight(1f)
        )
        HomeQuickActionCard(
            label = "Tạo Map\ntừ ảnh",
            icon = Icons.Filled.AutoFixHigh,
            bgColor = UriiColors.SoftMapsTile,
            iconTint = UriiColors.Warning,
            onClick = onOpenCreateMap,
            modifier = Modifier.weight(1f)
        )
        HomeQuickActionCard(
            label = "Custom\nOrder",
            icon = Icons.Outlined.Inventory2,
            bgColor = UriiColors.SoftOrderTile,
            iconTint = UriiColors.PrimaryDark,
            onClick = onOpenCustomOrder,
            modifier = Modifier.weight(1f)
        )
        HomeQuickActionCard(
            label = "Urii\nGame",
            icon = Icons.Outlined.SportsEsports,
            bgColor = UriiColors.Cream,
            iconTint = UriiColors.OnSurface,
            onClick = onOpenPixelStudio,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HomeQuickActionCard(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        modifier = modifier
            .heightIn(min = 90.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                ),
                color = UriiColors.OnSurface,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CategoryIconChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) UriiColors.Primary else UriiColors.SurfaceCard,
        border = if (selected) null else BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) UriiColors.OnPrimary else UriiColors.OnSurface,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) UriiColors.OnPrimary else UriiColors.OnSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HomeProductCard(
    product: ProductDto,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = UriiColors.SurfaceCard,
        border = BorderStroke(1.dp, UriiColors.OutlineVariant.copy(alpha = 0.85f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .width(148.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                    .aspectRatio(1.05f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(UriiColors.HeroCream)
            ) {
                AsyncImage(
                    model = ImageUrlResolver.resolve(product.image),
                    contentDescription = product.name,
                    placeholder = painterResource(R.drawable.urii_logo_mark),
                    error = painterResource(R.drawable.urii_logo_mark),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (product.isSale && (product.originalPrice ?: 0L) > product.displayPrice) {
                    val pct = (((product.originalPrice!! - product.displayPrice) * 100) / product.originalPrice).toInt()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = UriiColors.Secondary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "-$pct%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = UriiColors.OnSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = UriiColors.SurfaceCard.copy(alpha = 0.94f),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLike)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Yêu thích",
                            tint = if (isLiked) UriiColors.Secondary else UriiColors.OnSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp
                    ),
                    color = UriiColors.OnSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                        Text(
                            text = CurrencyFormatter.formatVnd(product.displayPrice),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            ),
                            color = UriiColors.Primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (product.isSale && (product.originalPrice ?: 0L) > product.displayPrice) {
                            Text(
                                text = CurrencyFormatter.formatVnd(product.originalPrice!!),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 10.5.sp,
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = UriiColors.OnSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.Primary,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAddToCart)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AddShoppingCart,
                                contentDescription = "Thêm vào giỏ",
                                tint = UriiColors.OnPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    showChevron: Boolean,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = UriiSpacing.PageMargin, end = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            ),
            color = UriiColors.OnSurface
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Xem tất cả",
                style = MaterialTheme.typography.labelMedium,
                color = UriiColors.Primary
            )
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = UriiColors.Primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun categoryIconFor(name: String): ImageVector {
    val n = name.lowercase()
    return when {
        n.contains("kit") || n.contains("combo") || n.contains("bộ") -> Icons.Outlined.Inventory2
        n.contains("hạt") || n.contains("nhựa") || n.contains("bead") -> Icons.Outlined.Grain
        n.contains("dụng cụ") || n.contains("nhíp") || n.contains("bàn ủi") || n.contains("bảng") -> Icons.Outlined.ContentCut
        n.contains("thành phẩm") || n.contains("quà") || n.contains("móc") -> Icons.Outlined.CardGiftcard
        else -> Icons.Outlined.Category
    }
}

@Preview(name = "Home Fixed - Small Phone 1.25x Font (99+ Badge)", widthDp = 360, heightDp = 960, fontScale = 1.25f)
@Composable
private fun HomeScreenRedesignLargeFontPreview() {
    val sampleState = HomeUiState(
        loading = false,
        cartCount = 120,
        unreadNotifCount = 11,
        categories = listOf(
            CategoryDto(id = "kit", name = "Bộ KIT DIY"),
            CategoryDto(id = "bead", name = "Hạt nhựa"),
            CategoryDto(id = "tool", name = "Dụng cụ")
        ),
        products = listOf(
            ProductDto(
                id = "p1",
                name = "Combo hạt ủi 24 màu + Dụng cụ",
                isSale = true,
                originalPrice = 65000,
                currentPrice = 50000
            ),
            ProductDto(
                id = "p2",
                name = "Hạt nhựa ủi lẻ 1.000 viên",
                currentPrice = 13000
            )
        ),
        maps = listOf(
            SampleMapDto(mapId = "M01", mapName = "Mèo hồng"),
            SampleMapDto(mapId = "M02", mapName = "Ngôi sao"),
            SampleMapDto(mapId = "M03", mapName = "Dâu tây")
        )
    )
    UriiTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(UriiColors.Surface)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                HomeScreenContent(
                    state = sampleState,
                    onSearchChange = {},
                    onRetry = {},
                    onOpenNotifications = {},
                    onOpenCart = {},
                    onOpenCategory = {},
                    onOpenProduct = {},
                    onToggleLike = {},
                    onAddToCart = {},
                    onOpenMapDetail = {},
                    onOpenMaps = {},
                    onOpenCreateMap = {},
                    onOpenCustomOrder = {},
                    onOpenBlogList = {},
                    onOpenBlogDetail = {},
                    onOpenPixelStudio = {}
                )
            }
            UriiFloatingBottomBar(
                selectedTab = BottomNavTab.HOME,
                onTabSelected = {}
            )
        }
    }
}

@Preview(name = "Home Fixed - Standard (390x1020)", widthDp = 390, heightDp = 1020)
@Composable
private fun HomeScreenRedesignPreview() {
    val sampleState = HomeUiState(
        loading = false,
        cartCount = 11,
        unreadNotifCount = 5,
        categories = listOf(
            CategoryDto(id = "kit", name = "Kit DIY"),
            CategoryDto(id = "bead", name = "Hạt nhựa"),
            CategoryDto(id = "tool", name = "Dụng cụ"),
            CategoryDto(id = "done", name = "Thành phẩm")
        ),
        products = listOf(
            ProductDto(
                id = "p1",
                name = "Combo hạt ủi 24 màu + Bộ dụng cụ 7 món",
                isSale = true,
                originalPrice = 65000,
                currentPrice = 50000
            ),
            ProductDto(
                id = "p2",
                name = "Hạt nhựa ủi lẻ (1.000 viên/túi)",
                currentPrice = 13000
            ),
            ProductDto(
                id = "p3",
                name = "Bàn ủi mini chuyên dụng",
                currentPrice = 50000
            )
        ),
        maps = listOf(
            SampleMapDto(mapId = "M01", mapName = "Mèo hồng"),
            SampleMapDto(mapId = "M02", mapName = "Ngôi sao"),
            SampleMapDto(mapId = "M03", mapName = "Dâu tây"),
            SampleMapDto(mapId = "M04", mapName = "Chim cánh cụt"),
            SampleMapDto(mapId = "M05", mapName = "Thỏ bông")
        )
    )
    UriiTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(UriiColors.Surface)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                HomeScreenContent(
                    state = sampleState,
                    onSearchChange = {},
                    onRetry = {},
                    onOpenNotifications = {},
                    onOpenCart = {},
                    onOpenCategory = {},
                    onOpenProduct = {},
                    onToggleLike = {},
                    onAddToCart = {},
                    onOpenMapDetail = {},
                    onOpenMaps = {},
                    onOpenCreateMap = {},
                    onOpenCustomOrder = {},
                    onOpenBlogList = {},
                    onOpenBlogDetail = {},
                    onOpenPixelStudio = {}
                )
            }
            UriiFloatingBottomBar(
                selectedTab = BottomNavTab.HOME,
                onTabSelected = {}
            )
        }
    }
}
