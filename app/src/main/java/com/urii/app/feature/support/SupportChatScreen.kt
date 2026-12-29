package com.urii.app.feature.support

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.core.content.edit
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.designsystem.UriiCheckerboardStrip
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiGradients
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiTheme
import com.urii.app.core.network.ImageUrlResolver
import com.urii.app.core.network.RealtimeSocketManager
import com.urii.app.data.ChatChipDto
import com.urii.app.data.ChatFaqDto
import com.urii.app.data.ChatHistoryTurnDto
import com.urii.app.data.ChatMediaCardDto
import com.urii.app.data.UriiRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

private val QUICK_EMOJIS = listOf("😊", "❤️", "✨", "🙏", "👍", "📦", "🎨", "🔥", "💡", "🥰")

private val DEFAULT_SUGGESTIONS = listOf(
    "Xem bộ Kit DIY",
    "Bảng màu hạt ủi",
    "Thư viện map mẫu",
    "Đặt làm theo yêu cầu",
    "Chính sách freeship",
    "Chat với Admin"
)

@Serializable
data class UiChatBubble(
    val id: String,
    val sender: String, // user | bot | admin
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val targetUrl: String? = null,
    val targetLabel: String? = null,
    val isWarning: Boolean = false,
    val chips: List<ChatChipDto> = emptyList(),
    val mediaCards: List<ChatMediaCardDto> = emptyList()
)

@Serializable
data class SavedChatSession(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<UiChatBubble>
)

data class SupportUiState(
    val faqs: List<ChatFaqDto> = emptyList(),
    val messages: List<UiChatBubble> = emptyList(),
    val sessionId: String? = null,
    val localSessionId: String = UUID.randomUUID().toString(),
    val pastSessions: List<SavedChatSession> = emptyList(),
    val mode: String = "ai", // ai | waiting | active
    val sending: Boolean = false
)

