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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Query("SELECT * FROM meals ORDER BY dateEpochDay DESC, CASE mealPeriod WHEN 'DINNER' THEN 2 WHEN 'LUNCH' THEN 1 ELSE 0 END DESC")
    fun getAllMeals(): Flow<List<MealEntry>>

    @Query("SELECT * FROM meals ORDER BY dateEpochDay DESC")
    suspend fun getAllMealsOnce(): List<MealEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeals(meals: List<MealEntry>): List<Long>

    @Update
    suspend fun updateMeal(meal: MealEntry): Int

    @Delete
    suspend fun deleteMeal(meal: MealEntry): Int

    @Query("DELETE FROM meals WHERE dateEpochDay = :dateEpochDay AND mealPeriod = :mealPeriod")
    suspend fun deleteMealBySlot(dateEpochDay: Long, mealPeriod: MealPeriod): Int
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Migration de v1 vers v2 si nécessaire
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE meals ADD COLUMN note TEXT NOT NULL DEFAULT ''")
    }
}

@Database(entities = [MealEntry::class], version = 3, exportSchema = false)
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
