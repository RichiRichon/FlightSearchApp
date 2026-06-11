package com.dsm.g7.flightsearchapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.dsm.g7.flightsearchapp.data.local.AppDatabase
import com.dsm.g7.flightsearchapp.data.preferences.UserPreferencesRepository
import com.dsm.g7.flightsearchapp.ui.FlightSearchScreen
import com.dsm.g7.flightsearchapp.ui.FlightsViewModel
import com.dsm.g7.flightsearchapp.ui.theme.FlightSearchAppTheme

class MainActivity : ComponentActivity() {

    private val database by lazy { AppDatabase.getDatabase(applicationContext) }
    private val preferencesRepository by lazy {
        UserPreferencesRepository(applicationContext)
    }

    private val viewModel: FlightsViewModel by viewModels {
        FlightsViewModel.Factory(
            airportDao = database.airportDao(),
            favoriteDao = database.favoriteDao(),
            preferencesRepository = preferencesRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FlightSearchAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FlightSearchScreen(viewModel = viewModel)
                }
            }
        }
    }
}