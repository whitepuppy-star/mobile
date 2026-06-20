package com.careagent.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careagent.app.agent.CareAgent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val isToolActivity: Boolean = false
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val careAgent: CareAgent
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    val isProcessing: StateFlow<Boolean> = careAgent.isProcessing

    init {
        _messages.value = listOf(
            ChatMessage(
                text = "안녕하세요! 오늘 간병 업무를 말씀해 주세요.\n\n예: \"오전 11시에 미음 절반 드셨고 해열제 먹였어. 저녁엔 혈압 체크해줘\"",
                isUser = false
            )
        )
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return

        val userMsg = ChatMessage(text = text, isUser = true)
        _messages.value = _messages.value + userMsg

        viewModelScope.launch {
            try {
                val reply = careAgent.chat(text)
                _messages.value = _messages.value + ChatMessage(text = reply, isUser = false)
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage(
                    text = "오류가 발생했습니다: ${e.message}",
                    isUser = false
                )
            }
        }
    }

    fun clearChat() {
        careAgent.clearHistory()
        _messages.value = listOf(
            ChatMessage(
                text = "대화가 초기화되었습니다. 새로운 업무를 말씀해 주세요.",
                isUser = false
            )
        )
    }
}
