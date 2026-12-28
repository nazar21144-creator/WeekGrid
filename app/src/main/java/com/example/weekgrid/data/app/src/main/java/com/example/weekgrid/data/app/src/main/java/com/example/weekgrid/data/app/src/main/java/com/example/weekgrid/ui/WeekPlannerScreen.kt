package com.example.weekgrid.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.weekgrid.data.SubCellWithTasks
import com.example.weekgrid.data.TaskItemEntity
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

private val DAY_LABELS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WeekPlannerScreen(
    weekStart: LocalDate,
    subCellsByDay: Map<Int, List<SubCellWithTasks>>,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onAddSubCell: (dayIndex: Int, title: String) -> Unit,
    onAddTask: (subCellId: Long, text: String) -> Unit,
    onToggleStrike: (TaskItemEntity) -> Unit,
    onDeleteSelected: (Set<Long>) -> Unit
) {
    val initialDay = remember(weekStart) {
        val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (currentMonday == weekStart) (LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6) else 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialDay,
        pageCount = { DAY_LABELS.size }
    )
    val scope = rememberCoroutineScope()

    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val newSubCellTitleByDay = remember { mutableStateMapOf<Int, String>() }
    val draftBySubCell = remember { mutableStateMapOf<Long, String>() }

    LaunchedEffect(pagerState.currentPage) {
        selectedIds = emptySet()
    }

    val selectionMode = selectedIds.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = {
                selectedIds = emptySet()
                onPrevWeek()
            }) { Text("←", style = MaterialTheme.typography.titleLarge) }

            Text(
                text = "Тиждень",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (selectionMode) {
                Button(
                    onClick = {
                        onDeleteSelected(selectedIds)
                        selectedIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Видалити (${selectedIds.size})")
                }
            } else {
                IconButton(onClick = {
                    selectedIds = emptySet()
                    onNextWeek()
                }) { Text("→", style = MaterialTheme.typography.titleLarge) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DAY_LABELS.forEachIndexed { idx, label ->
                val isSelected = idx == pagerState.currentPage
                val totalTasks = subCellsByDay[idx].orEmpty().sumOf { it.tasks.size }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            selectedIds = emptySet()
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, fontWeight = FontWeight.Bold)
                        Text(
                            text = totalTasks.toString(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { dayIndex ->
            val daySubCells = subCellsByDay[dayIndex].orEmpty()
            val newSubCellTitle = newSubCellTitleByDay[dayIndex] ?: ""

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSubCellTitle,
                        onValueChange = { newSubCellTitleByDay[dayIndex] = it },
                        placeholder = { Text("Нова внутрішня комірка (${DAY_LABELS[dayIndex]})") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val title = newSubCellTitle.trim().ifEmpty { "Блок" }
                            onAddSubCell(dayIndex, title)
                            newSubCellTitleByDay[dayIndex] = ""
                        }
                    ) {
                        Text("+ Комірка")
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(daySubCells, key = { it.subCell.id }) { block ->
                        val subId = block.subCell.id
                        val draft = draftBySubCell[subId] ?: ""

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = block.subCell.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                block.tasks.forEachIndexed { index, task ->
                                    val isCheckedForDelete = task.id in selectedIds
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = {
                                                    if (selectionMode) {
                                                        selectedIds = if (isCheckedForDelete) {
                                                            selectedIds - task.id
                                                        } else {
                                                            selectedIds + task.id
                                                        }
                                                    } else {
                                                        onToggleStrike(task)
                                                    }
                                                },
                                                onLongClick = {
                                                    selectedIds = selectedIds + task.id
                                                }
                                            ),
                                        color = if (isCheckedForDelete) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${index + 1}.",
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = task.text,
                                                modifier = Modifier.weight(1f),
                                                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                                                color = if (task.isDone) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            if (selectionMode) {
                                                Checkbox(
                                                    checked = isCheckedForDelete,
                                                    onCheckedChange = { checked ->
                                                        selectedIds = if (checked) {
                                                            selectedIds + task.id
                                                        } else {
                                                            selectedIds - task.id
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { draftBySubCell[subId] = it },
                                    placeholder = { Text("${block.tasks.size + 1}. Введи задачу...") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            val cleaned = draft.trim()
                                            if (cleaned.isNotEmpty()) {
                                                onAddTask(subId, cleaned)
                                                draftBySubCell[subId] = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
