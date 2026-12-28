package com.example.weekgrid.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sub_cells",
    indices = [Index("weekStartEpochDay", "dayIndex")]
)
data class SubCellEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekStartEpochDay: Long,
    val dayIndex: Int,
    val title: String = "Блок",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "task_items",
    foreignKeys = [
        ForeignKey(
            entity = SubCellEntity::class,
            parentColumns = ["id"],
            childColumns = ["subCellId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subCellId")]
)
data class TaskItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subCellId: Long,
    val text: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

data class SubCellWithTasks(
    val subCell: SubCellEntity,
    val tasks: List<TaskItemEntity>
)
