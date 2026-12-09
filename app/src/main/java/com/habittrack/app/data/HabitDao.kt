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

    @Query("SELECT * FROM habit_logs")
    abstract suspend fun allLogsOnce(): List<HabitLog>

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

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay IN (:days) AND status = 'AUTO_DONE'")
    abstract suspend fun deleteAutoDoneDays(habitId: Long, days: List<Long>)

    @Query("UPDATE habit_logs SET status = 'MANUAL_DONE' WHERE habitId = :habitId AND epochDay < :beforeDay AND status = 'AUTO_DONE' AND count > 0")
    abstract suspend fun archiveAutoDoneBefore(habitId: Long, beforeDay: Long)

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
        upsertLog(HabitLog(habitId, today, (log?.count ?: 0) + 1, habit.targetCount, LogStatus.MANUAL_DONE))
        recompute(habitId, today)
        return findById(habitId)?.isCompleted == true
    }

    /**
     * Sets the check-in count for any [day] (past or today); 0 marks [LogStatus.MANUAL_UNDONE]
     * so the Auto-Done engine never overwrites the user's explicit choice.
     * Keeps the target recorded for that day if one exists. Returns the previous log (for undo).
     */
    @Transaction
    open suspend fun setDayCount(habitId: Long, day: Long, count: Int, today: Long): HabitLog? {
        val habit = findById(habitId) ?: return null
        val previous = findLog(habitId, day)
        val target = previous?.target ?: habit.targetCount
        if (count <= 0) {
            upsertLog(HabitLog(habitId, day, 0, target, LogStatus.MANUAL_UNDONE))
        } else {
            upsertLog(HabitLog(habitId, day, count, target, LogStatus.MANUAL_DONE))
        }
        recompute(habitId, today)
        return previous
    }

    /** Clears this period's check-ins as MANUAL_UNDONE. Returns the removed logs (for undo). */
    @Transaction
    open suspend fun resetPeriod(habitId: Long, today: Long): List<HabitLog> {
        val habit = findById(habitId) ?: return emptyList()
        val from = habit.frequency.periodStart(today)
        val removed = logsInRange(habitId, from, today)
        val undone = removed.map { it.copy(count = 0, status = LogStatus.MANUAL_UNDONE) }
        if (undone.isNotEmpty()) upsertLogs(undone)
        recompute(habitId, today)
        return removed
    }

    /**
     * Reconciles a single habit's `AUTO_DONE` logs against its exact [Habit.startedAtMillis] at
     * [nowMillis]: deletes stale `AUTO_DONE` rows (when moved forward) and inserts missing elapsed
     * `AUTO_DONE` cycles (when moved backward or after 24h completes), never overwriting manual
     * logs (`MANUAL_DONE` or `MANUAL_UNDONE`).
     */
    @Transaction
    open suspend fun reconcileHabitCycles(habitId: Long, nowMillis: Long, today: Long): Int {
        val habit = findById(habitId) ?: return 0
        val existingLogs = allLogsFor(habitId)
        val rec = reconcileAutoDoneLogs(habit, existingLogs, nowMillis)
        if (rec.staleAutoDoneDays.isNotEmpty()) {
            rec.staleAutoDoneDays.chunked(500).forEach { chunk ->
                deleteAutoDoneDays(habitId, chunk)
            }
        }
        if (rec.missingAutoDoneLogs.isNotEmpty()) {
            upsertLogs(rec.missingAutoDoneLogs)
        }
        recompute(habitId, today)
        return rec.missingAutoDoneLogs.size
    }

    /** Inserts a new habit and immediately reconciles elapsed 24h cycles atomically. */
    @Transaction
    open suspend fun addHabitAndReconcile(habit: Habit, nowMillis: Long, today: Long): Long {
        val newId = insert(habit.copy(id = 0, currentCount = 0, isCompleted = false, sortOrder = maxSortOrder() + 1))
        reconcileHabitCycles(newId, nowMillis, today)
        return newId
    }

    /** Updates a habit and immediately reconciles stale/missing AUTO_DONE cycles atomically. */
    @Transaction
    open suspend fun updateHabitAndReconcile(habit: Habit, nowMillis: Long, today: Long) {
        // If the user explicitly edits startedAtMillis earlier than a prior reset boundary, lift the boundary.
        val normalized = if (habit.resetAtMillis > 0L && habit.startedAtMillis < habit.resetAtMillis) {
            habit.copy(resetAtMillis = 0L)
        } else {
            habit
        }
        update(normalized)
        reconcileHabitCycles(normalized.id, nowMillis, today)
    }

    /**
     * Resets a habit's timer cleanly to [nowMillis] (`0s` elapsed, `Current streak = 0`) while
     * preserving all earlier completed historical days (`< today`) so `Best streak` stays accurate.
     */
    @Transaction
    open suspend fun resetHabitTimer(habitId: Long, nowMillis: Long, today: Long) {
        val habit = findById(habitId) ?: return
        // Preserve past completed AUTO_DONE cycles as historical records for Best Streak.
        archiveAutoDoneBefore(habitId, today)
        // Clear any check-in on today so the fresh run starts cleanly at 0s.
        deleteLogs(habitId, today, today)
        update(habit.copy(startedAtMillis = nowMillis, resetAtMillis = nowMillis))
        reconcileHabitCycles(habitId, nowMillis, today)
    }

    /**
     * Reconciles all completed 24-hour cycles across all habits in Room, never overwriting
     * existing manual logs (such as [LogStatus.MANUAL_UNDONE] or [LogStatus.MANUAL_DONE]).
     */
    @Transaction
    open suspend fun autoCompleteElapsedCycles(nowMillis: Long, today: Long): Int {
        var insertedCount = 0
        allHabitsOnce().forEach { habit ->
            insertedCount += reconcileHabitCycles(habit.id, nowMillis, today)
        }
        return insertedCount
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
    open suspend fun revertMetadata(snapshot: Habit, today: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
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
                startedAtMillis = snapshot.startedAtMillis,
                resetAtMillis = snapshot.resetAtMillis,
            )
        )
        reconcileHabitCycles(snapshot.id, nowMillis, today)
        return true
    }
}
