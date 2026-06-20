package com.careagent.app.data.model

import com.google.firebase.firestore.DocumentId

data class HandoffLog(
    @DocumentId
    val id: String = "",
    val date: String = "",
    val fromCaregiverId: String = "",
    val toCaregiverId: String = "",
    val summaryText: String = "",
    val completedTaskIds: List<String> = emptyList(),
    val pendingTaskIds: List<String> = emptyList(),
    val createdAt: Long = 0,
    val patientId: String = ""
)
