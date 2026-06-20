package com.careagent.app.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.careagent.app.data.model.Task
import com.careagent.app.ui.viewmodel.HandoffSummaryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HandoffSummaryScreen(
    onNavigateBack: () -> Unit,
    viewModel: HandoffSummaryViewModel = hiltViewModel()
) {
    val completedTasks by viewModel.completedTasks.collectAsState()
    val pendingTasks by viewModel.pendingTasks.collectAsState()
    val notifyResult by viewModel.notifyResult.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("인수인계 현황", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(title = "✅ 이번 교대 완료 업무 (${completedTasks.size}건)")
            }

            if (completedTasks.isEmpty()) {
                item { EmptyState("완료된 업무가 없습니다") }
            } else {
                items(completedTasks) { task ->
                    HandoffTaskCard(task = task, isDone = true)
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "⏳ 다음 교대 대기 업무 (${pendingTasks.size}건)")
            }

            if (pendingTasks.isEmpty()) {
                item { EmptyState("대기 중인 업무가 없습니다") }
            } else {
                items(pendingTasks) { task ->
                    HandoffTaskCard(task = task, isDone = false)
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.notifyNextCaregiver() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("다음 간병인에게 알림 보내기")
                }
                notifyResult?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun EmptyState(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.Gray)
    }
}

@Composable
private fun HandoffTaskCard(task: Task, isDone: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) Color(0xFFF1F8E9) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = task.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (task.scheduledTime.isNotEmpty()) {
                    Text(text = task.scheduledTime, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
            if (!isDone && task.priority == "high") {
                Text(
                    text = "긴급",
                    color = Color(0xFFD32F2F),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
