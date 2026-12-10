package io.github.mossener.dailyhexagram.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DayEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class DailyHexagramDatabase : RoomDatabase() {
    abstract fun dayEntryDao(): DayEntryDao

    companion object {
        private const val DATABASE_NAME = "daily_hexagram.db"

        @Volatile
        private var instance: DailyHexagramDatabase? = null

        fun getInstance(context: Context): DailyHexagramDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DailyHexagramDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
        }
    }
}
