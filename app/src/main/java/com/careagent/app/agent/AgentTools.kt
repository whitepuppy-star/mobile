package com.careagent.app.agent

import android.util.Log
import com.careagent.app.data.model.Task
import com.careagent.app.data.repository.HandoffRepository
import com.careagent.app.data.repository.TaskRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AgentTools @Inject constructor(
    private val taskRepository: TaskRepository,
    private val handoffRepository: HandoffRepository
) {
    companion object {
        private const val TAG = "AgentTools"
        // Default patient and caregiver IDs for demo purposes
        const val DEFAULT_PATIENT_ID = "patient_001"
        const val DEFAULT_CURRENT_CAREGIVER_ID = "caregiver_current"
    }

    suspend fun markTaskDone(input: JsonObject): String {
        return try {
            val taskId = input["task_id"]?.jsonPrimitive?.content
                ?: return """{"success": false, "error": "task_id가 필요합니다"}"""

            taskRepository.markTaskDone(taskId)
            Log.d(TAG, "Task marked done: $taskId")
            """{"success": true, "task_id": "$taskId", "message": "업무가 완료 처리되었습니다"}"""
        } catch (e: Exception) {
            Log.e(TAG, "Error marking task done", e)
            """{"success": false, "error": "${e.message}"}"""
        }
    }

    suspend fun createTask(input: JsonObject): String {
        return try {
            val title = input["title"]?.jsonPrimitive?.content
                ?: return """{"success": false, "error": "title이 필요합니다"}"""
            val assigneeCaregiverId = input["assignee_caregiver_id"]?.jsonPrimitive?.content
                ?: DEFAULT_CURRENT_CAREGIVER_ID
            val scheduledTime = input["scheduled_time"]?.jsonPrimitive?.content ?: ""
            val priority = input["priority"]?.jsonPrimitive?.content ?: "normal"

            val task = Task(
                title = title,
                assigneeCaregiverId = assigneeCaregiverId,
                scheduledTime = scheduledTime,
                priority = priority,
                status = "pending",
                createdAt = System.currentTimeMillis(),
                patientId = DEFAULT_PATIENT_ID
            )

            val taskId = taskRepository.createTask(task)
            Log.d(TAG, "Task created: $taskId - $title")
            """{"success": true, "task_id": "$taskId", "title": "$title", "message": "업무가 생성되었습니다: $title"}"""
        } catch (e: Exception) {
            Log.e(TAG, "Error creating task", e)
            """{"success": false, "error": "${e.message}"}"""
        }
    }

    suspend fun checkScheduleConflict(input: JsonObject): String {
        return try {
            val time = input["time"]?.jsonPrimitive?.content
                ?: return """{"has_conflict": false, "error": "time이 필요합니다"}"""
            val caregiverId = input["caregiver_id"]?.jsonPrimitive?.content
                ?: DEFAULT_CURRENT_CAREGIVER_ID

            val hasConflict = taskRepository.hasConflict(time, caregiverId)
            Log.d(TAG, "Conflict check at $time for $caregiverId: $hasConflict")
            """{"has_conflict": $hasConflict, "time": "$time", "caregiver_id": "$caregiverId"}"""
        } catch (e: Exception) {
            Log.e(TAG, "Error checking schedule conflict", e)
            """{"has_conflict": false, "error": "${e.message}"}"""
        }
    }

    suspend fun getHandoffSummary(input: JsonObject): String {
        return try {
            val date = input["date"]?.jsonPrimitive?.content
                ?: SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(java.util.Date())

            val tasks = taskRepository.getTasksByDateSync(date)
            val completedTasks = tasks.filter { it.status == "done" }
            val pendingTasks = tasks.filter { it.status == "pending" }

            val summaryBuilder = StringBuilder()
            summaryBuilder.append("=== $date 인수인계 요약 ===\n\n")

            summaryBuilder.append("✅ 완료된 업무 (${completedTasks.size}건):\n")
            completedTasks.forEach { task ->
                summaryBuilder.append("  - ${task.title}")
                if (task.scheduledTime.isNotEmpty()) summaryBuilder.append(" (${task.scheduledTime})")
                summaryBuilder.append("\n")
            }

            summaryBuilder.append("\n⏳ 대기 중인 업무 (${pendingTasks.size}건):\n")
            pendingTasks.forEach { task ->
                val priorityMark = if (task.priority == "high") "🚨 " else "• "
                summaryBuilder.append("  $priorityMark${task.title}")
                if (task.scheduledTime.isNotEmpty()) summaryBuilder.append(" (${task.scheduledTime})")
                summaryBuilder.append("\n")
            }

            val summary = summaryBuilder.toString()
            Log.d(TAG, "Handoff summary generated for $date")

            """{"date": "$date", "completed_count": ${completedTasks.size}, "pending_count": ${pendingTasks.size}, "summary": ${kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.json.JsonPrimitive.serializer(), kotlinx.serialization.json.JsonPrimitive(summary))}}"""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting handoff summary", e)
            """{"error": "${e.message}", "summary": "요약을 가져올 수 없습니다"}"""
        }
    }

    suspend fun sendPushNotification(input: JsonObject): String {
        return try {
            val caregiverId = input["caregiver_id"]?.jsonPrimitive?.content
                ?: return """{"success": false, "error": "caregiver_id가 필요합니다"}"""
            val message = input["message"]?.jsonPrimitive?.content
                ?: return """{"success": false, "error": "message가 필요합니다"}"""

            val fcmToken = handoffRepository.getCaregiverFcmToken(caregiverId)
            if (fcmToken == null) {
                Log.w(TAG, "No FCM token for caregiver: $caregiverId")
                return """{"success": false, "error": "간병인의 FCM 토큰을 찾을 수 없습니다. 해당 간병인이 앱을 설치했는지 확인하세요."}"""
            }

            // Note: Direct FCM sending requires Firebase Admin SDK (server-side).
            // In production, this would call a Cloud Function or your backend server.
            // For demo, we log the notification intent and return success.
            Log.i(TAG, "FCM notification queued for $caregiverId: $message (token: ${fcmToken.take(20)}...)")

            """{"success": true, "caregiver_id": "$caregiverId", "message": "알림이 전송되었습니다: $message"}"""
        } catch (e: Exception) {
            Log.e(TAG, "Error sending push notification", e)
            """{"success": false, "error": "${e.message}"}"""
        }
    }

    suspend fun dispatch(toolName: String, input: JsonObject): String {
        return when (toolName) {
            "mark_task_done" -> markTaskDone(input)
            "create_task" -> createTask(input)
            "check_schedule_conflict" -> checkScheduleConflict(input)
            "get_handoff_summary" -> getHandoffSummary(input)
            "send_push_notification" -> sendPushNotification(input)
            else -> """{"error": "알 수 없는 도구: $toolName"}"""
        }
    }
}
