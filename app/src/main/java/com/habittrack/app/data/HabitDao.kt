package com.habittrack.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HabitDao {

    // ---- Habits -------------------------------------------------------------

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    abstract fun getAllHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE id = :id")
    abstract fun getHabitById(id: Long): Flow<Habit?>

    @Query("SELECT * FROM habits")
    abstract suspend fun allHabitsOnce(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    abstract suspend fun findById(id: Long): Habit?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM habits")
    abstract suspend fun maxSortOrder(): Int

    // Not REPLACE: with the CASCADE foreign key, REPLACE would wipe the habit's logs.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insert(habit: Habit): Long

    @Update
    abstract suspend fun update(habit: Habit)

    @Query("DELETE FROM habits WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("UPDATE habits SET sortOrder = :sortOrder WHERE id = :id")
    abstract suspend fun updateSortOrder(id: Long, sortOrder: Int)

    /** Persists a full custom order atomically: ids[0] gets sortOrder 0, and so on. */
    @Transaction
    open suspend fun updateSortOrders(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> updateSortOrder(id, index) }
    }

    // ---- Daily logs ---------------------------------------------------------

    /**
     * Days counted toward a habit's day goal: for daily habits, days whose count reached that
     * day's target; for weekly habits, any day with a check-in (same rule as the 5-day strip).
     */
    @Query(
        """
        SELECT l.habitId AS habitId, COUNT(*) AS days
        FROM habit_logs AS l INNER JOIN habits AS h ON h.id = l.habitId
        WHERE l.count > 0 AND (h.frequency = 'WEEKLY' OR l.count >= l.target)
        GROUP BY l.habitId
        """
    )
    abstract fun observeDoneDayCounts(): Flow<List<HabitDayCount>>

    @Query("SELECT * FROM habit_logs ORDER BY epochDay")
    abstract fun observeAllLogs(): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY epochDay")
    abstract fun observeLogsFor(habitId: Long): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId")
    abstract suspend fun allLogsFor(habitId: Long): List<HabitLog>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay BETWEEN :from AND :to")
    abstract suspend fun logsInRange(habitId: Long, from: Long, to: Long): List<HabitLog>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :day")
    abstract suspend fun findLog(habitId: Long, day: Long): HabitLog?

    @Query("SELECT COALESCE(SUM(count), 0) FROM habit_logs WHERE habitId = :habitId AND epochDay BETWEEN :from AND :to")
    abstract suspend fun sumCounts(habitId: Long, from: Long, to: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertLog(log: HabitLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertLogs(logs: List<HabitLog>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay BETWEEN :from AND :to")
    abstract suspend fun deleteLogs(habitId: Long, from: Long, to: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    abstract suspend fun deleteAllLogs(habitId: Long)

    @Query("UPDATE habit_logs SET target = :target WHERE habitId = :habitId AND epochDay = :day")
    abstract suspend fun updateLogTarget(habitId: Long, day: Long, target: Int)

    // ---- Derived state ------------------------------------------------------

    /**
     * Logs are the source of truth. Re-derives the habit's currentCount/isCompleted from the
     * logs in its current period (today, or this week) and syncs today's log target.
     */
    @Transaction
    open suspend fun recompute(habitId: Long, today: Long) {
        val habit = findById(habitId) ?: return
        updateLogTarget(habitId, today, habit.targetCount)
        val sum = sumCounts(habitId, habit.frequency.periodStart(today), today)
        val count = sum.coerceAtMost(habit.targetCount)
        val done = sum >= habit.targetCount
        if (habit.currentCount != count || habit.isCompleted != done) {
            update(habit.copy(currentCount = count, isCompleted = done))
        }
    }

    /** Run on launch and whenever the date changes, so daily/weekly counts roll over. */
    @Transaction
    open suspend fun recomputeAll(today: Long) {
        allHabitsOnce().forEach { recompute(it.id, today) }
    }

    /** Adds one check-in for today. Returns true if this check-in completed the period. */
    @Transaction
    open suspend fun increment(habitId: Long, today: Long): Boolean {
        recompute(habitId, today)
        val habit = findById(habitId) ?: return false
        if (habit.isCompleted) return false
        val log = findLog(habitId, today)
        upsertLog(HabitLog(habitId, today, (log?.count ?: 0) + 1, habit.targetCount))
        recompute(habitId, today)
        return findById(habitId)?.isCompleted == true
    }

    /**
     * Sets the check-in count for any [day] (past or today); 0 removes the record.
     * Keeps the target recorded for that day if one exists. Returns the previous log (for undo).
     */
    @Transaction
    open suspend fun setDayCount(habitId: Long, day: Long, count: Int, today: Long): HabitLog? {
        val habit = findById(habitId) ?: return null
        val previous = findLog(habitId, day)
        if (count <= 0) {
            deleteLogs(habitId, day, day)
        } else {
            upsertLog(HabitLog(habitId, day, count, previous?.target ?: habit.targetCount))
        }
        recompute(habitId, today)
        return previous
    }

    /** Clears this period's check-ins. Returns the removed logs (for undo). */
    @Transaction
    open suspend fun resetPeriod(habitId: Long, today: Long): List<HabitLog> {
        val habit = findById(habitId) ?: return emptyList()
        val from = habit.frequency.periodStart(today)
        val removed = logsInRange(habitId, from, today)
        deleteLogs(habitId, from, today)
        recompute(habitId, today)
        return removed
    }

    /** Deletes the habit and its history. Returns the history (for undo). */
    @Transaction
    open suspend fun deleteWithLogs(habitId: Long): List<HabitLog> {
        val logs = allLogsFor(habitId)
        deleteAllLogs(habitId)
        deleteById(habitId)
        return logs
    }

    @Transaction
    open suspend fun restoreDeleted(habit: Habit, logs: List<HabitLog>, today: Long) {
        if (findById(habit.id) != null) return
        insert(habit)
        upsertLogs(logs)
        recompute(habit.id, today)
    }

    /** Replaces the habit's logs in [from]..[to] with [logs], then re-derives progress. */
    @Transaction
    open suspend fun restoreLogs(habitId: Long, from: Long, to: Long, logs: List<HabitLog>, today: Long) {
        if (findById(habitId) == null) return
        deleteLogs(habitId, from, to)
        upsertLogs(logs)
        recompute(habitId, today)
    }

    /**
     * Reverts only the user-editable metadata to [snapshot]'s values, keeping the row's
     * live progress and sortOrder; progress is then re-derived against the restored target.
     */
    @Transaction
    open suspend fun revertMetadata(snapshot: Habit, today: Long): Boolean {
        val current = findById(snapshot.id) ?: return false
        update(
            current.copy(
                title = snapshot.title,
                description = snapshot.description,
                iconName = snapshot.iconName,
                colorHex = snapshot.colorHex,
                frequency = snapshot.frequency,
                targetCount = snapshot.targetCount,
                goalDays = snapshot.goalDays,
                timeOfDay = snapshot.timeOfDay,
                reminderEnabled = snapshot.reminderEnabled,
                reminderHour = snapshot.reminderHour,
                reminderMinute = snapshot.reminderMinute,
            )
        )
        recompute(snapshot.id, today)
        return true
    }
}
