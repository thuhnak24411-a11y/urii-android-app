package com.urii.app.feature.blog

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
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

data class BlogUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val blogs: List<BlogDto> = emptyList(),
    val likedIds: Set<Int> = emptySet(),
    val detail: BlogDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val toast: String? = null
)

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
            _state.update { it.copy(loading = true, error = null) }
            val bJob = async { repo.getBlogs() }
            val lJob = async { if (authRepository.isLoggedIn()) repo.getMyLikedBlogIds() else ApiResult.Success(emptySet()) }
            val bRes = bJob.await()
            if (bRes is ApiResult.Error) {
                _state.update { it.copy(loading = false, error = bRes.message) }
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
            val bRes = repo.getBlogDetail(slug)
            if (bRes is ApiResult.Error) {
                _state.update { it.copy(loading = false, error = bRes.message) }
                return@launch
            }
            val blog = (bRes as ApiResult.Success).data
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

    fun toggleLike(blogId: Int, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        val liked = _state.value.likedIds.contains(blogId)
        viewModelScope.launch {
            when (val res = repo.toggleLikeBlog(blogId, liked)) {
                is ApiResult.Success -> _state.update { s ->
                    s.copy(likedIds = if (res.data) s.likedIds + blogId else s.likedIds - blogId)
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun addComment(blogId: Int, content: String, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        if (content.isBlank()) return
        viewModelScope.launch {
            when (val res = repo.createComment(blogId, content)) {
                is ApiResult.Success -> {
                    val refreshed = (repo.getComments(blogId) as? ApiResult.Success)?.data.orEmpty()
                    _state.update { it.copy(comments = refreshed, toast = "Đã đăng bình luận!") }
                }
                is ApiResult.Error -> _state.update { it.copy(toast = res.message) }
            }
        }
    }

    fun replyToComment(blogId: Int, commentId: Int, content: String, replyToAuthor: String?, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        if (content.isBlank()) return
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

    fun react(blogId: Int, commentId: Int, emoji: String, onNeedAuth: () -> Unit) {
        if (!authRepository.isLoggedIn()) { onNeedAuth(); return }
        viewModelScope.launch {
            if (repo.reactComment(commentId, emoji) is ApiResult.Success) {
                val refreshed = (repo.getComments(blogId) as? ApiResult.Success)?.data.orEmpty()
                _state.update { it.copy(comments = refreshed) }
            }
        }
    }

    fun createPost(title: String, excerpt: String, content: String, category: String, image: String, onDone: () -> Unit) {
        viewModelScope.launch {
            when (val res = repo.createBlog(CreateBlogRequest(title, excerpt, content, category, image))) {
                is ApiResult.Success -> { _state.update { it.copy(toast = "Đã đăng bài viết!") }; onDone() }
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
    LaunchedEffect(Unit) { viewModel.loadList() }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    val list = remember(state.blogs, state.likedIds, mode, userId) {
        when (mode) {
            "saved" -> state.blogs.filter { state.likedIds.contains(it.id) }
            "mine" -> state.blogs.filter { !userId.isNullOrBlank() && it.userId == userId }
            else -> state.blogs
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = when (mode) {
                "saved" -> "Bài viết đã lưu"
                "mine" -> "Blog của tôi"
                else -> "Cộng đồng DIY"
            },
            onBack = onBack,
            actions = {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = UriiColors.PrimaryContainer,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clickable { if (userId != null) onOpenCreate() else onNeedAuth() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Add, "Viết bài", tint = UriiColors.Primary, modifier = Modifier.size(16.dp))
                        Text("Viết bài", style = MaterialTheme.typography.labelMedium, color = UriiColors.Primary)
                    }
                }
            }
        )
        when {
            state.loading -> UriiLoadingView(message = "Đang tải bài viết cộng đồng...")
            state.error != null -> UriiErrorView(state.error!!, viewModel::loadList)
            list.isEmpty() -> UriiEmptyView("Chưa có bài viết nào.")
            else -> LazyColumn(contentPadding = PaddingValues(UriiSpacing.PageMargin), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(list, key = { it.id }) { blog ->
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
                            AsyncImage(
                                model = ImageUrlResolver.resolve(blog.image ?: blog.thumbnail),
                                contentDescription = blog.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFF1EE))
                            )
                            Column(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                blog.category?.let { UriiStatusBadge(it, Color(0xFFFDF3D7), Color(0xFF7A4B00)) }
                                Text(blog.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(blog.excerpt.orEmpty(), style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${blog.author ?: "Urii"} • ${blog.date.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = UriiColors.OnSurfaceVariant)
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
    var replyingTo by remember { mutableStateOf<CommentDto?>(null) }
    var replyText by remember { mutableStateOf("") }
    LaunchedEffect(slug) { viewModel.loadDetail(slug) }
    LaunchedEffect(state.toast) { state.toast?.let { onShowMessage(it); viewModel.consumeToast() } }

    val blog = state.detail
    val isLiked = blog != null && state.likedIds.contains(blog.id)

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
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
                AsyncImage(
                    model = ImageUrlResolver.resolve(blog.image ?: blog.thumbnail),
                    contentDescription = blog.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp).background(UriiColors.SurfaceContainer, MaterialTheme.shapes.medium)
                )
                Text(blog.title, style = MaterialTheme.typography.headlineMedium)
                Text("${blog.author ?: "Urii"} • ${blog.date.orEmpty()} • ${blog.views} lượt xem", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant)
                Text(stripHtml(blog.content ?: blog.excerpt), style = MaterialTheme.typography.bodyLarge)

                HorizontalDivider(color = UriiColors.OutlineVariant)
                Text("Bình luận (${state.comments.size})", style = MaterialTheme.typography.titleMedium)
                UriiFormField(commentText, { commentText = it }, "Viết bình luận", "Chia sẻ cảm nghĩ của bạn...")
                UriiPrimaryButton("Gửi bình luận", onClick = {
                    viewModel.addComment(blog.id, commentText, onNeedAuth)
                    commentText = ""
                })

                state.comments.forEach { c ->
                    Surface(shape = MaterialTheme.shapes.medium, color = UriiColors.SurfaceCard, shadowElevation = 2.dp, border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${c.author ?: "Thành viên"} • ${c.time.orEmpty()}", style = MaterialTheme.typography.labelMedium)
                            Text(c.content, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                REACTION_EMOJIS.forEach { e ->
                                    val cnt = c.reactions.count { it.emoji == e }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (cnt > 0) UriiColors.PrimaryContainer else UriiColors.SurfaceContainer,
                                        modifier = Modifier.clickable { viewModel.react(blog.id, c.id, e, onNeedAuth) }
                                    ) {
                                        Text(if (cnt > 0) "$e $cnt" else e, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            c.replies.forEach { r ->
                                Text("↳ ${r.author ?: "Thành viên"}: ${r.content}", style = MaterialTheme.typography.bodySmall, color = UriiColors.OnSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
                            }
                            TextButton(onClick = { replyingTo = c; replyText = "" }) {
                                Text("Trả lời", style = MaterialTheme.typography.labelSmall, color = UriiColors.Primary)
                            }
                            if (replyingTo?.id == c.id) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    UriiFormField(replyText, { replyText = it }, "Trả lời ${c.author ?: "thành viên"}", "Nhập nội dung...", modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        viewModel.replyToComment(blog.id, c.id, replyText, c.author, onNeedAuth)
                                        replyingTo = null; replyText = ""
                                    }) { Text("Gửi", color = UriiColors.Primary) }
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
    var uploading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                uploading = true
                when (val res = viewModel.uploadImage(context, uri)) {
                    is ApiResult.Success -> { imageUrl = res.data; onShowMessage("Đã tải ảnh bìa!") }
                    is ApiResult.Error -> onShowMessage(res.message)
                }
                uploading = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar("Viết bài mới", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UriiFormField(title, { title = it }, "Tiêu đề bài viết", "VD: Mẹo ủi hạt đều đẹp...")
            UriiFormField(category, { category = it }, "Chuyên mục", "Hướng dẫn DIY / Ý tưởng thiết kế...")
            UriiFormField(excerpt, { excerpt = it }, "Mô tả ngắn", "Tóm tắt nội dung...")
            UriiFormField(content, { content = it }, "Nội dung bài viết", "Chia sẻ kinh nghiệm của bạn...")
            UriiSecondaryButton(if (uploading) "Đang tải ảnh..." else "Chọn ảnh bìa", onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, enabled = !uploading)
            UriiPrimaryButton("Đăng bài viết", onClick = {
                viewModel.createPost(title, excerpt, content, category, imageUrl, onDone = onBack)
            }, enabled = title.isNotBlank() && content.isNotBlank())
        }
    }
}
