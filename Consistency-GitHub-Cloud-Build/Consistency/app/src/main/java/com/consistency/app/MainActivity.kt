package com.consistency.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.consistency.app.data.HabitPlan
import com.consistency.app.data.HabitSession
import com.consistency.app.ui.ConsistencyViewModel
import com.consistency.app.ui.theme.ConsistencyTheme
import com.consistency.app.reminders.DailyMaintenanceWorker
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyMaintenanceWorker.schedule(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { ConsistencyTheme { ConsistencyApp() } }
    }
}

@Composable
private fun ConsistencyApp(vm: ConsistencyViewModel = viewModel()) {
    val plans by vm.plans.collectAsState()
    val sessions by vm.today.collectAsState()
    val week by vm.week.collectAsState()
    val month by vm.month.collectAsState()
    val yesterday by vm.yesterday.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var addOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { vm.refreshDay(); delay(60_000) } }
    Scaffold(
        floatingActionButton = {
            if (tab == 1) FloatingActionButton(onClick = { addOpen = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add habit")
            }
        },
        bottomBar = {
            NavigationBar {
                listOf("Home", "Habits", "Growth").forEachIndexed { index, name ->
                    NavigationBarItem(
                        selected = tab == index, onClick = { tab = index },
                        icon = { Icon(listOf(Icons.Default.Home, Icons.Default.CheckCircle, Icons.Default.Insights)[index], contentDescription = name) },
                        label = { Text(name) }
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> HomeScreen(plans, sessions, yesterday, Modifier.padding(padding), vm)
            1 -> HabitsScreen(plans, Modifier.padding(padding), onDelete = vm::deletePlan)
            else -> GrowthScreen(plans, sessions, week, month, Modifier.padding(padding))
        }
    }
    if (addOpen) AddHabitDialog(
        onDismiss = { addOpen = false },
        onCreate = { name, type, minutes, times, duration ->
            vm.addPlan(name, type, minutes, times, duration)
            addOpen = false
        }
    )
}

@Composable
private fun HomeScreen(
    plans: List<HabitPlan>, sessions: List<HabitSession>, yesterday: List<HabitSession>,
    modifier: Modifier, vm: ConsistencyViewModel
) {
    val names = plans.associate { it.id to it.name }
    val completed = sessions.count { it.status == "COMPLETED" }
    val failed = sessions.count { it.status == "FAILED" }
    val pending = sessions.size - completed - failed
    val percent = if (sessions.isEmpty()) 0 else completed * 100 / sessions.size
    val yesterdayDone = yesterday.count { it.status == "COMPLETED" }
    val yesterdayPercent = if (yesterday.isEmpty()) 0 else yesterdayDone * 100 / yesterday.size
    val yesterdayDate = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))
    LazyColumn(Modifier.fillMaxSize().then(modifier), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Consistency", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), style = MaterialTheme.typography.titleMedium)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TODAY'S COMPLETION", color = MaterialTheme.colorScheme.onPrimary)
                    Text("$percent%", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onPrimary)
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiary, trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = .25f))
                    Text("$completed completed  •  $pending pending  •  $failed failed", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        item { Text("Today's sessions", style = MaterialTheme.typography.titleLarge) }
        if (sessions.isEmpty()) item { EmptyCard("Nothing scheduled today", "Add a habit and its daily session times in Habits.") }
        items(sessions, key = { it.id }) { session ->
            SessionCard(session, names[session.habitId] ?: "Habit", vm)
        }
        item {
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Daily report", style = MaterialTheme.typography.titleLarge)
                    Text(yesterdayDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (yesterday.isEmpty()) Text("No session records for yesterday.")
                    else {
                        Text("$yesterdayPercent% completed")
                        Text("$yesterdayDone completed  •  ${yesterday.count { it.status == "FAILED" }} failed  •  ${yesterday.size} total")
                        yesterday.filter { it.status == "FAILED" }.forEach { s ->
                            Text("• ${names[s.habitId] ?: "Habit"} — ${formatTime(s.scheduledMinute)}", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: HabitSession, habitName: String, vm: ConsistencyViewModel) {
    var secondsLeft by remember(session.id, session.startedAt) { mutableIntStateOf(0) }
    val plan = vm.planFor(session.habitId)
    val duration = plan?.targetMinutes ?: 0
    LaunchedEffect(session.startedAt, session.status, duration) {
        if (session.status == "IN_PROGRESS" && session.startedAt != null && duration > 0) {
            while (true) {
                val left = duration * 60 - ((System.currentTimeMillis() - session.startedAt) / 1000).toInt()
                secondsLeft = left.coerceAtLeast(0)
                if (left <= 0) { vm.complete(session, duration); break }
                delay(1000)
            }
        }
    }
    Card {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(habitName, style = MaterialTheme.typography.titleMedium)
                    Text("Session ${session.sessionIndex + 1}  •  ${formatTime(session.scheduledMinute)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(session.status)
            }
            when (session.status) {
                "PENDING" -> if (plan == null) {
                    CircularProgressIndicator()
                } else if (plan.type == "TIMER") {
                    Button(onClick = { vm.start(session) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Timer, null); Spacer(Modifier.width(8.dp)); Text("Start ${duration}-minute timer") }
                } else {
                    Button(onClick = { vm.complete(session) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(8.dp)); Text("Mark complete") }
                }
                "IN_PROGRESS" -> {
                    Text("${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.headlineMedium)
                    LinearProgressIndicator(progress = { if (duration == 0) 0f else 1f - secondsLeft / (duration * 60f) }, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { vm.complete(session, (((System.currentTimeMillis() - (session.startedAt ?: System.currentTimeMillis())) / 60_000).toInt()).coerceAtLeast(1)) }) { Text("Finish now") }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val label = when (status) { "COMPLETED" -> "Completed"; "FAILED" -> "Failed"; "IN_PROGRESS" -> "In progress"; else -> "Pending" }
    AssistChip(onClick = {}, label = { Text(label) }, enabled = false)
}

@Composable
private fun HabitsScreen(plans: List<HabitPlan>, modifier: Modifier, onDelete: (Long) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().then(modifier), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Your habits", style = MaterialTheme.typography.headlineLarge)
            Text("Manage what you want to practise every day.")
        }
        if (plans.isEmpty()) item { EmptyCard("Start with one habit", "Tap + to create your first scheduled habit.") }
        items(plans, key = { it.id }) { p ->
            Card {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                        Text("${if (p.type == "TIMER") "Countdown · ${p.targetMinutes} min" else "Yes / No"} · ${p.sessionsPerDay} session(s) daily", style = MaterialTheme.typography.bodySmall)
                        Text("Reminders: ${p.reminderMinutes.split(",").joinToString { formatTime(it.toIntOrNull() ?: 540) }}", style = MaterialTheme.typography.bodySmall)
                        Text(if (p.durationDays == 0) "Everyday" else "${p.durationDays}-day habit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onDelete(p.id) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete habit") }
                }
            }
        }
    }
}

@Composable
private fun GrowthScreen(
    plans: List<HabitPlan>, today: List<HabitSession>, week: List<HabitSession>, month: List<HabitSession>, modifier: Modifier
) {
    var period by remember { mutableStateOf("Day") }
    val data = when (period) { "Day" -> today; "Month" -> month; else -> week }
    val dailyRows = data.groupBy { it.dateKey }.toSortedMap().entries.toList()
    val done = data.count { it.status == "COMPLETED" }
    val total = data.size
    val percent = if (total == 0) 0 else done * 100 / total
    val names = plans.associate { it.id to it.name }
    LazyColumn(Modifier.fillMaxSize().then(modifier), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Your growth", style = MaterialTheme.typography.headlineLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Day", "Week", "Month").forEachIndexed { i, v ->
                    SegmentedButton(selected = period == v, onClick = { period = v }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(v) }
                }
            }
        }
        item {
            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$percent%", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Text("$done completed of $total sessions")
                    Text("${data.count { it.status == "FAILED" }} failed · ${data.sumOf { it.actualMinutes }} timer minutes completed")
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("${data.count { it.status == "FAILED" }} failed sessions")
                }
            }
        }
        item { Text("Progress by date", style = MaterialTheme.typography.titleLarge) }
        items(dailyRows, key = { it.key }) { entry ->
            val rowDone = entry.value.count { it.status == "COMPLETED" }
            val rowTotal = entry.value.size
            Card { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(entry.key)
                Text("$rowDone / $rowTotal completed · ${entry.value.count { it.status == "FAILED" }} failed")
                LinearProgressIndicator(progress = { if (rowTotal == 0) 0f else rowDone.toFloat() / rowTotal }, modifier = Modifier.fillMaxWidth())
            } }
        }
        item { Text("Habit breakdown", style = MaterialTheme.typography.titleLarge) }
        items(plans, key = { it.id }) { p ->
            val rows = data.filter { it.habitId == p.id }
            val c = rows.count { it.status == "COMPLETED" }
            val t = rows.size
            Card {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(names[p.id] ?: p.name, style = MaterialTheme.typography.titleMedium)
                    Text("$c completed · ${rows.count { it.status == "FAILED" }} failed · $t total")
                    LinearProgressIndicator(progress = { if (t == 0) 0f else c.toFloat() / t }, modifier = Modifier.fillMaxWidth())
                    if (p.type == "TIMER") Text("Target time: ${p.targetMinutes} min per session · ${rows.sumOf { it.actualMinutes }} min completed")
                }
            }
        }
        item { Text("Today's completed: ${today.count { it.status == "COMPLETED" }} / ${today.size}", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun AddHabitDialog(onDismiss: () -> Unit, onCreate: (String, String, Int, List<Int>, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("YES_NO") }
    var minutes by remember { mutableStateOf("15") }
    var count by remember { mutableIntStateOf(1) }
    var duration by remember { mutableStateOf("Everyday") }
    var times by remember { mutableStateOf(listOf("09:00 AM")) }
    val scroll = rememberScrollState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a habit") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Habit name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Habit type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "YES_NO", onClick = { type = "YES_NO" }, label = { Text("Yes / No") })
                    FilterChip(selected = type == "TIMER", onClick = { type = "TIMER" }, label = { Text("Countdown") })
                }
                if (type == "TIMER") {
                    OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(2) }, label = { Text("Duration (1–59 minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Text("Sessions per day", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (count > 1) { count--; times = times.take(count) } }) { Icon(Icons.Default.Remove, null) }
                    Text("$count", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { if (count < 6) { count++; times = times + "09:00 AM" } }) { Icon(Icons.Default.Add, null) }
                }
                Text("Reminder time for each session (12-hour AM/PM, e.g. 09:00 AM)")
                times.forEachIndexed { i, value ->
                    OutlinedTextField(
                        value = value, onValueChange = { v -> times = times.toMutableList().also { it[i] = v.uppercase().take(8) } },
                        label = { Text("Session ${i + 1} time") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("Habit duration", style = MaterialTheme.typography.labelLarge)
                Column {
                    listOf("7 days", "14 days", "21 days", "30 days", "45 days", "60 days", "90 days", "Everyday").chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { v -> FilterChip(selected = duration == v, onClick = { duration = v }, label = { Text(v) }) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = times.mapNotNull { parseTime(it) }
                    val mins = minutes.toIntOrNull() ?: 0
                    if (name.isNotBlank() && parsed.size == count && (type != "TIMER" || mins in 1..59)) {
                        onCreate(name, type, mins, parsed, if (duration == "Everyday") 0 else duration.substringBefore(" ").toInt())
                    }
                },
                enabled = name.isNotBlank() && times.all { parseTime(it) != null } && (type != "TIMER" || (minutes.toIntOrNull() ?: 0) in 1..59)
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun parseTime(value: String): Int? {
    val match = Regex("^(0?[1-9]|1[0-2]):([0-5][0-9])\\\\s*(AM|PM)$", RegexOption.IGNORE_CASE).matchEntire(value.trim()) ?: return null
    val hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    val period = match.groupValues[3].uppercase()
    val hour24 = (hour % 12) + if (period == "PM") 12 else 0
    return hour24 * 60 + minute
}
private fun formatTime(minute: Int): String {
    val hour24 = (minute / 60).coerceIn(0, 23)
    val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
    val period = if (hour24 < 12) "AM" else "PM"
    return "%02d:%02d %s".format(hour12, minute % 60, period)
}

@Composable
private fun EmptyCard(title: String, message: String) {
    Card { Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } }
}
