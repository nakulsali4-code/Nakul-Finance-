package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.TaskEntry
import com.example.model.TaskPriority
import com.example.ui.theme.LocalFinanceColors
import com.example.util.FinanceDateUtils

private enum class TasksFilterOption(val label: String) {
    ALL("બધા ટાસ્ક"),
    TODAY("આજે"),
    PENDING("બાકી"),
    OVERDUE("સમય વીતી ગયો"),
    COMPLETED("પૂર્ણ")
}

@Composable
fun TasksScreen(
    tasks: List<TaskEntry>,
    onBack: () -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (TaskEntry) -> Unit,
    onToggleCompleted: (TaskEntry) -> Unit,
    onDeleteTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHistory by remember { mutableStateOf(false) }
    BackHandler {
        if (showHistory) {
            showHistory = false
        } else {
            onBack()
        }
    }

    val financeColors = LocalFinanceColors.current
    var filterOption by remember { mutableStateOf(TasksFilterOption.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteConfirmTask by remember { mutableStateOf<TaskEntry?>(null) }

    val todayKey = remember { FinanceDateUtils.todayDateKey() }
    val nowMillis = System.currentTimeMillis()

    val filteredTasks = remember(tasks, filterOption, searchQuery, showHistory, todayKey, nowMillis) {
        val q = searchQuery.trim().lowercase()
        val base = if (showHistory) {
            tasks.sortedByDescending { it.updatedMillis }
        } else {
            tasks.filter { !it.completed }
        }
        base.filter { task ->
            val isOverdue = !task.completed && !task.repeatDaily && task.dueAtMillis in 1 until nowMillis
            val matchesFilter = when (filterOption) {
                TasksFilterOption.ALL -> true
                TasksFilterOption.TODAY -> task.dueDateKey == todayKey || task.repeatDaily
                TasksFilterOption.PENDING -> !task.completed
                TasksFilterOption.OVERDUE -> isOverdue
                TasksFilterOption.COMPLETED -> task.completed
            }
            val matchesSearch = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.description.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    val pendingCount = remember(tasks) { tasks.count { !it.completed } }
    val todayPendingCount = remember(tasks, todayKey) {
        tasks.count { !it.completed && (it.dueDateKey == todayKey || it.repeatDaily) }
    }
    val overdueCount = remember(tasks, nowMillis) {
        tasks.count { !it.completed && !it.repeatDaily && it.dueAtMillis in 1 until nowMillis }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = {
                                if (showHistory) showHistory = false else onBack()
                            },
                            modifier = Modifier.testTag("tasks_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "પાછા જાઓ"
                            )
                        }
                        Text(
                            text = if (showHistory) "હિસ્ટ્રી" else stringResource(R.string.tasks_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                showHistory = !showHistory
                                filterOption = TasksFilterOption.ALL
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tasks_history_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (showHistory) Icons.Filled.TaskAlt else Icons.Filled.History,
                                contentDescription = if (showHistory) "સક્રિય ટાસ્ક" else "હિસ્ટ્રી",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (showHistory) "ટાસ્ક" else "હિસ્ટ્રી",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onAddTask,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tasks_top_add_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("નવો", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }

            if (showHistory) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "સાચવેલા ટાસ્ક / રિમાઇન્ડરની હિસ્ટ્રી (${tasks.size}) — Edit કે Delete કરી શકો છો.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "બાકી ટાસ્ક",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$pendingCount",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = financeColors.debtAmberContainer.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "આજના",
                                style = MaterialTheme.typography.labelMedium,
                                color = financeColors.debtAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$todayPendingCount",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.debtAmber
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = financeColors.expenseContainer.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "મોડા થયેલા",
                                style = MaterialTheme.typography.labelMedium,
                                color = financeColors.expense,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$overdueCount",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.expense
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ટાસ્ક શોધો…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "સાફ કરો")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasks_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val visibleOptions = if (showHistory) {
                        listOf(
                            TasksFilterOption.ALL,
                            TasksFilterOption.COMPLETED,
                            TasksFilterOption.PENDING,
                            TasksFilterOption.TODAY
                        )
                    } else {
                        listOf(
                            TasksFilterOption.ALL,
                            TasksFilterOption.TODAY,
                            TasksFilterOption.PENDING,
                            TasksFilterOption.OVERDUE
                        )
                    }
                    visibleOptions.forEach { option ->
                        FilterChip(
                            selected = filterOption == option,
                            onClick = { filterOption = option },
                            label = {
                                Text(
                                    if (showHistory && option == TasksFilterOption.ALL) "બધી હિસ્ટ્રી" else option.label
                                )
                            },
                            modifier = Modifier.testTag("tasks_filter_${option.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = when {
                                    tasks.isEmpty() -> "હજુ કોઈ ટાસ્ક ઉમેર્યો નથી"
                                    showHistory -> "આ ફિલ્ટરમાં કોઈ હિસ્ટ્રી નથી"
                                    else -> "કોઈ બાકી ટાસ્ક નથી"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (showHistory) {
                                    "તમારા સાચવેલા અને પૂર્ણ થયેલા બધા ટાસ્ક અહીં દેખાશે."
                                } else {
                                    "જૂના અથવા પૂર્ણ ટાસ્ક જોવા ઉપર 'હિસ્ટ્રી' બટન દબાવો."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    TaskItemCard(
                        task = task,
                        todayKey = todayKey,
                        nowMillis = nowMillis,
                        onEdit = { onEditTask(task) },
                        onToggleCompleted = { onToggleCompleted(task) },
                        onDelete = { deleteConfirmTask = task }
                    )
                }
            }
        }
    }

    deleteConfirmTask?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTask = null },
            title = { Text("ટાસ્ક કાઢી નાખવો છે?") },
            text = { Text("\"${target.title}\" કાયમ માટે કાઢી નાખવામાં આવશે.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(target.id)
                        deleteConfirmTask = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTask = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: TaskEntry,
    todayKey: String,
    nowMillis: Long,
    onEdit: () -> Unit,
    onToggleCompleted: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val isOverdue = !task.completed && !task.repeatDaily && task.dueAtMillis in 1 until nowMillis
    val isToday = task.dueDateKey == todayKey || task.repeatDaily

    val priorityContainer = when (task.parsedPriority) {
        TaskPriority.HIGH -> financeColors.expenseContainer
        TaskPriority.MEDIUM -> financeColors.debtAmberContainer
        TaskPriority.LOW -> financeColors.incomeContainer
    }
    val priorityContent = when (task.parsedPriority) {
        TaskPriority.HIGH -> financeColors.expense
        TaskPriority.MEDIUM -> financeColors.debtAmber
        TaskPriority.LOW -> financeColors.income
    }

    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (task.completed) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isOverdue) 2.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier.testTag("task_complete_btn_${task.id}")
                ) {
                    Icon(
                        imageVector = if (task.completed) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.RadioButtonUnchecked
                        },
                        contentDescription = if (task.completed) "પૂર્ણ થયું" else "પૂર્ણ કરો",
                        tint = if (task.completed) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                        color = if (task.completed) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = priorityContainer
                ) {
                    Text(
                        text = task.parsedPriority.gujaratiLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = priorityContent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp, end = 8.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        task.completed -> MaterialTheme.colorScheme.surfaceVariant
                        isOverdue -> financeColors.expenseContainer
                        task.repeatDaily -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        isToday -> financeColors.debtAmberContainer
                        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val badgeTint = when {
                            task.completed -> MaterialTheme.colorScheme.onSurfaceVariant
                            isOverdue -> financeColors.expense
                            task.repeatDaily -> MaterialTheme.colorScheme.primary
                            isToday -> financeColors.debtAmber
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Icon(
                            imageVector = when {
                                !task.reminderEnabled -> Icons.Filled.NotificationsOff
                                task.repeatDaily -> Icons.Filled.Repeat
                                isOverdue -> Icons.Filled.Schedule
                                else -> Icons.Filled.NotificationsActive
                            },
                            contentDescription = if (task.repeatDaily) "દરરોજ" else null,
                            tint = badgeTint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = buildString {
                                if (task.repeatDaily) {
                                    append("દરરોજ • ")
                                } else if (isToday) {
                                    append("આજે • ")
                                } else {
                                    append("${FinanceDateUtils.formatDisplayDate(task.dueDateKey)} • ")
                                }
                                append(FinanceDateUtils.formatDisplayTime12h(task.dueTimeText))
                                if (isOverdue) append(" (સમય વીતી ગયો)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("task_edit_btn_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("task_delete_btn_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
