package com.ipn.upiicsa.upiramp.ui.report

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.ipn.upiicsa.upiramp.data.local.RampEntity
import com.ipn.upiicsa.upiramp.data.local.RampStatus
import com.ipn.upiicsa.upiramp.data.local.SyncStatus
import com.ipn.upiicsa.upiramp.data.local.UpiicsaBuildings
import com.ipn.upiicsa.upiramp.data.local.UpiicsaMapGeometry
import com.ipn.upiicsa.upiramp.data.repository.RampRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

data class ReportRampUiState(
    val rampCode: String = "R-30",
    val name: String = "",
    val availableBuildings: List<String> = UpiicsaBuildings.ALL.map { it.name },
    val buildingRef: String = UpiicsaBuildings.ALL.firstOrNull()?.name ?: "Edificio Ingeniería",
    val buildingSide: String = "Costado Norte",
    val status: RampStatus = RampStatus.BUENO,
    val description: String = "",
    val latitudeText: String = "",
    val longitudeText: String = "",
    val savedPhotoUri: String? = null,
    val isCompressingPhoto: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val buildingError: String? = null,
    val descriptionError: String? = null,
    val photoError: String? = null,
    val locationError: String? = null,
    val saveSuccess: Boolean = false
)

class ReportRampViewModel(
    private val repository: RampRepository,
    initialLocation: LatLng?,
    nextRampCode: String
) : ViewModel() {

    val allBuildings: List<String> = UpiicsaBuildings.ALL.map { it.name }

    private val startCoords = initialLocation ?: UpiicsaMapGeometry.CAMPUS_CENTER
    private val initialDetectedBuilding = UpiicsaBuildings.findNearestBuilding(startCoords).name

    private val _uiState = MutableStateFlow(
        ReportRampUiState(
            rampCode = nextRampCode,
            availableBuildings = allBuildings,
            buildingRef = initialDetectedBuilding,
            latitudeText = String.format(Locale.US, "%.6f", startCoords.latitude),
            longitudeText = String.format(Locale.US, "%.6f", startCoords.longitude)
        )
    )
    val uiState: StateFlow<ReportRampUiState> = _uiState.asStateFlow()

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(name = value, nameError = if (value.isNotBlank()) null else it.nameError)
        }
    }

    fun onBuildingChanged(value: String) {
        _uiState.update {
            it.copy(
                buildingRef = value,
                buildingError = if (value.isNotBlank()) null else it.buildingError
            )
        }
    }

    fun onSideChanged(value: String) {
        _uiState.update { it.copy(buildingSide = value) }
    }

    fun onStatusChanged(value: RampStatus) {
        _uiState.update { it.copy(status = value) }
    }

    fun onDescriptionChanged(value: String) {
        _uiState.update {
            it.copy(
                description = value,
                descriptionError = if (value.isNotBlank()) null else it.descriptionError
            )
        }
    }

    fun onCoordinatesUpdated(latLng: LatLng) {
        val detectedBuilding = UpiicsaBuildings.findNearestBuilding(latLng).name
        _uiState.update {
            it.copy(
                buildingRef = detectedBuilding,
                buildingError = null,
                latitudeText = String.format(Locale.US, "%.6f", latLng.latitude),
                longitudeText = String.format(Locale.US, "%.6f", latLng.longitude),
                locationError = null
            )
        }
    }

    fun onLatitudeTextChanged(value: String) {
        _uiState.update { current ->
            val parsedLat = value.trim().toDoubleOrNull()
            val parsedLng = current.longitudeText.trim().toDoubleOrNull()
            val updatedBuilding = if (parsedLat != null && parsedLng != null) {
                UpiicsaBuildings.findNearestBuilding(LatLng(parsedLat, parsedLng)).name
            } else {
                current.buildingRef
            }
            current.copy(
                latitudeText = value,
                buildingRef = updatedBuilding,
                locationError = null
            )
        }
    }

    fun onLongitudeTextChanged(value: String) {
        _uiState.update { current ->
            val parsedLat = current.latitudeText.trim().toDoubleOrNull()
            val parsedLng = value.trim().toDoubleOrNull()
            val updatedBuilding = if (parsedLat != null && parsedLng != null) {
                UpiicsaBuildings.findNearestBuilding(LatLng(parsedLat, parsedLng)).name
            } else {
                current.buildingRef
            }
            current.copy(
                longitudeText = value,
                buildingRef = updatedBuilding,
                locationError = null
            )
        }
    }

    fun processCapturedImage(context: Context, rawUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCompressingPhoto = true, photoError = null) }
            val webpUri = withContext(Dispatchers.IO) {
                ImageStorageHelper.compressAndSaveAsWebP(context, rawUri)
            }
            _uiState.update {
                it.copy(
                    savedPhotoUri = webpUri,
                    isCompressingPhoto = false,
                    photoError = if (webpUri == null) "No se pudo procesar la fotografía." else null
                )
            }
        }
    }

    fun saveNewRamp() {
        val current = _uiState.value
        val lat = current.latitudeText.trim().toDoubleOrNull()
        val lng = current.longitudeText.trim().toDoubleOrNull()

        val nameErr = if (current.name.isBlank()) "Ingresa un nombre identificador para la rampa." else null
        val buildingErr = if (current.buildingRef.isBlank()) "Selecciona el edificio cercano." else null
        val descErr = if (current.description.isBlank()) "Describe la pendiente, barandal o estado del piso." else null
        val photoErr = if (current.savedPhotoUri == null) "Toma o adjunta una fotografía como evidencia." else null
        val locErr = if (lat == null || lng == null) "Coordenadas GPS inválidas." else null

        if (nameErr != null || buildingErr != null || descErr != null || photoErr != null || locErr != null) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    buildingError = buildingErr,
                    descriptionError = descErr,
                    photoError = photoErr,
                    locationError = locErr
                )
            }
            return
        }

        val isVerticalWall = current.buildingSide.contains("Oriente") || current.buildingSide.contains("Poniente")
        val deltaLat = if (isVerticalWall) 0.000028 else 0.0
        val deltaLng = if (isVerticalWall) 0.0 else 0.000032

        val entity = RampEntity(
            id = "ramp_user_${UUID.randomUUID()}",
            code = current.rampCode,
            name = current.name.trim(),
            buildingRef = current.buildingRef.trim(),
            buildingSide = current.buildingSide,
            description = current.description.trim(),
            status = current.status.name,
            photoUri = current.savedPhotoUri!!,
            startLat = lat!! - deltaLat,
            startLng = lng!! - deltaLng,
            endLat = lat + deltaLat,
            endLng = lng + deltaLng,
            orientation = if (isVerticalWall) "VERTICAL" else "HORIZONTAL",
            syncStatus = SyncStatus.PENDING.name
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repository.insertNewRamp(entity)
            _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
        }
    }

    class Factory(
        private val repository: RampRepository,
        private val initialLocation: LatLng?,
        private val nextRampCode: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportRampViewModel(repository, initialLocation, nextRampCode) as T
        }
    }
}