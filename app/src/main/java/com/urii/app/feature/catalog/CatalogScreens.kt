package com.urii.app.feature.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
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
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiProductCard
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.designsystem.stripHtml
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.CategoryDto
import com.urii.app.data.ProductDto
import com.urii.app.data.ReviewDto
import com.urii.app.data.UriiRepository
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.feature.auth.UriiPrimaryButton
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
    SALE("Đang giảm giá")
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

    fun selectCategory(id: String?) = _state.update { it.copy(selectedCategory = id) }
    fun setSearch(q: String) = _state.update { it.copy(searchQuery = q) }
    fun setSort(s: ProductSort) = _state.update { it.copy(sort = s) }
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

    LaunchedEffect(initialCategory, favoritesOnly) {
        viewModel.init(initialCategory, favoritesOnly)
    }
    LaunchedEffect(state.toast) {
        state.toast?.let { onShowMessage(it); viewModel.consumeToast() }
    }

    val filtered = remember(state.products, state.selectedCategory, state.searchQuery, state.sort, state.favoritesOnly, state.likedIds) {
        var list = state.products
        if (state.favoritesOnly) list = list.filter { state.likedIds.contains(it.effectiveId) }
        if (!state.selectedCategory.isNullOrBlank()) list = list.filter { it.category.equals(state.selectedCategory, true) }
        val q = state.searchQuery.trim().lowercase()
        if (q.isNotEmpty()) list = list.filter { it.name.lowercase().contains(q) }
        when (state.sort) {
            ProductSort.DEFAULT -> list
            ProductSort.PRICE_ASC -> list.sortedBy { it.displayPrice }
            ProductSort.PRICE_DESC -> list.sortedByDescending { it.displayPrice }
            ProductSort.SALE -> list.filter { it.isSale }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(title = if (favoritesOnly) "Sản phẩm yêu thích" else "Sản phẩm", onBack = onBack)

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::setSearch,
            placeholder = {
                Text(
                    "Tìm sản phẩm...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = UriiColors.OnSurfaceVariant
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = UriiColors.OnSurfaceVariant) },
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

        if (!favoritesOnly) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterPill("Tất cả", state.selectedCategory == null) { viewModel.selectCategory(null) }
                }
                items(state.categories, key = { it.id }) { cat ->
                    FilterPill(cat.name, state.selectedCategory == cat.id) { viewModel.selectCategory(cat.id) }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ProductSort.entries) { sort ->
                FilterPill(sort.label, state.sort == sort, activeBg = UriiColors.Cream, activeFg = UriiColors.OnCream) {
                    viewModel.setSort(sort)
                }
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
    val reviews: List<ReviewDto> = emptyList(),
    val isLiked: Boolean = false,
    val adding: Boolean = false,
    val toast: String? = null
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(ProductDetailUiState())
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    fun load(productId: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val productsRes = repo.getProducts()
            if (productsRes is ApiResult.Error) {
                _state.update { it.copy(loading = false, error = productsRes.message) }
                return@launch
            }
            val product = (productsRes as ApiResult.Success).data.firstOrNull {
                it.effectiveId == productId || it.slug == productId
            }
            if (product == null) {
                _state.update { it.copy(loading = false, error = "Không tìm thấy sản phẩm.") }
                return@launch
            }
            val reviewsJob = async { repo.getProductReviews(product.effectiveId) }
            val likedJob = async { if (authRepository.isLoggedIn()) repo.getLikedProductIds() else ApiResult.Success(emptySet()) }
            _state.update {
                it.copy(
                    loading = false,
                    product = product,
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

    fun addToCart(variantIndex: Int?, qty: Int, onNeedAuth: () -> Unit) {
        val product = _state.value.product ?: return
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        val variantName = variantIndex?.let { product.variants.getOrNull(it)?.name }
        viewModelScope.launch {
            _state.update { it.copy(adding = true) }
            when (val res = repo.addToCart(product.effectiveId, variantIndex, variantName, qty)) {
                is ApiResult.Success -> _state.update { it.copy(adding = false, toast = "Đã thêm $qty sản phẩm vào giỏ hàng!") }
                is ApiResult.Error -> _state.update { it.copy(adding = false, toast = res.message) }
            }
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    onNeedAuth: () -> Unit,
    onOpenCart: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedVariantIdx by remember(productId) { mutableIntStateOf(0) }
    var quantity by remember(productId) { mutableIntStateOf(1) }

    LaunchedEffect(productId) { viewModel.load(productId) }
    LaunchedEffect(state.toast) {
        state.toast?.let { onShowMessage(it); viewModel.consumeToast() }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = "Chi tiết sản phẩm",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.toggleLike(onNeedAuth) }) {
                    Icon(
                        imageVector = if (state.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Yêu thích",
                        tint = if (state.isLiked) UriiColors.Secondary else UriiColors.OnSurface
                    )
                }
            }
        )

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
                    AsyncImage(
                        model = ImageUrlResolver.resolve(displayImage),
                        contentDescription = p.name,
                        contentScale = ContentScale.Crop,
                        error = painterResource(R.drawable.urii_logo_mark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(UriiColors.SurfaceContainer)
                    )

                    Column(
                        modifier = Modifier.padding(UriiSpacing.PageMargin),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                CurrencyFormatter.formatVnd(displayPrice),
                                style = MaterialTheme.typography.headlineLarge,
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

                        Text(p.name, style = MaterialTheme.typography.titleLarge, color = UriiColors.OnSurface)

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
                        Text("Đánh giá (${state.reviews.size})", style = MaterialTheme.typography.titleMedium)
                        if (state.reviews.isEmpty()) {
                            Text("Chưa có đánh giá nào cho sản phẩm này.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                        } else {
                            state.reviews.forEach { rev ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = UriiColors.SurfaceCard,
                                    border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(rev.author ?: rev.userName ?: "Khách hàng", style = MaterialTheme.typography.labelLarge)
                                            Text("${"★".repeat(rev.rating.coerceIn(1, 5))}", color = Color(0xFFE6A100))
                                        }
                                        if (!rev.variantName.isNullOrBlank()) {
                                            Text("Phân loại: ${rev.variantName}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                                        }
                                        if (rev.content.isNotBlank()) {
                                            Text(rev.content, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sticky action bar
                Surface(color = UriiColors.SurfaceCard, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(UriiSpacing.PageMargin),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UriiPrimaryButton(
                            text = if (availableStock > 0) "Thêm vào giỏ" else "Tạm hết hàng",
                            enabled = availableStock > 0,
                            loading = state.adding,
                            onClick = {
                                viewModel.addToCart(
                                    if (p.variants.isNotEmpty()) selectedVariantIdx else null,
                                    quantity,
                                    onNeedAuth
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = UriiColors.PrimaryContainer,
                            modifier = Modifier.height(48.dp).clickable(onClick = onOpenCart)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text("Xem giỏ", style = MaterialTheme.typography.labelLarge, color = UriiColors.Primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
