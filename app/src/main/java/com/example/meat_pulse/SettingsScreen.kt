package com.example.meat_pulse

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

data class HelpDialogInfo(
    val title: String,
    val explanation: String,
    val sourceName: String,
    val sourceUrl: String
)

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meat_pulse_settings", Context.MODE_PRIVATE) }
    val userPrefs by viewModel.userPreferences.collectAsState()

    var remindersEnabled by remember { mutableStateOf(prefs.getBoolean("reminders_enabled", false)) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    var helpDialogInfo by remember { mutableStateOf<HelpDialogInfo?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    var whiteSmall by remember(userPrefs) { mutableStateOf(userPrefs.whiteSmallGrams.toInt().toString()) }
    var whiteMedium by remember(userPrefs) { mutableStateOf(userPrefs.whiteMediumGrams.toInt().toString()) }
    var whiteLarge by remember(userPrefs) { mutableStateOf(userPrefs.whiteLargeGrams.toInt().toString()) }
    var whiteCo2 by remember(userPrefs) { mutableStateOf(userPrefs.whiteCo2PerKg.toString()) }

    var redSmall by remember(userPrefs) { mutableStateOf(userPrefs.redSmallGrams.toInt().toString()) }
    var redMedium by remember(userPrefs) { mutableStateOf(userPrefs.redMediumGrams.toInt().toString()) }
    var redLarge by remember(userPrefs) { mutableStateOf(userPrefs.redLargeGrams.toInt().toString()) }
    var redCo2 by remember(userPrefs) { mutableStateOf(userPrefs.redCo2PerKg.toString()) }

    var imputeMissing by remember(userPrefs) { mutableStateOf(userPrefs.imputeMissingMeals) }
    var customSound by remember(userPrefs) { mutableStateOf(userPrefs.customSoundEnabled) }
    var notificationVolume by remember(userPrefs) { mutableFloatStateOf(userPrefs.notificationVolume) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            remindersEnabled = true
            prefs.edit().putBoolean("reminders_enabled", true).apply()
            ReminderWorker.scheduleAllReminders(context, lunchHour = 12, dinnerHour = 20)
            snackbarMessage = "Rappels activés pour 12h00 et 20h00 !"
        } else {
            remindersEnabled = false
            prefs.edit().putBoolean("reminders_enabled", false).apply()
            snackbarMessage = "Permission de notification refusée."
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            viewModel.exportJournalToUri(it) { count, error ->
                snackbarMessage = if (error == null) {
                    "$count repas exportés avec succès !"
                } else {
                    "Erreur d'export : $error"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            pendingImportUri = it
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    // Modal d'aide avec lien web
    helpDialogInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { helpDialogInfo = null },
            title = { Text(info.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(info.explanation, style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.sourceUrl))
                                context.startActivity(intent)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🔗 Source : ${info.sourceName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { helpDialogInfo = null }) {
                    Text(stringResource(R.string.understood))
                }
            }
        )
    }

    // Confirmation avant import (écrasement des doublons Midi/Soir)
    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = {
                Text(stringResource(R.string.import_confirm_msg))
            },
            confirmButton = {
                Button(onClick = {
                    val targetUri = uri
                    pendingImportUri = null
                    viewModel.importJournalFromUri(targetUri) { count, error ->
                        snackbarMessage = if (error == null) {
                            context.getString(R.string.import_success, count)
                        } else {
                            context.getString(R.string.import_error, error)
                        }
                    }
                }) {
                    Text(stringResource(R.string.import_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 0: Langue
            Text(stringResource(R.string.section_language), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedControl(
                options = listOf(
                    "system" to stringResource(R.string.lang_system),
                    "fr" to stringResource(R.string.lang_fr),
                    "en" to stringResource(R.string.lang_en)
                ),
                selected = userPrefs.appLanguage,
                onSelected = { newLang ->
                    if (newLang != userPrefs.appLanguage) {
                        viewModel.updatePreferences(userPrefs.copy(appLanguage = newLang))
                        (context as? Activity)?.recreate()
                    }
                }
            )

            // Section 1: Notifications
            Text(stringResource(R.string.section_notifications), style = MaterialTheme.typography.titleMedium)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.daily_reminders), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.daily_reminders_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Switch(
                            checked = remindersEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val hasPermission = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!hasPermission) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            return@Switch
                                        }
                                    }
                                    remindersEnabled = true
                                    prefs.edit().putBoolean("reminders_enabled", true).apply()
                                    ReminderWorker.scheduleAllReminders(context, lunchHour = 12, dinnerHour = 20)
                                    snackbarMessage = context.getString(R.string.reminders_enabled_msg)
                                } else {
                                    remindersEnabled = false
                                    prefs.edit().putBoolean("reminders_enabled", false).apply()
                                    ReminderWorker.cancelAllReminders(context)
                                    snackbarMessage = context.getString(R.string.reminders_disabled_msg)
                                }
                            }
                        )
                    }

                    HorizontalDivider()

                    // Switch pour le son YumYum
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.custom_sound), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.custom_sound_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Switch(
                            checked = customSound,
                            onCheckedChange = { enabled ->
                                customSound = enabled
                                viewModel.updatePreferences(userPrefs.copy(customSoundEnabled = enabled))
                                snackbarMessage = context.getString(if (enabled) R.string.sound_enabled_msg else R.string.sound_disabled_msg)
                            }
                        )
                    }

                    if (customSound) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.sound_volume_label, (notificationVolume * 100).toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = notificationVolume,
                                onValueChange = { notificationVolume = it },
                                onValueChangeFinished = {
                                    viewModel.updatePreferences(userPrefs.copy(notificationVolume = notificationVolume))
                                },
                                valueRange = 0f..3f
                            )
                        }
                    }

                    // Bouton tester la notification immédiatement
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!hasPermission) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@OutlinedButton
                                }
                            }
                            ReminderWorker.triggerTestNotification(context)
                            snackbarMessage = context.getString(R.string.test_notification_sent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.test_notification))
                    }

                    // Crédit de l'auteur du son
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://freesound.org/people/Larakaa/sounds/503492/"))
                                context.startActivity(intent)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.sound_credit),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Section 2: Viande Blanche / Poisson
            Text(stringResource(R.string.section_white_meat), style = MaterialTheme.typography.titleMedium)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.portions_grams_label), style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = context.getString(R.string.help_white_portions_title),
                                    explanation = context.getString(R.string.help_white_portions_desc),
                                    sourceName = "Manger Bouger (Santé Publique France)",
                                    sourceUrl = "https://www.mangerbouger.fr"
                                )
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Text("❓", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = whiteSmall,
                            onValueChange = { whiteSmall = it },
                            label = { Text(stringResource(R.string.portion_small_g)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = whiteMedium,
                            onValueChange = { whiteMedium = it },
                            label = { Text(stringResource(R.string.portion_medium_g)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = whiteLarge,
                            onValueChange = { whiteLarge = it },
                            label = { Text(stringResource(R.string.portion_large_g)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.emission_factor_label), style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = context.getString(R.string.help_white_co2_title),
                                    explanation = context.getString(R.string.help_white_co2_desc),
                                    sourceName = "Base Agribalyse / ADEME",
                                    sourceUrl = "https://agribalyse.ademe.fr"
                                )
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Text("❓", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    OutlinedTextField(
                        value = whiteCo2,
                        onValueChange = { whiteCo2 = it },
                        label = { Text(stringResource(R.string.emission_factor_field)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 3: Viande Rouge
            Text(stringResource(R.string.section_red_meat), style = MaterialTheme.typography.titleMedium)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.portions_grams_label), style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = context.getString(R.string.help_red_portions_title),
                                    explanation = context.getString(R.string.help_red_portions_desc),
                                    sourceName = "Santé Publique France",
                                    sourceUrl = "https://www.santepubliquefrance.fr"
                                )
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Text("❓", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = redSmall,
                            onValueChange = { redSmall = it },
                            label = { Text(stringResource(R.string.portion_small_g)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = redMedium,
                            onValueChange = { redMedium = it },
                            label = { Text(stringResource(R.string.portion_medium_g)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = redLarge,
                            onValueChange = { redLarge = it },
                            label = { Text(stringResource(R.string.portion_large_g)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.emission_factor_label), style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = context.getString(R.string.help_red_co2_title),
                                    explanation = context.getString(R.string.help_red_co2_desc),
                                    sourceName = "Our World in Data / Poore & Nemecek",
                                    sourceUrl = "https://ourworldindata.org"
                                )
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Text("❓", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    OutlinedTextField(
                        value = redCo2,
                        onValueChange = { redCo2 = it },
                        label = { Text(stringResource(R.string.emission_factor_field)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 4: Imputation des repas manquants
            Text(stringResource(R.string.section_data_trends), style = MaterialTheme.typography.titleMedium)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.impute_missing_title), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.impute_missing_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Switch(
                            checked = imputeMissing,
                            onCheckedChange = { imputeMissing = it }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text(stringResource(R.string.backup_transfer_title), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("meat_pulse_backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.btn_export))
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.btn_import))
                        }
                    }
                }
            }

            // Boutons Enregistrer & Réinitialiser
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val defaultPrefs = UserPreferences()
                        viewModel.updatePreferences(defaultPrefs)
                        snackbarMessage = context.getString(R.string.defaults_restored)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.defaults))
                }

                Button(
                    onClick = {
                        val updated = UserPreferences(
                            whiteSmallGrams = whiteSmall.toFloatOrNull() ?: 70f,
                            whiteMediumGrams = whiteMedium.toFloatOrNull() ?: 125f,
                            whiteLargeGrams = whiteLarge.toFloatOrNull() ?: 200f,
                            whiteCo2PerKg = whiteCo2.toFloatOrNull() ?: 6.0f,

                            redSmallGrams = redSmall.toFloatOrNull() ?: 70f,
                            redMediumGrams = redMedium.toFloatOrNull() ?: 125f,
                            redLargeGrams = redLarge.toFloatOrNull() ?: 200f,
                            redCo2PerKg = redCo2.toFloatOrNull() ?: 27.0f,

                            imputeMissingMeals = imputeMissing,
                            customSoundEnabled = customSound,
                            notificationVolume = notificationVolume,
                            appLanguage = userPrefs.appLanguage
                        )
                        viewModel.updatePreferences(updated)
                        snackbarMessage = context.getString(R.string.settings_saved)
                    },
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text(stringResource(R.string.save))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(16.dp))
    }
}
