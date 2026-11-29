package com.example.meat_pulse

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Query("SELECT * FROM meals ORDER BY dateEpochDay DESC, CASE mealPeriod WHEN 'DINNER' THEN 2 WHEN 'LUNCH' THEN 1 ELSE 0 END DESC")
    fun getAllMeals(): Flow<List<MealEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEntry): Long

    @Update
    suspend fun updateMeal(meal: MealEntry): Int

    @Delete
    suspend fun deleteMeal(meal: MealEntry): Int
}

@Database(entities = [MealEntry::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
}

class Converters {
    @TypeConverter fun fromMeatType(value: MeatType): String = value.name
    @TypeConverter fun toMeatType(value: String): MeatType = MeatType.valueOf(value)

    @TypeConverter fun fromPortion(value: Portion): String = value.name
    @TypeConverter fun toPortion(value: String): Portion = Portion.valueOf(value)

    @TypeConverter fun fromMealPeriod(value: MealPeriod): String = value.name
    @TypeConverter fun toMealPeriod(value: String): MealPeriod = MealPeriod.valueOf(value)
}
