package com.consistency.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.consistency.app.data.Habit
import com.consistency.app.ui.ConsistencyViewModel
import com.consistency.app.ui.theme.ConsistencyTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ConsistencyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ConsistencyTheme {
                ConsistencyApp(viewModel)
            }
        }
    }
}

private data class Tab(val label: String, val icon: ImageVector)

@Composable
private fun ConsistencyApp(viewModel: ConsistencyViewModel) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        Tab("Home", Icons.Default.Home),
        Tab("Habits", Icons.Default.CheckCircle),
        Tab("Planner", Icons.Default.CalendarToday),
        Tab("Goals", Icons.Default.Flag),
        Tab("Growth", Icons.Default.Insights)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab == 1 || selectedTab == 0) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add habit")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> HomeScreen(habits, Modifier.padding(padding), onToggle = viewModel::toggleHabit)
            1 -> HabitsScreen(
                habits, Modifier.padding(padding),
                onToggle = viewModel::toggleHabit,
                onDelete = viewModel::deleteHabit
            )
            2 -> PlaceholderScreen("Planner", "Plan your day, organize tasks and focus sessions.", Icons.Default.CalendarToday, Modifier.padding(padding))
            3 -> PlaceholderScreen("Goals", "Break bigger ambitions into small milestones.", Icons.Default.Flag, Modifier.padding(padding))
            else -> PlaceholderScreen("Your growth", "Your weekly and monthly progress will live here.", Icons.Default.Insights, Modifier.padding(padding))
        }
    }

    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, category ->
                viewModel.addHabit(name, category)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun HomeScreen(habits: List<Habit>, modifier: Modifier, onToggle: (Habit) -> Unit) {
    val completed = habits.count { it.completedToday }
    val percent = if (habits.isEmpty()) 0 else completed * 100 / habits.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Consistency.", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text("Make today count.", style = MaterialTheme.typography.headlineLarge)
            Text("Small progress is still progress.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(20.dp)) {
                    Text("TODAY'S PROGRESS", color = MaterialTheme.colorScheme.onPrimary)
                    Text("$percent%", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onPrimary)
                    LinearProgressIndicator(
                        progress = { percent / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = .25f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("$completed of ${habits.size} habits completed", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        item { Text("Today's habits", style = MaterialTheme.typography.titleLarge) }
        if (habits.isEmpty()) {
            item { EmptyState("No habits yet", "Tap + to add your first small commitment.") }
        } else {
            items(habits.take(5), key = { it.id }) { habit ->
                HabitRow(habit, onToggle)
            }
        }
    }
}

@Composable
private fun HabitsScreen(
    habits: List<Habit>,
    modifier: Modifier,
    onToggle: (Habit) -> Unit,
    onDelete: (Long) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Your habits", style = MaterialTheme.typography.headlineLarge)
            Text("Build a rhythm, one day at a time.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (habits.isEmpty()) {
            item { EmptyState("Start with one habit", "Choose something small enough to repeat.") }
        } else {
            items(habits, key = { it.id }) { habit ->
                HabitRow(habit, onToggle, onDelete)
            }
        }
    }
}

@Composable
private fun HabitRow(habit: Habit, onToggle: (Habit) -> Unit, onDelete: ((Long) -> Unit)? = null) {
    Card(shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = habit.completedToday, onCheckedChange = { onToggle(habit) })
            Column(Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium)
                Text(habit.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onDelete != null) {
                IconButton(onClick = { onDelete(habit.id) }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete habit")
                }
            }
        }
    }
}

@Composable
private fun AddHabitDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personal") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Habit name") }, singleLine = true
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Personal", "Health", "Learning").forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(name, category) }, enabled = name.isNotBlank()) { Text("Add habit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PlaceholderScreen(title: String, description: String, icon: ImageVector, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AssistChip(onClick = {}, label = { Text("Coming in the next build") })
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
