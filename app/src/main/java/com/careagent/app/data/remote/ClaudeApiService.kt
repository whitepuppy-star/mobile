package com.careagent.app.data.remote

import com.careagent.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClaudeApiService @Inject constructor() {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    private val client = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val tools: JsonArray = buildJsonArray {
        // mark_task_done
        add(buildJsonObject {
            put("name", JsonPrimitive("mark_task_done"))
            put("description", JsonPrimitive("완료된 간병 업무를 완료 상태로 표시합니다. 환자가 식사, 투약, 혈압 체크 등을 완료했을 때 사용합니다."))
            put("input_schema", buildJsonObject {
                put("type", JsonPrimitive("object"))
                put("properties", buildJsonObject {
                    put("task_id", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("완료 처리할 업무의 Firestore 문서 ID"))
                    })
                })
                put("required", buildJsonArray { add(JsonPrimitive("task_id")) })
            })
        })

        // create_task
        add(buildJsonObject {
            put("name", JsonPrimitive("create_task"))
            put("description", JsonPrimitive("다음 간병인을 위한 새 업무를 생성합니다. 아직 수행되지 않은 간병 업무(혈압 체크, 저녁 투약 등)를 다음 교대 간병인에게 인계할 때 사용합니다."))
            put("input_schema", buildJsonObject {
                put("type", JsonPrimitive("object"))
                put("properties", buildJsonObject {
                    put("title", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("업무 제목 (예: 저녁 혈압 체크, 야간 투약)"))
                    })
                    put("assignee_caregiver_id", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("업무를 담당할 간병인의 ID"))
                    })
                    put("scheduled_time", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("예정 시간 (ISO 8601 형식: yyyy-MM-ddTHH:mm)"))
                    })
                    put("priority", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("enum", buildJsonArray {
                            add(JsonPrimitive("high"))
                            add(JsonPrimitive("normal"))
                        })
                        put("description", JsonPrimitive("업무 우선순위. 긴급하거나 시간이 중요한 업무는 high, 일반 업무는 normal"))
                    })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("title"))
                    add(JsonPrimitive("assignee_caregiver_id"))
                    add(JsonPrimitive("scheduled_time"))
                    add(JsonPrimitive("priority"))
                })
            })
        })

        // check_schedule_conflict
        add(buildJsonObject {
            put("name", JsonPrimitive("check_schedule_conflict"))
            put("description", JsonPrimitive("특정 시간에 간병인의 스케줄 충돌을 확인합니다. 동일 시간에 이미 다른 업무가 있는지 확인합니다."))
            put("input_schema", buildJsonObject {
                put("type", JsonPrimitive("object"))
                put("properties", buildJsonObject {
                    put("time", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("확인할 시간 (ISO 8601 형식: yyyy-MM-ddTHH:mm)"))
                    })
                    put("caregiver_id", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("스케줄을 확인할 간병인의 ID"))
                    })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("time"))
                    add(JsonPrimitive("caregiver_id"))
                })
            })
        })

        // get_handoff_summary
        add(buildJsonObject {
            put("name", JsonPrimitive("get_handoff_summary"))
            put("description", JsonPrimitive("특정 날짜의 인수인계 요약을 가져옵니다. 완료된 업무와 대기 중인 업무 목록을 포함합니다."))
            put("input_schema", buildJsonObject {
                put("type", JsonPrimitive("object"))
                put("properties", buildJsonObject {
                    put("date", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("요약을 가져올 날짜 (yyyy-MM-dd 형식)"))
                    })
                })
                put("required", buildJsonArray { add(JsonPrimitive("date")) })
            })
        })

        // send_push_notification
        add(buildJsonObject {
            put("name", JsonPrimitive("send_push_notification"))
            put("description", JsonPrimitive("다음 간병인에게 FCM 푸시 알림을 전송합니다. 인수인계 내용이나 긴급 사항을 알릴 때 사용합니다."))
            put("input_schema", buildJsonObject {
                put("type", JsonPrimitive("object"))
                put("properties", buildJsonObject {
                    put("caregiver_id", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("알림을 받을 간병인의 ID"))
                    })
                    put("message", buildJsonObject {
                        put("type", JsonPrimitive("string"))
                        put("description", JsonPrimitive("전송할 알림 메시지 내용"))
                    })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("caregiver_id"))
                    add(JsonPrimitive("message"))
                })
            })
        })
    }

    data class ClaudeResponse(
        val stopReason: String,
        val content: List<ContentBlock>
    )

    sealed class ContentBlock {
        data class Text(val text: String) : ContentBlock()
        data class ToolUse(
            val id: String,
            val name: String,
            val input: JsonObject
        ) : ContentBlock()
    }

    suspend fun sendMessage(messages: List<JsonObject>): ClaudeResponse = withContext(Dispatchers.IO) {
        val systemPrompt = """당신은 한국 간병인을 돕는 AI 에이전트입니다.
간병인이 자유롭게 말하는 간병 업무 내용을 이해하고, 적절한 도구를 사용하여 업무를 관리합니다.

주요 역할:
1. 완료된 업무 파악 및 완료 처리 (식사, 투약, 처치 등)
2. 다음 간병인을 위한 새 업무 생성 (인계 사항)
3. 스케줄 충돌 감지 및 알림
4. 인수인계 요약 생성
5. 다음 간병인에게 푸시 알림 전송

업무 처리 시 주의사항:
- 한국어로 대화하며, 친절하고 전문적인 어조를 유지합니다
- 업무 우선순위를 정확히 판단합니다 (긴급: 투약, 응급처치 / 일반: 일상 케어)
- 시간 정보가 불명확하면 오늘 날짜를 기준으로 추정합니다
- 스케줄 충돌이 발생하면 간병인에게 즉시 알립니다
- 항상 환자 안전을 최우선으로 생각합니다"""

        val requestBody = buildJsonObject {
            put("model", JsonPrimitive("claude-sonnet-4-6"))
            put("max_tokens", JsonPrimitive(4096))
            put("system", JsonPrimitive(systemPrompt))
            put("tools", tools)
            put("messages", JsonArray(messages))
        }

        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", BuildConfig.CLAUDE_API_KEY)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(requestBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string()
            ?: throw Exception("빈 응답을 받았습니다")

        if (!response.isSuccessful) {
            throw Exception("API 오류 ${response.code}: $responseBody")
        }

        parseResponse(responseBody)
    }

    private fun parseResponse(responseBody: String): ClaudeResponse {
        val jsonElement = json.parseToJsonElement(responseBody)
        val jsonObj = jsonElement.jsonObject

        val stopReason = jsonObj["stop_reason"]?.jsonPrimitive?.content ?: "end_turn"
        val contentArray = jsonObj["content"]?.jsonArray ?: buildJsonArray {}

        val contentBlocks = contentArray.mapNotNull { element ->
            val block = element.jsonObject
            when (block["type"]?.jsonPrimitive?.content) {
                "text" -> ContentBlock.Text(
                    text = block["text"]?.jsonPrimitive?.content ?: ""
                )
                "tool_use" -> ContentBlock.ToolUse(
                    id = block["id"]?.jsonPrimitive?.content ?: "",
                    name = block["name"]?.jsonPrimitive?.content ?: "",
                    input = block["input"]?.jsonObject ?: buildJsonObject {}
                )
                else -> null
            }
        }

        return ClaudeResponse(stopReason = stopReason, content = contentBlocks)
    }

    fun buildUserMessage(text: String): JsonObject = buildJsonObject {
        put("role", JsonPrimitive("user"))
        put("content", buildJsonArray {
            add(buildJsonObject {
                put("type", JsonPrimitive("text"))
                put("text", JsonPrimitive(text))
            })
        })
    }

    fun buildAssistantMessage(contentBlocks: List<ContentBlock>): JsonObject = buildJsonObject {
        put("role", JsonPrimitive("assistant"))
        put("content", buildJsonArray {
            contentBlocks.forEach { block ->
                when (block) {
                    is ContentBlock.Text -> add(buildJsonObject {
                        put("type", JsonPrimitive("text"))
                        put("text", JsonPrimitive(block.text))
                    })
                    is ContentBlock.ToolUse -> add(buildJsonObject {
                        put("type", JsonPrimitive("tool_use"))
                        put("id", JsonPrimitive(block.id))
                        put("name", JsonPrimitive(block.name))
                        put("input", block.input)
                    })
                }
            }
        })
    }

    fun buildToolResultMessage(toolUseId: String, result: String, isError: Boolean = false): JsonObject = buildJsonObject {
        put("role", JsonPrimitive("user"))
        put("content", buildJsonArray {
            add(buildJsonObject {
                put("type", JsonPrimitive("tool_result"))
                put("tool_use_id", JsonPrimitive(toolUseId))
                put("content", JsonPrimitive(result))
                if (isError) put("is_error", JsonPrimitive(true))
            })
        })
    }

    fun buildToolResultsMessage(results: List<Pair<String, String>>): JsonObject = buildJsonObject {
        put("role", JsonPrimitive("user"))
        put("content", buildJsonArray {
            results.forEach { (toolUseId, result) ->
                add(buildJsonObject {
                    put("type", JsonPrimitive("tool_result"))
                    put("tool_use_id", JsonPrimitive(toolUseId))
                    put("content", JsonPrimitive(result))
                })
            }
        })
    }
}