@HiltViewModel
class SupportViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val repo: UriiRepository,
    private val socketManager: RealtimeSocketManager,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val historyJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _state = MutableStateFlow(SupportUiState())
    val state: StateFlow<SupportUiState> = _state.asStateFlow()

    private fun prefsKey(): String = "urii_chat_history_${sessionStore.currentUser.value?.id ?: "guest"}"

    private fun loadSavedSessions(): List<SavedChatSession> {
        val raw = appContext.getSharedPreferences(prefsKey(), Context.MODE_PRIVATE)
            .getString("sessions", null) ?: return emptyList()
        return runCatching {
            historyJson.decodeFromString<List<SavedChatSession>>(raw)
                .sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    private fun persistCurrentSession(localId: String, messages: List<UiChatBubble>) {
        if (messages.isEmpty()) return
        val firstUser = messages.firstOrNull { it.sender == "user" }?.text?.take(48)?.ifBlank { null }
            ?: "Cuộc trò chuyện"
        val updated = SavedChatSession(
            id = localId,
            title = firstUser,
            updatedAt = System.currentTimeMillis(),
            messages = messages.takeLast(80)
        )
        val merged = (listOf(updated) + loadSavedSessions().filterNot { it.id == localId }).take(20)
        appContext.getSharedPreferences(prefsKey(), Context.MODE_PRIVATE).edit {
            putString("sessions", historyJson.encodeToString(merged))
        }
        _state.update { it.copy(pastSessions = merged) }
    }

    fun restoreSession(session: SavedChatSession) {
        val sid = _state.value.sessionId
        if (sid != null) socketManager.leaveChat(sid)
        _state.update {
            it.copy(
                localSessionId = session.id,
                messages = session.messages,
                sessionId = null,
                mode = "ai",
                sending = false
            )
        }
    }

    fun deleteSavedSession(sessionId: String) {
        val filtered = loadSavedSessions().filterNot { it.id == sessionId }
        appContext.getSharedPreferences(prefsKey(), Context.MODE_PRIVATE).edit {
            putString("sessions", historyJson.encodeToString(filtered))
        }
        _state.update { st ->
            val clearActive = st.localSessionId == sessionId
            st.copy(
                pastSessions = filtered,
                messages = if (clearActive) emptyList() else st.messages,
                localSessionId = if (clearActive) UUID.randomUUID().toString() else st.localSessionId
            )
        }
    }

    init {
        _state.update { it.copy(pastSessions = loadSavedSessions()) }
        viewModelScope.launch {
            val faqs = (repo.getChatFaqs() as? ApiResult.Success)?.data.orEmpty()
            _state.update { it.copy(faqs = faqs) }
        }
        viewModelScope.launch {
            socketManager.events.collect { ev ->
                if (_state.value.mode != "ai" && (ev.type == "chat:message" || ev.type == "chat:update" || ev.type == "chat:status")) {
                    _state.value.sessionId?.let { refreshSession(it) }
                }
            }
        }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _state.value.sending) return

        // Mirror web behavior: tapping "Chat với Admin" chip jumps directly to live agent
        if (trimmed.equals("Chat với Admin", ignoreCase = true) ||
            trimmed.equals("Gặp CSKH", ignoreCase = true) ||
            trimmed.equals("Kết nối nhân viên", ignoreCase = true)
        ) {
            requestLiveAgent()
            return
        }

        val userBubble = UiChatBubble(
            id = "u_${UUID.randomUUID()}",
            sender = "user",
            text = trimmed,
            timestamp = System.currentTimeMillis()
        )
        val history = _state.value.messages
            .takeLast(8)
            .map {
                ChatHistoryTurnDto(
                    role = if (it.sender == "user") "user" else "model",
                    text = it.text
                )
            }

        val updatedList = _state.value.messages + userBubble
        val currentLocalId = _state.value.localSessionId
        _state.update { it.copy(messages = updatedList, sending = true) }
        persistCurrentSession(currentLocalId, updatedList)

        viewModelScope.launch {
            if (_state.value.mode == "ai") {
                when (val res = repo.askAiRich(trimmed, history)) {
                    is ApiResult.Success -> {
                        val d = res.data
                        val botBubble = UiChatBubble(
                            id = "b_${UUID.randomUUID()}",
                            sender = "bot",
                            text = d.text,
                            timestamp = System.currentTimeMillis(),
                            targetUrl = d.targetUrl?.takeIf { it.isNotBlank() },
                            targetLabel = d.targetLabel?.takeIf { it.isNotBlank() },
                            isWarning = d.isWarning,
                            chips = d.chips.filter { it.label.isNotBlank() },
                            mediaCards = d.mediaCards.filter { it.title.isNotBlank() }
                        )
                        val afterBot = _state.value.messages + botBubble
                        _state.update { it.copy(sending = false, messages = afterBot) }
                        persistCurrentSession(currentLocalId, afterBot)
                    }
                    is ApiResult.Error -> {
                        _state.update {
                            it.copy(
                                sending = false,
                                messages = it.messages + UiChatBubble(
                                    id = "e_${UUID.randomUUID()}",
                                    sender = "bot",
                                    text = "Chưa kết nối được trợ lý AI lúc này: ${res.message}",
                                    timestamp = System.currentTimeMillis(),
                                    isWarning = true
                                )
                            )
                        }
                    }
                }
            } else {
                val sid = ensureSession()
                if (sid != null) {
                    repo.sendChatMessage(sid, trimmed)
                    refreshSession(sid)
                }
                _state.update { it.copy(sending = false) }
            }
        }
    }

    fun requestLiveAgent() {
        viewModelScope.launch {
            val sid = ensureSession() ?: return@launch
            socketManager.connect(sessionStore.getToken(), sessionStore.currentUser.value?.id)
            socketManager.joinChat(sid)
            repo.requestChatAgent(sid)
            _state.update {
                it.copy(
                    mode = "waiting",
                    messages = it.messages + UiChatBubble(
                        id = "sys_${System.currentTimeMillis()}",
                        sender = "bot",
                        text = "Đã gửi yêu cầu kết nối nhân viên CSKH Urii. Bạn chờ chút nhé, tụi mình sẽ phản hồi ngay!",
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun cancelLiveAgent() {
        val sid = _state.value.sessionId
        if (sid == null) {
            _state.update { it.copy(mode = "ai") }
            return
        }
        viewModelScope.launch {
            repo.cancelChatAgent(sid)
            _state.update {
                it.copy(
                    mode = "ai",
                    messages = it.messages + UiChatBubble(
                        id = "sys_${System.currentTimeMillis()}",
                        sender = "bot",
                        text = "Đã chuyển về chế độ Trợ lý AI Urii. Mình sẵn sàng hỗ trợ bạn tiếp!",
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun resetChat() {
        val sid = _state.value.sessionId
        if (sid != null) socketManager.leaveChat(sid)
        _state.update {
            it.copy(
                messages = emptyList(),
                sessionId = null,
                localSessionId = UUID.randomUUID().toString(),
                mode = "ai",
                sending = false
            )
        }
    }

    fun clearCurrentChat() {
        val sid = _state.value.sessionId
        val lid = _state.value.localSessionId
        viewModelScope.launch {
            if (sid != null) repo.clearChatMessages(sid)
            deleteSavedSession(lid)
            _state.update { it.copy(messages = emptyList(), sending = false) }
        }
    }

    private suspend fun ensureSession(): String? {
        _state.value.sessionId?.let { return it }
        val res = repo.createOrGetChatSession()
        val sid = (res as? ApiResult.Success)?.data?.sessionId
        if (!sid.isNullOrBlank()) _state.update { it.copy(sessionId = sid) }
        return sid
    }

    private suspend fun refreshSession(sessionId: String) {
        val res = repo.getChatSession(sessionId)
        if (res is ApiResult.Success) {
            val bubbles = res.data.messages.filter { it.recalledAt == null }.mapIndexed { i, m ->
                UiChatBubble(
                    id = m.messageId ?: "m_$i",
                    sender = m.sender,
                    text = m.text,
                    timestamp = if (m.timestamp > 0L) m.timestamp else System.currentTimeMillis()
                )
            }
            if (bubbles.isNotEmpty()) {
                _state.update { it.copy(messages = bubbles, mode = res.data.status) }
            }
        }
    }

    override fun onCleared() {
        _state.value.sessionId?.let { socketManager.leaveChat(it) }
        super.onCleared()
    }
}

@Composable
fun SupportChatScreen(
    onBack: () -> Unit,
    onNavigateTargetUrl: (String) -> Unit = {},
    viewModel: SupportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SupportChatContent(
        state = state,
        onBack = onBack,
        onSend = viewModel::sendMessage,
        onRequestAgent = viewModel::requestLiveAgent,
        onCancelAgent = viewModel::cancelLiveAgent,
        onResetChat = viewModel::resetChat,
        onClearChat = viewModel::clearCurrentChat,
        onRestoreSession = viewModel::restoreSession,
        onDeleteSession = viewModel::deleteSavedSession,
        onNavigateTargetUrl = onNavigateTargetUrl
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupportChatContent(
    state: SupportUiState,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onRequestAgent: () -> Unit,
    onCancelAgent: () -> Unit,
    onResetChat: () -> Unit,
    onClearChat: () -> Unit,
    onRestoreSession: (SavedChatSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNavigateTargetUrl: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.sending) {
        val count = state.messages.size + (if (state.sending) 1 else 0)
        if (count > 0) {
            listState.animateScrollToItem(count)
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = UriiColors.SurfaceCard,
            title = { Text("Xóa đoạn chat?", color = UriiColors.PrimaryDark, fontWeight = FontWeight.ExtraBold) },
            text = { Text("Toàn bộ tin nhắn trong phiên trò chuyện hiện tại sẽ được dọn sạch.", color = UriiColors.OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearChat() }) {
                    Text("Xóa", color = UriiColors.Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Hủy", color = UriiColors.OnSurfaceVariant)
                }
            }
        )
    }

    if (showHistory) {
        val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = UriiColors.SurfaceCard,
            title = { Text("Lịch sử trò chuyện", color = UriiColors.PrimaryDark, fontWeight = FontWeight.ExtraBold) },
            text = {
                if (state.pastSessions.isEmpty()) {
                    Text("Bạn chưa có phiên trò chuyện nào được lưu.", color = UriiColors.OnSurfaceVariant)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(state.pastSessions, key = { it.id }) { sess ->
                            val isCurrent = sess.id == state.localSessionId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) UriiColors.Cream else UriiColors.HeroCream,
                                border = BorderStroke(0.9.dp, if (isCurrent) UriiColors.Primary else UriiColors.SoftCardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onRestoreSession(sess)
                                        showHistory = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = sess.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = UriiColors.PrimaryDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${dateFmt.format(Date(sess.updatedAt))} • ${sess.messages.size} tin nhắn",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = UriiColors.OnSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSession(sess.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, "Xóa phiên", tint = UriiColors.Primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistory = false }) {
                    Text("Đóng", color = UriiColors.Primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UriiColors.Surface)
            .imePadding()
    ) {
        // Branded Chatbot Header using urii_mascot_face
        Surface(
            color = UriiColors.SurfaceCard,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = UriiColors.PrimaryDark
                        )
                    }

                    Box(modifier = Modifier.size(42.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = UriiColors.Cream,
                            border = BorderStroke(1.2.dp, UriiColors.SoftTaglineBorder),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.urii_mascot_face),
                                contentDescription = "Urii AI Chatbot",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(UriiColors.SurfaceCard)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(if (state.mode == "waiting") Color(0xFFF59E0B) else Color(0xFF22C55E))
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.mode == "active") com.urii.app.core.designsystem.UriiStrings.t("CSKH Urii", "Urii Support")
                            else com.urii.app.core.designsystem.UriiStrings.t("Trợ lý AI Urii", "Urii AI Assistant"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = UriiColors.PrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (state.mode) {
                                "waiting" -> com.urii.app.core.designsystem.UriiStrings.t("Đang chờ nhân viên...", "Waiting for agent...")
                                "active" -> com.urii.app.core.designsystem.UriiStrings.t("Tư vấn viên đang hỗ trợ", "Agent is online")
                                else -> com.urii.app.core.designsystem.UriiStrings.t("Sẵn sàng giải đáp 24/7", "Ready to help 24/7")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = UriiColors.OnSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    IconButton(onClick = { showHistory = true }) {
                        Icon(Icons.Filled.History, contentDescription = "Lịch sử trò chuyện", tint = UriiColors.OnSurfaceVariant)
                    }
                    if (state.messages.isNotEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Xóa đoạn chat", tint = UriiColors.OnSurfaceVariant)
                        }
                    }
                    IconButton(onClick = onResetChat) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Cuộc trò chuyện mới", tint = UriiColors.OnSurfaceVariant)
                    }
                }

                // Thin retro checkerboard trim accent
                UriiCheckerboardStrip(
                    rows = 1,
                    squareSize = 7.dp,
                    primaryColor = UriiColors.Primary,
                    secondaryColor = UriiColors.Cream
                )
            }
        }

        // Mode action bar (switch between AI and Live Agent)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(UriiColors.HeroCream)
                .padding(horizontal = UriiSpacing.PageMargin, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (state.mode == "ai") "Hỏi đáp tự động bằng Gemini AI" else "Đang kết nối tư vấn viên",
                style = MaterialTheme.typography.labelSmall,
                color = UriiColors.OnSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (state.mode == "ai") UriiColors.Cream else UriiColors.PrimaryContainer,
                border = BorderStroke(0.8.dp, UriiColors.SoftTaglineBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = if (state.mode == "ai") onRequestAgent else onCancelAgent)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        tint = UriiColors.PrimaryDark,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (state.mode == "ai") "Gặp CSKH" else "Về AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = UriiColors.PrimaryDark
                    )
                }
            }
        }

        // Messages List + Decorative Welcome Card
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Welcome Greeting Card (uses decorative urii_mascot_wave)
            item(key = "welcome_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = UriiColors.Cream,
                    border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(UriiGradients.WarmCream)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.urii_mascot_wave),
                                contentDescription = "Mascot Urii chào bạn",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(72.dp, 54.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Xin chào! Mình là Urii AI",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = UriiColors.PrimaryDark
                                )
                                Text(
                                    text = "Hỏi mình về hạt ủi, bảng màu, kit DIY, map mẫu, đơn hàng hoặc đặt làm riêng nhé!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UriiColors.OnSurfaceVariant
                                )
                            }
                        }

                        val chipLabels = if (state.faqs.isNotEmpty()) {
                            state.faqs.map { it.title }.take(6)
                        } else {
                            DEFAULT_SUGGESTIONS
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chipLabels.forEach { label ->
                                ChatSuggestionChip(label = label, onClick = { onSend(label) })
                            }
                        }
                    }
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                ChatMessageRow(
                    bubble = msg,
                    onChipClick = onSend,
                    onNavigateTarget = onNavigateTargetUrl
                )
            }

            if (state.sending) {
                item(key = "typing") {
                    TypingIndicatorRow()
                }
            }
        }

        // Quick Emoji Strip
        AnimatedVisibility(visible = showEmojiBar) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UriiColors.HeroCream),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(QUICK_EMOJIS) { emoji ->
                    Surface(
                        shape = CircleShape,
                        color = UriiColors.SurfaceCard,
                        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { input += emoji }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        // Composer Footer
        Surface(
            color = UriiColors.SurfaceCard,
            shadowElevation = 6.dp,
            border = BorderStroke(0.8.dp, UriiColors.SoftDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showEmojiBar = !showEmojiBar },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mood,
                            contentDescription = "Chọn emoji",
                            tint = if (showEmojiBar) UriiColors.Primary else UriiColors.OnSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                text = com.urii.app.core.designsystem.UriiStrings.t("Nhập câu hỏi cho Urii...", "Ask Urii anything..."),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = UriiColors.OnSurfaceVariant.copy(alpha = 0.65f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        trailingIcon = if (input.isNotEmpty()) {
                            {
                                IconButton(onClick = { input = "" }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Xóa chữ",
                                        tint = UriiColors.OnSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (input.isNotBlank() && !state.sending) {
                                onSend(input)
                                input = ""
                                showEmojiBar = false
                            }
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = UriiColors.SurfaceCard,
                            unfocusedContainerColor = UriiColors.SoftInputBg,
                            focusedBorderColor = UriiColors.Primary,
                            unfocusedBorderColor = UriiColors.SoftCardBorder,
                            cursorColor = UriiColors.Primary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    val canSend = input.isNotBlank() && !state.sending
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                brush = if (canSend) {
                                    UriiGradients.BrandRed
                                } else {
                                    androidx.compose.ui.graphics.SolidColor(UriiColors.Outline)
                                }
                            )
                            .clickable(enabled = canSend) {
                                onSend(input)
                                input = ""
                                showEmojiBar = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gửi",
                            tint = UriiColors.OnPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = "Cung cấp bởi Urii AI Engine",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = UriiColors.OnSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageRow(
    bubble: UiChatBubble,
    onChipClick: (String) -> Unit,
    onNavigateTarget: (String) -> Unit
) {
    val isUser = bubble.sender == "user"
    val timeText = remember(bubble.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(bubble.timestamp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isUser) {
            Surface(
                shape = CircleShape,
                color = UriiColors.Cream,
                border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
                modifier = Modifier
                    .padding(end = 8.dp, bottom = 18.dp)
                    .size(34.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.urii_mascot_face),
                    contentDescription = "Bot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                )
            }
        }

        Column(
            modifier = Modifier.widthIn(max = 290.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val bubbleShape = if (isUser) {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
            } else {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
            }

            if (isUser) {
                Box(
                    modifier = Modifier
                        .clip(bubbleShape)
                        .background(UriiGradients.BrandRed)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = bubble.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = UriiColors.OnPrimary
                    )
                }
            } else {
                Surface(
                    shape = bubbleShape,
                    color = if (bubble.isWarning) UriiColors.ErrorContainer else UriiColors.SurfaceCard,
                    border = BorderStroke(
                        0.9.dp,
                        if (bubble.isWarning) UriiColors.Error.copy(alpha = 0.35f) else UriiColors.SoftCardBorder
                    ),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = parseSimpleMarkdownBold(bubble.text),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (bubble.isWarning) UriiColors.OnErrorContainer else UriiColors.OnSurface
                        )

                        if (bubble.mediaCards.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                bubble.mediaCards.forEach { card ->
                                    ChatMediaCardItem(
                                        card = card,
                                        onClick = { if (card.url.isNotBlank()) onNavigateTarget(card.url) }
                                    )
                                }
                            }
                        }

                        if (!bubble.targetUrl.isNullOrBlank() && !bubble.targetLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = UriiColors.Cream,
                                border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onNavigateTarget(bubble.targetUrl) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = bubble.targetLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = UriiColors.PrimaryDark
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = UriiColors.Primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (bubble.chips.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bubble.chips.forEach { chip ->
                        ChatSuggestionChip(
                            label = chip.label,
                            onClick = { onChipClick(chip.resolvedAction) }
                        )
                    }
                }
            }

            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = UriiColors.OnSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun ChatMediaCardItem(
    card: ChatMediaCardDto,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = UriiColors.HeroCream,
        border = BorderStroke(0.8.dp, UriiColors.SoftCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!card.image.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(UriiColors.SurfaceCard)
                ) {
                    AsyncImage(
                        model = ImageUrlResolver.resolve(card.image),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.urii_logo_mark),
                        error = painterResource(R.drawable.urii_logo_mark),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!card.badge.isNullOrBlank()) {
                    Text(
                        text = card.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = UriiColors.Primary
                    )
                }
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = UriiColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!card.subtitle.isNullOrBlank()) {
                    Text(
                        text = card.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = UriiColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = UriiColors.Primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ChatSuggestionChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = UriiColors.SurfaceCard,
        border = BorderStroke(0.9.dp, UriiColors.SoftTaglineBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = UriiColors.PrimaryDark,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TypingIndicatorRow() {
    val transition = rememberInfiniteTransition(label = "typing")
    val dotOffsets = (0..2).map { idx ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = -4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420, delayMillis = idx * 140),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot$idx"
        )
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = UriiColors.Cream,
            border = BorderStroke(1.dp, UriiColors.SoftTaglineBorder),
            modifier = Modifier.size(34.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.urii_mascot_face),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.padding(2.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = UriiColors.SurfaceCard,
            border = BorderStroke(0.9.dp, UriiColors.SoftCardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dotOffsets.forEachIndexed { idx, offset ->
                    Box(
                        modifier = Modifier
                            .offset(y = offset.value.dp)
                            .size(7.dp)
                            .alpha(0.65f + idx * 0.12f)
                            .clip(CircleShape)
                            .background(UriiColors.Primary)
                    )
                }
            }
        }
    }
}

private fun parseSimpleMarkdownBold(raw: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    while (cursor < raw.length) {
        val start = raw.indexOf("**", cursor)
        if (start == -1) {
            append(raw.substring(cursor))
            break
        }
        val end = raw.indexOf("**", start + 2)
        if (end == -1) {
            append(raw.substring(cursor))
            break
        }
        append(raw.substring(cursor, start))
        pushStyle(SpanStyle(fontWeight = FontWeight.ExtraBold))
        append(raw.substring(start + 2, end))
        pop()
        cursor = end + 2
    }
}

@Preview(name = "Urii AI Chatbot", showSystemUi = true)
@Composable
private fun SupportChatScreenPreview() {
    UriiTheme {
        SupportChatContent(
            state = SupportUiState(
                messages = listOf(
                    UiChatBubble(id = "u1", sender = "user", text = "Cho mình xem bộ Kit DIY dễ làm cho người mới nhé!"),
                    UiChatBubble(
                        id = "b1",
                        sender = "bot",
                        text = "Dạ Urii có sẵn **bộ Kit DIY 24 màu** rất dễ làm cho người mới bắt đầu ✨",
                        targetUrl = "/products?category=KIT",
                        targetLabel = "Xem bộ sưu tập Kit DIY",
                        chips = listOf(
                            ChatChipDto("Bảng màu hạt", "Bảng màu hạt ủi"),
                            ChatChipDto("Chat với Admin", "Chat với Admin")
                        )
                    )
                )
            ),
            onBack = {},
            onSend = {},
            onRequestAgent = {},
            onCancelAgent = {},
            onResetChat = {},
            onClearChat = {},
            onRestoreSession = {},
            onDeleteSession = {},
            onNavigateTargetUrl = {}
        )
    }
}
