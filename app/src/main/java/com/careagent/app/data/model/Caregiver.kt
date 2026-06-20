package com.careagent.app.data.model

import com.google.firebase.firestore.DocumentId

data class Caregiver(
    @DocumentId
    val id: String = "",
    val name: String = "",
    val fcmToken: String = "",
    val shiftStart: String = "",
    val shiftEnd: String = "",
    val patientId: String = "",
    val isActive: Boolean = false
)
