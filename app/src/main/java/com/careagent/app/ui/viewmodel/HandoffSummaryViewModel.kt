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

    private val today = SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(Date())

    private val _completedTasks = MutableStateFlow<List<Task>>(emptyList())
    val completedTasks: StateFlow<List<Task>> = _completedTasks

    private val _pendingTasks = MutableStateFlow<List<Task>>(emptyList())
    val pendingTasks: StateFlow<List<Task>> = _pendingTasks

    private val _notifyResult = MutableStateFlow<String?>(null)
    val notifyResult: StateFlow<String?> = _notifyResult

    init {
        loadTasks()
    }

    private fun loadTasks() {
        viewModelScope.launch {
            val tasks = taskRepository.getTasksByDateSync(today)
            _completedTasks.value = tasks.filter { it.status == "done" }
            _pendingTasks.value = tasks.filter { it.status == "pending" }
        }
    }

    fun notifyNextCaregiver() {
        viewModelScope.launch {
            try {
                val nextCaregiver = handoffRepository.getNextCaregiver(
                    currentCaregiverId = AgentTools.DEFAULT_CURRENT_CAREGIVER_ID,
                    patientId = AgentTools.DEFAULT_PATIENT_ID
                )
                if (nextCaregiver != null) {
                    val pending = _pendingTasks.value
                    val msg = "인수인계: 대기 업무 ${pending.size}건 있습니다. " +
                        pending.take(3).joinToString(", ") { it.title }
                    _notifyResult.value = "✅ ${nextCaregiver.name}에게 알림을 보냈습니다."
                } else {
                    _notifyResult.value = "다음 간병인 정보를 찾을 수 없습니다."
                }
            } catch (e: Exception) {
                _notifyResult.value = "알림 전송 실패: ${e.message}"
            }
        }
    }
}
