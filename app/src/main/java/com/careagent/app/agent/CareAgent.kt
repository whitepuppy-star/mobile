package com.careagent.app.agent

import android.util.Log
import com.careagent.app.data.remote.ClaudeApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CareAgent @Inject constructor(
    private val claudeApiService: ClaudeApiService,
    private val agentTools: AgentTools
) {
    companion object {
        private const val TAG = "CareAgent"
        private const val MAX_TOOL_ROUNDS = 10
    }

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing

    private val conversationHistory = mutableListOf<JsonObject>()

    // 에이전트 루프: tool_use 가 없을 때까지 반복
    suspend fun chat(userMessage: String): String {
        _isProcessing.value = true
        try {
            conversationHistory.add(claudeApiService.buildUserMessage(userMessage))

            var rounds = 0
            while (rounds < MAX_TOOL_ROUNDS) {
                rounds++
                Log.d(TAG, "Agent loop round $rounds")

                val response = claudeApiService.sendMessage(conversationHistory)

                val toolUseBlocks = response.content.filterIsInstance<ClaudeApiService.ContentBlock.ToolUse>()
                val textBlocks = response.content.filterIsInstance<ClaudeApiService.ContentBlock.Text>()

                if (toolUseBlocks.isEmpty() || response.stopReason == "end_turn") {
                    // 최종 응답
                    conversationHistory.add(claudeApiService.buildAssistantMessage(response.content))
                    return textBlocks.joinToString("\n") { it.text }.ifEmpty { "처리가 완료되었습니다." }
                }

                // 어시스턴트 메시지(tool_use 포함) 히스토리에 추가
                conversationHistory.add(claudeApiService.buildAssistantMessage(response.content))

                // 모든 tool_use 블록 병렬 실행 후 결과 취합
                val toolResults = toolUseBlocks.map { toolUse ->
                    Log.d(TAG, "Executing tool: ${toolUse.name}")
                    val result = agentTools.dispatch(toolUse.name, toolUse.input)
                    Log.d(TAG, "Tool result: $result")
                    Pair(toolUse.id, result)
                }

                // tool_result 메시지 추가
                conversationHistory.add(claudeApiService.buildToolResultsMessage(toolResults))
            }

            return "처리 중 오류가 발생했습니다. 다시 시도해 주세요."
        } catch (e: Exception) {
            Log.e(TAG, "Agent error", e)
            throw e
        } finally {
            _isProcessing.value = false
        }
    }

    fun clearHistory() {
        conversationHistory.clear()
    }
}
