package com.simpleandroidapp.focusdesk

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class FocusTask(
    val id: Long,
    val title: String,
    val completed: Boolean,
    val createdAt: Long
)

data class FocusSession(
    val id: Long,
    val minutes: Int,
    val completedAt: Long
)

enum class FocusTab {
    Timer,
    Tasks,
    History,
    Settings
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusDeskTheme {
                FocusDeskApp()
            }
        }
    }
}

@Composable
fun FocusDeskTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Color(0xFF245C4A),
        onPrimary = Color.White,
        secondary = Color(0xFF8A5A2B),
        tertiary = Color(0xFFE0A83B),
        background = Color(0xFFF8F6F0),
        surface = Color(0xFFFFFCF7),
        surfaceVariant = Color(0xFFE6E0D6),
        onSurface = Color(0xFF20231F)
    )

    MaterialTheme(
        colorScheme = colors,
        typography = MaterialTheme.typography,
        content = content
    )
}

@Composable
fun FocusDeskApp() {
    val context = LocalContext.current
    val store = remember { FocusDeskStore(context) }
    val tasks = remember { mutableStateListOf<FocusTask>().apply { addAll(store.loadTasks()) } }
    val sessions = remember { mutableStateListOf<FocusSession>().apply { addAll(store.loadSessions()) } }
    var selectedTab by rememberSaveable { mutableStateOf(FocusTab.Timer) }

    fun saveTasks() = store.saveTasks(tasks)
    fun saveSessions() = store.saveSessions(sessions)
    fun resetAll() {
        tasks.clear()
        sessions.clear()
        store.clear()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    FocusTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = when (tab) {
                                        FocusTab.Timer -> Icons.Default.Timer
                                        FocusTab.Tasks -> Icons.Default.CheckCircle
                                        FocusTab.History -> Icons.Default.History
                                        FocusTab.Settings -> Icons.Default.Settings
                                    },
                                    contentDescription = tab.name
                                )
                            },
                            label = { Text(tab.name) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AppHeader()
                when (selectedTab) {
                    FocusTab.Timer -> TimerScreen(
                        onComplete = { minutes ->
                            sessions.add(
                                0,
                                FocusSession(
                                    id = System.currentTimeMillis(),
                                    minutes = minutes,
                                    completedAt = System.currentTimeMillis()
                                )
                            )
                            while (sessions.size > 30) {
                                sessions.removeAt(sessions.lastIndex)
                            }
                            saveSessions()
                        }
                    )

                    FocusTab.Tasks -> TasksScreen(
                        tasks = tasks,
                        onAdd = { title ->
                            tasks.add(
                                0,
                                FocusTask(
                                    id = System.currentTimeMillis(),
                                    title = title.trim(),
                                    completed = false,
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                            saveTasks()
                        },
                        onToggle = { task ->
                            val index = tasks.indexOfFirst { it.id == task.id }
                            if (index >= 0) {
                                tasks[index] = task.copy(completed = !task.completed)
                                saveTasks()
                            }
                        },
                        onDelete = { task ->
                            tasks.removeAll { it.id == task.id }
                            saveTasks()
                        }
                    )

                    FocusTab.History -> HistoryScreen(sessions)
                    FocusTab.Settings -> SettingsScreen(
                        taskCount = tasks.size,
                        sessionCount = sessions.size,
                        onReset = ::resetAll
                    )
                }
            }
        }
    }
}

@Composable
fun AppHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Focus Desk",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "A local timer and checklist for one clear work session.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
    }
}

