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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.outlined.PushPin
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
import com.example.model.NoteEntry
import com.example.ui.theme.LocalFinanceColors
import com.example.util.FinanceDateUtils

private enum class NotesFilterOption(val label: String) {
    ALL("બધી નોંધ"),
    REMINDERS("રિમાઇન્ડર"),
    ACTIVE("બાકી"),
    COMPLETED("પૂર્ણ")
}

@Composable
fun NotesScreen(
    notes: List<NoteEntry>,
    onBack: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (NoteEntry) -> Unit,
    onToggleCompleted: (NoteEntry) -> Unit,
    onTogglePinned: (NoteEntry) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showHistory by remember { mutableStateOf(false) }
    BackHandler {
        if (showHistory) showHistory = false else onBack()
    }

    val financeColors = LocalFinanceColors.current
    var filterOption by remember { mutableStateOf(NotesFilterOption.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var deleteConfirmNote by remember { mutableStateOf<NoteEntry?>(null) }

    val filteredNotes = remember(notes, filterOption, searchQuery, showHistory) {
        val q = searchQuery.trim().lowercase()
        val base = if (showHistory) {
            notes.sortedByDescending { it.updatedMillis }
        } else {
            notes.filter { !it.completed }
        }
        base.filter { note ->
            val matchesFilter = when (filterOption) {
                NotesFilterOption.ALL -> true
                NotesFilterOption.REMINDERS -> note.reminderEnabled
                NotesFilterOption.ACTIVE -> !note.completed
                NotesFilterOption.COMPLETED -> note.completed
            }
            val matchesSearch = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    val activeCount = remember(notes) { notes.count { !it.completed } }
    val reminderCount = remember(notes) {
        notes.count { !it.completed && it.reminderEnabled }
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
                            modifier = Modifier.testTag("notes_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "પાછા જાઓ"
                            )
                        }
                        Text(
                            text = if (showHistory) "હિસ્ટ્રી" else stringResource(R.string.notes_title),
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
                                filterOption = NotesFilterOption.ALL
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("notes_history_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (showHistory) Icons.Filled.StickyNote2 else Icons.Filled.History,
                                contentDescription = if (showHistory) "સક્રિય નોંધ" else "હિસ્ટ્રી",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (showHistory) "નોંધ" else "હિસ્ટ્રી",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onAddNote,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("notes_top_add_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("નવી", style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
                                text = "સાચવેલી નોંધ / રિમાઇન્ડરની હિસ્ટ્રી (${notes.size}) — Edit કે Delete કરી શકો છો.",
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "બાકી નોંધ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$activeCount",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = financeColors.debtAmberContainer.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "ચાલુ રિમાઇન્ડર",
                                style = MaterialTheme.typography.labelMedium,
                                color = financeColors.debtAmber
                            )
                            Text(
                                text = "$reminderCount",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = financeColors.debtAmber
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("નોંધ અથવા રિમાઇન્ડર શોધો…") },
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
                        .testTag("notes_search_input")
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
                        listOf(NotesFilterOption.ALL, NotesFilterOption.COMPLETED, NotesFilterOption.ACTIVE, NotesFilterOption.REMINDERS)
                    } else {
                        listOf(NotesFilterOption.ALL, NotesFilterOption.REMINDERS)
                    }
                    visibleOptions.forEach { option ->
                        FilterChip(
                            selected = filterOption == option,
                            onClick = { filterOption = option },
                            label = {
                                Text(
                                    if (showHistory && option == NotesFilterOption.ALL) "બધી હિસ્ટ્રી" else option.label
                                )
                            },
                            modifier = Modifier.testTag("notes_filter_${option.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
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
                                    imageVector = Icons.Filled.StickyNote2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = when {
                                    notes.isEmpty() -> "હજુ કોઈ નોંધ ઉમેરી નથી"
                                    showHistory -> "આ ફિલ્ટરમાં કોઈ હિસ્ટ્રી નથી"
                                    else -> "કોઈ બાકી નોંધ નથી"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (showHistory) {
                                    "તમારી સાચવેલી અને પૂર્ણ થયેલી બધી નોંધ અહીં દેખાશે."
                                } else {
                                    "પૂર્ણ થયેલી નોંધ અને રિમાઇન્ડર જોવા ઉપર 'હિસ્ટ્રી' બટન દબાવો."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    NoteItemCard(
                        note = note,
                        onEdit = { onEditNote(note) },
                        onToggleCompleted = { onToggleCompleted(note) },
                        onTogglePinned = { onTogglePinned(note) },
                        onDelete = { deleteConfirmNote = note }
                    )
                }
            }
        }
    }

    deleteConfirmNote?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmNote = null },
            title = { Text("નોંધ કાઢી નાખવી છે?") },
            text = { Text("\"${target.title}\" કાયમ માટે કાઢી નાખવામાં આવશે.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(target.id)
                        deleteConfirmNote = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmNote = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun NoteItemCard(
    note: NoteEntry,
    onEdit: () -> Unit,
    onToggleCompleted: () -> Unit,
    onTogglePinned: () -> Unit,
    onDelete: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val isPastReminder = note.reminderEnabled &&
        !note.completed &&
        note.reminderAtMillis > 0L &&
        note.reminderAtMillis < System.currentTimeMillis()

    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (note.completed) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (note.pinned) 2.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${note.id}")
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
                    modifier = Modifier.testTag("note_complete_btn_${note.id}")
                ) {
                    Icon(
                        imageVector = if (note.completed) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Filled.RadioButtonUnchecked
                        },
                        contentDescription = if (note.completed) "પૂર્ણ થયું" else "પૂર્ણ કરો",
                        tint = if (note.completed) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (note.completed) TextDecoration.LineThrough else null,
                        color = if (note.completed) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onTogglePinned,
                    modifier = Modifier.testTag("note_pin_btn_${note.id}")
                ) {
                    Icon(
                        imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "પિન",
                        tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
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
                if (note.reminderEnabled && note.reminderDateKey.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            note.completed -> MaterialTheme.colorScheme.surfaceVariant
                            isPastReminder -> financeColors.expenseContainer
                            else -> financeColors.debtAmberContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = when {
                                    note.completed -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isPastReminder -> financeColors.expense
                                    else -> financeColors.debtAmber
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${FinanceDateUtils.formatDisplayDate(note.reminderDateKey)} • ${FinanceDateUtils.formatDisplayTime12h(note.reminderTimeText)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    note.completed -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isPastReminder -> financeColors.expense
                                    else -> financeColors.debtAmber
                                }
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("note_edit_btn_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("note_delete_btn_${note.id}")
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
