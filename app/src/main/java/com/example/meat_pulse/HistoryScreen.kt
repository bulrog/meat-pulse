package com.example.meat_pulse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

sealed class HistoryListItem {
    data class Logged(val meal: MealEntry) : HistoryListItem()
    data class Missing(val dateEpochDay: Long, val period: MealPeriod) : HistoryListItem()
}

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val meals by viewModel.allMeals.collectAsState()
    val userPrefs by viewModel.userPreferences.collectAsState()
    var mealToEdit by remember { mutableStateOf<MealEntry?>(null) }
    var missingToCreate by remember { mutableStateOf<Pair<LocalDate, MealPeriod>?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH) }

    val historyItems = remember(meals) {
        val today = LocalDate.now()
        val currentHour = LocalTime.now().hour

        val minEpochDay = meals.minOfOrNull { it.dateEpochDay } ?: today.minusDays(6).toEpochDay()
        val oldestDate = LocalDate.ofEpochDay(minEpochDay)

        val existingMealsMap = meals.groupBy { it.dateEpochDay to it.mealPeriod }
        val items = mutableListOf<HistoryListItem>()

        var cursor = today
        while (!cursor.isBefore(oldestDate)) {
            val epoch = cursor.toEpochDay()
            val isToday = cursor.isEqual(today)

            val dinnerLogged = existingMealsMap[epoch to MealPeriod.DINNER]
            if (!dinnerLogged.isNullOrEmpty()) {
                dinnerLogged.forEach { items.add(HistoryListItem.Logged(it)) }
            } else if (!isToday || currentHour >= 20) {
                items.add(HistoryListItem.Missing(epoch, MealPeriod.DINNER))
            }

            val lunchLogged = existingMealsMap[epoch to MealPeriod.LUNCH]
            if (!lunchLogged.isNullOrEmpty()) {
                lunchLogged.forEach { items.add(HistoryListItem.Logged(it)) }
            } else if (!isToday || currentHour >= 13) {
                items.add(HistoryListItem.Missing(epoch, MealPeriod.LUNCH))
            }

            cursor = cursor.minusDays(1)
        }
        items
    }

    if (historyItems.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Aucun repas enregistré pour le moment.", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = historyItems,
                key = { item ->
                    when (item) {
                        is HistoryListItem.Logged -> "logged_${item.meal.id}"
                        is HistoryListItem.Missing -> "missing_${item.dateEpochDay}_${item.period.name}"
                    }
                }
            ) { item ->
                when (item) {
                    is HistoryListItem.Logged -> {
                        val date = LocalDate.ofEpochDay(item.meal.dateEpochDay)
                        val grams = viewModel.getMealGrams(item.meal)
                        val co2 = viewModel.getMealCo2(item.meal)
                        MealCard(
                            meal = item.meal,
                            grams = grams,
                            co2 = co2,
                            dateLabel = "${date.format(dateFormatter).replaceFirstChar { it.uppercase() }} • ${item.meal.mealPeriod.label}",
                            onClick = { mealToEdit = item.meal }
                        )
                    }
                    is HistoryListItem.Missing -> {
                        val date = LocalDate.ofEpochDay(item.dateEpochDay)
                        MissingMealCard(
                            dateLabel = "${date.format(dateFormatter).replaceFirstChar { it.uppercase() }} • ${item.period.label}",
                            onClick = { missingToCreate = Pair(date, item.period) }
                        )
                    }
                }
            }
        }
    }

    mealToEdit?.let { meal ->
        EditMealDialog(
            meal = meal,
            viewModel = viewModel,
            onDismiss = { mealToEdit = null },
            onSave = { updated ->
                viewModel.updateMeal(updated)
                mealToEdit = null
            },
            onDelete = {
                viewModel.deleteMeal(meal)
                mealToEdit = null
            }
        )
    }

    missingToCreate?.let { (date, period) ->
        CreateMissingMealDialog(
            date = date,
            period = period,
            viewModel = viewModel,
            onDismiss = { missingToCreate = null },
            onSave = { meatType, portion, note ->
                viewModel.saveMeal(date, period, meatType, portion, note)
                missingToCreate = null
            }
        )
    }
}

