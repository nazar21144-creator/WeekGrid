package com.example.weekgrid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import com.example.weekgrid.data.SubCellEntity
import com.example.weekgrid.data.TaskItemEntity
import com.example.weekgrid.data.WeekDatabase
import com.example.weekgrid.ui.WeekPlannerScreen
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = WeekDatabase.getInstance(this).weekDao()

        setContent {
            val scope = rememberCoroutineScope()
            var weekStart by remember {
                mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
            }

            LaunchedEffect(weekStart) {
                val epochDay = weekStart.toEpochDay()
                if (dao.countSubCells(epochDay) == 0) {
                    for (day in 0..6) {
                        dao.insertSubCell(
                            SubCellEntity(
                                weekStartEpochDay = epochDay,
                                dayIndex = day,
                                title = "Основне",
                                sortOrder = 0
                            )
                        )
                    }
                }
            }

            val weekItems by dao.observeWeek(weekStart.toEpochDay()).collectAsState(initial = emptyList())
            val byDay = remember(weekItems) { weekItems.groupBy { it.subCell.dayIndex } }

            MaterialTheme {
                Surface {
                    key(weekStart) {
                        WeekPlannerScreen(
                            weekStart = weekStart,
                            subCellsByDay = byDay,
                            onPrevWeek = { weekStart = weekStart.minusWeeks(1) },
                            onNextWeek = { weekStart = weekStart.plusWeeks(1) },
                            onAddSubCell = { dayIndex, title ->
                                scope.launch {
                                    val order = byDay[dayIndex]?.size ?: 0
                                    dao.insertSubCell(
                                        SubCellEntity(
                                            weekStartEpochDay = weekStart.toEpochDay(),
                                            dayIndex = dayIndex,
                                            title = title,
                                            sortOrder = order
                                        )
                                    )
                                }
                            },
                            onAddTask = { subCellId, text ->
                                scope.launch {
                                    val currentCount = dao.getTasksForSubCell(subCellId).size
                                    dao.insertTask(
                                        TaskItemEntity(
                                            subCellId = subCellId,
                                            text = text,
                                            sortOrder = currentCount
                                        )
                                    )
                                }
                            },
                            onToggleStrike = { task ->
                                scope.launch { dao.updateTask(task.copy(isDone = !task.isDone)) }
                            },
                            onDeleteSelected = { ids ->
                                scope.launch { dao.deleteTasksByIds(ids.toList()) }
                            }
                        )
                    }
                }
            }
        }
    }
}
