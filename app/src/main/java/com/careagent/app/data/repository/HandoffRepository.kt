package com.careagent.app.data.repository

import com.careagent.app.data.model.Caregiver
import com.careagent.app.data.model.HandoffLog
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HandoffRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val handoffCollection = firestore.collection("handoff_logs")
    private val caregiversCollection = firestore.collection("caregivers")

    suspend fun createHandoffLog(log: HandoffLog): String {
        val docRef = handoffCollection.add(log).await()
        return docRef.id
    }

    suspend fun getHandoffLogByDate(date: String): HandoffLog? {
        val snapshot = handoffCollection
            .whereEqualTo("date", date)
            .limit(1)
            .get()
            .await()
        return snapshot.documents.firstOrNull()?.toObject(HandoffLog::class.java)
    }

    suspend fun updateHandoffSummary(logId: String, summary: String) {
        handoffCollection.document(logId)
            .update("summaryText", summary)
            .await()
    }

    suspend fun getCaregiverById(caregiverId: String): Caregiver? {
        return caregiversCollection.document(caregiverId).get().await()
            .toObject(Caregiver::class.java)
    }

    suspend fun getCaregiverFcmToken(caregiverId: String): String? {
        val caregiver = getCaregiverById(caregiverId)
        return caregiver?.fcmToken
    }

    suspend fun getNextCaregiver(currentCaregiverId: String, patientId: String): Caregiver? {
        val snapshot = caregiversCollection
            .whereEqualTo("patientId", patientId)
            .whereNotEqualTo("id", currentCaregiverId)
            .limit(1)
            .get()
            .await()
        return snapshot.documents.firstOrNull()?.toObject(Caregiver::class.java)
    }

    suspend fun registerCaregiver(caregiver: Caregiver): String {
        val docRef = caregiversCollection.add(caregiver).await()
        return docRef.id
    }

    suspend fun updateFcmToken(caregiverId: String, token: String) {
        caregiversCollection.document(caregiverId)
            .update("fcmToken", token)
            .await()
    }
}
