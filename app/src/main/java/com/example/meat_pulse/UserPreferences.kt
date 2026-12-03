package com.example.meat_pulse

import android.content.Context
import android.content.SharedPreferences

data class UserPreferences(
    // Viande Blanche
    val whiteSmallGrams: Float = 70f,
    val whiteMediumGrams: Float = 125f,
    val whiteLargeGrams: Float = 200f,
    val whiteCo2PerKg: Float = 6.0f,

    // Viande Rouge
    val redSmallGrams: Float = 70f,
    val redMediumGrams: Float = 125f,
    val redLargeGrams: Float = 200f,
    val redCo2PerKg: Float = 27.0f,

    // Imputation automatique des repas manquants
    val imputeMissingMeals: Boolean = false,

    // Son de notification personnalisé (yumyum)
    val customSoundEnabled: Boolean = true,
    val notificationVolume: Float = 1.0f,

    // Langue ("system", "fr", "en")
    val appLanguage: String = "system"
)

object PreferencesManager {
    private const val PREFS_NAME = "meat_pulse_user_prefs"

    // Clés SharedPreferences
    private const val KEY_WHITE_SMALL = "white_small_grams"
    private const val KEY_WHITE_MEDIUM = "white_medium_grams"
    private const val KEY_WHITE_LARGE = "white_large_grams"
    private const val KEY_WHITE_CO2 = "white_co2_per_kg"

    private const val KEY_RED_SMALL = "red_small_grams"
    private const val KEY_RED_MEDIUM = "red_medium_grams"
    private const val KEY_RED_LARGE = "red_large_grams"
    private const val KEY_RED_CO2 = "red_co2_per_kg"

    private const val KEY_IMPUTE_MISSING = "impute_missing_meals"
    private const val KEY_CUSTOM_SOUND = "custom_sound_enabled"
    private const val KEY_NOTIFICATION_VOLUME = "notification_volume"
    private const val KEY_APP_LANGUAGE = "app_language"

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPreferences(context: Context): UserPreferences {
        val p = getPrefs(context)
        return UserPreferences(
            whiteSmallGrams = p.getFloat(KEY_WHITE_SMALL, 70f),
            whiteMediumGrams = p.getFloat(KEY_WHITE_MEDIUM, 125f),
            whiteLargeGrams = p.getFloat(KEY_WHITE_LARGE, 200f),
            whiteCo2PerKg = p.getFloat(KEY_WHITE_CO2, 6.0f),

            redSmallGrams = p.getFloat(KEY_RED_SMALL, 70f),
            redMediumGrams = p.getFloat(KEY_RED_MEDIUM, 125f),
            redLargeGrams = p.getFloat(KEY_RED_LARGE, 200f),
            redCo2PerKg = p.getFloat(KEY_RED_CO2, 27.0f),

            imputeMissingMeals = p.getBoolean(KEY_IMPUTE_MISSING, false),
            customSoundEnabled = p.getBoolean(KEY_CUSTOM_SOUND, true),
            notificationVolume = p.getFloat(KEY_NOTIFICATION_VOLUME, 1.0f),
            appLanguage = p.getString(KEY_APP_LANGUAGE, "system") ?: "system"
        )
    }

    fun savePreferences(context: Context, prefs: UserPreferences) {
        getPrefs(context).edit().apply {
            putFloat(KEY_WHITE_SMALL, prefs.whiteSmallGrams)
            putFloat(KEY_WHITE_MEDIUM, prefs.whiteMediumGrams)
            putFloat(KEY_WHITE_LARGE, prefs.whiteLargeGrams)
            putFloat(KEY_WHITE_CO2, prefs.whiteCo2PerKg)

            putFloat(KEY_RED_SMALL, prefs.redSmallGrams)
            putFloat(KEY_RED_MEDIUM, prefs.redMediumGrams)
            putFloat(KEY_RED_LARGE, prefs.redLargeGrams)
            putFloat(KEY_RED_CO2, prefs.redCo2PerKg)

            putBoolean(KEY_IMPUTE_MISSING, prefs.imputeMissingMeals)
            putBoolean(KEY_CUSTOM_SOUND, prefs.customSoundEnabled)
            putFloat(KEY_NOTIFICATION_VOLUME, prefs.notificationVolume)
            putString(KEY_APP_LANGUAGE, prefs.appLanguage)
            apply()
        }
    }

    fun getPortionGrams(type: MeatType, portion: Portion, prefs: UserPreferences): Double {
        if (type == MeatType.NONE) return 0.0
        return when (type) {
            MeatType.WHITE -> when (portion) {
                Portion.SMALL -> prefs.whiteSmallGrams.toDouble()
                Portion.MEDIUM -> prefs.whiteMediumGrams.toDouble()
                Portion.LARGE -> prefs.whiteLargeGrams.toDouble()
            }
            MeatType.RED -> when (portion) {
                Portion.SMALL -> prefs.redSmallGrams.toDouble()
                Portion.MEDIUM -> prefs.redMediumGrams.toDouble()
                Portion.LARGE -> prefs.redLargeGrams.toDouble()
            }
            MeatType.NONE -> 0.0
        }
    }

    fun getCo2PerKg(type: MeatType, prefs: UserPreferences): Double {
        return when (type) {
            MeatType.WHITE -> prefs.whiteCo2PerKg.toDouble()
            MeatType.RED -> prefs.redCo2PerKg.toDouble()
            MeatType.NONE -> 0.0
        }
    }
}
