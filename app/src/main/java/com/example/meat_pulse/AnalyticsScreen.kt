package com.example.meat_pulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class TrendMetric(val label: String, val unit: String) {
    GRAMS("Grammes", "g"),
    CO2("Carbone", "kg CO2e")
}

enum class TrendViewMode(val label: String) {
    LAST_7_DAYS("7 jours"),
    LAST_30_DAYS("30 jours"),
    FULL_YEAR("Année")
}

@Composable
fun AnalyticsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val meals by viewModel.allMeals.collectAsState()
    val userPrefs by viewModel.userPreferences.collectAsState()

    var selectedMetric by remember { mutableStateOf(TrendMetric.GRAMS) }
    var selectedMode by remember { mutableStateOf(TrendViewMode.LAST_7_DAYS) }

    val today = remember { LocalDate.now() }
    var selectedYearMonth by remember { mutableStateOf(YearMonth.now()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Streaks sans viande
        val redStreak = remember(meals, today) { viewModel.getStreakInfo(meals, MeatType.RED, today) }
        val whiteStreak = remember(meals, today) { viewModel.getStreakInfo(meals, MeatType.WHITE, today) }
        val noMeatStreak = remember(meals, today) { viewModel.getStreakInfo(meals, MeatType.NONE, today) }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔥 Séries sans viande", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("🥩 Sans rouge", style = MaterialTheme.typography.labelMedium)
                        Text("${redStreak.currentDays} j", style = MaterialTheme.typography.titleLarge)
                        Text("Record : ${redStreak.maxDays} j", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("🍗 Sans blanche/poisson", style = MaterialTheme.typography.labelMedium)
                        Text("${whiteStreak.currentDays} j", style = MaterialTheme.typography.titleLarge)
                        Text("Record : ${whiteStreak.maxDays} j", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("🥗 Sans viande", style = MaterialTheme.typography.labelMedium)
                        Text("${noMeatStreak.currentDays} j", style = MaterialTheme.typography.titleLarge)
                        Text("Record : ${noMeatStreak.maxDays} j", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Mode selector
        Text("Période d'analyse", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedControl(
            options = TrendViewMode.values().map { it to it.label },
            selected = selectedMode,
            onSelected = { selectedMode = it }
        )

        // Metric selector
        Text("Métrique affichée", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedControl(
            options = TrendMetric.values().map { it to it.label },
            selected = selectedMetric,
            onSelected = { selectedMetric = it }
        )

        if (userPrefs.imputeMissingMeals) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ℹ️ Imputation active : les repas manquants sont automatiquement complétés avec votre moyenne des 30 derniers jours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        when (selectedMode) {
            TrendViewMode.LAST_7_DAYS, TrendViewMode.LAST_30_DAYS -> {
                val daysCount = if (selectedMode == TrendViewMode.LAST_7_DAYS) 7L else 30L
                val startEpoch = remember(selectedMode, today) {
                    today.minusDays(daysCount - 1).toEpochDay()
                }
                val periodMeals = remember(meals, startEpoch) {
                    meals.filter { it.dateEpochDay >= startEpoch }
                }
                SummaryAndDailyChart(
                    title = "Total sur les ${selectedMode.label}",
                    allMeals = meals,
                    periodMeals = periodMeals,
                    viewModel = viewModel,
                    imputeMissing = userPrefs.imputeMissingMeals,
                    daysCount = daysCount,
                    selectedMetric = selectedMetric,
                    startDate = today.minusDays(daysCount - 1),
                    endDate = today
                )
            }

            TrendViewMode.FULL_YEAR -> {
                val currentYear = today.year
                val yearMeals = remember(meals, currentYear) {
                    meals.filter {
                        val d = LocalDate.ofEpochDay(it.dateEpochDay)
                        d.year == currentYear
                    }
                }
                YearOverviewSection(
                    year = currentYear,
                    allMeals = meals,
                    yearMeals = yearMeals,
                    viewModel = viewModel,
                    imputeMissing = userPrefs.imputeMissingMeals,
                    selectedMetric = selectedMetric,
                    selectedMonth = selectedYearMonth,
                    onSelectMonth = { selectedYearMonth = it }
                )
            }
        }
    }
}

@Composable
fun SummaryAndDailyChart(
    title: String,
    allMeals: List<MealEntry>,
    periodMeals: List<MealEntry>,
    viewModel: MainViewModel,
    imputeMissing: Boolean,
    daysCount: Long,
    selectedMetric: TrendMetric,
    startDate: LocalDate,
    endDate: LocalDate
) {
    val (avgMealGrams, avgMealCo2) = remember(allMeals) {
        viewModel.get30DaysMealAverages(allMeals)
    }

    // Calcul journalier avec ou sans imputation
    val dailyValues = remember(periodMeals, daysCount, selectedMetric, startDate, viewModel, imputeMissing, avgMealGrams, avgMealCo2) {
        (0 until daysCount).map { offset ->
            val date = startDate.plusDays(offset)
            val epoch = date.toEpochDay()
            val dayMeals = periodMeals.filter { it.dateEpochDay == epoch }

            var dayGrams = dayMeals.sumOf { viewModel.getMealGrams(it) }
            var dayCo2 = dayMeals.sumOf { viewModel.getMealCo2(it) }

            if (imputeMissing) {
                // S'il manque midi ou soir, on ajoute la moyenne du repas
                val hasLunch = dayMeals.any { it.mealPeriod == MealPeriod.LUNCH }
                val hasDinner = dayMeals.any { it.mealPeriod == MealPeriod.DINNER }
                if (!hasLunch) {
                    dayGrams += avgMealGrams
                    dayCo2 += avgMealCo2
                }
                if (!hasDinner) {
                    dayGrams += avgMealGrams
                    dayCo2 += avgMealCo2
                }
            }

            val value = if (selectedMetric == TrendMetric.GRAMS) dayGrams.toFloat() else dayCo2.toFloat()
            val label = date.format(DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault()))
            Pair(label, value)
        }
    }

    val totalValue = dailyValues.sumOf { it.second.toDouble() }
    var selectedDayIndex by remember(startDate, daysCount) { mutableStateOf<Int?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            val mainText = if (selectedMetric == TrendMetric.GRAMS) {
                "${totalValue.toInt()} g de viande"
            } else {
                "${String.format(Locale.getDefault(), "%.2f", totalValue)} kg CO2e"
            }
            Text(mainText, style = MaterialTheme.typography.headlineMedium)
            val avgText = if (selectedMetric == TrendMetric.GRAMS) {
                "${(totalValue / daysCount).toInt()} g / jour"
            } else {
                "${String.format(Locale.getDefault(), "%.2f", totalValue / daysCount)} kg CO2e / jour"
            }
            Text("Moyenne : $avgText", style = MaterialTheme.typography.bodyMedium)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Évolution quotidienne (${selectedMetric.unit})", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))

            DailyBarChart(
                data = dailyValues,
                unitLabel = if (selectedMetric == TrendMetric.GRAMS) "g" else "kg",
                isDecimal = selectedMetric == TrendMetric.CO2,
                selectedIndex = selectedDayIndex,
                onBarClick = { idx -> selectedDayIndex = if (selectedDayIndex == idx) null else idx },
                primaryColor = MaterialTheme.colorScheme.primary,
                selectedColor = MaterialTheme.colorScheme.tertiary,
                axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
        }
    }

    // Détail des repas pour le jour sélectionné
    selectedDayIndex?.let { index ->
        val selectedDate = startDate.plusDays(index.toLong())
        val dayMeals = periodMeals.filter { it.dateEpochDay == selectedDate.toEpochDay() }
        val dayFormatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH) }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Repas du ${selectedDate.format(dayFormatter)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (dayMeals.isEmpty()) {
                    Text(
                        text = "Aucun repas renseigné pour ce jour.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                } else {
                    dayMeals.forEach { meal ->
                        val grams = viewModel.getMealGrams(meal).toInt()
                        val co2 = String.format(Locale.getDefault(), "%.2f", viewModel.getMealCo2(meal))
                        val desc = if (meal.meatType == MeatType.NONE) {
                            "Sans viande"
                        } else {
                            "${meal.meatType.label.substringBefore(" ")} (${meal.portion.label.substringBefore(" ")})"
                        }
                        val noteSuffix = if (meal.note.isNotBlank()) " — \"${meal.note}\"" else ""
                        Text(
                            text = "• ${meal.mealPeriod.label} : $desc • ${grams}g ($co2 kg CO2e)$noteSuffix",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }

    MealTypeDistributionCard(meals = periodMeals)
}

@Composable
fun YearOverviewSection(
    year: Int,
    allMeals: List<MealEntry>,
    yearMeals: List<MealEntry>,
    viewModel: MainViewModel,
    imputeMissing: Boolean,
    selectedMetric: TrendMetric,
    selectedMonth: YearMonth,
    onSelectMonth: (YearMonth) -> Unit
) {
    val (avgMealGrams, avgMealCo2) = remember(allMeals) {
        viewModel.get30DaysMealAverages(allMeals)
    }

    val monthlyData = (1..12).map { m ->
        val ym = YearMonth.of(year, m)
        val mMeals = yearMeals.filter {
            val d = LocalDate.ofEpochDay(it.dateEpochDay)
            d.year == year && d.monthValue == m
        }

        var mGrams = mMeals.sumOf { viewModel.getMealGrams(it) }
        var mCo2 = mMeals.sumOf { viewModel.getMealCo2(it) }

        if (imputeMissing) {
            val daysInMonth = ym.lengthOfMonth()
            for (d in 1..daysInMonth) {
                val epoch = ym.atDay(d).toEpochDay()
                val dayMeals = mMeals.filter { it.dateEpochDay == epoch }
                if (!dayMeals.any { it.mealPeriod == MealPeriod.LUNCH }) {
                    mGrams += avgMealGrams
                    mCo2 += avgMealCo2
                }
                if (!dayMeals.any { it.mealPeriod == MealPeriod.DINNER }) {
                    mGrams += avgMealGrams
                    mCo2 += avgMealCo2
                }
            }
        }

        val value = if (selectedMetric == TrendMetric.GRAMS) mGrams.toFloat() else mCo2.toFloat()
        Triple(ym, ym.month.getDisplayName(TextStyle.SHORT, Locale.FRENCH), value)
    }

    val totalYearValue = monthlyData.sumOf { it.third.toDouble() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Bilan de l'année $year", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            val mainText = if (selectedMetric == TrendMetric.GRAMS) {
                "${totalYearValue.toInt()} g de viande"
            } else {
                "${String.format(Locale.getDefault(), "%.2f", totalYearValue)} kg CO2e"
            }
            Text(mainText, style = MaterialTheme.typography.headlineMedium)
            val avgMonthText = if (selectedMetric == TrendMetric.GRAMS) {
                "${(totalYearValue / 12.0).toInt()} g / mois en moyenne"
            } else {
                "${String.format(Locale.getDefault(), "%.2f", totalYearValue / 12.0)} kg CO2e / mois en moyenne"
            }
            Text(avgMonthText, style = MaterialTheme.typography.bodyMedium)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Moyennes mensuelles en $year (touchez un mois)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(12.dp))

            InteractiveBarChart(
                items = monthlyData.map { it.second to it.third },
                unitLabel = if (selectedMetric == TrendMetric.GRAMS) "g" else "kg",
                isDecimal = selectedMetric == TrendMetric.CO2,
                selectedIndex = selectedMonth.monthValue - 1,
                onBarClick = { index -> onSelectMonth(YearMonth.of(year, index + 1)) },
                primaryColor = MaterialTheme.colorScheme.primary,
                selectedColor = MaterialTheme.colorScheme.tertiary,
                axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
        }
    }

    val monthName = selectedMonth.month.getDisplayName(TextStyle.FULL, Locale.FRENCH).replaceFirstChar { it.uppercase() }
    val monthMeals = remember(yearMeals, selectedMonth) {
        yearMeals.filter {
            val d = LocalDate.ofEpochDay(it.dateEpochDay)
            d.year == selectedMonth.year && d.monthValue == selectedMonth.monthValue
        }
    }

    SummaryAndDailyChart(
        title = "Détail de $monthName ${selectedMonth.year}",
        allMeals = allMeals,
        periodMeals = monthMeals,
        viewModel = viewModel,
        imputeMissing = imputeMissing,
        daysCount = selectedMonth.lengthOfMonth().toLong(),
        selectedMetric = selectedMetric,
        startDate = selectedMonth.atDay(1),
        endDate = selectedMonth.atEndOfMonth()
    )
}

private fun formatAxisValue(value: Float, isDecimal: Boolean, unitLabel: String): String {
    return if (isDecimal) {
        "${String.format(Locale.getDefault(), "%.1f", value)} $unitLabel"
    } else {
        "${value.toInt()} $unitLabel"
    }
}

@Composable
fun InteractiveBarChart(
    items: List<Pair<String, Float>>,
    unitLabel: String,
    isDecimal: Boolean,
    selectedIndex: Int,
    onBarClick: (Int) -> Unit,
    primaryColor: Color,
    selectedColor: Color,
    axisColor: Color,
    modifier: Modifier = Modifier
) {
    val maxValue = (items.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(1f)

    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatAxisValue(maxValue, isDecimal, unitLabel), style = MaterialTheme.typography.labelSmall)
                Text(formatAxisValue(maxValue / 2f, isDecimal, unitLabel), style = MaterialTheme.typography.labelSmall)
                Text("0 $unitLabel", style = MaterialTheme.typography.labelSmall)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(items) {
                        detectTapGestures { offset ->
                            val count = items.size
                            if (count > 0) {
                                val slotWidth = size.width / count
                                val clickedIndex = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                                onBarClick(clickedIndex)
                            }
                        }
                    }
            ) {
                // Horizontal grid lines & axes
                drawLine(axisColor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                drawLine(axisColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.dp.toPx())
                drawLine(axisColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.5.dp.toPx())
                drawLine(axisColor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1.5.dp.toPx())

                val count = items.size
                val spaceBetween = 4.dp.toPx()
                val totalSpacing = spaceBetween * (count - 1)
                val barWidth = (size.width - totalSpacing) / count

                items.forEachIndexed { index, (_, value) ->
                    val barHeight = (value / maxValue) * size.height
                    val left = index * (barWidth + spaceBetween)
                    val top = size.height - barHeight
                    val color = if (index == selectedIndex) selectedColor else primaryColor

                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items.forEachIndexed { index, (label, _) ->
                Text(
                    text = label.take(1).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == selectedIndex) selectedColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { onBarClick(index) }
                        }
                )
            }
        }
    }
}

@Composable
fun MealTypeDistributionCard(meals: List<MealEntry>) {
    val redCount = meals.count { it.meatType == MeatType.RED }
    val whiteCount = meals.count { it.meatType == MeatType.WHITE }
    val noneCount = meals.count { it.meatType == MeatType.NONE }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Répartition des repas renseignés", style = MaterialTheme.typography.titleMedium)
            Text("🥩 Viande rouge : $redCount repas")
            Text("🍗 Viande blanche / Poisson : $whiteCount repas")
            Text("🥗 Sans viande : $noneCount repas")
        }
    }
}

@Composable
fun DailyBarChart(
    data: List<Pair<String, Float>>,
    unitLabel: String,
    isDecimal: Boolean,
    selectedIndex: Int?,
    onBarClick: (Int) -> Unit,
    primaryColor: Color,
    selectedColor: Color,
    axisColor: Color,
    modifier: Modifier = Modifier
) {
    val maxValue = (data.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(1f)

    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(formatAxisValue(maxValue, isDecimal, unitLabel), style = MaterialTheme.typography.labelSmall)
                Text(formatAxisValue(maxValue / 2f, isDecimal, unitLabel), style = MaterialTheme.typography.labelSmall)
                Text("0 $unitLabel", style = MaterialTheme.typography.labelSmall)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(data) {
                        detectTapGestures { offset ->
                            val count = data.size
                            if (count > 0) {
                                val slotWidth = size.width / count
                                val clickedIndex = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                                onBarClick(clickedIndex)
                            }
                        }
                    }
            ) {
                // Horizontal grid lines & axes
                drawLine(axisColor, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                drawLine(axisColor, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.dp.toPx())
                drawLine(axisColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.5.dp.toPx())
                drawLine(axisColor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1.5.dp.toPx())

                val barCount = data.size
                val spaceBetween = (if (barCount > 15) 1.5.dp else 4.dp).toPx()
                val totalSpacing = spaceBetween * (barCount - 1)
                val barWidth = (size.width - totalSpacing) / barCount

                data.forEachIndexed { index, (_, value) ->
                    val barHeight = (value / maxValue) * size.height
                    val left = index * (barWidth + spaceBetween)
                    val top = size.height - barHeight
                    val color = if (index == selectedIndex) selectedColor else primaryColor

                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(data.firstOrNull()?.first ?: "", style = MaterialTheme.typography.labelSmall)
            if (data.size > 2) {
                Text(data[data.size / 2].first, style = MaterialTheme.typography.labelSmall)
            }
            Text(data.lastOrNull()?.first ?: "", style = MaterialTheme.typography.labelSmall)
        }
    }
}
