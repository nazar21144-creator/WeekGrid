package com.example.weekgrid.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WeekDao {
    @Transaction
    @Query(
        """
        SELECT * FROM sub_cells
        WHERE weekStartEpochDay = :weekStartEpochDay
        ORDER BY dayIndex ASC, sortOrder ASC, id ASC
        """
    )
    fun observeWeek(weekStartEpochDay: Long): Flow<List<SubCellWithTasks>>

    @Query("SELECT COUNT(*) FROM sub_cells WHERE weekStartEpochDay = :weekStartEpochDay")
    suspend fun countSubCells(weekStartEpochDay: Long): Int

    @Insert
    suspend fun insertSubCell(subCell: SubCellEntity): Long

    @Insert
    suspend fun insertTask(task: TaskItemEntity): Long

    @Update
    suspend fun updateTask(task: TaskItemEntity)

    @Query("DELETE FROM task_items WHERE id IN (:ids)")
    suspend fun deleteTasksByIds(ids: List<Long>)

    @Query("SELECT * FROM task_items WHERE subCellId = :subCellId ORDER BY sortOrder ASC, id ASC")
    suspend fun getTasksForSubCell(subCellId: Long): List<TaskItemEntity>
}
