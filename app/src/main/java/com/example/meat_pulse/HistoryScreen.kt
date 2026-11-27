package com.example.meat_pulse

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
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val meals by viewModel.allMeals.collectAsState()
    var mealToEdit by remember { mutableStateOf<MealEntry?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH) }

    if (meals.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Aucun repas enregistré pour le moment.", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(meals, key = { it.id }) { meal ->
                val date = LocalDate.ofEpochDay(meal.dateEpochDay)
                MealCard(
                    meal = meal,
                    dateLabel = "${date.format(dateFormatter).replaceFirstChar { it.uppercase() }} • ${meal.mealPeriod.label}",
                    onClick = { mealToEdit = meal }
                )
            }
        }
    }

    mealToEdit?.let { meal ->
        EditMealDialog(
            meal = meal,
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
}

@Composable
fun MealCard(meal: MealEntry, dateLabel: String, onClick: () -> Unit) {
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
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${meal.grams.toInt()} g", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "${String.format(Locale.getDefault(), "%.2f", meal.co2Kg)} kg CO2e",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMealDialog(
    meal: MealEntry,
    onDismiss: () -> Unit,
    onSave: (MealEntry) -> Unit,
    onDelete: () -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.ofEpochDay(meal.dateEpochDay)) }
    var selectedPeriod by remember { mutableStateOf(meal.mealPeriod) }
    var meatType by remember { mutableStateOf(meal.meatType) }
    var portion by remember { mutableStateOf(meal.portion) }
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
                // Choix Date & Midi/Soir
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
                    SingleChoiceSegmentedControl(
                        options = Portion.values().map { it to it.label.substringBefore(" ") },
                        selected = portion,
                        onSelected = { portion = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    meal.copy(
                        dateEpochDay = selectedDate.toEpochDay(),
                        mealPeriod = selectedPeriod,
                        meatType = meatType,
                        portion = if (meatType == MeatType.NONE) Portion.SMALL else portion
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
