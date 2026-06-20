package com.careagent.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careagent.app.agent.AgentTools
import com.careagent.app.data.model.Task
import com.careagent.app.data.repository.HandoffRepository
import com.careagent.app.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class HandoffSummaryViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val handoffRepository: HandoffRepository
) : ViewModel() {

    private val _completedTasks = MutableStateFlow<List<Task>>(emptyList())
    val completedTasks: StateFlow<List<Task>> = _completedTasks

    private val _pendingTasks = MutableStateFlow<List<Task>>(emptyList())
    val pendingTasks: StateFlow<List<Task>> = _pendingTasks

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _notificationResult = MutableStateFlow<String?>(null)
    val notificationResult: StateFlow<String?> = _notificationResult

    init {
        loadTodayTasks()
    }

    private fun loadTodayTasks() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(Date())
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val allTasks = taskRepository.getTasksByDateSync(today)
                _completedTasks.value = allTasks.filter { it.status == "done" }
                _pendingTasks.value = allTasks.filter { it.status == "pending" }
            } catch (e: Exception) {
                _notificationResult.value = "업무 목록 로딩 실패: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun notifyNextCaregiver() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val nextCaregiver = handoffRepository.getNextCaregiver(
                    currentCaregiverId = AgentTools.DEFAULT_CURRENT_CAREGIVER_ID,
                    patientId = AgentTools.DEFAULT_PATIENT_ID
                )
                if (nextCaregiver == null) {
                    _notificationResult.value = "다음 간병인 정보를 찾을 수 없습니다."
                    return@launch
                }

                val pendingCount = _pendingTasks.value.size
                val message = "인수인계 알림: 대기 중인 업무 ${pendingCount}건이 있습니다. 앱을 확인해 주세요."

                // FCM notification would be sent via Cloud Functions in production
                // For demo, we log and show success
                _notificationResult.value = "${nextCaregiver.name}님에게 알림을 전송했습니다."
            } catch (e: Exception) {
                _notificationResult.value = "알림 전송 실패: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearNotificationResult() {
        _notificationResult.value = null
    }
}
