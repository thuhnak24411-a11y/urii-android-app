package com.urii.app.feature.support

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SupportAgent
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.urii.app.R
import com.urii.app.core.common.ApiResult
import com.urii.app.core.datastore.SessionStore
import com.urii.app.core.designsystem.UriiColors
import com.urii.app.core.designsystem.UriiSpacing
import com.urii.app.core.designsystem.UriiStatusBadge
import com.urii.app.core.designsystem.UriiTopBar
import com.urii.app.core.network.RealtimeSocketManager
import com.urii.app.data.ChatFaqDto
import com.urii.app.data.UriiRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class UiChatBubble(
    val id: String,
    val sender: String, // user | bot | admin
    val text: String
)

data class SupportUiState(
    val faqs: List<ChatFaqDto> = emptyList(),
    val messages: List<UiChatBubble> = listOf(
        UiChatBubble("welcome", "bot", "Xin chào! Mình là Trợ lý AI của Urii. Bạn có thể hỏi về sản phẩm, bảng màu hạt, cách đặt hàng hoặc bấm kết nối nhân viên hỗ trợ.")
    ),
    val sessionId: String? = null,
    val mode: String = "ai", // ai | waiting | active
    val sending: Boolean = false
)

@HiltViewModel
class SupportViewModel @Inject constructor(
    private val repo: UriiRepository,
    private val socketManager: RealtimeSocketManager,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(SupportUiState())
    val state: StateFlow<SupportUiState> = _state.asStateFlow()

    init {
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
        if (trimmed.isEmpty()) return
        val userBubble = UiChatBubble("u_${UUID.randomUUID()}", "user", trimmed)
        _state.update { it.copy(messages = it.messages + userBubble, sending = true) }

        viewModelScope.launch {
            if (_state.value.mode == "ai") {
                val reply = when (val res = repo.askAi(trimmed)) {
                    is ApiResult.Success -> res.data
                    is ApiResult.Error -> "Không kết nối được AI: ${res.message}"
                }
                _state.update {
                    it.copy(
                        sending = false,
                        messages = it.messages + UiChatBubble("b_${UUID.randomUUID()}", "bot", reply)
                    )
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
                    messages = it.messages + UiChatBubble("sys_${System.currentTimeMillis()}", "bot", "Đã gửi yêu cầu kết nối nhân viên CSKH Urii. Vui lòng chờ trong giây lát.")
                )
            }
        }
    }

    fun cancelLiveAgent() {
        val sid = _state.value.sessionId ?: return
        viewModelScope.launch {
            repo.cancelChatAgent(sid)
            _state.update { it.copy(mode = "ai") }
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
                UiChatBubble(m.messageId ?: "m_$i", m.sender, m.text)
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
    viewModel: SupportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(UriiColors.Surface)) {
        UriiTopBar(
            title = "Hỗ trợ Urii",
            onBack = onBack,
            actions = {
                if (state.mode == "ai") {
                    TextButton(onClick = viewModel::requestLiveAgent) {
                        Icon(Icons.Filled.SupportAgent, null, tint = UriiColors.Primary, modifier = Modifier.size(18.dp))
                        Text(" Gặp CSKH", color = UriiColors.Primary)
                    }
                } else {
                    TextButton(onClick = viewModel::cancelLiveAgent) {
                        Text("Về AI", color = UriiColors.OnSurfaceVariant)
                    }
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = UriiSpacing.PageMargin, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(painterResource(R.drawable.ic_chatbot_ai), null, modifier = Modifier.size(28.dp))
            UriiStatusBadge(
                when (state.mode) {
                    "waiting" -> "Đang chờ nhân viên..."
                    "active" -> "Đang chat với CSKH"
                    else -> "Trợ lý AI Urii"
                },
                UriiColors.Cream,
                UriiColors.OnCream
            )
        }

        if (state.faqs.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = UriiSpacing.PageMargin, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.faqs, key = { it.id }) { faq ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = UriiColors.SurfaceCard,
                        modifier = Modifier.clickable { viewModel.sendMessage(faq.title) }
                    ) {
                        Text(faq.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(UriiSpacing.PageMargin),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.messages, key = { it.id }) { m ->
                val isUser = m.sender == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) UriiColors.Primary else UriiColors.SurfaceCard,
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = m.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) UriiColors.OnPrimary else UriiColors.OnSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Surface(color = UriiColors.SurfaceCard, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Nhập câu hỏi...") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = input.isNotBlank() && !state.sending,
                    onClick = { viewModel.sendMessage(input); input = "" }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Gửi", tint = UriiColors.Primary)
                }
            }
        }
    }
}
