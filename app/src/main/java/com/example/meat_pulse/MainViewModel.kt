package com.example.meat_pulse

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val dao: MealDao) : ViewModel() {

    val allMeals: StateFlow<List<MealEntry>> = dao.getAllMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveMeal(meatType: MeatType, portion: Portion, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            dao.insertMeal(
                MealEntry(
                    meatType = meatType,
                    portion = if (meatType == MeatType.NONE) Portion.SMALL else portion
                )
            )
            onSaved()
        }
    }

    fun updateMeal(meal: MealEntry, onUpdated: () -> Unit = {}) {
        viewModelScope.launch {
            dao.updateMeal(meal)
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
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
