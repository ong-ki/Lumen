package com.habittrack.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HabitRepository(private val dao: HabitDao) {
    val habits: Flow<List<Habit>> = dao.getAllHabits()

    fun observeDoneDayCounts(): Flow<Map<Long, Int>> =
        dao.observeDoneDayCounts().map { list -> list.associate { it.habitId to it.days } }

    fun observeAllLogs(): Flow<List<HabitLog>> = dao.observeAllLogs()

    fun observeHabit(id: Long): Flow<Habit?> = dao.getHabitById(id)

    fun observeLogsFor(habitId: Long): Flow<List<HabitLog>> = dao.observeLogsFor(habitId)

    /** New habits go to the end of the custom order and immediately reconcile elapsed cycles. */
    suspend fun addHabit(
        habit: Habit,
        nowMillis: Long = System.currentTimeMillis(),
        today: Long = java.time.LocalDate.now().toEpochDay(),
    ): Long = dao.addHabitAndReconcile(habit, nowMillis, today)

    /** Saves edited metadata and reconciles stale/missing AUTO_DONE cycles against startedAtMillis. */
    suspend fun updateHabit(habit: Habit, today: Long, nowMillis: Long = System.currentTimeMillis()) {
        dao.updateHabitAndReconcile(habit, nowMillis, today)
    }

    suspend fun resetTimer(habitId: Long, nowMillis: Long, today: Long) {
        dao.resetHabitTimer(habitId, nowMillis, today)
    }

    suspend fun syncAll(today: Long) = dao.recomputeAll(today)

    suspend fun autoCompleteElapsedCycles(nowMillis: Long, today: Long): Int =
        dao.autoCompleteElapsedCycles(nowMillis, today)

    /** Returns today's log as it was before (for undo) and whether the period is now complete. */
    suspend fun increment(habitId: Long, today: Long): Pair<HabitLog?, Boolean> {
        val before = dao.findLog(habitId, today)
        return before to dao.increment(habitId, today)
    }

    suspend fun setDayCount(habitId: Long, day: Long, count: Int, today: Long): HabitLog? =
        dao.setDayCount(habitId, day, count, today)

    suspend fun findHabit(id: Long): Habit? = dao.findById(id)

    suspend fun allHabitsOnce(): List<Habit> = dao.allHabitsOnce()

    suspend fun allLogsOnce(): List<HabitLog> = dao.allLogsOnce()

    suspend fun allLogsFor(habitId: Long): List<HabitLog> = dao.allLogsFor(habitId)

    suspend fun isCompleted(habitId: Long): Boolean = dao.findById(habitId)?.isCompleted == true

    suspend fun resetPeriod(habitId: Long, today: Long): List<HabitLog> = dao.resetPeriod(habitId, today)

    suspend fun deleteHabit(habitId: Long): List<HabitLog> = dao.deleteWithLogs(habitId)

    suspend fun restoreDeleted(habit: Habit, logs: List<HabitLog>, today: Long) =
        dao.restoreDeleted(habit, logs, today)

    suspend fun restoreLogs(habitId: Long, from: Long, to: Long, logs: List<HabitLog>, today: Long) =
        dao.restoreLogs(habitId, from, to, logs, today)

    suspend fun revertMetadata(snapshot: Habit, today: Long, nowMillis: Long = System.currentTimeMillis()): Boolean =
        dao.revertMetadata(snapshot, today, nowMillis)

    suspend fun reorder(orderedIds: List<Long>) = dao.updateSortOrders(orderedIds)
}
