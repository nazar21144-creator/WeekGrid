package com.example.weekgrid.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SubCellEntity::class, TaskItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WeekDatabase : RoomDatabase() {
    abstract fun weekDao(): WeekDao

    companion object {
        @Volatile
        private var INSTANCE: WeekDatabase? = null

        fun getInstance(context: Context): WeekDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WeekDatabase::class.java,
                    "weekgrid.db"
                ).build().also { INSTANCE = it }
            }
    }
}
