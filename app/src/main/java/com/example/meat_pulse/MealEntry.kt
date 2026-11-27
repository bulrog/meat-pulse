package com.example.meat_pulse

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MeatType(val label: String, val co2PerKg: Double) {
    NONE("Aucune", 0.0),
    WHITE("Blanche (volaille/porc)", 6.0),
    RED("Rouge (bœuf/agneau)", 27.0)
}

enum class Portion(val label: String, val grams: Double) {
    SMALL("Petite (~70g)", 70.0),
    MEDIUM("Moyenne (~125g)", 125.0),
    LARGE("Grande (~200g)", 200.0)
}

enum class MealPeriod(val label: String) {
    LUNCH("Midi"),
    DINNER("Soir")
}

@Entity(tableName = "meals")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long, // Nombre de jours depuis 1970-01-01 (LocalDate.toEpochDay())
    val mealPeriod: MealPeriod = MealPeriod.LUNCH,
    val meatType: MeatType,
    val portion: Portion,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val grams: Double get() = if (meatType == MeatType.NONE) 0.0 else portion.grams
    val co2Kg: Double get() = (grams / 1000.0) * meatType.co2PerKg
}
