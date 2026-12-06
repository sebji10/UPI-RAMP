package com.ipn.upiicsa.upiramp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.LatLng
import com.ipn.upiicsa.upiramp.data.local.AppDatabase
import com.ipn.upiicsa.upiramp.data.preferences.UserPreferences
import com.ipn.upiicsa.upiramp.data.repository.RampRepository
import com.ipn.upiicsa.upiramp.ui.map.MapViewModel
import com.ipn.upiicsa.upiramp.ui.map.UpiicsaMapScreen
import com.ipn.upiicsa.upiramp.ui.report.ReportRampScreen
import com.ipn.upiicsa.upiramp.ui.report.ReportRampViewModel
import com.ipn.upiicsa.upiramp.ui.theme.UPIRAMPTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = RampRepository(database.rampDao())
        val preferences = UserPreferences(applicationContext)

        setContent {
            val mapViewModel: MapViewModel = viewModel(
                factory = remember { MapViewModel.Factory(repository, preferences) }
            )
            val uiState by mapViewModel.uiState.collectAsState()

            var isReportingRamp by rememberSaveable { mutableStateOf(false) }
            var reportInitialLocation by remember { mutableStateOf<LatLng?>(null) }

            UPIRAMPTheme(highContrast = uiState.highContrast) {
                if (isReportingRamp) {
                    val nextCode = "R-${uiState.ramps.size + 1}"
                    val reportViewModel: ReportRampViewModel = viewModel(
                        key = nextCode,
                        factory = remember(reportInitialLocation, nextCode) {
                            ReportRampViewModel.Factory(
                                repository = repository,
                                initialLocation = reportInitialLocation,
                                nextRampCode = nextCode
                            )
                        }
                    )

                    ReportRampScreen(
                        viewModel = reportViewModel,
                        onNavigateBack = { isReportingRamp = false },
                        onRampSaved = { savedCode ->
                            isReportingRamp = false
                            Toast.makeText(
                                this,
                                "Rampa $savedCode guardada localmente y agregada al mapa",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                } else {
                    UpiicsaMapScreen(
                        viewModel = mapViewModel,
                        onOpenNewRampReport = { currentUserLatLng ->
                            reportInitialLocation = currentUserLatLng
                            isReportingRamp = true
                        }
                    )
                }
            }
        }
    }
}