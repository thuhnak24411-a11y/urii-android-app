package com.urii.app.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
import com.urii.app.core.datastore.UriiSettingsStore
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.ProductDto
import com.urii.app.data.SampleMapDto
import com.urii.app.data.UriiRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GlobalSearchUiState(
    val products: List<ProductDto> = emptyList(),
    val maps: List<SampleMapDto> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val loading: Boolean = false
)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val settingsStore: UriiSettingsStore
) : ViewModel() {
    private val _state = MutableStateFlow(
        GlobalSearchUiState(
            products = repo.peekCachedProducts().orEmpty(),
            maps = repo.peekCachedMaps().orEmpty(),
            recentSearches = settingsStore.recentSearches()
        )
    )
    val state: StateFlow<GlobalSearchUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = it.products.isEmpty() && it.maps.isEmpty(),
                    recentSearches = settingsStore.recentSearches()
                )
            }
            val pJob = async { repo.getProducts() }
            val mJob = async { repo.getSampleMaps() }
            _state.update {
                it.copy(
                    loading = false,
                    products = (pJob.await() as? ApiResult.Success)?.data ?: it.products,
                    maps = (mJob.await() as? ApiResult.Success)?.data ?: it.maps
                )
            }
        }
    }

    fun saveSearch(q: String) {
        if (q.trim().isBlank()) return
        val updated = settingsStore.addRecentSearch(q)
        _state.update { it.copy(recentSearches = updated) }
    }

    fun removeSearch(q: String) {
        val updated = settingsStore.removeRecentSearch(q)
        _state.update { it.copy(recentSearches = updated) }
    }

    fun clearSearches() {
        settingsStore.clearRecentSearches()
        _state.update { it.copy(recentSearches = emptyList()) }
    }
}

@Composable
fun GlobalSearchScreen(
    initialScope: String = "all",
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenMap: (String) -> Unit,
    viewModel: GlobalSearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var scope by remember(initialScope) { mutableStateOf(initialScope) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        viewModel.load()
        runCatching { focusRequester.requestFocus() }
    }

    val normalized = query.trim().lowercase()
    val filteredProducts = remember(state.products, normalized, scope) {
        if (scope == "maps") emptyList()
        else state.products.filter {
            normalized.isBlank() || it.name.lowercase().contains(normalized) || it.slug.lowercase().contains(normalized)
        }
    }
    val filteredMaps = remember(state.maps, normalized, scope) {
        if (scope == "products") emptyList()
        else state.maps.filter {
            normalized.isBlank() || it.mapName.lowercase().contains(normalized) || it.categories.any { c -> c.lowercase().contains(normalized) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        // Dedicated search header with smaller placeholder text
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, com.urii.app.core.designsystem.UriiStrings.t("Quay lại", "Back"), tint = UriiColors.PrimaryDark)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (scope == "maps") com.urii.app.core.designsystem.UriiStrings.t("Tìm map mẫu...", "Search sample maps...")
                        else com.urii.app.core.designsystem.UriiStrings.t("Tìm sản phẩm, mã màu, map...", "Search products, colors, maps..."),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = UriiColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = UriiColors.Primary, modifier = Modifier.size(19.dp)) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, com.urii.app.core.designsystem.UriiStrings.t("Xóa", "Clear"), modifier = Modifier.size(18.dp)) }
                    }
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, color = UriiColors.OnSurface),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.saveSearch(query) }),
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = UriiColors.Primary,
                    unfocusedBorderColor = UriiColors.SoftCardBorder,
                    focusedContainerColor = UriiColors.SurfaceCard,
                    unfocusedContainerColor = UriiColors.SurfaceCard
                ),
                modifier = Modifier.weight(1f).focusRequester(focusRequester)
            )
        }

        // Scope filter pills
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = UriiSpacing.PageMargin, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "all" to com.urii.app.core.designsystem.UriiStrings.t("Tất cả", "All"),
                "products" to com.urii.app.core.designsystem.UriiStrings.t("Sản phẩm", "Shop"),
                "maps" to com.urii.app.core.designsystem.UriiStrings.t("Map mẫu", "Maps")
            ).forEach { (id, label) ->
                val active = scope == id
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) UriiColors.Primary else UriiColors.Cream,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { scope = id }
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) UriiColors.OnPrimary else UriiColors.OnCream,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // ONLY user's real recent searches when query is empty (no hardcoded default tags!)
        if (query.isBlank() && state.recentSearches.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = UriiSpacing.PageMargin, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.History, null, tint = UriiColors.OnSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(
                            com.urii.app.core.designsystem.UriiStrings.t("Tìm kiếm gần đây", "Recent searches"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = UriiColors.PrimaryDark
                        )
                    }
                    TextButton(onClick = viewModel::clearSearches, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                        Text(com.urii.app.core.designsystem.UriiStrings.t("Xóa lịch sử", "Clear history"), style = MaterialTheme.typography.labelSmall, color = UriiColors.Primary)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.recentSearches.forEach { term ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = UriiColors.SurfaceCard,
                            border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                query = term
                                viewModel.saveSearch(term)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(term, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurface)
                                Icon(
                                    Icons.Filled.Close,
                                    com.urii.app.core.designsystem.UriiStrings.t("Xóa từ khóa", "Remove keyword"),
                                    tint = UriiColors.OnSurfaceVariant,
                                    modifier = Modifier.size(13.dp).clickable { viewModel.removeSearch(term) }
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredProducts.isEmpty() && filteredMaps.isEmpty() && !state.loading) {
                item {
                    UriiEmptyView(
                        com.urii.app.core.designsystem.UriiStrings.t(
                            "Không tìm thấy kết quả phù hợp cho \"$query\".",
                            "No matching results found for \"$query\"."
                        )
                    )
                }
            }
            if (filteredProducts.isNotEmpty()) {
                item {
                    Text(
                        com.urii.app.core.designsystem.UriiStrings.t("Sản phẩm (${filteredProducts.size})", "Products (${filteredProducts.size})"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = UriiColors.PrimaryDark
                    )
                }
                items(filteredProducts.take(20), key = { "p_${it.effectiveId}" }) { prod ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            viewModel.saveSearch(query)
                            onOpenProduct(prod.effectiveId)
                        }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AsyncImage(
                                model = ImageUrlResolver.resolve(prod.image),
                                contentDescription = prod.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(UriiColors.HeroCream)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(prod.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(CurrencyFormatter.formatVnd(prod.displayPrice), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.Primary)
                            }
                        }
                    }
                }
            }
            if (filteredMaps.isNotEmpty()) {
                item {
                    Text(
                        com.urii.app.core.designsystem.UriiStrings.t("Map mẫu (${filteredMaps.size})", "Sample maps (${filteredMaps.size})"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = UriiColors.PrimaryDark
                    )
                }
                items(filteredMaps.take(20), key = { "m_${it.mapId}" }) { map ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            viewModel.saveSearch(query)
                            onOpenMap(map.mapId)
                        }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AsyncImage(
                                model = ImageUrlResolver.resolve(map.mainImage),
                                contentDescription = map.mapName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(UriiColors.HeroCream)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(map.mapName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                map.difficulty?.let { UriiStatusBadge(it, UriiColors.Cream, UriiColors.OnCream) }
                            }
                        }
                    }
                }
            }
        }
    }
}
