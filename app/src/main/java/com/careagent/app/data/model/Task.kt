package com.careagent.app.data.model

import com.google.firebase.firestore.DocumentId

data class Task(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val assigneeCaregiverId: String = "",
    val scheduledTime: String = "",
    val priority: String = "normal", // "high" or "normal"
    val status: String = "pending",  // "pending" or "done"
    val createdAt: Long = 0,
    val patientId: String = ""
)
