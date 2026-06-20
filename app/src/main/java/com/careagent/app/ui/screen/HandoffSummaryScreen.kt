package com.careagent.app.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val isLoading by viewModel.isLoading.collectAsState()
    val notificationResult by viewModel.notificationResult.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(notificationResult) {
        notificationResult?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearNotificationResult()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("인수인계 현황", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "뒤로",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SummaryStatsCard(
                        completedCount = completedTasks.size,
                        pendingCount = pendingTasks.size
                    )
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    SectionHeader(
                        title = "이번 교대 완료 업무",
                        count = completedTasks.size,
                        color = Color(0xFF2E7D32)
                    )
                }

                if (completedTasks.isEmpty()) {
                    item { EmptyTaskCard("완료된 업무가 없습니다") }
                } else {
                    items(completedTasks) { task ->
                        HandoffCompletedTaskCard(task = task)
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    SectionHeader(
                        title = "다음 교대 대기 업무",
                        count = pendingTasks.size,
                        color = Color(0xFF1565C0)
                    )
                }

                if (pendingTasks.isEmpty()) {
                    item { EmptyTaskCard("다음 교대 대기 업무가 없습니다 ✅") }
                } else {
                    items(pendingTasks) { task ->
                        HandoffPendingTaskCard(task = task)
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                item {
                    Button(
                        onClick = { viewModel.notifyNextCaregiver() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "다음 간병인에게 알림 보내기",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun SummaryStatsCard(completedCount: Int, pendingCount: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1565C0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(
                value = "$completedCount",
                label = "완료",
                color = Color(0xFF81C784)
            )
            Divider(
                modifier = Modifier
                    .height(50.dp)
                    .width(1.dp),
                color = Color.White.copy(alpha = 0.3f)
            )
            StatItem(
                value = "$pendingCount",
                label = "대기 중",
                color = Color(0xFFFFEB3B)
            )
        }
    }
}

@Composable
fun StatItem(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.9f)
        )
    }
}

@Composable
fun HandoffCompletedTaskCard(task: Task) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA5D6A7))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "완료됨",
                tint = Color(0xFF2E7D32),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = task.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1B5E20),
                    textDecoration = TextDecoration.LineThrough
                )
                if (task.scheduledTime.isNotEmpty()) {
                    Text(
                        text = task.scheduledTime,
                        fontSize = 11.sp,
                        color = Color(0xFF66BB6A)
                    )
                }
            }
        }
    }
}

@Composable
fun HandoffPendingTaskCard(task: Task) {
    val isHighPriority = task.priority == "high"
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighPriority) Color(0xFFFFF3F3) else Color(0xFFF3F8FF)
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isHighPriority) 2.dp else 1.dp,
            color = if (isHighPriority) Color(0xFFEF9A9A) else Color(0xFF90CAF9)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isHighPriority) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = "긴급",
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = "대기",
                    tint = Color(0xFF1976D2),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isHighPriority) Color(0xFFB71C1C) else Color(0xFF0D47A1)
                )
                if (task.scheduledTime.isNotEmpty()) {
                    Text(
                        text = "⏰ ${task.scheduledTime}",
                        fontSize = 11.sp,
                        color = Color(0xFF666666)
                    )
                }
            }
        }
    }
}
