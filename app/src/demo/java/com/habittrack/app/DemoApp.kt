package com.habittrack.app

import com.habittrack.app.data.Habit
import com.habittrack.app.data.HabitDatabase
import com.habittrack.app.data.HabitLog
import com.habittrack.app.data.TimeOfDay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** Demo build: seeds a month of believable sample habits once, for README screenshots. */
class DemoApp : HabitTrackApp() {
    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("demo", MODE_PRIVATE)
        if (prefs.getBoolean("seeded", false)) return
        settings.setOnboardingDone(true)
        prefs.edit().putBoolean("seeded", true).apply()
        CoroutineScope(Dispatchers.IO).launch { seed() }
    }

    private suspend fun seed() {
        val today = LocalDate.now()
        val start = today.minusDays(30)
        val startMillis = start.atTime(7, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // title, icon, colour, target, slot, goal, done-ratio over history, today's count
        data class Spec(val title: String, val icon: String, val color: String, val target: Int,
                        val slot: TimeOfDay, val goal: Int?, val rate: Int, val todayCount: Int)
        val specs = listOf(
            Spec("Drink Water", "LocalDrink", "#00ACC1", 8, TimeOfDay.ALL_DAY, null, 85, 5),
            Spec("Morning Walk", "DirectionsRun", "#43A047", 1, TimeOfDay.MORNING, 30, 80, 1),
            Spec("Read 10 Pages", "MenuBook", "#FB8C00", 1, TimeOfDay.EVENING, null, 70, 0),
            Spec("Meditate", "SelfImprovement", "#8E24AA", 1, TimeOfDay.MORNING, 60, 65, 1),
            Spec("Sleep by 11pm", "Bedtime", "#3F51B5", 1, TimeOfDay.EVENING, null, 55, 0),
        )
        val dao = HabitDatabase.getInstance(this).habitDao()
        specs.forEachIndexed { i, s ->
            val id = repository.addHabit(
                Habit(title = s.title, iconName = s.icon, colorHex = s.color, targetCount = s.target,
                    timeOfDay = s.slot, goalDays = s.goal, createdAt = startMillis, startedAtMillis = startMillis)
            )
            val logs = (0L..30L).mapNotNull { back ->
                val day = today.minusDays(back)
                val count = when {
                    back == 0L -> s.todayCount
                    // Deterministic pseudo-random pattern so each habit has its own rhythm.
                    ((day.toEpochDay() * 37 + i * 101) % 100) < s.rate -> s.target
                    s.target > 1 -> s.target / 2
                    else -> 0
                }
                if (count > 0) HabitLog(id, day.toEpochDay(), count, s.target) else null
            }
            dao.upsertLogs(logs)
        }
        repository.syncAll(today.toEpochDay())
    }
}
