package com.urii.app.feature.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiProductCard
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.designsystem.UriiZoomableImageDialog
import com.urii.app.core.designsystem.stripHtml
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.CategoryDto
import com.urii.app.data.ProductDto
import com.urii.app.data.ReviewDto
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.urii.app.core.datastore.UriiSettingsStore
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

enum class ProductSort(val label: String) {
    DEFAULT("Mặc định"),
    PRICE_ASC("Giá tăng"),
    PRICE_DESC("Giá giảm"),
    SALE("Đang giảm giá"),
    RATING_DESC("Đánh giá cao")
}

enum class RatingFilter(val key: String, val label: String) {
    ALL("all", "Tất cả"),
    GTE_4_5("4.5", "4.5★+"),
    GTE_4("4.0", "4.0★+"),
    GTE_3_5("3.5", "3.5★+"),
    GTE_3("3.0", "3.0★+"),
    BELOW_3("below-3", "Dưới 3★")
}

enum class PriceRangeFilter(val label: String) {
    ALL("Tất cả"),
    UNDER_30K("Dưới 30k"),
    RANGE_30_100K("30k – 100k"),
    OVER_100K("Trên 100k")
}

data class CatalogUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val products: List<ProductDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val likedIds: Set<String> = emptySet(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val sort: ProductSort = ProductSort.DEFAULT,
    val ratingFilter: RatingFilter = RatingFilter.ALL,
    val priceRange: PriceRangeFilter = PriceRangeFilter.ALL,
    val favoritesOnly: Boolean = false,
    val toast: String? = null
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    fun init(initialCategory: String?, favoritesOnly: Boolean) {
        _state.update { it.copy(selectedCategory = initialCategory, favoritesOnly = favoritesOnly) }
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
                        categories = repo.peekCachedCategories().orEmpty()
                    )
                }
            } else {
                _state.update { it.copy(loading = true, error = null) }
            }
            val pJob = async { repo.getProducts(forceRefresh = forceRefresh) }
            val cJob = async { repo.getCategories(forceRefresh = forceRefresh) }
            val lJob = async { if (authRepository.isLoggedIn()) repo.getLikedProductIds() else ApiResult.Success(emptySet()) }
            val pRes = pJob.await()
            if (pRes is ApiResult.Error) {
                if (cachedProducts == null || forceRefresh) {
                    _state.update { it.copy(loading = false, error = pRes.message) }
                } else {
                    _state.update { it.copy(loading = false, toast = pRes.message) }
                }
                return@launch
            }
            _state.update {
                it.copy(
                    loading = false,
                    products = (pRes as ApiResult.Success).data,
                    categories = (cJob.await() as? ApiResult.Success)?.data.orEmpty(),
                    likedIds = (lJob.await() as? ApiResult.Success)?.data.orEmpty()
                )
            }
        }
    }

    fun setSearch(q: String) = _state.update { it.copy(searchQuery = q) }
    fun applyFilters(
        category: String?,
        rating: RatingFilter,
        priceRange: PriceRangeFilter,
        sort: ProductSort
    ) = _state.update {
        it.copy(
            selectedCategory = category,
            ratingFilter = rating,
            priceRange = priceRange,
            sort = sort
        )
    }

    fun resetFilters() = _state.update {
        it.copy(
            selectedCategory = null,
            ratingFilter = RatingFilter.ALL,
            priceRange = PriceRangeFilter.ALL,
            sort = ProductSort.DEFAULT
        )
    }
    fun toggleLike(productId: String, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        val liked = _state.value.likedIds.contains(productId)
        viewModelScope.launch {
            when (val res = repo.toggleLikeProduct(productId, liked)) {
                is ApiResult.Success -> _state.update { s ->
                    s.copy(likedIds = if (res.data) s.likedIds + productId else s.likedIds - productId)
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun addToCart(product: ProductDto, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        viewModelScope.launch {
            when (val res = repo.addToCart(product.effectiveId, if (product.variants.isNotEmpty()) 0 else null, product.variants.firstOrNull()?.name, 1)) {
                is ApiResult.Success -> _state.update { it.copy(toast = "Đã thêm \"${product.name}\" vào giỏ hàng") }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun ProductListScreen(
    initialCategory: String? = null,
    favoritesOnly: Boolean = false,
    onBack: (() -> Unit)? = null,
    onNeedAuth: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showFilterDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialCategory, favoritesOnly) {
        viewModel.init(initialCategory, favoritesOnly)
    }
    LaunchedEffect(state.toast) {
        state.toast?.let { onShowMessage(it); viewModel.consumeToast() }
    }

    val activeFilterCount = remember(state.selectedCategory, state.ratingFilter, state.priceRange, state.sort, favoritesOnly) {
        var count = 0
        if (!favoritesOnly && !state.selectedCategory.isNullOrBlank()) count++
        if (state.ratingFilter != RatingFilter.ALL) count++
        if (state.priceRange != PriceRangeFilter.ALL) count++
        if (state.sort != ProductSort.DEFAULT) count++
        count
    }

    val filtered = remember(
        state.products,
        state.selectedCategory,
        state.searchQuery,
        state.sort,
        state.ratingFilter,
        state.priceRange,
        state.favoritesOnly,
        state.likedIds
    ) {
        var list = state.products
        if (state.favoritesOnly) list = list.filter { state.likedIds.contains(it.effectiveId) }
        if (!state.selectedCategory.isNullOrBlank()) list = list.filter { it.category.equals(state.selectedCategory, true) }
        val q = state.searchQuery.trim().lowercase()
        if (q.isNotEmpty()) list = list.filter { it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
        list = when (state.ratingFilter) {
            RatingFilter.ALL -> list
            RatingFilter.GTE_4_5 -> list.filter { it.rating >= 4.5 }
            RatingFilter.GTE_4 -> list.filter { it.rating >= 4.0 }
            RatingFilter.GTE_3_5 -> list.filter { it.rating >= 3.5 }
            RatingFilter.GTE_3 -> list.filter { it.rating >= 3.0 }
            RatingFilter.BELOW_3 -> list.filter { it.rating < 3.0 }
        }
        list = when (state.priceRange) {
            PriceRangeFilter.ALL -> list
            PriceRangeFilter.UNDER_30K -> list.filter { it.displayPrice < 30_000L }
            PriceRangeFilter.RANGE_30_100K -> list.filter { it.displayPrice in 30_000L..100_000L }
            PriceRangeFilter.OVER_100K -> list.filter { it.displayPrice > 100_000L }
        }
        when (state.sort) {
            ProductSort.DEFAULT -> list
            ProductSort.PRICE_ASC -> list.sortedBy { it.displayPrice }
            ProductSort.PRICE_DESC -> list.sortedByDescending { it.displayPrice }
            ProductSort.SALE -> list.filter { it.isSale }
            ProductSort.RATING_DESC -> list.sortedByDescending { it.rating }
        }
    }

    if (showFilterDialog) {
        var draftCat by remember { mutableStateOf(state.selectedCategory) }
        var draftRating by remember { mutableStateOf(state.ratingFilter) }
        var draftPrice by remember { mutableStateOf(state.priceRange) }
        var draftSort by remember { mutableStateOf(state.sort) }
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            containerColor = UriiColors.SurfaceCard,
            title = {
                Text(
                    com.urii.app.core.designsystem.UriiStrings.t("Bộ lọc sản phẩm", "Filter Products"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = UriiColors.PrimaryDark
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!favoritesOnly && state.categories.isNotEmpty()) {
                        Text(com.urii.app.core.designsystem.UriiStrings.t("Danh mục", "Category"), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterPill(com.urii.app.core.designsystem.UriiStrings.t("Tất cả", "All"), draftCat == null) { draftCat = null }
                            state.categories.forEach { cat ->
                                FilterPill(cat.name, draftCat == cat.id) { draftCat = cat.id }
                            }
                        }
                    }

                    Text(com.urii.app.core.designsystem.UriiStrings.t("Đánh giá", "Rating"), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RatingFilter.entries.forEach { rf ->
                            FilterPill(rf.label, draftRating == rf, activeBg = UriiColors.Cream, activeFg = UriiColors.OnCream) {
                                draftRating = rf
                            }
                        }
                    }

                    Text(com.urii.app.core.designsystem.UriiStrings.t("Khoảng giá", "Price Range"), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PriceRangeFilter.entries.forEach { pr ->
                            FilterPill(pr.label, draftPrice == pr) { draftPrice = pr }
                        }
                    }

                    Text(com.urii.app.core.designsystem.UriiStrings.t("Sắp xếp", "Sort by"), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProductSort.entries.forEach { s ->
                            FilterPill(s.label, draftSort == s, activeBg = UriiColors.Cream, activeFg = UriiColors.OnCream) {
                                draftSort = s
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.Primary,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                        viewModel.applyFilters(draftCat, draftRating, draftPrice, draftSort)
                        showFilterDialog = false
                    }
                ) {
                    Text(
                        "Áp dụng",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = UriiColors.OnPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.resetFilters()
                    showFilterDialog = false
                }) {
                    Text("Đặt lại", color = UriiColors.OnSurfaceVariant)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = if (favoritesOnly) com.urii.app.core.designsystem.UriiStrings.t("Sản phẩm yêu thích", "Wishlist")
            else com.urii.app.core.designsystem.UriiStrings.t("Sản phẩm", "Products"),
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UriiSpacing.PageMargin, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::setSearch,
                placeholder = {
                    Text(
                        com.urii.app.core.designsystem.UriiStrings.t("Tìm sản phẩm...", "Search products..."),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = UriiColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = UriiColors.OnSurfaceVariant) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearch("") }) {
                            Icon(Icons.Filled.Close, com.urii.app.core.designsystem.UriiStrings.t("Xóa", "Clear"), tint = UriiColors.OnSurfaceVariant)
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
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (activeFilterCount > 0) UriiColors.Primary else UriiColors.SurfaceCard,
                border = if (activeFilterCount > 0) null else BorderStroke(1.dp, UriiColors.OutlineVariant),
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showFilterDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "Bộ lọc",
                        tint = if (activeFilterCount > 0) UriiColors.OnPrimary else UriiColors.PrimaryDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (activeFilterCount > 0) "${com.urii.app.core.designsystem.UriiStrings.t("Lọc", "Filter")} ($activeFilterCount)"
                        else com.urii.app.core.designsystem.UriiStrings.t("Lọc", "Filter"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (activeFilterCount > 0) UriiColors.OnPrimary else UriiColors.PrimaryDark
                    )
                }
            }
        }

        if (activeFilterCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UriiSpacing.PageMargin, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Đang hiển thị ${filtered.size} sản phẩm • $activeFilterCount bộ lọc",
                    style = MaterialTheme.typography.labelSmall,
                    color = UriiColors.OnSurfaceVariant
                )
                Text(
                    "Xóa lọc",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = UriiColors.Primary,
                    modifier = Modifier.clickable { viewModel.resetFilters() }
                )
            }
        }

        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, viewModel::load)
            filtered.isEmpty() -> UriiEmptyView(
                if (favoritesOnly) "Bạn chưa có sản phẩm yêu thích nào." else "Không tìm thấy sản phẩm phù hợp."
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(UriiSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { product ->
                            UriiProductCard(
                                product = product,
                                isLiked = state.likedIds.contains(product.effectiveId),
                                onClick = { onOpenProduct(product.effectiveId) },
                                onToggleLike = { viewModel.toggleLike(product.effectiveId, onNeedAuth) },
                                onAddToCart = { viewModel.addToCart(product, onNeedAuth) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    activeBg: Color = UriiColors.Primary,
    activeFg: Color = UriiColors.OnPrimary,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) activeBg else UriiColors.SurfaceCard,
        border = if (selected) null else BorderStroke(1.dp, UriiColors.Outline),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) activeFg else UriiColors.OnSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ==================== PRODUCT DETAIL ====================
data class ProductDetailUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val product: ProductDto? = null,
    val similarProducts: List<ProductDto> = emptyList(),
    val reviews: List<ReviewDto> = emptyList(),
    val likedReviewIds: Set<String> = emptySet(),
    val isLiked: Boolean = false,
    val adding: Boolean = false,
    val toast: String? = null
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository,
    private val settingsStore: UriiSettingsStore
) : ViewModel() {
    private val _state = MutableStateFlow(ProductDetailUiState(likedReviewIds = settingsStore.likedReviewIds()))
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    fun toggleReviewLike(reviewId: String) {
        val localNext = settingsStore.toggleLikedReview(reviewId)
        _state.update { it.copy(likedReviewIds = localNext) }
        if (!authRepository.isLoggedIn()) return
        viewModelScope.launch {
            when (val res = repo.toggleReviewLike(reviewId)) {
                is ApiResult.Success -> {
                    _state.update { st ->
                        val updatedReviews = st.reviews.map { r ->
                            if (r.id == reviewId) r.copy(likesCount = res.data.likesCount, isLiked = res.data.isLiked) else r
                        }
                        val nextIds = if (res.data.isLiked) st.likedReviewIds + reviewId else st.likedReviewIds - reviewId
                        st.copy(reviews = updatedReviews, likedReviewIds = nextIds)
                    }
                }
                is ApiResult.Error -> Unit // keep local toggle gracefully
            }
        }
    }

    fun load(productId: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val productsRes = repo.getProducts()
            if (productsRes is ApiResult.Error) {
                _state.update { it.copy(loading = false, error = productsRes.message) }
                return@launch
            }
            val allProducts = (productsRes as ApiResult.Success).data
            val product = allProducts.firstOrNull {
                it.effectiveId == productId || it.slug == productId
            }
            if (product == null) {
                _state.update { it.copy(loading = false, error = "Không tìm thấy sản phẩm.") }
                return@launch
            }
            val sameCat = allProducts.filter {
                it.effectiveId != product.effectiveId && it.category.equals(product.category, true)
            }
            val similar = (sameCat + allProducts.filter {
                it.effectiveId != product.effectiveId && !it.category.equals(product.category, true)
            }.sortedByDescending { it.rating }).take(8)
            val reviewsJob = async { repo.getProductReviews(product.effectiveId) }
            val likedJob = async { if (authRepository.isLoggedIn()) repo.getLikedProductIds() else ApiResult.Success(emptySet()) }
            _state.update {
                it.copy(
                    loading = false,
                    product = product,
                    similarProducts = similar,
                    reviews = (reviewsJob.await() as? ApiResult.Success)?.data.orEmpty(),
                    isLiked = (likedJob.await() as? ApiResult.Success)?.data?.contains(product.effectiveId) == true
                )
            }
        }
    }

    fun toggleLike(onNeedAuth: () -> Unit) {
        val product = _state.value.product ?: return
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        viewModelScope.launch {
            when (val res = repo.toggleLikeProduct(product.effectiveId, _state.value.isLiked)) {
                is ApiResult.Success -> _state.update { it.copy(isLiked = res.data) }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun addToCart(
        variantIndex: Int?,
        qty: Int,
        onNeedAuth: () -> Unit,
        onSuccess: (() -> Unit)? = null
    ) {
        val product = _state.value.product ?: return
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        val variantName = variantIndex?.let { product.variants.getOrNull(it)?.name }
        viewModelScope.launch {
            _state.update { it.copy(adding = true) }
            when (val res = repo.addToCart(product.effectiveId, variantIndex, variantName, qty)) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            adding = false,
                            toast = if (onSuccess == null) "Đã thêm $qty sản phẩm vào giỏ hàng!" else null
                        )
                    }
                    onSuccess?.invoke()
                }
                is ApiResult.Error -> _state.update { it.copy(adding = false, toast = res.message) }
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    onNeedAuth: () -> Unit,
    onOpenCart: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenHome: () -> Unit = {},
    onOpenChat: () -> Unit = {},
    onBuyNowToCheckout: () -> Unit = onOpenCart,
    onOpenProduct: (String) -> Unit = {},
    viewModel: ProductDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedVariantIdx by remember(productId) { mutableIntStateOf(0) }
    var quantity by remember(productId) { mutableIntStateOf(1) }
    var zoomUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(productId) { viewModel.load(productId) }
    LaunchedEffect(state.toast) {
        state.toast?.let { onShowMessage(it); viewModel.consumeToast() }
    }

    zoomUrl?.let { url ->
        UriiZoomableImageDialog(imageUrl = url, onDismiss = { zoomUrl = null })
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        // Shopee-inspired top bar with Back, Search pill, Cart & Home
        Surface(color = UriiColors.SurfaceCard, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = UriiColors.PrimaryDark)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.SurfaceContainer,
                    border = BorderStroke(0.8.dp, UriiColors.OutlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Search, null, tint = UriiColors.OnSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(
                            com.urii.app.core.designsystem.UriiStrings.t("Tìm sản phẩm Urii...", "Search Urii products..."),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = UriiColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onOpenCart, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.ShoppingCart, "Giỏ hàng", tint = UriiColors.PrimaryDark)
                }
                IconButton(onClick = onOpenHome, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Home, "Trang chủ", tint = UriiColors.PrimaryDark)
                }
            }
        }

        when {
            state.loading -> UriiLoadingView()
            state.error != null -> UriiErrorView(state.error!!, onRetry = { viewModel.load(productId) })
            state.product != null -> {
                val p = state.product!!
                val activeVariant = p.variants.getOrNull(selectedVariantIdx)
                val displayPrice = activeVariant?.price ?: p.displayPrice
                val displayImage = activeVariant?.image?.takeIf { it.isNotBlank() } ?: p.image
                val availableStock = activeVariant?.availableStock ?: p.availableStock

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    val resolvedImg = ImageUrlResolver.resolve(displayImage)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(UriiColors.HeroCream)
                            .clickable { if (!resolvedImg.isNullOrBlank()) zoomUrl = resolvedImg }
                    ) {
                        AsyncImage(
                            model = resolvedImg,
                            contentDescription = p.name,
                            contentScale = ContentScale.Crop,
                            error = painterResource(R.drawable.urii_logo_mark),
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!resolvedImg.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.5f),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.ZoomIn, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("Xem ảnh", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }

                    // Shopee-style highlight promo strip in Urii palette
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(UriiGradients.BrandRed)
                            .padding(horizontal = UriiSpacing.PageMargin, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.ConfirmationNumber, null, tint = Color(0xFFFFF0C2), modifier = Modifier.size(16.dp))
                            Text(
                                if (p.isSale) "Ưu đãi Urii • Đang giảm giá sốc" else "Ưu đãi thành viên • Tích Xu 1xu = 1₫",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Text(
                            if (availableStock > 0) "Sẵn hàng" else "Hết hàng",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFF0C2)
                        )
                    }

                    // Price + Rating + Like card
                    Surface(color = UriiColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(UriiSpacing.PageMargin),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        CurrencyFormatter.formatVnd(displayPrice),
                                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = UriiColors.Primary
                                    )
                                    if (p.isSale && (p.originalPrice ?: 0L) > displayPrice) {
                                        Text(
                                            CurrencyFormatter.formatVnd(p.originalPrice!!),
                                            style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                            color = UriiColors.OnSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.toggleLike(onNeedAuth) }) {
                                    Icon(
                                        imageVector = if (state.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Yêu thích",
                                        tint = if (state.isLiked) UriiColors.Secondary else UriiColors.OnSurfaceVariant
                                    )
                                }
                            }

                            Text(p.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface)

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Star, null, tint = Color(0xFFE6A100), modifier = Modifier.size(16.dp))
                                    Text("${"%.1f".format(p.rating)} (${p.reviewCount} đánh giá)", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                }
                                UriiStatusBadge(
                                    text = if (availableStock > 0) "Còn $availableStock" else "Hết hàng",
                                    containerColor = if (availableStock > 0) UriiColors.SuccessContainer else UriiColors.ErrorContainer,
                                    contentColor = if (availableStock > 0) UriiColors.OnSuccessContainer else UriiColors.OnErrorContainer
                                )
                            }

                            // Mini perk rows like Shopee
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = UriiColors.HeroCream,
                                border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.LocalShipping, null, tint = UriiColors.Primary, modifier = Modifier.size(16.dp))
                                        Text("Giao toàn quốc • Đóng gói chống va đập kỹ", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Verified, null, tint = UriiColors.Primary, modifier = Modifier.size(16.dp))
                                        Text("Cam kết chính hãng Urii Handmade • Hỗ trợ đổi trả 7 ngày", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.padding(horizontal = UriiSpacing.PageMargin, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        if (p.variants.isNotEmpty()) {
                            Text("Phân loại", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                p.variants.forEachIndexed { idx, v ->
                                    FilterPill(v.name, selectedVariantIdx == idx) {
                                        selectedVariantIdx = idx
                                        quantity = 1
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Số lượng", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { if (quantity > 1) quantity-- }) { Icon(Icons.Filled.Remove, "Giảm") }
                                Text("$quantity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 8.dp))
                                IconButton(onClick = { if (quantity < availableStock.coerceAtLeast(1)) quantity++ }) { Icon(Icons.Filled.Add, "Tăng") }
                            }
                        }

                        if (!p.description.isNullOrBlank()) {
                            HorizontalDivider(color = UriiColors.OutlineVariant)
                            Text("Mô tả sản phẩm", style = MaterialTheme.typography.titleMedium)
                            Text(stripHtml(p.description), style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurfaceVariant)
                        }

                        if (p.specifications.isNotEmpty()) {
                            HorizontalDivider(color = UriiColors.OutlineVariant)
                            Text("Thông số", style = MaterialTheme.typography.titleMedium)
                            p.specifications.forEach { (k, v) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.labelMedium, color = UriiColors.OnSurface)
                                }
                            }
                        }

                        HorizontalDivider(color = UriiColors.OutlineVariant)
                        val reviewContext = LocalContext.current
                        var reviewFilter by remember(productId) { mutableStateOf("all") }
                        val filteredReviews = remember(state.reviews, reviewFilter) {
                            when (reviewFilter) {
                                "photos" -> state.reviews.filter { it.allImages.isNotEmpty() }
                                "videos" -> state.reviews.filter { it.allVideos.isNotEmpty() }
                                else -> state.reviews
                            }
                        }
                        Text(
                            "Đánh giá sản phẩm (${state.reviews.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = UriiColors.PrimaryDark
                        )
                        if (state.reviews.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "all" to "Tất cả (${state.reviews.size})",
                                    "photos" to "Có ảnh (${state.reviews.count { it.allImages.isNotEmpty() }})",
                                    "videos" to "Có video (${state.reviews.count { it.allVideos.isNotEmpty() }})"
                                ).forEach { (id, label) ->
                                    val active = reviewFilter == id
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (active) UriiColors.Primary else UriiColors.SurfaceCard,
                                        border = BorderStroke(0.8.dp, if (active) UriiColors.Primary else UriiColors.SoftCardBorder),
                                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { reviewFilter = id }
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) Color.White else UriiColors.PrimaryDark,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (filteredReviews.isEmpty()) {
                            Text(
                                if (state.reviews.isEmpty()) "Chưa có đánh giá nào cho sản phẩm này."
                                else "Chưa có đánh giá phù hợp bộ lọc này.",
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                        } else {
                            filteredReviews.forEach { rev ->
                                val likedThis = state.likedReviewIds.contains(rev.id)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = UriiColors.SurfaceCard,
                                    border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            AsyncImage(
                                                model = ImageUrlResolver.resolve(rev.resolvedAvatar),
                                                contentDescription = rev.userName ?: rev.author,
                                                placeholder = painterResource(R.drawable.img_avatar_default),
                                                error = painterResource(R.drawable.img_avatar_default),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(34.dp).clip(CircleShape)
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    rev.userName ?: rev.author ?: "Khách hàng",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = UriiColors.PrimaryDark
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Text("★".repeat(rev.rating.coerceIn(1, 5)), color = Color(0xFFE6A100), style = MaterialTheme.typography.labelMedium)
                                                    rev.createdAt?.take(10)?.let {
                                                        Text(it, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                                                    }
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (likedThis) UriiColors.PrimaryContainer else UriiColors.HeroCream,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { viewModel.toggleReviewLike(rev.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        if (likedThis) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                                        contentDescription = "Hữu ích",
                                                        tint = UriiColors.Primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        buildString {
                                                            append(if (likedThis) "Đã thích" else "Hữu ích")
                                                            if (rev.likesCount > 0) append(" (${rev.likesCount})")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = UriiColors.Primary
                                                    )
                                                }
                                            }
                                        }
                                        if (!rev.variantName.isNullOrBlank()) {
                                            Text("Phân loại: ${rev.variantName}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                        }
                                        if (rev.content.isNotBlank()) {
                                            Text(rev.content, style = MaterialTheme.typography.bodyMedium, color = UriiColors.OnSurface)
                                        }
                                        if (rev.allImages.isNotEmpty() || rev.allVideos.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                rev.allImages.forEach { rawUrl ->
                                                    val imgUrl = ImageUrlResolver.resolve(rawUrl)
                                                    if (!imgUrl.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = imgUrl,
                                                            contentDescription = "Ảnh đánh giá",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(74.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(UriiColors.HeroCream)
                                                                .clickable { zoomUrl = imgUrl }
                                                        )
                                                    }
                                                }
                                                rev.allVideos.forEach { rawUrl ->
                                                    val vidUrl = ImageUrlResolver.resolve(rawUrl)
                                                    if (!vidUrl.isNullOrBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(74.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(Color(0xFF2B1E1F))
                                                                .clickable {
                                                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                                                        setDataAndType(vidUrl.toUri(), "video/*")
                                                                    }
                                                                    runCatching { reviewContext.startActivity(intent) }
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(Icons.Filled.PlayCircle, "Xem video đánh giá", tint = Color.White, modifier = Modifier.size(30.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (rev.replies.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                                rev.replies.forEach { rep ->
                                                    Surface(shape = RoundedCornerShape(12.dp), color = UriiColors.Cream, modifier = Modifier.fillMaxWidth()) {
                                                        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                "${rep.author ?: "Urii Store"}${if (rep.role == "admin") " • Phản hồi từ Shop" else ""}",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = UriiColors.Primary
                                                            )
                                                            Text(rep.content, style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurface)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Similar products (web parity)
                        if (state.similarProducts.isNotEmpty()) {
                            HorizontalDivider(color = UriiColors.OutlineVariant)
                            Text(
                                com.urii.app.core.designsystem.UriiStrings.t("Sản phẩm tương tự", "Similar Products"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = UriiColors.PrimaryDark
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 8.dp)
                            ) {
                                items(state.similarProducts, key = { it.effectiveId }) { sim ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = UriiColors.SurfaceCard,
                                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                        modifier = Modifier
                                            .width(142.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenProduct(sim.effectiveId) }
                                    ) {
                                        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            AsyncImage(
                                                model = ImageUrlResolver.resolve(sim.image),
                                                contentDescription = sim.name,
                                                contentScale = ContentScale.Crop,
                                                error = painterResource(R.drawable.urii_logo_mark),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(UriiColors.HeroCream)
                                            )
                                            Text(
                                                sim.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = UriiColors.OnSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                CurrencyFormatter.formatVnd(sim.displayPrice),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = UriiColors.Primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Shopee-style sticky bottom bar: Chatbot icon | Add-to-cart icon | Buy Now button
                Surface(color = UriiColors.SurfaceCard, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenChat)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.SupportAgent, "Chat Urii", tint = UriiColors.PrimaryDark, modifier = Modifier.size(22.dp))
                            Text("Chat", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(UriiColors.OutlineVariant)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = availableStock > 0 && !state.adding) {
                                    viewModel.addToCart(
                                        if (p.variants.isNotEmpty()) selectedVariantIdx else null,
                                        quantity,
                                        onNeedAuth
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Filled.AddShoppingCart,
                                "Thêm vào giỏ",
                                tint = if (availableStock > 0) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(com.urii.app.core.designsystem.UriiStrings.t("Thêm giỏ", "Add"), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (availableStock > 0) UriiGradients.BrandRed
                                    else androidx.compose.ui.graphics.SolidColor(UriiColors.OutlineVariant)
                                )
                                .clickable(enabled = availableStock > 0 && !state.adding) {
                                    viewModel.addToCart(
                                        if (p.variants.isNotEmpty()) selectedVariantIdx else null,
                                        quantity,
                                        onNeedAuth,
                                        onSuccess = onBuyNowToCheckout
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (state.adding) com.urii.app.core.designsystem.UriiStrings.t("Đang xử lý...", "Processing...")
                                    else if (availableStock > 0) com.urii.app.core.designsystem.UriiStrings.t("Mua ngay", "Buy Now")
                                    else com.urii.app.core.designsystem.UriiStrings.t("Tạm hết hàng", "Sold Out"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                if (availableStock > 0 && !state.adding) {
                                    Text(
                                        CurrencyFormatter.formatVnd(displayPrice * quantity),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Color(0xFFFFF0C2)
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
