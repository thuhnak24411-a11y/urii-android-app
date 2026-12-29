package com.urii.app.feature.search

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.core.common.ApiResult
import com.urii.app.core.common.CurrencyFormatter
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
    val loading: Boolean = false
)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val repo: UriiRepository
) : ViewModel() {
    private val _state = MutableStateFlow(
        GlobalSearchUiState(
            products = repo.peekCachedProducts().orEmpty(),
            maps = repo.peekCachedMaps().orEmpty()
        )
    )
    val state: StateFlow<GlobalSearchUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.products.isEmpty() && it.maps.isEmpty()) }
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

    val quickTags = listOf("Hạt refill", "Kit DIY", "Bút gắp", "Móc khóa", "Gấu", "Mèo")

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        // Dedicated search header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", tint = UriiColors.PrimaryDark)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (scope == "maps") "Tìm map mẫu..." else "Tìm sản phẩm, mã màu, map mẫu...") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = UriiColors.Primary) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Xóa") }
                    }
                },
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
            listOf("all" to "Tất cả", "products" to "Sản phẩm", "maps" to "Map mẫu").forEach { (id, label) ->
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

        // Quick suggestions when query is empty
        if (query.isBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = UriiSpacing.PageMargin, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTags.take(4).forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { query = tag }
                    ) {
                        Text(tag, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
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
                item { UriiEmptyView("Không tìm thấy kết quả phù hợp cho \"$query\".") }
            }
            if (filteredProducts.isNotEmpty()) {
                item {
                    Text("Sản phẩm (${filteredProducts.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                }
                items(filteredProducts.take(20), key = { "p_${it.effectiveId}" }) { prod ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onOpenProduct(prod.effectiveId) }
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
                    Text("Map mẫu (${filteredMaps.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                }
                items(filteredMaps.take(20), key = { "m_${it.mapId}" }) { map ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onOpenMap(map.mapId) }
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AsyncImage(
                                model = ImageUrlResolver.resolve(map.mainImage),
                                contentDescription = map.mapName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(UriiColors.HeroCream)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(map.mapName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                map.difficulty?.let { UriiStatusBadge(it, UriiColors.Cream, UriiColors.OnCream) }
                            }
                        }
                    }
                }
            }
        }
    }
}
