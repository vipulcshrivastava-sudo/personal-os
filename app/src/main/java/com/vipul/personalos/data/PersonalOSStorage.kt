package com.vipul.personalos.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.roundToInt

class PersonalOSStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "personal_os_prefs"
        private const val KEY_DEMO_MODE = "demo_mode"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_DAILY_LOGS = "daily_logs"
        private const val KEY_WEIGHTS = "weight_entries"
        private const val KEY_EXERCISES = "exercise_templates"
        private const val KEY_EXERCISE_LOGS = "exercise_logs"
        private const val KEY_PREP_TASKS = "prep_tasks"
        private const val KEY_SETTINGS = "notification_settings"
        private const val KEY_STEP_BASELINE_DATE = "step_baseline_date"
        private const val KEY_STEP_BASELINE_SENSOR = "step_baseline_sensor"
        private const val KEY_STEP_SENSOR_OFFSET = "step_sensor_offset"
    }

    init {
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            prefs.edit().putBoolean(KEY_INITIALIZED, true).apply()
            resetToCleanData()
        }
    }

    fun isDemoMode(): Boolean = prefs.getBoolean(KEY_DEMO_MODE, false)

    fun isDermaRollerDay(dayOfWeek: Int): Boolean {
        return dayOfWeek == Calendar.SUNDAY || dayOfWeek == Calendar.THURSDAY
    }

    fun loadState(nowMillis: Long = System.currentTimeMillis()): PersonalOSState {
        val activeDateKey = RolloverClock.getActiveDateKey(nowMillis)
        val activeDayOfWeek = RolloverClock.getActiveDayOfWeek(nowMillis)
        val activeSlot = RolloverClock.getActiveAffirmationSlot(nowMillis)

        val logsMap = loadDailyLogsMap().toMutableMap()
        val todayLog = logsMap[activeDateKey] ?: DailyLog(dateKey = activeDateKey)
        logsMap[activeDateKey] = todayLog

        val keys14 = RolloverClock.getPreviousDateKeys(14, nowMillis)
        val history = keys14.map { k -> logsMap[k] ?: DailyLog(dateKey = k) }

        val templates = loadExerciseTemplates()
        val exerciseLogs = loadExerciseLogs()
        val weights = loadWeights()
        val prepTasks = loadPrepTasks()
        val settings = loadSettings()

        val winScore = calculateWinScore(todayLog, activeDayOfWeek, prepTasks.size)
        val streak = calculateStreak(logsMap, prepTasks.size, nowMillis)
        val cleanFocusStreak = calculateCleanFocusStreak(logsMap, nowMillis)
        val dermaWeekCount = countDermaThisWeek(logsMap, activeDateKey)

        return PersonalOSState(
            activeDateKey = activeDateKey,
            activeDayOfWeek = activeDayOfWeek,
            activeSlot = activeSlot,
            isDemoMode = isDemoMode(),
            todayLog = todayLog,
            dailyHistory = history,
            weightEntries = weights,
            exerciseTemplates = templates,
            exerciseLogs = exerciseLogs,
            prepTasks = prepTasks,
            settings = settings,
            currentWinScore = winScore,
            currentStreak = streak,
            cleanFocusStreak = cleanFocusStreak,
            dermaRollerThisWeekCount = dermaWeekCount
        )
    }

    fun calculateWinScore(
        log: DailyLog,
        dayOfWeek: Int = Calendar.MONDAY,
        prepTaskCount: Int = 2
    ): Int {
        var score = 0
        // Affirmation read (8 pts Morning + 7 pts Night = 15 pts)
        if (log.morningAffirmationRead) score += 8
        if (log.nightAffirmationRead) score += 7

        // Steps / Gym (25 pts)
        val stepsPts = ((log.steps.coerceAtMost(10_000)) / 10_000f * 15f).roundToInt()
        score += stepsPts
        val gymPts = if (RolloverClock.isMonToFri(dayOfWeek)) {
            if (log.gymChoice == GymChoice.TRAINED) 10 else 0
        } else {
            if (log.steps >= 10_000) 10 else 0
        }
        score += gymPts

        // Diet adherence (20 pts)
        val cap = getCalorieCap(log)
        if (log.caloriesKcal in 1100..cap) {
            score += 20
        } else if (log.caloriesKcal > 0) {
            score += 10
        }

        // Prep & Focus (20 pts: up to 10 for prep tasks, 5 for >=15m focus, 5 for No-Shorts check-in)
        val prepPts = if (prepTaskCount > 0) {
            ((log.completedPrepTaskIds.size.coerceAtMost(prepTaskCount)).toFloat() / prepTaskCount * 10f).roundToInt()
        } else 10
        score += prepPts
        if (log.focusedPrepMinutes >= 15) score += 5
        if (log.noShortsCleanFocus) score += 5

        // Non-negotiables (20 pts total; Derma Roller included ONLY on Sunday & Thursday)
        val includeDerma = isDermaRollerDay(dayOfWeek)
        val totalNonNeg = if (includeDerma) 6 else 5
        var doneNonNeg = 0
        if (log.minoxidilAm) doneNonNeg++
        if (log.minoxidilPm) doneNonNeg++
        if (log.creatine) doneNonNeg++
        if (log.waterGoal) doneNonNeg++
        if (log.nightWindDown) doneNonNeg++
        if (includeDerma && log.dermaRoller) doneNonNeg++
        score += ((doneNonNeg.toFloat() / totalNonNeg) * 20f).roundToInt()

        return score.coerceIn(0, 100)
    }

    fun getCalorieCap(log: DailyLog): Int {
        var cap = if (log.sundayCheatMode) 2300 else 1700
        if (log.bonus14kSteps && !log.sundayCheatMode) cap += 220
        return cap
    }

    private fun calculateStreak(logsMap: Map<String, DailyLog>, prepTaskCount: Int, nowMillis: Long): Int {
        var streak = 0
        val cal = RolloverClock.getActiveCalendar(nowMillis)
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        for (i in 0 until 60) {
            val k = fmt.format(cal.time)
            val log = logsMap[k]
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            val win = if (log != null) calculateWinScore(log, dayOfWeek, prepTaskCount) else 0
            if (win >= 60) {
                streak++
            } else if (i > 0) {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun calculateCleanFocusStreak(logsMap: Map<String, DailyLog>, nowMillis: Long): Int {
        var streak = 0
        val cal = RolloverClock.getActiveCalendar(nowMillis)
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        for (i in 0 until 60) {
            val k = fmt.format(cal.time)
            val log = logsMap[k]
            if (log?.noShortsCleanFocus == true) {
                streak++
            } else if (i > 0) {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun countDermaThisWeek(logsMap: Map<String, DailyLog>, activeDateKey: String): Int {
        val currentWeek = RolloverClock.getWeekKey(activeDateKey)
        return logsMap.values.count { RolloverClock.getWeekKey(it.dateKey) == currentWeek && it.dermaRoller }
    }

    fun updateTodayLog(nowMillis: Long = System.currentTimeMillis(), transform: (DailyLog) -> DailyLog) {
        val activeKey = RolloverClock.getActiveDateKey(nowMillis)
        val map = loadDailyLogsMap().toMutableMap()
        val current = map[activeKey] ?: DailyLog(dateKey = activeKey)
        map[activeKey] = transform(current)
        saveDailyLogsMap(map)
    }

    fun logMealEntry(entry: MealLogEntry, nowMillis: Long = System.currentTimeMillis()) {
        updateTodayLog(nowMillis) { log ->
            val nextIds = if (entry.presetId != null) log.loggedMealIds + entry.presetId else log.loggedMealIds
            log.copy(
                caloriesKcal = log.caloriesKcal + entry.kcal,
                proteinGrams = log.proteinGrams + entry.protein,
                loggedMealIds = nextIds,
                mealHistory = log.mealHistory + entry
            )
        }
    }

    fun undoLastMeal(nowMillis: Long = System.currentTimeMillis()): Boolean {
        var undone = false
        updateTodayLog(nowMillis) { log ->
            val last = log.mealHistory.lastOrNull() ?: return@updateTodayLog log
            undone = true
            val nextIds = if (last.presetId != null) {
                val idx = log.loggedMealIds.lastIndexOf(last.presetId)
                if (idx >= 0) log.loggedMealIds.toMutableList().apply { removeAt(idx) } else log.loggedMealIds
            } else log.loggedMealIds
            log.copy(
                caloriesKcal = (log.caloriesKcal - last.kcal).coerceAtLeast(0),
                proteinGrams = (log.proteinGrams - last.protein).coerceAtLeast(0),
                loggedMealIds = nextIds,
                mealHistory = log.mealHistory.dropLast(1)
            )
        }
        return undone
    }

    fun undoMealPreset(preset: MealPreset, nowMillis: Long = System.currentTimeMillis()) {
        updateTodayLog(nowMillis) { log ->
            val histIdx = log.mealHistory.indexOfLast { it.presetId == preset.id }
            val nextHistory = if (histIdx >= 0) {
                log.mealHistory.toMutableList().apply { removeAt(histIdx) }
            } else log.mealHistory
            val idIdx = log.loggedMealIds.lastIndexOf(preset.id)
            if (idIdx < 0 && histIdx < 0) return@updateTodayLog log
            val nextIds = if (idIdx >= 0) {
                log.loggedMealIds.toMutableList().apply { removeAt(idIdx) }
            } else log.loggedMealIds
            log.copy(
                caloriesKcal = (log.caloriesKcal - preset.kcal).coerceAtLeast(0),
                proteinGrams = (log.proteinGrams - preset.protein).coerceAtLeast(0),
                loggedMealIds = nextIds,
                mealHistory = nextHistory
            )
        }
    }

    fun addWeeklyWeight(weightKg: Float, nowMillis: Long = System.currentTimeMillis()) {
        val activeKey = RolloverClock.getActiveDateKey(nowMillis)
        val label = RolloverClock.getActiveDisplayDate(nowMillis)
        val list = loadWeights().toMutableList()
        val existingIdx = list.indexOfFirst { it.dateKey == activeKey }
        val entry = WeightEntry(activeKey, label, weightKg)
        if (existingIdx >= 0) list[existingIdx] = entry else list.add(entry)
        saveWeights(list.sortedBy { it.dateKey })
    }

    fun logExerciseSet(
        exercise: ExerciseTemplate,
        weightKg: Float,
        reps: Int,
        seconds: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val activeKey = RolloverClock.getActiveDateKey(nowMillis)
        val logs = loadExerciseLogs().toMutableList()
        val idx = logs.indexOfFirst { it.dateKey == activeKey && it.exerciseId == exercise.id }
        if (idx >= 0) {
            val prev = logs[idx]
            logs[idx] = prev.copy(
                sets = prev.sets + 1,
                metricType = exercise.metricType,
                weightKg = weightKg,
                reps = reps,
                seconds = seconds
            )
        } else {
            logs.add(
                ExerciseSessionLog(
                    dateKey = activeKey,
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    metricType = exercise.metricType,
                    sets = 1,
                    weightKg = weightKg,
                    reps = reps,
                    seconds = seconds
                )
            )
        }
        saveExerciseLogs(logs)
    }

    fun addCustomExercise(
        dayOfWeek: Int,
        name: String,
        metricType: ExerciseMetricType,
        defaultWeightKg: Float,
        defaultReps: Int,
        defaultSeconds: Int,
        cue: String
    ) {
        val list = loadExerciseTemplates().toMutableList()
        val id = "custom_${System.currentTimeMillis()}"
        list.add(
            ExerciseTemplate(
                id = id,
                dayOfWeek = dayOfWeek,
                name = name.trim(),
                metricType = metricType,
                defaultWeightKg = if (metricType == ExerciseMetricType.SECONDS) 0f else defaultWeightKg,
                defaultReps = if (metricType == ExerciseMetricType.SECONDS) 0 else defaultReps,
                defaultSeconds = if (metricType == ExerciseMetricType.SECONDS) defaultSeconds else 0,
                cue = cue.ifBlank { "Controlled form, progressive overload" }
            )
        )
        saveExerciseTemplates(list)
    }

    fun deleteExercise(exerciseId: String) {
        val remaining = loadExerciseTemplates().filterNot { it.id == exerciseId }
        saveExerciseTemplates(remaining)
    }

    fun addPrepTask(title: String) {
        val list = loadPrepTasks().toMutableList()
        list.add(PrepTask(id = "prep_${System.currentTimeMillis()}", title = title.trim()))
        savePrepTasks(list)
    }

    fun deletePrepTask(id: String) {
        savePrepTasks(loadPrepTasks().filterNot { it.id == id })
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("demoMode", isDemoMode())
        root.put("dailyLogs", JSONArray(prefs.getString(KEY_DAILY_LOGS, "[]") ?: "[]"))
        root.put("weightEntries", JSONArray(prefs.getString(KEY_WEIGHTS, "[]") ?: "[]"))
        root.put("exerciseTemplates", JSONArray(prefs.getString(KEY_EXERCISES, "[]") ?: "[]"))
        root.put("exerciseLogs", JSONArray(prefs.getString(KEY_EXERCISE_LOGS, "[]") ?: "[]"))
        root.put("prepTasks", JSONArray(prefs.getString(KEY_PREP_TASKS, "[]") ?: "[]"))
        root.put("settings", JSONObject(prefs.getString(KEY_SETTINGS, "{}") ?: "{}"))
        return root.toString(2)
    }

    fun restoreFromBackupJson(jsonText: String): Boolean {
        return try {
            val root = JSONObject(jsonText)
            val editor = prefs.edit()
            if (root.has("demoMode")) editor.putBoolean(KEY_DEMO_MODE, root.getBoolean("demoMode"))
            if (root.has("dailyLogs")) editor.putString(KEY_DAILY_LOGS, root.getJSONArray("dailyLogs").toString())
            if (root.has("weightEntries")) editor.putString(KEY_WEIGHTS, root.getJSONArray("weightEntries").toString())
            if (root.has("exerciseTemplates")) editor.putString(KEY_EXERCISES, root.getJSONArray("exerciseTemplates").toString())
            if (root.has("exerciseLogs")) editor.putString(KEY_EXERCISE_LOGS, root.getJSONArray("exerciseLogs").toString())
            if (root.has("prepTasks")) editor.putString(KEY_PREP_TASKS, root.getJSONArray("prepTasks").toString())
            if (root.has("settings")) editor.putString(KEY_SETTINGS, root.getJSONObject("settings").toString())
            editor.putBoolean(KEY_INITIALIZED, true)
            editor.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun saveSettings(settings: NotificationSettings) {
        val obj = JSONObject()
            .put("morningHour", settings.morningHour)
            .put("morningMinute", settings.morningMinute)
            .put("nightHour", settings.nightHour)
            .put("nightMinute", settings.nightMinute)
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    fun loadSettings(): NotificationSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return NotificationSettings()
        return try {
            val obj = JSONObject(raw)
            NotificationSettings(
                morningHour = obj.optInt("morningHour", 11),
                morningMinute = obj.optInt("morningMinute", 0),
                nightHour = obj.optInt("nightHour", 1),
                nightMinute = obj.optInt("nightMinute", 30)
            )
        } catch (_: Exception) {
            NotificationSettings()
        }
    }

    fun recordHardwareStepTotal(totalSinceBoot: Int, nowMillis: Long = System.currentTimeMillis()): Int {
        val activeKey = RolloverClock.getActiveDateKey(nowMillis)
        val savedDate = prefs.getString(KEY_STEP_BASELINE_DATE, null)
        var baseline = prefs.getInt(KEY_STEP_BASELINE_SENSOR, -1)
        if (savedDate != activeKey || baseline < 0 || totalSinceBoot < baseline) {
            baseline = totalSinceBoot
            prefs.edit()
                .putString(KEY_STEP_BASELINE_DATE, activeKey)
                .putInt(KEY_STEP_BASELINE_SENSOR, baseline)
                .putInt(KEY_STEP_SENSOR_OFFSET, 0)
                .apply()
        }
        val sensorDelta = (totalSinceBoot - baseline).coerceAtLeast(0)
        val map = loadDailyLogsMap().toMutableMap()
        val log = map[activeKey] ?: DailyLog(dateKey = activeKey)
        val previousSensor = prefs.getInt(KEY_STEP_SENSOR_OFFSET, 0)
        val diff = (sensorDelta - previousSensor).coerceAtLeast(0)
        if (diff > 0) {
            prefs.edit().putInt(KEY_STEP_SENSOR_OFFSET, sensorDelta).apply()
            map[activeKey] = log.copy(steps = log.steps + diff)
            saveDailyLogsMap(map)
        }
        return (map[activeKey]?.steps ?: log.steps)
    }

    fun enableDemoData(nowMillis: Long = System.currentTimeMillis()) {
        val keys14 = RolloverClock.getPreviousDateKeys(14, nowMillis)
        val logsMap = mutableMapOf<String, DailyLog>()
        val sampleSteps = listOf(10420, 11850, 9600, 13200, 14450, 11200, 12700, 10850, 14100, 12900, 15200, 11400, 13650, 12450)
        val sampleMoods = listOf(3, 4, 3, 4, 5, 4, 4, 5, 4, 3, 5, 4, 5, 4)

        keys14.forEachIndexed { idx, dateKey ->
            val cal = Calendar.getInstance().apply {
                time = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(dateKey)!!
            }
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val isWeekday = RolloverClock.isMonToFri(dow)
            val isToday = idx == keys14.lastIndex
            logsMap[dateKey] = DailyLog(
                dateKey = dateKey,
                morningAffirmationRead = true,
                nightAffirmationRead = !isToday,
                gymChoice = if (isWeekday) GymChoice.TRAINED else GymChoice.UNSET,
                steps = sampleSteps[idx],
                mood = sampleMoods[idx],
                caloriesKcal = if (isToday) 1185 else 1685,
                proteinGrams = if (isToday) 89 else 108,
                loggedMealIds = if (isToday) listOf("safed_matar", "soya_pulao", "pre_workout_creatine") else listOf("safed_matar", "soya_pulao", "malai_free_milk", "pre_workout_creatine"),
                mealHistory = if (isToday) {
                    listOf(
                        MealLogEntry("m1", "Warm Safed Matar Tadka / Chaat", 495, 33, "safed_matar"),
                        MealLogEntry("m2", "High-Protein Soya Masala Pulao", 680, 56, "soya_pulao"),
                        MealLogEntry("m3", "Pre-Workout Electrolytes + 2.5g Creatine", 10, 0, "pre_workout_creatine")
                    )
                } else emptyList(),
                bonus14kSteps = sampleSteps[idx] >= 14000,
                sundayCheatMode = false,
                minoxidilAm = true,
                minoxidilPm = !isToday,
                dermaRoller = dow == Calendar.THURSDAY || dow == Calendar.SUNDAY,
                creatine = true,
                waterGoal = !isToday,
                nightWindDown = !isToday,
                focusedPrepMinutes = if (isToday) 25 else 40,
                completedPrepTaskIds = if (isToday) listOf("prep_english") else listOf("prep_english", "prep_reading"),
                noShortsCleanFocus = true
            )
        }
        saveDailyLogsMap(logsMap)

        val calBase = RolloverClock.getActiveCalendar(nowMillis)
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val disp = java.text.SimpleDateFormat("MMM d", java.util.Locale.US)
        val weightValues = listOf(76.3f, 75.5f, 74.6f, 73.8f, 73.1f, 72.4f, 71.8f, 71.1f)
        val weights = weightValues.mapIndexed { idx, kg ->
            val c = calBase.clone() as Calendar
            c.add(Calendar.WEEK_OF_YEAR, -(weightValues.size - 1 - idx))
            WeightEntry(fmt.format(c.time), disp.format(c.time), kg)
        }
        saveWeights(weights)
        saveExerciseTemplates(CatalogData.defaultExercises)
        savePrepTasks(CatalogData.defaultPrepTasks)

        val exLogs = mutableListOf<ExerciseSessionLog>()
        val benchWeights = listOf(7.5f, 7.5f, 10f, 10f, 12.5f)
        val rowWeights = listOf(7.5f, 10f, 10f, 12.5f, 12.5f)
        val curlWeights = listOf(2.5f, 5f, 5f, 5f, 7.5f)
        val vSquatWeights = listOf(15f, 20f, 20f, 25f, 30f)
        val ropeWeights = listOf(10f, 12.5f, 15f, 15f, 17.5f)
        val revPecWeights = listOf(10f, 12.5f, 15f, 15f, 17.5f)
        val plankSecs = listOf(30, 35, 40, 45, 50)
        val hangSecs = listOf(20, 25, 30, 35, 40)

        for (w in 0 until 5) {
            val dKey = keys14[(w * 3).coerceAtMost(keys14.lastIndex)]
            exLogs.add(ExerciseSessionLog(dKey, "mon_bench", "Bench Press", ExerciseMetricType.WEIGHT_REPS, 3, benchWeights[w], 10 + (w % 2), 0))
            exLogs.add(ExerciseSessionLog(dKey, "tue_one_arm_row", "One-Arm DB Rows", ExerciseMetricType.WEIGHT_REPS, 3, rowWeights[w], 12, 0))
            exLogs.add(ExerciseSessionLog(dKey, "tue_bicep_curls", "DB Bicep Curls", ExerciseMetricType.WEIGHT_REPS, 3, curlWeights[w], 12, 0))
            exLogs.add(ExerciseSessionLog(dKey, "thu_v_squat", "V-Squats", ExerciseMetricType.WEIGHT_REPS, 3, vSquatWeights[w], 10, 0))
            exLogs.add(ExerciseSessionLog(dKey, "mon_rope_pushdown", "Cable Rope Pushdown", ExerciseMetricType.WEIGHT_REPS, 3, ropeWeights[w], 12, 0))
            exLogs.add(ExerciseSessionLog(dKey, "wed_rev_pec_deck", "Reverse Pec Deck Flies", ExerciseMetricType.WEIGHT_REPS, 3, revPecWeights[w], 14, 0))
            exLogs.add(ExerciseSessionLog(dKey, "mon_plank", "Forearm Plank", ExerciseMetricType.SECONDS, 3, 0f, 0, plankSecs[w]))
            exLogs.add(ExerciseSessionLog(dKey, "mon_dead_hang", "Dead Hangs", ExerciseMetricType.SECONDS, 3, 0f, 0, hangSecs[w]))
        }
        saveExerciseLogs(exLogs)
        prefs.edit().putBoolean(KEY_DEMO_MODE, true).apply()
    }

    fun resetToCleanData(nowMillis: Long = System.currentTimeMillis()) {
        val activeKey = RolloverClock.getActiveDateKey(nowMillis)
        saveDailyLogsMap(mapOf(activeKey to DailyLog(dateKey = activeKey)))
        saveWeights(listOf(WeightEntry(activeKey, RolloverClock.getActiveDisplayDate(nowMillis), 76.3f)))
        saveExerciseTemplates(CatalogData.defaultExercises)
        saveExerciseLogs(emptyList())
        savePrepTasks(CatalogData.defaultPrepTasks)
        prefs.edit().putBoolean(KEY_DEMO_MODE, false).apply()
    }

    private fun loadDailyLogsMap(): Map<String, DailyLog> {
        val raw = prefs.getString(KEY_DAILY_LOGS, null) ?: return emptyMap()
        val result = mutableMapOf<String, DailyLog>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val mealsArr = o.optJSONArray("loggedMealIds")
                val mealIds = mutableListOf<String>()
                if (mealsArr != null) {
                    for (m in 0 until mealsArr.length()) mealIds.add(mealsArr.getString(m))
                }
                val histArr = o.optJSONArray("mealHistory")
                val mealHistory = mutableListOf<MealLogEntry>()
                if (histArr != null) {
                    for (h in 0 until histArr.length()) {
                        val ho = histArr.getJSONObject(h)
                        mealHistory.add(
                            MealLogEntry(
                                id = ho.getString("id"),
                                name = ho.getString("name"),
                                kcal = ho.getInt("kcal"),
                                protein = ho.optInt("protein", 0),
                                presetId = ho.optString("presetId", "").ifBlank { null }
                            )
                        )
                    }
                }
                val prepArr = o.optJSONArray("completedPrepTaskIds")
                val prepIds = mutableListOf<String>()
                if (prepArr != null) {
                    for (p in 0 until prepArr.length()) prepIds.add(prepArr.getString(p))
                }
                val log = DailyLog(
                    dateKey = o.getString("dateKey"),
                    morningAffirmationRead = o.optBoolean("morningAffirmationRead", false),
                    nightAffirmationRead = o.optBoolean("nightAffirmationRead", false),
                    gymChoice = GymChoice.valueOf(o.optString("gymChoice", GymChoice.UNSET.name)),
                    steps = o.optInt("steps", 0),
                    mood = o.optInt("mood", 4),
                    caloriesKcal = o.optInt("caloriesKcal", 0),
                    proteinGrams = o.optInt("proteinGrams", 0),
                    loggedMealIds = mealIds,
                    mealHistory = mealHistory,
                    bonus14kSteps = o.optBoolean("bonus14kSteps", false),
                    sundayCheatMode = o.optBoolean("sundayCheatMode", false),
                    minoxidilAm = o.optBoolean("minoxidilAm", false),
                    minoxidilPm = o.optBoolean("minoxidilPm", false),
                    dermaRoller = o.optBoolean("dermaRoller", false),
                    creatine = o.optBoolean("creatine", false),
                    waterGoal = o.optBoolean("waterGoal", false),
                    nightWindDown = o.optBoolean("nightWindDown", false),
                    focusedPrepMinutes = o.optInt("focusedPrepMinutes", 0),
                    completedPrepTaskIds = prepIds,
                    noShortsCleanFocus = o.optBoolean("noShortsCleanFocus", false)
                )
                result[log.dateKey] = log
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun saveDailyLogsMap(map: Map<String, DailyLog>) {
        val arr = JSONArray()
        map.values.sortedBy { it.dateKey }.takeLast(60).forEach { l ->
            val histArr = JSONArray()
            l.mealHistory.forEach { m ->
                histArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("name", m.name)
                        .put("kcal", m.kcal)
                        .put("protein", m.protein)
                        .put("presetId", m.presetId ?: "")
                )
            }
            val o = JSONObject()
                .put("dateKey", l.dateKey)
                .put("morningAffirmationRead", l.morningAffirmationRead)
                .put("nightAffirmationRead", l.nightAffirmationRead)
                .put("gymChoice", l.gymChoice.name)
                .put("steps", l.steps)
                .put("mood", l.mood)
                .put("caloriesKcal", l.caloriesKcal)
                .put("proteinGrams", l.proteinGrams)
                .put("loggedMealIds", JSONArray(l.loggedMealIds))
                .put("mealHistory", histArr)
                .put("bonus14kSteps", l.bonus14kSteps)
                .put("sundayCheatMode", l.sundayCheatMode)
                .put("minoxidilAm", l.minoxidilAm)
                .put("minoxidilPm", l.minoxidilPm)
                .put("dermaRoller", l.dermaRoller)
                .put("creatine", l.creatine)
                .put("waterGoal", l.waterGoal)
                .put("nightWindDown", l.nightWindDown)
                .put("focusedPrepMinutes", l.focusedPrepMinutes)
                .put("completedPrepTaskIds", JSONArray(l.completedPrepTaskIds))
                .put("noShortsCleanFocus", l.noShortsCleanFocus)
            arr.put(o)
        }
        prefs.edit().putString(KEY_DAILY_LOGS, arr.toString()).apply()
    }

    private fun loadWeights(): List<WeightEntry> {
        val raw = prefs.getString(KEY_WEIGHTS, null) ?: return emptyList()
        val list = mutableListOf<WeightEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    WeightEntry(
                        dateKey = o.getString("dateKey"),
                        label = o.getString("label"),
                        weightKg = o.getDouble("weightKg").toFloat()
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    private fun saveWeights(list: List<WeightEntry>) {
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(
                JSONObject()
                    .put("dateKey", w.dateKey)
                    .put("label", w.label)
                    .put("weightKg", w.weightKg.toDouble())
            )
        }
        prefs.edit().putString(KEY_WEIGHTS, arr.toString()).apply()
    }

    private fun loadExerciseTemplates(): List<ExerciseTemplate> {
        val raw = prefs.getString(KEY_EXERCISES, null) ?: return CatalogData.defaultExercises
        val list = mutableListOf<ExerciseTemplate>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ExerciseTemplate(
                        id = o.getString("id"),
                        dayOfWeek = o.getInt("dayOfWeek"),
                        name = o.getString("name"),
                        metricType = runCatching {
                            ExerciseMetricType.valueOf(o.optString("metricType", ExerciseMetricType.WEIGHT_REPS.name))
                        }.getOrDefault(ExerciseMetricType.WEIGHT_REPS),
                        defaultWeightKg = o.optDouble("defaultWeightKg", 10.0).toFloat(),
                        defaultReps = o.optInt("defaultReps", 10),
                        defaultSeconds = o.optInt("defaultSeconds", 30),
                        cue = o.optString("cue", ""),
                        isFinisher = o.optBoolean("isFinisher", false)
                    )
                )
            }
        } catch (_: Exception) {
            return CatalogData.defaultExercises
        }
        return list
    }

    private fun saveExerciseTemplates(list: List<ExerciseTemplate>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("dayOfWeek", e.dayOfWeek)
                    .put("name", e.name)
                    .put("metricType", e.metricType.name)
                    .put("defaultWeightKg", e.defaultWeightKg.toDouble())
                    .put("defaultReps", e.defaultReps)
                    .put("defaultSeconds", e.defaultSeconds)
                    .put("cue", e.cue)
                    .put("isFinisher", e.isFinisher)
            )
        }
        prefs.edit().putString(KEY_EXERCISES, arr.toString()).apply()
    }

    private fun loadExerciseLogs(): List<ExerciseSessionLog> {
        val raw = prefs.getString(KEY_EXERCISE_LOGS, null) ?: return emptyList()
        val list = mutableListOf<ExerciseSessionLog>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ExerciseSessionLog(
                        dateKey = o.getString("dateKey"),
                        exerciseId = o.getString("exerciseId"),
                        exerciseName = o.getString("exerciseName"),
                        metricType = runCatching {
                            ExerciseMetricType.valueOf(o.optString("metricType", ExerciseMetricType.WEIGHT_REPS.name))
                        }.getOrDefault(ExerciseMetricType.WEIGHT_REPS),
                        sets = o.getInt("sets"),
                        weightKg = o.optDouble("weightKg", 0.0).toFloat(),
                        reps = o.optInt("reps", 0),
                        seconds = o.optInt("seconds", 0)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    private fun saveExerciseLogs(list: List<ExerciseSessionLog>) {
        val arr = JSONArray()
        list.takeLast(300).forEach { e ->
            arr.put(
                JSONObject()
                    .put("dateKey", e.dateKey)
                    .put("exerciseId", e.exerciseId)
                    .put("exerciseName", e.exerciseName)
                    .put("metricType", e.metricType.name)
                    .put("sets", e.sets)
                    .put("weightKg", e.weightKg.toDouble())
                    .put("reps", e.reps)
                    .put("seconds", e.seconds)
            )
        }
        prefs.edit().putString(KEY_EXERCISE_LOGS, arr.toString()).apply()
    }

    private fun loadPrepTasks(): List<PrepTask> {
        val raw = prefs.getString(KEY_PREP_TASKS, null) ?: return CatalogData.defaultPrepTasks
        val list = mutableListOf<PrepTask>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(PrepTask(id = o.getString("id"), title = o.getString("title")))
            }
        } catch (_: Exception) {
            return CatalogData.defaultPrepTasks
        }
        return list
    }

    private fun savePrepTasks(list: List<PrepTask>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().put("id", t.id).put("title", t.title))
        }
        prefs.edit().putString(KEY_PREP_TASKS, arr.toString()).apply()
    }
}
