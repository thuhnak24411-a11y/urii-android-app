package com.urii.app.feature.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiProductCard
import com.urii.app.core.designsystem.UriiSpacing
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
    private val authRepository: AuthRepository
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
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(isLoggedIn) {
        viewModel.refreshUserBadges()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshUserBadges()
    }
    LaunchedEffect(state.toast) {
        state.toast?.let {
            onShowMessage(it)
            viewModel.consumeToast()
        }
    }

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

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        // Header bar matching Stitch `trang_ch_urii`
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = UriiSpacing.PageMargin, end = 6.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.urii_logo_full),
                contentDescription = "Urii",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(44.dp)
                    .width(78.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Ủi cả thế giới",
                style = MaterialTheme.typography.labelMedium,
                color = UriiColors.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { if (isLoggedIn) onOpenNotifications() else onNeedAuth() }) {
                BadgedBox(badge = {
                    if (state.unreadNotifCount > 0) {
                        Badge(containerColor = UriiColors.Secondary) { Text("${state.unreadNotifCount}") }
                    }
                }) {
                    Icon(Icons.Filled.Notifications, "Thông báo", tint = UriiColors.OnSurface)
                }
            }
            IconButton(onClick = { if (isLoggedIn) onOpenCart() else onNeedAuth() }) {
                BadgedBox(badge = {
                    if (state.cartCount > 0) {
                        Badge(containerColor = UriiColors.Primary) { Text("${state.cartCount}") }
                    }
                }) {
                    Icon(Icons.Filled.ShoppingCart, "Giỏ hàng", tint = UriiColors.OnSurface)
                }
            }
        }

        // Search input
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchChange,
            placeholder = {
                Text(
                    "Tìm hạt ủi, kit DIY, map...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = UriiColors.OnSurfaceVariant) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchChange("") }) {
                        Icon(Icons.Filled.Close, "Xóa tìm kiếm", tint = UriiColors.OnSurfaceVariant)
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
                .padding(horizontal = UriiSpacing.PageMargin, vertical = 6.dp)
        )

        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, onRetry = viewModel::load)
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (query.isEmpty()) {
                    // Hero banner
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = UriiColors.Cream,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UriiSpacing.PageMargin)
                        ) {
                            Row(
                                modifier = Modifier.padding(UriiSpacing.Lg),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(UriiSpacing.Md)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Sáng tạo Perler Beads theo cách của bạn",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = UriiColors.OnCream
                                    )
                                    Text(
                                        "Freeship đơn từ 200.000₫ • Thanh toán COD & VietQR tự động",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = UriiColors.OnCream.copy(alpha = 0.85f)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = UriiColors.Primary,
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .clickable(onClick = onOpenCreateMap)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                "Tạo map từ ảnh ngay",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = UriiColors.OnPrimary
                                            )
                                        }
                                    }
                                }
                                Image(
                                    painter = painterResource(R.drawable.urii_logo_full),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(60.dp)
                                )
                            }
                        }
                    }

                    // Quick feature shortcuts
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item { QuickTile("Tạo map", Icons.Filled.AutoFixHigh, UriiColors.PrimaryContainer, UriiColors.Primary, onOpenCreateMap) }
                            item { QuickTile("Đặt riêng", Icons.Filled.AutoAwesome, UriiColors.Cream, UriiColors.OnCream, onOpenCustomOrder) }
                            item { QuickTile("Blog DIY", Icons.AutoMirrored.Filled.MenuBook, UriiColors.SuccessContainer, UriiColors.OnSuccessContainer, onOpenBlogList) }
                            item { QuickTile("Hỗ trợ AI", Icons.Filled.Forum, UriiColors.PrimaryContainer, UriiColors.Primary, onOpenSupportChat) }
                            item { QuickTile("Pixel Studio", Icons.Filled.VideogameAsset, UriiColors.WarningContainer, UriiColors.OnWarningContainer, onOpenPixelStudio) }
                        }
                    }

                    // Category chips
                    if (state.categories.isNotEmpty()) {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = UriiColors.Primary,
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clickable { onOpenCategory(null) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                "Tất cả",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = UriiColors.OnPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                items(state.categories, key = { it.id }) { cat ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = UriiColors.SurfaceCard,
                                        border = BorderStroke(1.dp, UriiColors.Outline),
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clickable { onOpenCategory(cat.id) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                cat.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = UriiColors.OnSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Products section
                item {
                    SectionHeader(
                        title = if (query.isEmpty()) "Sản phẩm nổi bật" else "Sản phẩm (${filteredProducts.size})",
                        onSeeAll = { onOpenCategory(null) }
                    )
                }
                val displayProducts = (if (query.isEmpty()) filteredProducts.take(6) else filteredProducts).chunked(2)
                items(displayProducts) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = UriiSpacing.PageMargin),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { product ->
                            UriiProductCard(
                                product = product,
                                isLiked = state.likedProductIds.contains(product.effectiveId),
                                onClick = { onOpenProduct(product.effectiveId) },
                                onToggleLike = { viewModel.toggleLike(product.effectiveId, onNeedAuth) },
                                onAddToCart = { viewModel.quickAddToCart(product, onNeedAuth) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // Maps preview
                if (filteredMaps.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (query.isEmpty()) "Map mẫu phổ biến" else "Map mẫu (${filteredMaps.size})",
                            onSeeAll = onOpenMaps
                        )
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredMaps.take(8), key = { it.mapId }) { map ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = UriiColors.SurfaceCard,
                                    border = BorderStroke(1.dp, UriiColors.OutlineVariant),
                                    modifier = Modifier
                                        .width(150.dp)
                                        .clickable { onOpenMapDetail(map.mapId) }
                                ) {
                                    Column {
                                        AsyncImage(
                                            model = ImageUrlResolver.resolve(map.mainImage),
                                            contentDescription = map.mapName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(UriiColors.SurfaceContainer)
                                        )
                                        Column(Modifier.padding(8.dp)) {
                                            Text(map.mapName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                listOfNotNull(map.difficulty, map.gridSize).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = UriiColors.OnSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Blogs preview
                if (filteredBlogs.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (query.isEmpty()) "Góc sáng tạo (Blog)" else "Bài viết (${filteredBlogs.size})",
                            onSeeAll = onOpenBlogList
                        )
                    }
                    items(filteredBlogs.take(3), key = { it.id }) { blog ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = UriiColors.SurfaceCard,
                            border = BorderStroke(1.dp, UriiColors.OutlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = UriiSpacing.PageMargin)
                                .clickable { onOpenBlogDetail(blog.slug) }
                        ) {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AsyncImage(
                                    model = ImageUrlResolver.resolve(blog.image ?: blog.thumbnail),
                                    contentDescription = blog.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .background(UriiColors.SurfaceContainer, MaterialTheme.shapes.small)
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(blog.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(blog.excerpt.orEmpty(), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
private fun QuickTile(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(76.dp).clickable(onClick = onClick)
    ) {
        Surface(shape = RoundedCornerShape(16.dp), color = bg, modifier = Modifier.size(52.dp)) {
            Icon(icon, label, tint = fg, modifier = Modifier.padding(13.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = UriiColors.OnSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(title: String, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = UriiSpacing.PageMargin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = UriiColors.OnSurface)
        TextButton(onClick = onSeeAll) {
            Text("Xem tất cả", style = MaterialTheme.typography.labelMedium, color = UriiColors.Primary)
        }
    }
}
