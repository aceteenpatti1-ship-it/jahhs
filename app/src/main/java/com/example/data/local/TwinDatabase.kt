package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class TwinTypeConverters {
    @TypeConverter
    fun fromCloneMode(mode: CloneMode): String = mode.name

    @TypeConverter
    fun toCloneMode(value: String): CloneMode =
        runCatching { CloneMode.valueOf(value) }.getOrDefault(CloneMode.WEB_SANDBOX)
}

@Database(entities = [ClonedAppEntity::class], version = 1, exportSchema = false)
@TypeConverters(TwinTypeConverters::class)
abstract class TwinDatabase : RoomDatabase() {
    abstract fun clonedAppDao(): ClonedAppDao

    companion object {
        @Volatile
        private var INSTANCE: TwinDatabase? = null

        fun getInstance(context: Context): TwinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TwinDatabase::class.java,
                    "twinspace.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
