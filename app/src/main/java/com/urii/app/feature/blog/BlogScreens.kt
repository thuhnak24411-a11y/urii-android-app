package com.urii.app.feature.blog

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiEmptyView
import com.urii.app.core.designsystem.UriiErrorView
import com.urii.app.core.designsystem.UriiLoadingView
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.designsystem.stripHtml
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.data.BlogDto
import com.urii.app.data.CommentDto
import com.urii.app.data.CreateBlogRequest
import com.urii.app.data.UriiRepository
import com.urii.app.domain.repository.AuthRepository
import com.urii.app.feature.auth.UriiFormField
import com.urii.app.feature.auth.UriiPrimaryButton
import com.urii.app.feature.auth.UriiSecondaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val REACTION_EMOJIS = listOf("👍", "❤️", "😂", "😮", "😢")

private val BLOG_SORT_OPTIONS = listOf("Mới nhất", "Nhiều thích", "Nhiều xem")

private val STICKER_MAP: List<Pair<String, Int>> = listOf(
    "chat_sticker_01" to R.drawable.chat_sticker_01,
    "chat_sticker_02" to R.drawable.chat_sticker_02,
    "chat_sticker_03" to R.drawable.chat_sticker_03,
    "chat_sticker_04" to R.drawable.chat_sticker_04,
    "chat_sticker_05" to R.drawable.chat_sticker_05,
    "chat_sticker_06" to R.drawable.chat_sticker_06,
    "chat_sticker_07" to R.drawable.chat_sticker_07,
    "chat_sticker_08" to R.drawable.chat_sticker_08,
    "chat_sticker_09" to R.drawable.chat_sticker_09,
    "chat_sticker_10" to R.drawable.chat_sticker_10,
    "chat_sticker_11" to R.drawable.chat_sticker_11,
    "chat_sticker_12" to R.drawable.chat_sticker_12,
    "chat_sticker_13" to R.drawable.chat_sticker_13,
    "chat_sticker_14" to R.drawable.chat_sticker_14,
    "chat_sticker_15" to R.drawable.chat_sticker_15,
    "chat_sticker_16" to R.drawable.chat_sticker_16,
    "chat_sticker_17" to R.drawable.chat_sticker_17,
    "chat_sticker_18" to R.drawable.chat_sticker_18,
    "chat_sticker_19" to R.drawable.chat_sticker_19,
    "chat_sticker_20" to R.drawable.chat_sticker_20,
    "chat_sticker_21" to R.drawable.chat_sticker_21,
    "chat_sticker_22" to R.drawable.chat_sticker_22,
    "chat_sticker_23" to R.drawable.chat_sticker_23,
    "chat_sticker_24" to R.drawable.chat_sticker_24,
)

private val STICKER_BY_CODE: Map<String, Int> = STICKER_MAP.toMap()
private val STICKER_REGEX = Regex("\\[sticker:(chat_sticker_\\d{2})]")

data class BlogUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val blogs: List<BlogDto> = emptyList(),
    val likedIds: Set<Int> = emptySet(),
    val detail: BlogDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val recentlyPostedCommentId: Int? = null,
    val likers: List<com.urii.app.data.BlogLikerDto> = emptyList(),
    val toast: String? = null
)

private val SENSITIVE_WORD_PATTERNS = listOf(
    "dm", "dmm", "dkm", "vcl", "vl", "cc", "cl", "dit", "du ma", "deo",
    "lon", "buoi", "cac", "ngu", "oc cho", "cho de", "khon nan", "suc vat",
    "fuck", "shit", "bitch", "asshole", "bastard", "dick", "slut", "nigger",
    "scam lua dao", "chui the"
)

