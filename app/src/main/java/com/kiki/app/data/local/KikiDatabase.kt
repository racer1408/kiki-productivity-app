package com.kiki.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.kiki.app.data.model.AiMessageEntity
import com.kiki.app.data.model.CategoryEntity
import com.kiki.app.data.model.FocusSessionEntity
import com.kiki.app.data.model.RecurrenceType
import com.kiki.app.data.model.ScheduleSlotEntity
import com.kiki.app.data.model.SubtaskEntity
import com.kiki.app.data.model.TaskEntity
import com.kiki.app.data.model.TaskPriority
import com.kiki.app.data.model.TimerMode

class KikiTypeConverters {
    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority =
        runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)

    @TypeConverter
    fun fromRecurrenceType(value: RecurrenceType): String = value.name

    @TypeConverter
    fun toRecurrenceType(value: String): RecurrenceType =
        runCatching { RecurrenceType.valueOf(value) }.getOrDefault(RecurrenceType.NONE)

    @TypeConverter
    fun fromTimerMode(value: TimerMode): String = value.name

    @TypeConverter
    fun toTimerMode(value: String): TimerMode =
        runCatching { TimerMode.valueOf(value) }.getOrDefault(TimerMode.POMODORO)
}

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        CategoryEntity::class,
        FocusSessionEntity::class,
        ScheduleSlotEntity::class,
        AiMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(KikiTypeConverters::class)
abstract class KikiDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun categoryDao(): CategoryDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun aiMessageDao(): AiMessageDao

    companion object {
        @Volatile
        private var INSTANCE: KikiDatabase? = null

        fun getInstance(context: Context): KikiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KikiDatabase::class.java,
                    "kiki_productivity.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
