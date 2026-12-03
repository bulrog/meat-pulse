package com.example.meat_pulse

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.meat_pulse.ui.theme.MeatpulseTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val prefs = PreferencesManager.loadPreferences(newBase)
        val lang = prefs.appLanguage
        if (lang == "fr" || lang == "en") {
            val locale = Locale(lang)
            Locale.setDefault(locale)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            super.attachBaseContext(newBase.createConfigurationContext(config))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = MainViewModel.getDatabase(applicationContext)
        val viewModel = MainViewModel(db.mealDao(), applicationContext)

        setContent {
            MeatpulseTheme {
                MainAppScaffold(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(viewModel: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val title = when (selectedTab) {
        0 -> stringResource(R.string.title_entry)
        1 -> stringResource(R.string.title_history)
        2 -> stringResource(R.string.title_trends)
        else -> stringResource(R.string.title_settings)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text(stringResource(R.string.tab_entry)) },
                    icon = { Text("➕") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text(stringResource(R.string.tab_history)) },
                    icon = { Text("📋") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text(stringResource(R.string.tab_trends)) },
                    icon = { Text("📊") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    label = { Text(stringResource(R.string.tab_settings)) },
                    icon = { Text("⚙️") }
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { padding ->
        when (selectedTab) {
            0 -> QuickEntryScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(padding)
            )
            1 -> HistoryScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(padding)
            )
            2 -> AnalyticsScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(padding)
            )
            3 -> SettingsScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(padding)
            )
        }
    }
}
