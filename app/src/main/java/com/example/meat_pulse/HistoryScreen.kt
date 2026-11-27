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
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val meals by viewModel.allMeals.collectAsState()
    var mealToEdit by remember { mutableStateOf<MealEntry?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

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
                MealCard(
                    meal = meal,
                    dateStr = dateFormat.format(Date(meal.timestamp)),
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
fun MealCard(meal: MealEntry, dateStr: String, onClick: () -> Unit) {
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
                Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(2.dp))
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

@Composable
fun EditMealDialog(
    meal: MealEntry,
    onDismiss: () -> Unit,
    onSave: (MealEntry) -> Unit,
    onDelete: () -> Unit
) {
    var meatType by remember { mutableStateOf(meal.meatType) }
    var portion by remember { mutableStateOf(meal.portion) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier le repas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Type de viande", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedControl(
                    options = MeatType.values().map { it to it.label.substringBefore(" ") },
                    selected = meatType,
                    onSelected = { meatType = it }
                )

                if (meatType != MeatType.NONE) {
                    Text("Portion", style = MaterialTheme.typography.labelLarge)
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
