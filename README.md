# 간병 에이전트 (CareAgent) - Multi-Caregiver Handoff AI Assistant

Android app that uses Claude AI (claude-sonnet-4-6) with Tool Use to help Korean caregivers manage handoffs.

## Features

- **AI Chat**: Korean-language free-form input parsed by Claude AI
- **Tool Use Agent Loop**: Claude autonomously calls tools to complete tasks
- **Real-time Sync**: Firebase Firestore for multi-caregiver task sync
- **Push Notifications**: FCM alerts for next caregiver
- **Handoff Summary**: Shift summary with completed/pending task breakdown

## Setup

### 1. Claude API Key
In `app/build.gradle.kts`, replace `YOUR_CLAUDE_API_KEY` with your actual key, or set it via `local.properties`:
```
CLAUDE_API_KEY=your_key_here
```

### 2. Firebase
Replace `app/google-services.json` with your actual Firebase project config from:
https://console.firebase.google.com → Project Settings → Your apps

### 3. Firestore Collections
Create these collections in Firestore:
- `tasks` — care task documents
- `caregivers` — caregiver profiles with FCM tokens
- `handoff_logs` — shift handoff summaries

## Architecture

```
CareAgent (agentic loop)
  ↓ sends messages to
ClaudeApiService (OkHttp → api.anthropic.com/v1/messages)
  ↓ tool_use blocks dispatched to
AgentTools (mark_task_done, create_task, check_schedule_conflict, get_handoff_summary, send_push_notification)
  ↓ reads/writes
TaskRepository + HandoffRepository → Firebase Firestore
```

## Claude Tools

| Tool | Purpose |
|------|---------|
| `mark_task_done(task_id)` | Mark a care task as completed |
| `create_task(title, assignee_caregiver_id, scheduled_time, priority)` | Create a new task for next caregiver |
| `check_schedule_conflict(time, caregiver_id)` | Detect scheduling conflicts |
| `get_handoff_summary(date)` | Generate shift handoff summary |
| `send_push_notification(caregiver_id, message)` | Alert next caregiver via FCM |

## Example Input

> "오늘 오전 11시에 미음 절반 드셨고 해열제 먹였어. 저녁엔 혈압 체크해줘"

Claude will:
1. Mark the morning meal task as done (`mark_task_done`)
2. Mark the medication as done (`mark_task_done`)
3. Create an evening blood pressure check task (`create_task` with high priority)
4. Check for schedule conflicts (`check_schedule_conflict`)
5. Respond with a Korean summary of actions taken
