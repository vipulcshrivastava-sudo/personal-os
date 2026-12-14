package com.vipul.personalos.data

enum class AffirmationSlot {
    MORNING,
    NIGHT
}

enum class GymChoice {
    UNSET,
    TRAINED,
    REST_SKIPPED
}

enum class ExerciseMetricType {
    WEIGHT_REPS,
    SECONDS
}

data class AffirmationScript(
    val dayOfWeek: Int,
    val dayName: String,
    val slot: AffirmationSlot,
    val title: String,
    val body: String
)

data class MealPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val kcal: Int,
    val protein: Int
)

data class MealLogEntry(
    val id: String,
    val name: String,
    val kcal: Int,
    val protein: Int,
    val presetId: String? = null
)

data class ExerciseTemplate(
    val id: String,
    val dayOfWeek: Int, // Calendar.MONDAY .. Calendar.FRIDAY
    val name: String,
    val metricType: ExerciseMetricType = ExerciseMetricType.WEIGHT_REPS,
    val defaultWeightKg: Float = 10f,
    val defaultReps: Int = 10,
    val defaultSeconds: Int = 30,
    val cue: String = "",
    val isFinisher: Boolean = false
)

data class ExerciseSessionLog(
    val dateKey: String,
    val exerciseId: String,
    val exerciseName: String,
    val metricType: ExerciseMetricType = ExerciseMetricType.WEIGHT_REPS,
    val sets: Int,
    val weightKg: Float,
    val reps: Int,
    val seconds: Int = 0
) {
    val volumeKg: Float
        get() = if (metricType == ExerciseMetricType.SECONDS) 0f else sets * reps * weightKg
}

data class WeightEntry(
    val dateKey: String,
    val label: String,
    val weightKg: Float
)

data class PrepTask(
    val id: String,
    val title: String
)

data class DailyLog(
    val dateKey: String,
    val morningAffirmationRead: Boolean = false,
    val nightAffirmationRead: Boolean = false,
    val gymChoice: GymChoice = GymChoice.UNSET,
    val steps: Int = 0,
    val mood: Int = 4, // 1..5
    val caloriesKcal: Int = 0,
    val proteinGrams: Int = 0,
    val loggedMealIds: List<String> = emptyList(),
    val mealHistory: List<MealLogEntry> = emptyList(),
    val bonus14kSteps: Boolean = false,
    val sundayCheatMode: Boolean = false,
    val minoxidilAm: Boolean = false,
    val minoxidilPm: Boolean = false,
    val dermaRoller: Boolean = false,
    val creatine: Boolean = false,
    val waterGoal: Boolean = false,
    val nightWindDown: Boolean = false,
    val focusedPrepMinutes: Int = 0,
    val completedPrepTaskIds: List<String> = emptyList(),
    val noShortsCleanFocus: Boolean = false
)

data class NotificationSettings(
    val morningHour: Int = 11,
    val morningMinute: Int = 0,
    val nightHour: Int = 1,
    val nightMinute: Int = 30
)

data class PersonalOSState(
    val activeDateKey: String,
    val activeDayOfWeek: Int,
    val activeSlot: AffirmationSlot,
    val isDemoMode: Boolean,
    val todayLog: DailyLog,
    val dailyHistory: List<DailyLog>,
    val weightEntries: List<WeightEntry>,
    val exerciseTemplates: List<ExerciseTemplate>,
    val exerciseLogs: List<ExerciseSessionLog>,
    val prepTasks: List<PrepTask>,
    val settings: NotificationSettings,
    val currentWinScore: Int,
    val currentStreak: Int,
    val cleanFocusStreak: Int,
    val dermaRollerThisWeekCount: Int
)
