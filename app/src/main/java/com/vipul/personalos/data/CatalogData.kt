package com.vipul.personalos.data

import java.util.Calendar

object CatalogData {

    val mealPresets: List<MealPreset> = listOf(
        MealPreset(
            id = "safed_matar",
            name = "Warm Safed Matar Tadka / Chaat",
            subtitle = "150g matar + ½ tsp oil",
            kcal = 495,
            protein = 33
        ),
        MealPreset(
            id = "soya_pulao",
            name = "High-Protein Soya Masala Pulao",
            subtitle = "100g soya + 50g rice + 1 tsp oil",
            kcal = 680,
            protein = 56
        ),
        MealPreset(
            id = "daal_chawal_soya",
            name = "Daal-Chawal + Dry Masala Soya Swap",
            subtitle = "65g daal + 85g rice + 100g soya",
            kcal = 690,
            protein = 55
        ),
        MealPreset(
            id = "malai_free_milk",
            name = "Warm Malai-Free Milk",
            subtitle = "500 ml skimmed / toned",
            kcal = 270,
            protein = 17
        ),
        MealPreset(
            id = "pre_workout_creatine",
            name = "Pre-Workout Electrolytes + 2.5g Creatine",
            subtitle = "Lemon + pinch of salt + water",
            kcal = 10,
            protein = 0
        )
    )