@Composable
fun TimerScreen(onComplete: (Int) -> Unit) {
    val presets = listOf(15, 25, 45)
    var selectedMinutes by rememberSaveable { mutableIntStateOf(25) }
    var customMinutes by rememberSaveable { mutableStateOf("30") }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(25 * 60) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var lastCompletedSessionId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000)
            remainingSeconds -= 1
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            val completionId = System.currentTimeMillis()
            if (lastCompletedSessionId != completionId) {
                lastCompletedSessionId = completionId
                onComplete(selectedMinutes)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(
                    text = formatSeconds(remainingSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    presets.forEach { minutes ->
                        AssistChip(
                            onClick = {
                                selectedMinutes = minutes
                                remainingSeconds = minutes * 60
                                isRunning = false
                            },
                            label = { Text("${minutes}m") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = { value ->
                            customMinutes = value.filter { it.isDigit() }.take(3)
                        },
                        label = { Text("Custom minutes") },
                        singleLine = true,
                        modifier = Modifier.width(176.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            val minutes = customMinutes.toIntOrNull()?.coerceIn(1, 180) ?: 25
                            selectedMinutes = minutes
                            remainingSeconds = minutes * 60
                            isRunning = false
                        }
                    ) {
                        Text("Set")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { isRunning = !isRunning },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRunning) "Pause" else "Start")
                    }
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            remainingSeconds = selectedMinutes * 60
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset")
                    }
                }
            }
        }
    }
}

@Composable
fun TasksScreen(
    tasks: List<FocusTask>,
    onAdd: (String) -> Unit,
    onToggle: (FocusTask) -> Unit,
    onDelete: (FocusTask) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(80) },
                label = { Text("Task") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onAdd(draft)
                        draft = ""
                    }
                },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add task")
            }
        }

        if (tasks.isEmpty()) {
            EmptyState("Add one task to give your next session a target.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tasks, key = { it.id }) { task ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggle(task) }) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Toggle task",
                                    tint = if (task.completed) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = if (task.completed) 0.56f else 1f
                                )
                            )
                            IconButton(onClick = { onDelete(task) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete task")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(sessions: List<FocusSession>) {
    if (sessions.isEmpty()) {
        EmptyState("Complete a focus session to see it here.")
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(sessions, key = { it.id }) { session ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${session.minutes} minute session",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatDate(session.completedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    taskCount: Int,
    sessionCount: Int,
    onReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Local data", style = MaterialTheme.typography.titleLarge)
                Text("Tasks stored: $taskCount")
                Text("Sessions stored: $sessionCount")
                Text(
                    text = "Focus Desk stores this information only on this device.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                )
                OutlinedButton(onClick = onReset) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset local data")
                }
            }
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(20.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
    }
}

fun formatSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(Locale.US, minutes, seconds)
}

fun formatDate(timestamp: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(timestamp))
}

class FocusDeskStore(context: Context) {
    private val preferences = context.getSharedPreferences("focus_desk_state", Context.MODE_PRIVATE)

    fun loadTasks(): List<FocusTask> {
        val raw = preferences.getString(KEY_TASKS, "[]").orEmpty()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        FocusTask(
                            id = item.getLong("id"),
                            title = item.getString("title"),
                            completed = item.getBoolean("completed"),
                            createdAt = item.getLong("createdAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveTasks(tasks: List<FocusTask>) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(
                JSONObject()
                    .put("id", task.id)
                    .put("title", task.title)
                    .put("completed", task.completed)
                    .put("createdAt", task.createdAt)
            )
        }
        preferences.edit().putString(KEY_TASKS, array.toString()).apply()
    }

    fun loadSessions(): List<FocusSession> {
        val raw = preferences.getString(KEY_SESSIONS, "[]").orEmpty()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        FocusSession(
                            id = item.getLong("id"),
                            minutes = item.getInt("minutes"),
                            completedAt = item.getLong("completedAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSessions(sessions: List<FocusSession>) {
        val array = JSONArray()
        sessions.forEach { session ->
            array.put(
                JSONObject()
                    .put("id", session.id)
                    .put("minutes", session.minutes)
                    .put("completedAt", session.completedAt)
            )
        }
        preferences.edit().putString(KEY_SESSIONS, array.toString()).apply()
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private companion object {
        const val KEY_TASKS = "tasks"
        const val KEY_SESSIONS = "sessions"
    }
}
