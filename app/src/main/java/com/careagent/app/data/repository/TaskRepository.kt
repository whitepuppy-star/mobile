package com.careagent.app.data.repository

import com.careagent.app.data.model.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val tasksCollection = firestore.collection("tasks")

    fun getTasksForCaregiver(caregiverId: String): Flow<List<Task>> = callbackFlow {
        val listener = tasksCollection
            .whereEqualTo("assigneeCaregiverId", caregiverId)
            .orderBy("scheduledTime", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val tasks = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Task::class.java)
                } ?: emptyList()
                trySend(tasks)
            }
        awaitClose { listener.remove() }
    }

    fun getPendingTasksForCaregiver(caregiverId: String): Flow<List<Task>> = callbackFlow {
        val listener = tasksCollection
            .whereEqualTo("assigneeCaregiverId", caregiverId)
            .whereEqualTo("status", "pending")
            .orderBy("scheduledTime", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val tasks = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Task::class.java)
                } ?: emptyList()
                trySend(tasks)
            }
        awaitClose { listener.remove() }
    }

    fun getTasksByDate(date: String): Flow<List<Task>> = callbackFlow {
        val listener = tasksCollection
            .whereGreaterThanOrEqualTo("scheduledTime", "${date}T00:00")
            .whereLessThan("scheduledTime", "${date}T23:59")
            .orderBy("scheduledTime", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val tasks = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Task::class.java)
                } ?: emptyList()
                trySend(tasks)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createTask(task: Task): String {
        val docRef = tasksCollection.add(task).await()
        return docRef.id
    }

    suspend fun markTaskDone(taskId: String) {
        tasksCollection.document(taskId)
            .update("status", "done")
            .await()
    }

    suspend fun getTaskById(taskId: String): Task? {
        return tasksCollection.document(taskId).get().await()
            .toObject(Task::class.java)
    }

    suspend fun hasConflict(scheduledTime: String, caregiverId: String): Boolean {
        val snapshot = tasksCollection
            .whereEqualTo("assigneeCaregiverId", caregiverId)
            .whereEqualTo("scheduledTime", scheduledTime)
            .whereEqualTo("status", "pending")
            .get()
            .await()
        return !snapshot.isEmpty
    }

    suspend fun getTasksByDateSync(date: String): List<Task> {
        val snapshot = tasksCollection
            .whereGreaterThanOrEqualTo("scheduledTime", "${date}T00:00")
            .whereLessThan("scheduledTime", "${date}T23:59")
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(Task::class.java) }
    }
}