@Composable
fun MealCard(meal: MealEntry, grams: Double, co2: Double, dateLabel: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (meal.meatType == MeatType.NONE) "Repas sans viande" else "${meal.meatType.label.substringBefore(" ")} - ${meal.portion.label.substringBefore(" ")}",
                    style = MaterialTheme.typography.titleMedium
                )
                if (meal.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "💬 \"${meal.note}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${grams.toInt()} g", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${String.format(Locale.getDefault(), "%.2f", co2)} kg CO2e",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun MissingMealCard(dateLabel: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "⚠️ Repas non renseigné",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            FilledTonalButton(
                onClick = onClick,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Remplir")
            }
        }
    }
}

@Composable
fun CreateMissingMealDialog(
    date: LocalDate,
    period: MealPeriod,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSave: (MeatType, Portion, String) -> Unit
) {
    var meatType by remember { mutableStateOf(MeatType.NONE) }
    var portion by remember { mutableStateOf(Portion.MEDIUM) }
    var note by remember { mutableStateOf("") }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saisir le repas manquant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${date.format(shortDateFormatter).replaceFirstChar { it.uppercase() }} • ${period.label}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Text("Type de viande", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedControl(
                    options = MeatType.values().map { it to it.label.substringBefore(" ") },
                    selected = meatType,
                    onSelected = { meatType = it }
                )

                if (meatType != MeatType.NONE) {
                    Text("Portion", style = MaterialTheme.typography.labelMedium)
                    val portionOptions = Portion.values().map { p ->
                        val g = viewModel.getPortionGrams(meatType, p).toInt()
                        p to "${p.label.substringBefore(" ")} (${g}g)"
                    }
                    SingleChoiceSegmentedControl(
                        options = portionOptions,
                        selected = portion,
                        onSelected = { portion = it }
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Commentaire (optionnel)") },
                    placeholder = { Text("Ex: Poulet rôti...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(meatType, portion, note) }) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMealDialog(
    meal: MealEntry,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSave: (MealEntry) -> Unit,
    onDelete: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.ofEpochDay(meal.dateEpochDay)) }
    var selectedPeriod by remember { mutableStateOf(meal.mealPeriod) }
    var meatType by remember { mutableStateOf(meal.meatType) }
    var portion by remember { mutableStateOf(meal.portion) }
    var note by remember { mutableStateOf(meal.note) }
    var showDatePicker by remember { mutableStateOf(false) }

    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier le repas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Date : ${selectedDate.format(shortDateFormatter)}")
                }

                Text("Moment", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedControl(
                    options = MealPeriod.values().map { it to it.label },
                    selected = selectedPeriod,
                    onSelected = { selectedPeriod = it }
                )

                Text("Type de viande", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedControl(
                    options = MeatType.values().map { it to it.label.substringBefore(" ") },
                    selected = meatType,
                    onSelected = { meatType = it }
                )

                if (meatType != MeatType.NONE) {
                    Text("Portion", style = MaterialTheme.typography.labelMedium)
                    val portionOptions = Portion.values().map { p ->
                        val g = viewModel.getPortionGrams(meatType, p).toInt()
                        p to "${p.label.substringBefore(" ")} (${g}g)"
                    }
                    SingleChoiceSegmentedControl(
                        options = portionOptions,
                        selected = portion,
                        onSelected = { portion = it }
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Commentaire (optionnel)") },
                    placeholder = { Text("Ex: Plat préparé...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    meal.copy(
                        dateEpochDay = selectedDate.toEpochDay(),
                        mealPeriod = selectedPeriod,
                        meatType = meatType,
                        portion = if (meatType == MeatType.NONE) Portion.SMALL else portion,
                        note = note.trim()
                    )
                )
            }) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Supprimer")
                }
                TextButton(onClick = onDismiss) {
                    Text("Annuler")
                }
            }
        }
    )
}
