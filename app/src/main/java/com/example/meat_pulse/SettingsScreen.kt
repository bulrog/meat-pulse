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
                    Text("Compris")
                }
            }
        )
    }

    // Confirmation avant import (écrasement des doublons Midi/Soir)
    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("Confirmer l'import") },
            text = {
                Text("Les repas existants ayant la même date et le même moment (Midi/Soir) seront remplacés par ceux du fichier importé. Continuer ?")
            },
            confirmButton = {
                Button(onClick = {
                    val targetUri = uri
                    pendingImportUri = null
                    viewModel.importJournalFromUri(targetUri) { count, error ->
                        snackbarMessage = if (error == null) {
                            "$count repas importés (doublons remplacés) !"
                        } else {
                            "Erreur d'import : $error"
                        }
                    }
                }) {
                    Text("Écraser et importer")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text("Annuler")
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
                            Text("Rappels quotidiens", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Recevoir une notification à 12h00 et 20h00",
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
                                    snackbarMessage = "Rappels activés pour 12h00 et 20h00 !"
                                } else {
                                    remindersEnabled = false
                                    prefs.edit().putBoolean("reminders_enabled", false).apply()
                                    ReminderWorker.cancelAllReminders(context)
                                    snackbarMessage = "Rappels désactivés."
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
                            Text("Son personnalisé (Yum Yum)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Joue le son 'Yum Yum' lors de la notification",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Switch(
                            checked = customSound,
                            onCheckedChange = { enabled ->
                                customSound = enabled
                                viewModel.updatePreferences(userPrefs.copy(customSoundEnabled = enabled))
                                snackbarMessage = if (enabled) "Son Yum Yum activé !" else "Son standard rétabli."
                            }
                        )
                    }

                    if (customSound) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Volume du son : ${(notificationVolume * 100).toInt()}%",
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
                            snackbarMessage = "Notification de test envoyée (délai: 2s)..."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🔔 Tester la notification maintenant")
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
                            text = "🎵 Son par Larakaa sur Freesound (Licence CC)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Section 2: Viande Blanche / Poisson
            Text("🍗🐟 Viande Blanche / Poisson", style = MaterialTheme.typography.titleMedium)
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
                        Text("Portions en grammes", style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = "Portions de viande blanche / poisson",
                                    explanation = "Les repères nutritionnels de santé publique estiment généralement une portion adulte standard à ~100-125g (un filet de poulet, une escalope de porc ou un filet de poisson). Une portion réduite équivaut à ~70g, tandis qu'une grande portion avoisine 180-200g.",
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
                            label = { Text("Petite (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = whiteMedium,
                            onValueChange = { whiteMedium = it },
                            label = { Text("Moyenne (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = whiteLarge,
                            onValueChange = { whiteLarge = it },
                            label = { Text("Grande (g)") },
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
                        Text("Facteur d'émission", style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = "Empreinte CO2e (viande blanche / poisson)",
                                    explanation = "La volaille et le poisson émettent en moyenne 5 à 7 kg CO2e par kilo consommé, et le porc autour de 6 à 8 kg CO2e/kg. La moyenne standard retenue par défaut est de 6.0 kg CO2e/kg.",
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
                        label = { Text("Facteur d'émission (kg CO2e / kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 3: Viande Rouge
            Text("🥩 Viande Rouge (bœuf, agneau)", style = MaterialTheme.typography.titleMedium)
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
                        Text("Portions en grammes", style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = "Tailles des portions de viande rouge",
                                    explanation = "Les recommandations de santé publique conseillent de limiter la viande rouge à 500g par semaine (soit 3-4 portions de 120-150g). Une portion moyenne de steak haché ou pavé est de 125g, une petite part de ~70-80g et une entrecôte de ~200-250g.",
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
                            label = { Text("Petite (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = redMedium,
                            onValueChange = { redMedium = it },
                            label = { Text("Moyenne (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = redLarge,
                            onValueChange = { redLarge = it },
                            label = { Text("Grande (g)") },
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
                        Text("Facteur d'émission", style = MaterialTheme.typography.labelLarge)
                        IconButton(
                            onClick = {
                                helpDialogInfo = HelpDialogInfo(
                                    title = "Empreinte CO2e de la viande rouge",
                                    explanation = "En raison de la fermentation entérique des ruminants (méthane) et des besoins fourragers, le bœuf génère entre 25 et 35 kg CO2e par kilo de viande (voire jusqu'à 60-100 kg selon le mode d'élevage). La valeur moyenne française retenue par l'ADEME est de ~27.0 kg CO2e/kg.",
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
                        label = { Text("Facteur d'émission (kg CO2e / kg)") },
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
