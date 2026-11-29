package com.example.meat_pulse

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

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

    fun saveMeal(
        date: LocalDate,
        period: MealPeriod,
        meatType: MeatType,
        portion: Portion,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            dao.insertMeal(
                MealEntry(
                    dateEpochDay = date.toEpochDay(),
                    mealPeriod = period,
                    meatType = meatType,
                    portion = if (meatType == MeatType.NONE) Portion.SMALL else portion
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

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "meat_pulse.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
