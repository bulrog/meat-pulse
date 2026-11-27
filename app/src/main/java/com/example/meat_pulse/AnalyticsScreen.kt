package com.example.meat_pulse

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class TrendMetric(val label: String, val unit: String) {
    GRAMS("Grammes de viande", "g"),
    CO2("Empreinte carbone", "kg CO2e")
}

enum class TrendPeriod(val label: String, val days: Long) {
    LAST_7_DAYS("7 jours", 7),
    LAST_30_DAYS("30 jours", 30)
}

@Composable
fun AnalyticsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val meals by viewModel.allMeals.collectAsState()
    var selectedMetric by remember { mutableStateOf(TrendMetric.GRAMS) }
    var selectedPeriod by remember { mutableStateOf(TrendPeriod.LAST_7_DAYS) }

    val today = remember { LocalDate.now() }
    val startDayEpoch = remember(selectedPeriod, today) {
        today.minusDays(selectedPeriod.days - 1).toEpochDay()
    }

    // Filtrer les repas sur la période choisie
    val periodMeals = remember(meals, startDayEpoch) {
        meals.filter { it.dateEpochDay >= startDayEpoch }
    }

    val totalGrams = periodMeals.sumOf { it.grams }
    val totalCo2 = periodMeals.sumOf { it.co2Kg }
    val redMeatMealsCount = periodMeals.count { it.meatType == MeatType.RED }
    val whiteMeatMealsCount = periodMeals.count { it.meatType == MeatType.WHITE }
    val vegMealsCount = periodMeals.count { it.meatType == MeatType.NONE }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Sélecteur de période
        Text("Période d'analyse", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedControl(
            options = TrendPeriod.values().map { it to it.label },
            selected = selectedPeriod,
            onSelected = { selectedPeriod = it }
        )

        // Sélecteur d'unité
        Text("Métrique affichée", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedControl(
            options = TrendMetric.values().map { it to it.label },
            selected = selectedMetric,
            onSelected = { selectedMetric = it }
        )

        // Résumé en chiffres
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Total sur les ${selectedPeriod.label} :",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                val mainValueText = if (selectedMetric == TrendMetric.GRAMS) {
                    "${totalGrams.toInt()} g de viande"
                } else {
                    "${String.format(Locale.getDefault(), "%.2f", totalCo2)} kg CO2e"
                }
                Text(
                    text = mainValueText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                val avgPerDay = if (selectedMetric == TrendMetric.GRAMS) {
                    "${(totalGrams / selectedPeriod.days).toInt()} g / jour"
                } else {
                    "${String.format(Locale.getDefault(), "%.2f", totalCo2 / selectedPeriod.days)} kg CO2e / jour"
                }
                Text(
                    text = "Moyenne : $avgPerDay",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        // Graphique en barres natif Compose
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Évolution (${selectedMetric.unit})",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Agrégation jour par jour
                val dailyValues = remember(periodMeals, selectedPeriod, selectedMetric, today) {
                    (0 until selectedPeriod.days).map { offset ->
                        val date = today.minusDays(selectedPeriod.days - 1 - offset)
                        val epoch = date.toEpochDay()
                        val dayMeals = periodMeals.filter { it.dateEpochDay == epoch }
                        val value = if (selectedMetric == TrendMetric.GRAMS) {
                            dayMeals.sumOf { it.grams }.toFloat()
                        } else {
                            dayMeals.sumOf { it.co2Kg }.toFloat()
                        }
                        val shortLabel = date.format(DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault()))
                        Pair(shortLabel, value)
                    }
                }

                DailyBarChart(
                    data = dailyValues,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            }
        }

        // Répartition des repas
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Répartition des repas", style = MaterialTheme.typography.titleMedium)
                Text("🥩 Viande rouge : $redMeatMealsCount repas")
                Text("🍗 Viande blanche : $whiteMeatMealsCount repas")
                Text("🥗 Sans viande : $vegMealsCount repas")
            }
        }
    }
}

@Composable
fun DailyBarChart(
    data: List<Pair<String, Float>>,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val maxValue = (data.maxOfOrNull { it.second } ?: 0f).coerceAtLeast(1f)

    Column(modifier = modifier) {
        Canvas(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val barCount = data.size
            val spaceBetween = 4.dp.toPx()
            val totalSpacing = spaceBetween * (barCount - 1)
            val barWidth = (size.width - totalSpacing) / barCount

            data.forEachIndexed { index, (_, value) ->
                val barHeight = (value / maxValue) * size.height
                val left = index * (barWidth + spaceBetween)
                val top = size.height - barHeight

                drawRect(
                    color = primaryColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Étiquettes simplifiées : premier et dernier jour
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(data.firstOrNull()?.first ?: "", style = MaterialTheme.typography.labelSmall)
            Text(data.lastOrNull()?.first ?: "", style = MaterialTheme.typography.labelSmall)
        }
    }
}