    val defaultExercises: List<ExerciseTemplate> = listOf(
        // Monday — Chest & Triceps + Core/Forearms
        ExerciseTemplate("mon_bench", Calendar.MONDAY, "Bench Press", ExerciseMetricType.WEIGHT_REPS, 10f, 10, 0, "Controlled eccentric, arch stable"),
        ExerciseTemplate("mon_pec_deck", Calendar.MONDAY, "Pec Deck / Chest Flyes", ExerciseMetricType.WEIGHT_REPS, 20f, 12, 0, "Slight elbow bend, squeeze peak"),
        ExerciseTemplate("mon_rope_pushdown", Calendar.MONDAY, "Cable Rope Pushdown", ExerciseMetricType.WEIGHT_REPS, 15f, 12, 0, "Elbows pinned at ribs, split rope"),
        ExerciseTemplate("mon_incline_skull", Calendar.MONDAY, "Incline DB Skull Crushers", ExerciseMetricType.WEIGHT_REPS, 5f, 12, 0, "Full stretch behind head"),
        ExerciseTemplate("mon_plank", Calendar.MONDAY, "Forearm Plank", ExerciseMetricType.SECONDS, 0f, 0, 40, "Finisher: 3×30-45s hollow brace", true),
        ExerciseTemplate("mon_dead_hang", Calendar.MONDAY, "Dead Hangs", ExerciseMetricType.SECONDS, 0f, 0, 30, "Finisher: 2-3×20-40s grip & decompress", true),
        ExerciseTemplate("mon_wrist_curls", Calendar.MONDAY, "Seated DB Wrist + Reverse Curls", ExerciseMetricType.WEIGHT_REPS, 3.5f, 15, 0, "Finisher: 2.5-5 kg slow forearm pump", true),

        // Tuesday — Back & Biceps
        ExerciseTemplate("tue_one_arm_row", Calendar.TUESDAY, "One-Arm DB Rows", ExerciseMetricType.WEIGHT_REPS, 10f, 12, 0, "Pull elbow toward hip, zero twist"),
        ExerciseTemplate("tue_lat_pulldown", Calendar.TUESDAY, "Lat Pulldown / Seated Row", ExerciseMetricType.WEIGHT_REPS, 30f, 12, 0, "Depress scapula before pulling"),
        ExerciseTemplate("tue_bicep_curls", Calendar.TUESDAY, "DB Bicep Curls", ExerciseMetricType.WEIGHT_REPS, 5f, 12, 0, "Cue: 2.5 kg warm-up set first"),
        ExerciseTemplate("tue_hammer_curls", Calendar.TUESDAY, "Hammer Curls", ExerciseMetricType.WEIGHT_REPS, 5f, 12, 0, "Neutral grip, control negative"),

        // Wednesday — Shoulders + Core/Forearms
        ExerciseTemplate("wed_rev_pec_deck", Calendar.WEDNESDAY, "Reverse Pec Deck Flies", ExerciseMetricType.WEIGHT_REPS, 15f, 14, 0, "Cue: 10-15° elbow bend, open grip"),
        ExerciseTemplate("wed_shoulder_press", Calendar.WEDNESDAY, "DB Shoulder Press", ExerciseMetricType.WEIGHT_REPS, 7.5f, 10, 0, "Tuck elbows slightly forward"),
        ExerciseTemplate("wed_lat_raise", Calendar.WEDNESDAY, "Lateral Raises", ExerciseMetricType.WEIGHT_REPS, 5f, 15, 0, "Lead with elbows, soft traps"),
        ExerciseTemplate("wed_plank", Calendar.WEDNESDAY, "Forearm Plank", ExerciseMetricType.SECONDS, 0f, 0, 40, "Finisher: 3×30-45s", true),
        ExerciseTemplate("wed_dead_hang", Calendar.WEDNESDAY, "Dead Hangs", ExerciseMetricType.SECONDS, 0f, 0, 30, "Finisher: 2-3×20-40s", true),
        ExerciseTemplate("wed_wrist_curls", Calendar.WEDNESDAY, "Seated Wrist Curls", ExerciseMetricType.WEIGHT_REPS, 3.5f, 15, 0, "Finisher: 2.5-5 kg", true),

        // Thursday — Legs
        ExerciseTemplate("thu_v_squat", Calendar.THURSDAY, "V-Squats", ExerciseMetricType.WEIGHT_REPS, 20f, 10, 0, "Cue: lower back glued to pad"),
        ExerciseTemplate("thu_leg_ext", Calendar.THURSDAY, "Leg Extensions", ExerciseMetricType.WEIGHT_REPS, 25f, 12, 0, "Pause 1s at full extension"),
        ExerciseTemplate("thu_leg_curl", Calendar.THURSDAY, "Seated Leg Curls", ExerciseMetricType.WEIGHT_REPS, 25f, 12, 0, "Full hamstring stretch at top"),
        ExerciseTemplate("thu_calf_raise", Calendar.THURSDAY, "Standing Calf Raises", ExerciseMetricType.WEIGHT_REPS, 20f, 15, 0, "2s pause in bottom stretch"),

        // Friday — Upper Arms / Weak Points + Core/Forearms
        ExerciseTemplate("fri_incline_bench", Calendar.FRIDAY, "Incline Bench Press", ExerciseMetricType.WEIGHT_REPS, 10f, 10, 0, "30° bench, drive upper chest"),
        ExerciseTemplate("fri_one_arm_row", Calendar.FRIDAY, "One-Arm Rows", ExerciseMetricType.WEIGHT_REPS, 10f, 12, 0, "Strict torso, full lat stretch"),
        ExerciseTemplate("fri_bicep_curls", Calendar.FRIDAY, "DB Bicep Curls", ExerciseMetricType.WEIGHT_REPS, 5f, 12, 0, "2.5 kg warm-up + working sets"),
        ExerciseTemplate("fri_rope_pushdown", Calendar.FRIDAY, "Cable Rope Pushdown", ExerciseMetricType.WEIGHT_REPS, 15f, 12, 0, "Lockout tricep squeeze"),
        ExerciseTemplate("fri_plank", Calendar.FRIDAY, "Forearm Plank", ExerciseMetricType.SECONDS, 0f, 0, 40, "Finisher: 3×30-45s", true),
        ExerciseTemplate("fri_dead_hang", Calendar.FRIDAY, "Dead Hangs", ExerciseMetricType.SECONDS, 0f, 0, 30, "Finisher: 2-3×20-40s", true),
        ExerciseTemplate("fri_wrist_curls", Calendar.FRIDAY, "Seated Wrist Curls", ExerciseMetricType.WEIGHT_REPS, 3.5f, 15, 0, "Finisher: 2.5-5 kg", true)
    )

    val defaultPrepTasks: List<PrepTask> = listOf(
        PrepTask("prep_english", "15-Min Spoken English Practice"),
        PrepTask("prep_reading", "Book Reading / Skill Prep")
    )

    val moodLabels = listOf(
        1 to "😤 Stressed",
        2 to "😴 Tired",
        3 to "😐 Neutral",
        4 to "😌 Calm",
        5 to "🔥 Locked In"
    )

    fun moodEmoji(mood: Int): String = when (mood) {
        1 -> "😤"
        2 -> "😴"
        3 -> "😐"
        4 -> "😌"
        else -> "🔥"
    }

    fun moodText(mood: Int): String = moodLabels.firstOrNull { it.first == mood }?.second ?: "😐 Neutral"
}
