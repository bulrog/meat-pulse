package com.example.meat_pulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.meat_pulse.ui.theme.MeatpulseTheme

class MainActivity : ComponentActivity() {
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
        0 -> "Meat Pulse - Saisie"
        1 -> "Meat Pulse - Historique"
        2 -> "Meat Pulse - Tendances"
        else -> "Meat Pulse - Réglages"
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
                    label = { Text("Saisie") },
                    icon = { Text("➕") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Historique") },
                    icon = { Text("📋") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Tendances") },
                    icon = { Text("📊") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    label = { Text("Réglages") },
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
