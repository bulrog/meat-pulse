package com.example.meat_pulse

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MeatType(val label: String, val co2PerKg: Double, @StringRes val labelRes: Int) {
    NONE("Aucune", 0.0, R.string.meat_none),
    WHITE("Blanche/Poisson (volaille, porc, poisson)", 6.0, R.string.meat_white),
    RED("Rouge (bœuf/agneau)", 27.0, R.string.meat_red)
}

enum class Portion(val label: String, val grams: Double, @StringRes val labelRes: Int) {
    SMALL("Petite (~70g)", 70.0, R.string.portion_small),
    MEDIUM("Moyenne (~125g)", 125.0, R.string.portion_medium),
    LARGE("Grande (~200g)", 200.0, R.string.portion_large)
}

enum class MealPeriod(val label: String, @StringRes val labelRes: Int) {
    LUNCH("Midi", R.string.period_lunch),
    DINNER("Soir", R.string.period_dinner)
}

@Entity(tableName = "meals")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val mealPeriod: MealPeriod = MealPeriod.LUNCH,
    val meatType: MeatType,
    val portion: Portion,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val grams: Double get() = if (meatType == MeatType.NONE) 0.0 else portion.grams
    val co2Kg: Double get() = (grams / 1000.0) * meatType.co2PerKg
}
