package com.example.meat_pulse

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class MeatStreakInfo(
    val currentDays: Int,
    val maxDays: Int
)

class MainViewModel(
    private val dao: MealDao,
    private val context: Context
) : ViewModel() {

    val allMeals: StateFlow<List<MealEntry>> = dao.getAllMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _userPreferences = MutableStateFlow(PreferencesManager.loadPreferences(context))
    val userPreferences: StateFlow<UserPreferences> = _userPreferences.asStateFlow()

    fun updatePreferences(newPrefs: UserPreferences) {
        _userPreferences.value = newPrefs
        PreferencesManager.savePreferences(context, newPrefs)
    }

    fun getPortionGrams(type: MeatType, portion: Portion): Double {
        return PreferencesManager.getPortionGrams(type, portion, _userPreferences.value)
    }

    fun getMealGrams(meal: MealEntry): Double {
        return getPortionGrams(meal.meatType, meal.portion)
    }

    fun getMealCo2(meal: MealEntry): Double {
        if (meal.meatType == MeatType.NONE) return 0.0
        val grams = getMealGrams(meal)
        val factor = PreferencesManager.getCo2PerKg(meal.meatType, _userPreferences.value)
        return (grams / 1000.0) * factor
    }

    fun get30DaysMealAverages(meals: List<MealEntry>, today: LocalDate = LocalDate.now()): Pair<Double, Double> {
        val startEpoch = today.minusDays(29).toEpochDay()
        val last30DaysMeals = meals.filter { it.dateEpochDay >= startEpoch }
        if (last30DaysMeals.isEmpty()) return Pair(0.0, 0.0)

        val totalGrams = last30DaysMeals.sumOf { getMealGrams(it) }
        val totalCo2 = last30DaysMeals.sumOf { getMealCo2(it) }
        val count = last30DaysMeals.size.toDouble()

        return Pair(totalGrams / count, totalCo2 / count)
    }

    fun getStreakInfo(meals: List<MealEntry>, meatType: MeatType, today: LocalDate = LocalDate.now()): MeatStreakInfo {
        if (meals.isEmpty()) return MeatStreakInfo(0, 0)
        val todayEpoch = today.toEpochDay()
        val minEpoch = meals.minOf { it.dateEpochDay }.coerceAtMost(todayEpoch)
        val daysWithMeat = if (meatType == MeatType.NONE) {
            meals.filter { it.meatType != MeatType.NONE }.map { it.dateEpochDay }.toSet()
        } else {
            meals.filter { it.meatType == meatType }.map { it.dateEpochDay }.toSet()
        }

        var running = 0
        var maxStreak = 0
        for (epoch in minEpoch..todayEpoch) {
            if (epoch in daysWithMeat) {
                running = 0
            } else {
                running += 1
                if (running > maxStreak) maxStreak = running
            }
        }
        return MeatStreakInfo(currentDays = running, maxDays = maxStreak)
    }

    fun saveMeal(
        date: LocalDate,
        period: MealPeriod,
        meatType: MeatType,
        portion: Portion,
        note: String = "",
        replaceExisting: Boolean = false,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (replaceExisting) {
                dao.deleteMealBySlot(date.toEpochDay(), period)
            }
            dao.insertMeal(
                MealEntry(
                    dateEpochDay = date.toEpochDay(),
                    mealPeriod = period,
                    meatType = meatType,
                    portion = if (meatType == MeatType.NONE) Portion.SMALL else portion,
                    note = note.trim()
                )
            )
            onSaved()
        }
    }

    fun updateMeal(meal: MealEntry, onUpdated: () -> Unit = {}) {
        viewModelScope.launch {
            dao.updateMeal(meal.copy(updatedAt = System.currentTimeMillis()))
            onUpdated()
        }
    }

    fun deleteMeal(meal: MealEntry, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            dao.deleteMeal(meal)
            onDeleted()
        }
    }

    fun exportJournalToUri(uri: Uri, onResult: (Int, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val meals = withContext(Dispatchers.IO) { dao.getAllMealsOnce() }
                val prefs = _userPreferences.value

                val mealsArray = JSONArray()
                meals.forEach { meal ->
                    val obj = JSONObject().apply {
                        put("dateEpochDay", meal.dateEpochDay)
                        put("mealPeriod", meal.mealPeriod.name)
                        put("meatType", meal.meatType.name)
                        put("portion", meal.portion.name)
                        put("note", meal.note)
                        put("updatedAt", meal.updatedAt)
                    }
                    mealsArray.put(obj)
                }

                val settingsObj = JSONObject().apply {
                    put("whiteSmallGrams", prefs.whiteSmallGrams.toDouble())
                    put("whiteMediumGrams", prefs.whiteMediumGrams.toDouble())
                    put("whiteLargeGrams", prefs.whiteLargeGrams.toDouble())
                    put("whiteCo2PerKg", prefs.whiteCo2PerKg.toDouble())
                    put("redSmallGrams", prefs.redSmallGrams.toDouble())
                    put("redMediumGrams", prefs.redMediumGrams.toDouble())
                    put("redLargeGrams", prefs.redLargeGrams.toDouble())
                    put("redCo2PerKg", prefs.redCo2PerKg.toDouble())
                    put("imputeMissingMeals", prefs.imputeMissingMeals)
                    put("customSoundEnabled", prefs.customSoundEnabled)
                    put("notificationVolume", prefs.notificationVolume.toDouble())
                    put("appLanguage", prefs.appLanguage)
                }

                val rootObj = JSONObject().apply {
                    put("version", 2)
                    put("settings", settingsObj)
                    put("meals", mealsArray)
                }

                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(rootObj.toString(2).toByteArray(Charsets.UTF_8))
                    }
                }
                onResult(meals.size, null)
            } catch (e: Exception) {
                onResult(0, e.localizedMessage ?: "Erreur lors de l'export")
            }
        }
    }

    fun importJournalFromUri(uri: Uri, onResult: (Int, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val jsonText = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Impossible de lire le fichier")
                }.trim()

                val jsonArray: JSONArray
                if (jsonText.startsWith("[")) {
                    // Ancien format (tableau de repas uniquement)
                    jsonArray = JSONArray(jsonText)
                } else {
                    val rootObj = JSONObject(jsonText)
                    jsonArray = rootObj.optJSONArray("meals") ?: JSONArray()

                    rootObj.optJSONObject("settings")?.let { s ->
                        val current = _userPreferences.value
                        val restoredPrefs = UserPreferences(
                            whiteSmallGrams = s.optDouble("whiteSmallGrams", current.whiteSmallGrams.toDouble()).toFloat(),
                            whiteMediumGrams = s.optDouble("whiteMediumGrams", current.whiteMediumGrams.toDouble()).toFloat(),
                            whiteLargeGrams = s.optDouble("whiteLargeGrams", current.whiteLargeGrams.toDouble()).toFloat(),
                            whiteCo2PerKg = s.optDouble("whiteCo2PerKg", current.whiteCo2PerKg.toDouble()).toFloat(),
                            redSmallGrams = s.optDouble("redSmallGrams", current.redSmallGrams.toDouble()).toFloat(),
                            redMediumGrams = s.optDouble("redMediumGrams", current.redMediumGrams.toDouble()).toFloat(),
                            redLargeGrams = s.optDouble("redLargeGrams", current.redLargeGrams.toDouble()).toFloat(),
                            redCo2PerKg = s.optDouble("redCo2PerKg", current.redCo2PerKg.toDouble()).toFloat(),
                            imputeMissingMeals = s.optBoolean("imputeMissingMeals", current.imputeMissingMeals),
                            customSoundEnabled = s.optBoolean("customSoundEnabled", current.customSoundEnabled),
                            notificationVolume = s.optDouble("notificationVolume", current.notificationVolume.toDouble()).toFloat(),
                            appLanguage = s.optString("appLanguage", current.appLanguage)
                        )
                        updatePreferences(restoredPrefs)
                    }
                }

                val importedMeals = mutableListOf<MealEntry>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    importedMeals.add(
                        MealEntry(
                            dateEpochDay = obj.getLong("dateEpochDay"),
                            mealPeriod = MealPeriod.valueOf(obj.optString("mealPeriod", "LUNCH")),
                            meatType = MeatType.valueOf(obj.optString("meatType", "NONE")),
                            portion = Portion.valueOf(obj.optString("portion", "MEDIUM")),
                            note = obj.optString("note", ""),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
                withContext(Dispatchers.IO) {
                    importedMeals.forEach { meal ->
                        dao.deleteMealBySlot(meal.dateEpochDay, meal.mealPeriod)
                    }
                    dao.insertMeals(importedMeals)
                }
                onResult(importedMeals.size, null)
            } catch (e: Exception) {
                onResult(0, e.localizedMessage ?: "Fichier invalide")
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "meat_pulse.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
