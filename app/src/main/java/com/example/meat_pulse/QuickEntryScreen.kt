package com.example.meat_pulse

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedPeriod by remember {
        mutableStateOf(if (LocalTime.now().hour < 15) MealPeriod.LUNCH else MealPeriod.DINNER)
    }
    var selectedMeat by remember { mutableStateOf(MeatType.WHITE) }
    var selectedPortion by remember { mutableStateOf(Portion.MEDIUM) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val userPrefs by viewModel.userPreferences.collectAsState()
    val allMeals by viewModel.allMeals.collectAsState()

    val context = LocalContext.current
    var showOverwriteDialog by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    if (showOverwriteDialog) {
        val periodStr = stringResource(selectedPeriod.labelRes)
        AlertDialog(
            onDismissRequest = { showOverwriteDialog = false },
            title = { Text(stringResource(R.string.overwrite_meal_title)) },
            text = { Text(stringResource(R.string.overwrite_meal_msg, periodStr)) },
            confirmButton = {
                Button(onClick = {
                    showOverwriteDialog = false
                    viewModel.saveMeal(selectedDate, selectedPeriod, selectedMeat, selectedPortion, note, replaceExisting = true) {
                        snackbarMessage = context.getString(R.string.meal_saved, periodStr)
                        note = ""
                    }
                }) {
                    Text(stringResource(R.string.overwrite_meal_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverwriteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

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
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Choix Date & Période
            Text(stringResource(R.string.step_when), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1.3f)
                ) {
                    val label = when (selectedDate) {
                        LocalDate.now() -> stringResource(R.string.today)
                        LocalDate.now().minusDays(1) -> stringResource(R.string.yesterday)
                        else -> selectedDate.format(shortDateFormatter).replaceFirstChar { it.uppercase() }
                    }
                    Text(label)
                }
                SingleChoiceSegmentedControl(
                    options = MealPeriod.values().map { it to stringResource(it.labelRes) },
                    selected = selectedPeriod,
                    onSelected = { selectedPeriod = it },
                    modifier = Modifier.weight(1.2f)
                )
            }

            // 2. Choix Viande
            Text(stringResource(R.string.step_meat), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedControl(
                options = MeatType.values().map { it to stringResource(it.labelRes) },
                selected = selectedMeat,
                onSelected = { selectedMeat = it }
            )

            // 3. Choix Portion
            if (selectedMeat != MeatType.NONE) {
                Text(stringResource(R.string.step_portion), style = MaterialTheme.typography.titleMedium)
                val portionOptions = Portion.values().map { portion ->
                    val grams = viewModel.getPortionGrams(selectedMeat, portion).toInt()
                    portion to "${stringResource(portion.labelRes)} (${grams}g)"
                }
                SingleChoiceSegmentedControl(
                    options = portionOptions,
                    selected = selectedPortion,
                    onSelected = { selectedPortion = it }
                )
            }

            // 4. Commentaire optionnel
            Text(stringResource(R.string.step_note), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text(stringResource(R.string.note_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Estimation instantanée
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    val grams = viewModel.getPortionGrams(selectedMeat, selectedPortion)
                    val factor = PreferencesManager.getCo2PerKg(selectedMeat, userPrefs)
                    val co2 = (grams / 1000.0) * factor
                    Text(stringResource(R.string.estimated_impact), style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        stringResource(
                            R.string.impact_summary,
                            grams.toInt(),
                            String.format(Locale.getDefault(), "%.2f", co2)
                        ),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val exists = allMeals.any {
                        it.dateEpochDay == selectedDate.toEpochDay() && it.mealPeriod == selectedPeriod
                    }
                    if (exists) {
                        showOverwriteDialog = true
                    } else {
                        val periodStr = context.getString(selectedPeriod.labelRes)
                        viewModel.saveMeal(selectedDate, selectedPeriod, selectedMeat, selectedPortion, note) {
                            snackbarMessage = context.getString(R.string.meal_saved, periodStr)
                            note = ""
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(stringResource(R.string.save_meal))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun <T> SingleChoiceSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.selectableGroup(),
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
