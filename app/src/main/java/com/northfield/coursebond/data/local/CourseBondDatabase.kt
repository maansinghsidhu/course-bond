package com.northfield.coursebond.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectWallEntity::class,
        CustomPresetEntity::class,
        AiInspectionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class CourseBondDatabase : RoomDatabase() {
    abstract fun masonryDao(): MasonryDao

    companion object {
        @Volatile
        private var instance: CourseBondDatabase? = null

        fun getInstance(context: Context): CourseBondDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CourseBondDatabase::class.java,
                    "coursebond.db",
                ).build().also { instance = it }
            }
        }
    }
}