private fun normalizeViForModeration(input: String): String {
    val noMarks = java.text.Normalizer.normalize(input.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace('đ', 'd')
    return noMarks.replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
}

private fun containsSensitiveLanguage(text: String): String? {
    val normalized = " ${normalizeViForModeration(text)} "
    return SENSITIVE_WORD_PATTERNS.firstOrNull { term ->
        normalized.contains(" $term ")
    }
}

@HiltViewModel
class BlogViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val authRepository: AuthRepository,
    val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(BlogUiState())
    val state: StateFlow<BlogUiState> = _state.asStateFlow()

    fun loadList() {
        viewModelScope.launch {
            val cached = repo.peekCachedBlogs()
            if (cached != null) {
                _state.update { it.copy(loading = false, error = null, blogs = cached) }
            } else {
                _state.update { it.copy(loading = true, error = null) }
            }
            val bJob = async { repo.getBlogs() }
            val lJob = async { if (authRepository.isLoggedIn()) repo.getMyLikedBlogIds() else ApiResult.Success(emptySet()) }
            val bRes = bJob.await()
            if (bRes is ApiResult.Error) {
                if (cached == null) {
                    _state.update { it.copy(loading = false, error = bRes.message) }
                } else {
                    _state.update { it.copy(loading = false, toast = bRes.message) }
                }
                return@launch
            }
            _state.update {
                it.copy(
                    loading = false,
                    blogs = (bRes as ApiResult.Success).data,
                    likedIds = (lJob.await() as? ApiResult.Success)?.data.orEmpty()
                )
            }
        }
    }

    fun loadDetail(slug: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val res = repo.getBlogDetail(slug)) {
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = res.message) }
                is ApiResult.Success -> {
                    val blog = res.data
                    val cJob = async { repo.getComments(blog.id) }
                    val lJob = async { if (authRepository.isLoggedIn()) repo.getMyLikedBlogIds() else ApiResult.Success(emptySet()) }
                    _state.update {
                        it.copy(
                            loading = false,
                            detail = blog,
                            comments = (cJob.await() as? ApiResult.Success)?.data.orEmpty(),
                            likedIds = (lJob.await() as? ApiResult.Success)?.data.orEmpty()
                        )
                    }
                }
            }
        }
    }

    fun loadLikers(blogId: Int) {
        viewModelScope.launch {
            val res = repo.getBlogLikers(blogId)
            if (res is ApiResult.Success) {
                _state.update { it.copy(likers = res.data.likers) }
            }
        }
    }

    fun toggleLike(blogId: Int, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        viewModelScope.launch {
            val currentlyLiked = _state.value.likedIds.contains(blogId)
            when (val res = repo.toggleLikeBlog(blogId, currentlyLiked)) {
                is ApiResult.Success -> _state.update { st ->
                    val nowLiked = !currentlyLiked
                    val next = if (nowLiked) st.likedIds + blogId else st.likedIds - blogId
                    st.copy(likedIds = next, toast = if (nowLiked) "Đã lưu bài viết!" else "Đã bỏ lưu bài viết.")
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun addComment(blogId: Int, content: String, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        if (content.isBlank()) return
        if (containsSensitiveLanguage(content) != null) {
            _state.update { it.copy(toast = "Bình luận chứa ngôn từ không phù hợp / nhạy cảm. Vui lòng chỉnh sửa lại nhé!") }
            return
        }
        viewModelScope.launch {
            val prevIds = _state.value.comments.map { it.id }.toSet()
            when (val res = repo.createComment(blogId, content)) {
                is ApiResult.Success -> {
                    val refreshed = (repo.getComments(blogId) as? ApiResult.Success)?.data.orEmpty()
                    val newestId = refreshed.firstOrNull { it.id !in prevIds }?.id
                        ?: refreshed.maxByOrNull { it.id }?.id
                    _state.update {
                        it.copy(
                            comments = refreshed,
                            recentlyPostedCommentId = newestId,
                            toast = "Đã đăng bình luận!"
                        )
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun replyToComment(blogId: Int, commentId: Int, content: String, replyToAuthor: String?, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        if (content.isBlank()) return
        if (containsSensitiveLanguage(content) != null) {
            _state.update { it.copy(toast = "Nội dung trả lời chứa ngôn từ không phù hợp / nhạy cảm. Vui lòng chỉnh sửa!") }
            return
        }
        viewModelScope.launch {
            when (val res = repo.replyComment(commentId, content, replyToAuthor)) {
                is ApiResult.Success -> {
                    val refreshed = (repo.getComments(blogId) as? ApiResult.Success)?.data.orEmpty()
                    _state.update { it.copy(comments = refreshed, toast = "Đã trả lời bình luận!") }
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun react(blogId: Int, commentId: Int, emoji: String, onNeedAuth: () -> Unit, replyId: String? = null) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        viewModelScope.launch {
            if (repo.reactComment(commentId, emoji, replyId) is ApiResult.Success) {
                val refreshed = (repo.getComments(blogId) as? ApiResult.Success)?.data.orEmpty()
                _state.update { it.copy(comments = refreshed) }
            }
        }
    }

    fun createPost(title: String, excerpt: String, content: String, category: String, imageUrl: String, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.createBlog(CreateBlogRequest(title.trim(), excerpt.trim(), content.trim(), category.trim(), imageUrl))) {
                is ApiResult.Success -> {
                    _state.update { it.copy(toast = "Đã đăng bài viết!") }
                    onDone()
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    suspend fun uploadImage(context: android.content.Context, uri: Uri): ApiResult<String> =
        repo.uploadImageUri(context, uri)

    fun consumeToast() = _state.update { it.copy(toast = null) }
}

@Composable
fun BlogListScreen(
    mode: String = "all", // all | saved | mine
    onBack: (() -> Unit)? = null,
    onNeedAuth: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenCreate: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: BlogViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentUser by viewModel.sessionStore.currentUser.collectAsStateWithLifecycle()
    val userId = currentUser?.id
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    var selectedSort by remember { mutableStateOf("Mới nhất") }
    var zoomImageUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadList() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    zoomImageUrl?.let { url ->
        ZoomableImageDialog(imageUrl = url, onDismiss = { zoomImageUrl = null })
    }

    val categories = remember(state.blogs) {
        val cats = state.blogs.mapNotNull { it.category?.trim()?.takeIf(String::isNotEmpty) }.distinct()
        listOf("Tất cả") + cats
    }

    val list = remember(state.blogs, state.likedIds, mode, userId, searchQuery, selectedCategory, selectedSort) {
        val base = when (mode) {
            "saved" -> state.blogs.filter { state.likedIds.contains(it.id) }
            "mine" -> state.blogs.filter { !userId.isNullOrBlank() && it.userId == userId }
            else -> state.blogs
        }
        val q = searchQuery.trim().lowercase()
        val filtered = base.filter { blog ->
            val matchCat = selectedCategory == "Tất cả" || blog.category.equals(selectedCategory, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                blog.title.lowercase().contains(q) ||
                blog.excerpt.orEmpty().lowercase().contains(q) ||
                blog.author.orEmpty().lowercase().contains(q)
            matchCat && matchQuery
        }
        when (selectedSort) {
            "Nhiều thích" -> filtered.sortedByDescending { it.likes }
            "Nhiều xem" -> filtered.sortedByDescending { it.views }
            else -> filtered
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = when (mode) {
                "saved" -> com.urii.app.core.designsystem.UriiStrings.t("Bài viết đã lưu", "Saved Posts")
                "mine" -> com.urii.app.core.designsystem.UriiStrings.t("Blog của tôi", "My Blogs")
                else -> com.urii.app.core.designsystem.UriiStrings.t("Cộng đồng DIY", "DIY Community")
            },
            onBack = onBack,
            actions = {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.PrimaryContainer,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { if (userId != null) onOpenCreate() else onNeedAuth() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Add, "Viết bài", tint = UriiColors.Primary, modifier = Modifier.size(16.dp))
                        Text(com.urii.app.core.designsystem.UriiStrings.t("Viết bài", "Post"), style = MaterialTheme.typography.labelMedium, color = UriiColors.Primary)
                    }
                }
            }
        )

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    com.urii.app.core.designsystem.UriiStrings.t("Tìm bài viết, tác giả...", "Search posts, authors..."),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = UriiColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = UriiColors.OnSurfaceVariant) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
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
                .padding(horizontal = UriiSpacing.PageMargin, vertical = 4.dp)
        )

        // Category filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val selected = selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) UriiColors.Primary else UriiColors.SurfaceCard,
                    border = if (selected) null else BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedCategory = cat }
                ) {
                    Text(
                        text = if (cat == "Tất cả") com.urii.app.core.designsystem.UriiStrings.t("Tất cả", "All") else cat,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) UriiColors.OnPrimary else UriiColors.OnSurface,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Sort row
        LazyRow(
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text("Sắp xếp:", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant, modifier = Modifier.padding(end = 2.dp))
            }
            items(BLOG_SORT_OPTIONS) { opt ->
                val active = selectedSort == opt
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) UriiColors.Cream else UriiColors.SurfaceContainer,
                    border = if (active) BorderStroke(0.9.dp, UriiColors.Primary.copy(alpha = 0.5f)) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedSort = opt }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                        color = if (active) UriiColors.PrimaryDark else UriiColors.OnSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        when {
            state.loading -> UriiLoadingView(message = "Đang tải bài viết cộng đồng...")
            state.error != null -> UriiErrorView(state.error!!, viewModel::loadList)
            list.isEmpty() -> UriiEmptyView("Không tìm thấy bài viết phù hợp.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(list, key = { it.id }) { blog ->
                    val resolvedCover = ImageUrlResolver.resolve(blog.image ?: blog.thumbnail)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = UriiColors.SurfaceCard,
                        shadowElevation = 1.dp,
                        border = BorderStroke(1.dp, UriiColors.OutlineVariant.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenDetail(blog.slug) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(UriiColors.HeroCream)
                                    .clickable { if (!resolvedCover.isNullOrBlank()) zoomImageUrl = resolvedCover }
                            ) {
                                AsyncImage(
                                    model = resolvedCover,
                                    contentDescription = blog.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (!resolvedCover.isNullOrBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.ZoomIn, "Phóng to ảnh", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Column(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                blog.category?.let { UriiStatusBadge(it, UriiColors.Cream, UriiColors.PrimaryDark) }
                                Text(blog.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(blog.excerpt.orEmpty(), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                                ) {
                                    UserAvatar(avatarUrl = blog.avatar, size = 24.dp)
                                    Text(
                                        text = "${blog.author ?: "Urii"} • ${blog.date.orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = UriiColors.OnSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Filled.Favorite, null, tint = UriiColors.Primary, modifier = Modifier.size(13.dp))
                                            Text("${blog.likes}", style = MaterialTheme.typography.labelSmall, color = UriiColors.Primary)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Outlined.Visibility, null, tint = UriiColors.OnSurfaceVariant, modifier = Modifier.size(14.dp))
                                            Text("${blog.views}", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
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
}

@Composable
fun BlogDetailScreen(
    slug: String,
    onBack: () -> Unit,
    onNeedAuth: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: BlogViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }
    var showCommentStickers by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<CommentDto?>(null) }
    var replyTargetName by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }
    var showReplyStickers by remember { mutableStateOf(false) }
    var zoomImageUrl by remember { mutableStateOf<String?>(null) }
    var viewingMember by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }
    var showLikesPopup by remember { mutableStateOf(false) }

    LaunchedEffect(slug) { viewModel.loadDetail(slug) }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    zoomImageUrl?.let { url ->
        ZoomableImageDialog(imageUrl = url, onDismiss = { zoomImageUrl = null })
    }
    viewingMember?.let { (memberName, memberAvatar, memberCover) ->
        val memberPosts = remember(state.blogs, memberName) {
            state.blogs.filter { it.author.equals(memberName, ignoreCase = true) }
        }
        BlogMemberProfileDialog(
            name = memberName,
            avatarUrl = memberAvatar,
            coverUrl = memberCover ?: memberPosts.firstNotNullOfOrNull { it.cover?.takeIf(String::isNotBlank) },
            posts = memberPosts,
            onDismiss = { viewingMember = null }
        )
    }

    val blog = state.detail
    val isLiked = blog != null && state.likedIds.contains(blog.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UriiColors.Surface)
            .imePadding()
    ) {
        UriiTopBar(
            title = "Chi tiết bài viết",
            onBack = onBack,
            actions = {
                if (blog != null) {
                    IconButton(onClick = { viewModel.toggleLike(blog.id, onNeedAuth) }) {
                        Icon(if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Thích", tint = UriiColors.Secondary)
                    }
                }
            }
        )
        when {
            state.loading -> UriiLoadingView()
            blog == null -> UriiErrorView(state.error ?: "Không tìm thấy bài viết.", onRetry = { viewModel.loadDetail(slug) })
            else -> Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val resolvedCover = ImageUrlResolver.resolve(blog.image ?: blog.thumbnail)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(UriiColors.HeroCream)
                        .clickable { if (!resolvedCover.isNullOrBlank()) zoomImageUrl = resolvedCover }
                ) {
                    AsyncImage(
                        model = resolvedCover,
                        contentDescription = blog.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!resolvedCover.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.5f),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.ZoomIn, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Xem ảnh", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }

                // Interaction summary row directly beneath cover image (Views • Likes • Comments)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UriiColors.HeroCream,
                    border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.Visibility, null, tint = UriiColors.PrimaryDark, modifier = Modifier.size(17.dp))
                            Text("${blog.views}", style = MaterialTheme.typography.labelLarge, color = UriiColors.PrimaryDark)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable { viewModel.toggleLike(blog.id, onNeedAuth) }
                        ) {
                            Icon(
                                if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                null,
                                tint = UriiColors.Primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text("${blog.likes}", style = MaterialTheme.typography.labelLarge, color = UriiColors.Primary)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable { showLikesPopup = true }
                        ) {
                            Icon(Icons.Outlined.ChatBubbleOutline, null, tint = UriiColors.PrimaryDark, modifier = Modifier.size(16.dp))
                            Text("${state.comments.size} • Chi tiết", style = MaterialTheme.typography.labelMedium, color = UriiColors.PrimaryDark)
                        }
                    }
                }
                if (showLikesPopup) {
                    LaunchedEffect(blog.id) { viewModel.loadLikers(blog.id) }
                    BlogInteractionsDialog(
                        blog = blog,
                        comments = state.comments,
                        likers = state.likers,
                        isLikedByMe = isLiked,
                        onDismiss = { showLikesPopup = false }
                    )
                }

                blog.category?.let { UriiStatusBadge(it, UriiColors.Cream, UriiColors.PrimaryDark) }
                Text(blog.title, style = MaterialTheme.typography.headlineMedium, color = UriiColors.PrimaryDark)

                // Author bar with clickable avatar -> Mini Profile
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewingMember = Triple(blog.author ?: "Urii", blog.avatar, blog.cover) }
                        .padding(vertical = 2.dp)
                ) {
                    UserAvatar(avatarUrl = blog.avatar, size = 38.dp)
                    Column(Modifier.weight(1f)) {
                        Text(blog.author ?: "Urii", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                        Text("${blog.date.orEmpty()} • ${blog.views} lượt xem", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                    }
                }

                Text(stripHtml(blog.content ?: blog.excerpt), style = MaterialTheme.typography.bodyLarge, color = UriiColors.OnSurface)

                HorizontalDivider(color = UriiColors.OutlineVariant)
                Text("Bình luận (${state.comments.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)

                // Comment composer with full 24-sticker picker
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (showCommentStickers) UriiColors.Cream else UriiColors.SurfaceCard,
                        border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { showCommentStickers = !showCommentStickers }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Mood,
                                contentDescription = "Chọn sticker",
                                tint = if (showCommentStickers) UriiColors.Primary else UriiColors.OnSurfaceVariant
                            )
                        }
                    }
                    UriiFormField(
                        commentText,
                        { commentText = it },
                        "Viết bình luận",
                        "Chia sẻ cảm nghĩ của bạn...",
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(visible = showCommentStickers) {
                    StickerPickerTray(
                        onPickSticker = { code ->
                            val payload = if (commentText.isBlank()) "[sticker:$code]" else "${commentText.trim()} [sticker:$code]"
                            viewModel.addComment(blog.id, payload, onNeedAuth)
                            commentText = ""
                            showCommentStickers = false
                        }
                    )
                }

                UriiPrimaryButton(
                    "Gửi bình luận",
                    enabled = commentText.isNotBlank(),
                    onClick = {
                        viewModel.addComment(blog.id, commentText, onNeedAuth)
                        commentText = ""
                        showCommentStickers = false
                    }
                )

                // Comment filter/sort bar (default: newest first!)
                var commentFilter by remember(blog.id) { mutableStateOf("newest") }
                val displayedComments = remember(state.comments, commentFilter, state.recentlyPostedCommentId) {
                    val base = when (commentFilter) {
                        "oldest" -> state.comments.sortedBy { it.id }
                        "popular" -> state.comments.sortedByDescending { it.reactions.size + it.replies.size }
                        "sticker" -> state.comments.filter { it.content.contains("[sticker:") }
                        else -> state.comments.sortedByDescending { it.id }
                    }
                    val pinId = state.recentlyPostedCommentId
                    if (pinId != null) {
                        val pinned = base.firstOrNull { it.id == pinId }
                        if (pinned != null) listOf(pinned) + base.filterNot { it.id == pinId } else base
                    } else base
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "newest" to "Mới nhất",
                        "oldest" to "Cũ nhất",
                        "popular" to "Nhiều tương tác",
                        "sticker" to "Có sticker"
                    ).forEach { (id, label) ->
                        val active = commentFilter == id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) UriiColors.Primary else UriiColors.SurfaceCard,
                            border = BorderStroke(0.8.dp, if (active) UriiColors.Primary else UriiColors.SoftCardBorder),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { commentFilter = id }
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else UriiColors.PrimaryDark,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Comment cards with avatars, newly-posted yellow highlight, redesigned reply threads & stickers
                if (displayedComments.isEmpty()) {
                    Text("Không có bình luận nào khớp bộ lọc.", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                }
                displayedComments.forEach { c ->
                    val isJustPosted = state.recentlyPostedCommentId == c.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isJustPosted) Color(0xFFFFF6C2) else UriiColors.SurfaceCard,
                        shadowElevation = if (isJustPosted) 2.dp else 1.dp,
                        border = BorderStroke(
                            if (isJustPosted) 1.3.dp else 0.9.dp,
                            if (isJustPosted) Color(0xFFE6B800) else UriiColors.SoftCardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Comment header with clickable avatar -> Mini Profile
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewingMember = Triple(c.author ?: "Thành viên", c.avatar, c.cover) }
                            ) {
                                UserAvatar(avatarUrl = c.avatar, size = 34.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        c.author ?: "Thành viên",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = UriiColors.PrimaryDark
                                    )
                                    c.time?.takeIf(String::isNotBlank)?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                                    }
                                }
                                if (isJustPosted) {
                                    UriiStatusBadge("Vừa đăng", Color(0xFFFFE57F), UriiColors.PrimaryDark)
                                }
                            }

                            CommentRichBody(content = c.content, isReply = false)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    REACTION_EMOJIS.forEach { e ->
                                        val cnt = c.reactions.count { it.emoji == e }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (cnt > 0) UriiColors.PrimaryContainer else UriiColors.SurfaceContainer,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { viewModel.react(blog.id, c.id, e, onNeedAuth) }
                                        ) {
                                            Text(
                                                if (cnt > 0) "$e $cnt" else e,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        replyingTo = c
                                        replyTargetName = c.author
                                        replyText = ""
                                        showReplyStickers = false
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Reply, null, tint = UriiColors.Primary, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Trả lời", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UriiColors.Primary)
                                }
                            }

                            // Redesigned threaded replies
                            if (c.replies.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    c.replies.forEach { r ->
                                        // Facebook-style visual nesting: replies targeting another reply indent one level deeper!
                                        val isNestedReply = !r.replyToAuthor.isNullOrBlank() &&
                                            !r.replyToAuthor.equals(c.author, ignoreCase = true)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = if (isNestedReply) 20.dp else 0.dp)
                                                .height(IntrinsicSize.Min),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .fillMaxHeight()
                                                    .background(
                                                        if (isNestedReply) UriiColors.SoftTaglineBorder else UriiColors.PrimaryContainer,
                                                        RoundedCornerShape(2.dp)
                                                    )
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isNestedReply) UriiColors.Cream.copy(alpha = 0.5f) else UriiColors.HeroCream,
                                                border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { viewingMember = Triple(r.author ?: "Thành viên", r.avatar, r.cover) }
                                                    ) {
                                                        UserAvatar(avatarUrl = r.avatar, size = 26.dp)
                                                        Column(Modifier.weight(1f)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Text(
                                                                    r.author ?: "Thành viên",
                                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                    color = UriiColors.PrimaryDark
                                                                )
                                                                if (!r.replyToAuthor.isNullOrBlank()) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(6.dp),
                                                                        color = UriiColors.Cream
                                                                    ) {
                                                                        Text(
                                                                            "@${r.replyToAuthor}",
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                                            color = UriiColors.Primary,
                                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            r.time?.takeIf(String::isNotBlank)?.let {
                                                                Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = UriiColors.OnSurfaceVariant)
                                                            }
                                                        }
                                                        Text(
                                                            "Trả lời",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = UriiColors.Primary,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable {
                                                                    replyingTo = c
                                                                    replyTargetName = r.author
                                                                    replyText = ""
                                                                    showReplyStickers = false
                                                                }
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    CommentRichBody(content = r.content, isReply = true)
                                                    // Reactions on replies (mirrors web Facebook-style comment interaction)
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        REACTION_EMOJIS.forEach { e ->
                                                            val cnt = r.reactions.count { it.emoji == e }
                                                            Surface(
                                                                shape = RoundedCornerShape(999.dp),
                                                                color = if (cnt > 0) UriiColors.PrimaryContainer else UriiColors.SurfaceCard,
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(999.dp))
                                                                    .clickable { viewModel.react(blog.id, c.id, e, onNeedAuth, replyId = r.id) }
                                                            ) {
                                                                Text(
                                                                    if (cnt > 0) "$e $cnt" else e,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp)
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

                            // Inline reply composer with sticker tray
                            if (replyingTo?.id == c.id) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (showReplyStickers) UriiColors.Cream else UriiColors.SurfaceContainer,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .clickable { showReplyStickers = !showReplyStickers }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Outlined.Mood,
                                                    "Sticker trả lời",
                                                    tint = if (showReplyStickers) UriiColors.Primary else UriiColors.OnSurfaceVariant,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        UriiFormField(
                                            replyText,
                                            { replyText = it },
                                            "Trả lời ${replyTargetName ?: c.author ?: "thành viên"}",
                                            "Nhập nội dung trả lời...",
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            enabled = replyText.isNotBlank(),
                                            onClick = {
                                                viewModel.replyToComment(blog.id, c.id, replyText, replyTargetName ?: c.author, onNeedAuth)
                                                replyingTo = null; replyText = ""; showReplyStickers = false
                                            }
                                        ) { Text("Gửi", color = UriiColors.Primary, fontWeight = FontWeight.Bold) }
                                    }
                                    AnimatedVisibility(visible = showReplyStickers) {
                                        StickerPickerTray(
                                            onPickSticker = { code ->
                                                val payload = if (replyText.isBlank()) "[sticker:$code]" else "${replyText.trim()} [sticker:$code]"
                                                viewModel.replyToComment(blog.id, c.id, payload, replyTargetName ?: c.author, onNeedAuth)
                                                replyingTo = null; replyText = ""; showReplyStickers = false
                                            }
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
private fun BlogMemberProfileDialog(
    name: String,
    avatarUrl: String?,
    coverUrl: String? = null,
    posts: List<BlogDto>,
    onDismiss: () -> Unit
) {
    val joinedLabel = remember(posts) {
        posts.mapNotNull { it.date?.take(10)?.takeIf(String::isNotBlank) }.minOrNull()
    }
    val totalViews = remember(posts) { posts.sumOf { it.views } }
    val totalLikes = remember(posts) { posts.sumOf { it.likes } }
    val resolvedCover = ImageUrlResolver.resolve(coverUrl?.takeIf { it.isNotBlank() })

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = UriiColors.SurfaceCard,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Cover banner + overlapping circular avatar (user's saved cover, fallback to bg_cover_default)
                Box(modifier = Modifier.fillMaxWidth().height(152.dp)) {
                    if (!resolvedCover.isNullOrBlank()) {
                        AsyncImage(
                            model = resolvedCover,
                            contentDescription = "Ảnh bìa",
                            placeholder = painterResource(R.drawable.bg_cover_default),
                            error = painterResource(R.drawable.bg_cover_default),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(114.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.bg_cover_default),
                            contentDescription = "Ảnh bìa mặc định",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(114.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, "Đóng", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(3.5.dp, UriiColors.SurfaceCard),
                        shadowElevation = 4.dp,
                        modifier = Modifier.align(Alignment.BottomCenter).size(76.dp)
                    ) {
                        UserAvatar(avatarUrl = avatarUrl, size = 76.dp)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UriiStatusBadge("Thành viên Urii", UriiColors.Cream, UriiColors.PrimaryDark)
                        if (joinedLabel != null) {
                            UriiStatusBadge("Tham gia từ $joinedLabel", UriiColors.SurfaceContainer, UriiColors.OnSurfaceVariant)
                        }
                    }

                    // Bio card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = UriiColors.SurfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Tiểu sử", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                            Text(
                                if (posts.isNotEmpty())
                                    "Đam mê sáng tạo hạt nhựa ủi Perler Beads & chia sẻ kinh nghiệm DIY tại cộng đồng Urii."
                                else
                                    "Thành viên tích cực tương tác và bình luận tại cộng đồng sáng tạo Urii Handmade.",
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                        }
                    }

                    // Social stats row
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = UriiColors.HeroCream,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${posts.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.Primary)
                                Text("Bài viết", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$totalLikes", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.Primary)
                                Text("Lượt thích", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$totalViews", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                                Text("Lượt xem", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                            }
                        }
                    }

                    // Published posts list with cover thumbnails
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Bài viết đã đăng (${posts.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = UriiColors.PrimaryDark
                        )
                        if (posts.isEmpty()) {
                            Text(
                                "Thành viên này chưa đăng bài viết công khai nào.",
                                style = MaterialTheme.typography.bodySmall,
                                color = UriiColors.OnSurfaceVariant
                            )
                        } else {
                            posts.take(5).forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = UriiColors.SurfaceContainer,
                                    border = BorderStroke(0.7.dp, UriiColors.SoftCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = ImageUrlResolver.resolve(p.image ?: p.thumbnail),
                                            contentDescription = p.title,
                                            error = painterResource(R.drawable.urii_logo_mark),
                                            placeholder = painterResource(R.drawable.urii_logo_mark),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(UriiColors.HeroCream)
                                        )
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(p.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = UriiColors.OnSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                listOfNotNull(p.category, p.date?.take(10)).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = UriiColors.OnSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("Đóng", color = UriiColors.Primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BlogInteractionsDialog(
    blog: BlogDto,
    comments: List<CommentDto>,
    likers: List<com.urii.app.data.BlogLikerDto>,
    isLikedByMe: Boolean,
    onDismiss: () -> Unit
) {
    val allReactions = remember(comments) {
        comments.flatMap { it.reactions } + comments.flatMap { c -> c.replies.flatMap { it.reactions } }
    }
    val emojiSummary = remember(allReactions) {
        allReactions.groupBy { it.emoji }.entries.sortedByDescending { it.value.size }
    }
    val uniqueCommenters = remember(comments) {
        (comments.mapNotNull { it.author?.takeIf(String::isNotBlank) } +
            comments.flatMap { c -> c.replies.mapNotNull { it.author?.takeIf(String::isNotBlank) } }).distinct()
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UriiColors.SurfaceCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text("Tổng hợp lượt tương tác", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = UriiColors.HeroCream, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${blog.views}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                            Text("Lượt xem", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${blog.likes}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.Primary)
                            Text("Lượt thích", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${comments.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = UriiColors.PrimaryDark)
                            Text("Bình luận", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                        }
                    }
                }
                if (likers.isNotEmpty()) {
                    Text("Người đã thích bài viết (${likers.size}):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        likers.take(15).forEach { liker ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                UserAvatar(avatarUrl = liker.avatar, size = 28.dp)
                                Text(liker.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = UriiColors.OnSurface)
                            }
                        }
                    }
                } else if (isLikedByMe) {
                    Text("❤️ Bạn đã thích bài viết này.", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = UriiColors.Primary)
                }
                if (emojiSummary.isNotEmpty()) {
                    Text("Cảm xúc trên bình luận (${allReactions.size}):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        emojiSummary.forEach { (emoji, list) ->
                            Surface(shape = RoundedCornerShape(999.dp), color = UriiColors.Cream) {
                                Text("$emoji ${list.size}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
                if (uniqueCommenters.isNotEmpty()) {
                    Text("Thành viên tham gia bình luận (${uniqueCommenters.size}):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                    Text(uniqueCommenters.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng", color = UriiColors.Primary, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun UserAvatar(
    avatarUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = UriiColors.Cream,
        border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
        modifier = modifier.size(size)
    ) {
        AsyncImage(
            model = ImageUrlResolver.resolve(avatarUrl),
            contentDescription = "Ảnh đại diện",
            placeholder = painterResource(R.drawable.img_avatar_default),
            error = painterResource(R.drawable.img_avatar_default),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
        )
    }
}

@Composable
private fun CommentRichBody(content: String, isReply: Boolean) {
    val matches = STICKER_REGEX.findAll(content).toList()
    val plainText = STICKER_REGEX.replace(content, "").trim()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (plainText.isNotEmpty()) {
            Text(
                text = plainText,
                style = if (isReply) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = UriiColors.OnSurface
            )
        }
        if (matches.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                matches.forEach { m ->
                    val code = m.groupValues[1]
                    val resId: Int? = STICKER_BY_CODE[code]
                    if (resId != null) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = "Sticker",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (isReply) 72.dp else 88.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerPickerTray(
    onPickSticker: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = UriiColors.HeroCream,
        border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Chọn sticker Urii (24 mẫu)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = UriiColors.PrimaryDark
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().height(210.dp)
            ) {
                items(STICKER_MAP, key = { it.first }) { (code, resId) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.6.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPickSticker(code) }
                    ) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = code,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomableImageDialog(
    imageUrl: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) { scale = 1f; offset = Offset.Zero } else { scale = 2.4f }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale > 1.05f) offset + pan else Offset.Zero
                    }
                }
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Ảnh phóng to",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 40.dp, end = 18.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, "Đóng", tint = Color.White)
                }
            }
            Text(
                text = "Chụm để phóng to • Chạm đúp để đặt lại",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp)
            )
        }
    }
}

@Composable
fun BlogCreateScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    viewModel: BlogViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var excerpt by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Hướng dẫn DIY") }
    var imageUrl by remember { mutableStateOf("") }
    var localCoverUri by remember { mutableStateOf<Uri?>(null) }
    var uploading by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf(false) }
    var acceptedGuidelines by remember { mutableStateOf(false) }
    var showGuidelines by remember { mutableStateOf(false) }

    val categories = listOf("Hướng dẫn DIY", "Ý tưởng thiết kế", "Góc nghệ thuật", "Mẹo vặt")
    val wordCount = remember(content) {
        content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun wrapOrAppend(prefix: String, suffix: String = "") {
        content = if (content.isBlank()) "${prefix}nội dung$suffix"
        else "$content\n${prefix}nội dung$suffix"
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            localCoverUri = uri
            scope.launch {
                uploading = true
                when (val res = viewModel.uploadImage(context, uri)) {
                    is ApiResult.Success -> {
                        imageUrl = res.data
                        onShowMessage("Đã tải ảnh bìa thành công!")
                    }
                    is ApiResult.Error -> {
                        localCoverUri = null
                        onShowMessage(res.message)
                    }
                }
                uploading = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface).imePadding()) {
        UriiTopBar("Viết bài mới", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Community guidelines collapsible banner (inherited from web blog-create)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (acceptedGuidelines) UriiColors.SuccessContainer.copy(alpha = 0.45f) else UriiColors.HeroCream,
                border = BorderStroke(0.9.dp, if (acceptedGuidelines) UriiColors.OnSuccessContainer.copy(alpha = 0.3f) else UriiColors.SoftTaglineBorder),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { showGuidelines = !showGuidelines }
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (acceptedGuidelines) "✓ Đã đồng ý quy chuẩn cộng đồng" else "Quy chuẩn cộng đồng Urii",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = UriiColors.PrimaryDark
                        )
                        Text(
                            if (showGuidelines) "Thu gọn" else "Xem",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = UriiColors.Primary
                        )
                    }
                    AnimatedVisibility(visible = showGuidelines) {
                        Text(
                            "1. Văn minh & Tôn trọng: Không ngôn từ thô tục, công kích.\n" +
                                "2. Tác quyền: Ghi nguồn khi dùng mẫu sưu tầm.\n" +
                                "3. An toàn: Chia sẻ đúng kinh nghiệm ủi hạt nhiệt an toàn.\n" +
                                "4. Không spam quảng cáo ngoài cộng đồng Urii.",
                            style = MaterialTheme.typography.bodySmall,
                            color = UriiColors.OnSurfaceVariant
                        )
                    }
                }
            }

            // Cover image uploader + LIVE PREVIEW!
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = UriiColors.SurfaceCard,
                border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ảnh bìa bài viết", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = UriiColors.PrimaryDark)
                    val previewModel: Any? = localCoverUri ?: ImageUrlResolver.resolve(imageUrl)
                    if (previewModel != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(UriiColors.HeroCream)
                        ) {
                            AsyncImage(
                                model = previewModel,
                                contentDescription = "Ảnh bìa đã tải",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { localCoverUri = null; imageUrl = "" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Close, "Xóa ảnh bìa", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (uploading) Color(0xCC332527) else Color(0xCC1E7A3D),
                                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                            ) {
                                Text(
                                    if (uploading) "Đang tải lên..." else "✓ Đã tải ảnh bìa",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    UriiSecondaryButton(
                        text = if (uploading) "Đang tải ảnh..." else if (previewModel != null) "Đổi ảnh bìa khác" else "Chọn ảnh bìa",
                        enabled = !uploading,
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }
            }

            UriiFormField(
                title, { title = it }, "Tiêu đề bài viết *", "VD: Mẹo ủi hạt đều đẹp...",
                errorText = if (submitted && title.isBlank()) "Vui lòng nhập tiêu đề bài viết" else null
            )

            // Category chips (matching web options)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Chuyên mục", style = MaterialTheme.typography.labelMedium, color = UriiColors.OnSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val active = category == cat
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) UriiColors.Primary else UriiColors.SurfaceCard,
                            border = if (active) null else BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { category = cat }
                        ) {
                            Text(
                                cat,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else UriiColors.OnSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            UriiFormField(excerpt, { excerpt = it }, "Mô tả ngắn", "Tóm tắt nội dung...")

            // Web-style Rich Text Editor card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = UriiColors.SurfaceCard,
                border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Editor toolbar (inherited from web blog-create.html)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().background(UriiColors.HeroCream)
                    ) {
                        val tools = listOf(
                            "B" to { wrapOrAppend("**", "**") },
                            "I" to { wrapOrAppend("*", "*") },
                            "H2" to { wrapOrAppend("## ") },
                            "H3" to { wrapOrAppend("### ") },
                            "• List" to { wrapOrAppend("- ") },
                            "1. List" to { wrapOrAppend("1. ") },
                            "❝ Trích dẫn" to { wrapOrAppend("> ") },
                            "— Kẻ ngang" to { content = "$content\n---\n" }
                        )
                        items(tools) { (label, action) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = UriiColors.SurfaceCard,
                                border = BorderStroke(0.8.dp, UriiColors.OutlineVariant),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = action)
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = UriiColors.PrimaryDark,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (previewMode) UriiColors.Primary else UriiColors.Cream,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { previewMode = !previewMode }
                            ) {
                                Text(
                                    if (previewMode) "Soạn thảo" else "Xem trước",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (previewMode) Color.White else UriiColors.PrimaryDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = UriiColors.OutlineVariant)

                    if (previewMode) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                if (content.isBlank()) "Chưa có nội dung để xem trước..." else content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (content.isBlank()) UriiColors.OnSurfaceVariant else UriiColors.OnSurface
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            placeholder = {
                                Text(
                                    "Bắt đầu viết nội dung bài viết của bạn tại đây...\nDùng thanh công cụ phía trên để định dạng tiêu đề, in đậm, danh sách...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = UriiColors.OnSurfaceVariant
                                )
                            },
                            isError = submitted && content.isBlank(),
                            supportingText = if (submitted && content.isBlank()) {
                                { Text("Vui lòng nhập nội dung bài viết") }
                            } else null,
                            minLines = 7,
                            maxLines = 16,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = UriiColors.OnSurface),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = UriiColors.OutlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Số từ: $wordCount", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
                        Text(
                            if (acceptedGuidelines) "Sẵn sàng xuất bản" else "Cần đồng ý quy chuẩn",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (acceptedGuidelines) UriiColors.OnSuccessContainer else UriiColors.Primary
                        )
                    }
                }
            }

            // Consent toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { acceptedGuidelines = !acceptedGuidelines }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Checkbox(
                    checked = acceptedGuidelines,
                    onCheckedChange = { acceptedGuidelines = it }
                )
                Text(
                    "Tôi đồng ý tuân thủ Quy chuẩn cộng đồng & Hướng dẫn đăng bài Urii.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UriiColors.OnSurface
                )
            }

            UriiPrimaryButton("Đăng bài viết", enabled = !uploading, onClick = {
                submitted = true
                if (title.isBlank() || content.isBlank()) {
                    onShowMessage("Vui lòng nhập đầy đủ tiêu đề và nội dung bài viết.")
                    return@UriiPrimaryButton
                }
                if (!acceptedGuidelines) {
                    onShowMessage("Vui lòng tích đồng ý Quy chuẩn cộng đồng trước khi đăng bài.")
                    return@UriiPrimaryButton
                }
                viewModel.createPost(title, excerpt, content, category, imageUrl, onDone = onBack)
            })
        }
    }
}
