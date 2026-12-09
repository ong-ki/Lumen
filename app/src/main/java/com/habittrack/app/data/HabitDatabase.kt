package com.habittrack.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Habit::class, HabitLog::class], version = 9, exportSchema = true)
@TypeConverters(Converters::class)
abstract class HabitDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    companion object {
        /** Adds sortOrder, seeded from the old display order (newest first). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE habits SET sortOrder = (
                        SELECT COUNT(*) FROM habits AS h2
                        WHERE h2.createdAt > habits.createdAt
                           OR (h2.createdAt = habits.createdAt AND h2.id > habits.id)
                    )
                    """.trimIndent()
                )
            }
        }

        /** Adds per-day logs, seeding today's log from each habit's existing progress. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_LOGS_SQL)
                db.execSQL(CREATE_LOGS_INDEX_SQL)
                val today = java.time.LocalDate.now().toEpochDay()
                db.execSQL(
                    "INSERT INTO habit_logs (habitId, epochDay, count, target) " +
                        "SELECT id, $today, currentCount, targetCount FROM habits WHERE currentCount > 0"
                )
            }
        }

        /** Adds the optional day goal; existing habits become "ongoing" (NULL). */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN goalDays INTEGER DEFAULT NULL")
            }
        }

        /** Adds the time-of-day slot; existing habits become ALL_DAY. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN timeOfDay TEXT NOT NULL DEFAULT 'ALL_DAY'")
            }
        }

        /** Adds per-habit reminders; existing habits start with reminders off. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderHour INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE habits ADD COLUMN reminderMinute INTEGER DEFAULT NULL")
            }
        }

        /** Adds the rolling-day anchor; existing habits start from their creation time. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN startedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE habits SET startedAtMillis = createdAt")
            }
        }

        /** Adds explicit log status (AUTO_DONE / MANUAL_DONE / MANUAL_UNDONE) to preserve user overrides. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN status TEXT NOT NULL DEFAULT 'MANUAL_DONE'")
            }
        }

        /** Adds explicit resetAtMillis boundary so Reset Timer clears current streak while preserving Best Streak. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN resetAtMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: HabitDatabase? = null

        fun getInstance(context: Context): HabitDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HabitDatabase::class.java,
                    "habit_track.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9).build().also { INSTANCE = it }
            }
    }
}

private const val CREATE_LOGS_SQL =
    "CREATE TABLE IF NOT EXISTS `habit_logs` (`habitId` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, `count` INTEGER NOT NULL, `target` INTEGER NOT NULL, PRIMARY KEY(`habitId`, `epochDay`), FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
private const val CREATE_LOGS_INDEX_SQL =
    "CREATE INDEX IF NOT EXISTS `index_habit_logs_epochDay` ON `habit_logs` (`epochDay`)"
