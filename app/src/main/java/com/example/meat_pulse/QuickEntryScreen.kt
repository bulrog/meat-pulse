package com.example.meat_pulse

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var selectedMeat by remember { mutableStateOf(MeatType.WHITE) }
    var selectedPortion by remember { mutableStateOf(Portion.MEDIUM) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meat Pulse - Nouveau repas") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Type de viande
            Text("1. Type de viande", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedControl(
                options = MeatType.values().map { it to it.label.substringBefore(" ") },
                selected = selectedMeat,
                onSelected = { selectedMeat = it }
            )

            // Section 2: Portion (masquée si "Aucune")
            if (selectedMeat != MeatType.NONE) {
                Text("2. Portion", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedControl(
                    options = Portion.values().map { it to "${it.label.substringBefore(" ")} (${it.grams.toInt()}g)" },
                    selected = selectedPortion,
                    onSelected = { selectedPortion = it }
                )
            }

            // Estimation instantanée
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val grams = if (selectedMeat == MeatType.NONE) 0.0 else selectedPortion.grams
                    val co2 = (grams / 1000.0) * selectedMeat.co2PerKg
                    Text("Impact estimé :", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${grams.toInt()} g de viande  •  ${String.format(Locale.getDefault(), "%.2f", co2)} kg CO2e",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bouton de validation
            Button(
                onClick = {
                    viewModel.saveMeal(selectedMeat, selectedPortion) {
                        snackbarMessage = "Repas enregistré !"
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Enregistrer ce repas")
            }
        }
    }
}

@Composable
fun <T> SingleChoiceSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (option, label) ->
            val isSelected = option == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelected(option) },
                label = { Text(label) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
