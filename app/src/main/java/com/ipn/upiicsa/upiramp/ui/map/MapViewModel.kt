package com.ipn.upiicsa.upiramp.ui.map

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.ipn.upiicsa.upiramp.data.local.RampStatus
import com.ipn.upiicsa.upiramp.data.local.RampWithComments
import com.ipn.upiicsa.upiramp.data.local.RampCommentEntity
import com.ipn.upiicsa.upiramp.data.preferences.UserPreferences
import com.ipn.upiicsa.upiramp.data.repository.RampRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NearestRampInfo(
    val rampWithComments: RampWithComments,
    val distanceMeters: Int
)

data class MapUiState(
    val ramps: List<RampWithComments> = emptyList(),
    val selectedFilter: String = UserPreferences.FILTER_ALL,
    val highContrast: Boolean = false,
    val selectedRampId: String? = null,
    val userLocation: LatLng? = null,
    val nearestAccessibleRamp: NearestRampInfo? = null,
    val commentDraft: String = "",
    val authorDraft: String = "",
    val selectedStatusDraft: RampStatus? = null,
    val commentError: String? = null,
    val feedbackMessage: String? = null
) {
    val selectedRamp: RampWithComments?
        get() = ramps.find { it.ramp.id == selectedRampId }
}

private data class DraftState(
    val selectedRampId: String? = null,
    val userLocation: LatLng? = null,
    val commentDraft: String = "",
    val authorDraft: String = "",
    val selectedStatusDraft: RampStatus? = null,
    val commentError: String? = null,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModel(
    private val repository: RampRepository,
    private val preferences: UserPreferences
) : ViewModel() {

    private val draftState = MutableStateFlow(DraftState())

    private val filteredRampsFlow = preferences.selectedFilterFlow
        .flatMapLatest { filter -> repository.observeRamps(filter) }

    val uiState: StateFlow<MapUiState> = combine(
        filteredRampsFlow,
        preferences.selectedFilterFlow,
        preferences.highContrastFlow,
        draftState
    ) { ramps, filter, highContrast, draft ->
        val nearest = calculateNearestAccessibleRamp(draft.userLocation, ramps, filter)
        MapUiState(
            ramps = ramps,
            selectedFilter = filter,
            highContrast = highContrast,
            selectedRampId = draft.selectedRampId,
            userLocation = draft.userLocation,
            nearestAccessibleRamp = nearest,
            commentDraft = draft.commentDraft,
            authorDraft = draft.authorDraft,
            selectedStatusDraft = draft.selectedStatusDraft,
            commentError = draft.commentError,
            feedbackMessage = draft.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState()
    )

    fun onFilterSelected(filter: String) {
        viewModelScope.launch {
            preferences.saveFilter(filter)
        }
    }

    fun onToggleHighContrast(enabled: Boolean) {
        viewModelScope.launch {
            preferences.saveHighContrast(enabled)
        }
    }

    fun onRampClicked(rampWithComments: RampWithComments) {
        draftState.update {
            it.copy(
                selectedRampId = rampWithComments.ramp.id,
                commentError = null,
                selectedStatusDraft = null
            )
        }
    }

    fun onDismissSheet() {
        draftState.update {
            it.copy(
                selectedRampId = null,
                commentError = null,
                selectedStatusDraft = null
            )
        }
    }

    fun onUserLocationUpdated(location: LatLng) {
        draftState.update { it.copy(userLocation = location) }
    }

    fun onCommentDraftChanged(text: String) {
        draftState.update {
            it.copy(
                commentDraft = text,
                commentError = if (text.isNotBlank()) null else it.commentError
            )
        }
    }

    fun onAuthorDraftChanged(text: String) {
        draftState.update { it.copy(authorDraft = text) }
    }

    fun onStatusDraftSelected(status: RampStatus?) {
        draftState.update {
            it.copy(selectedStatusDraft = if (it.selectedStatusDraft == status) null else status)
        }
    }

    fun submitComment() {
        val current = uiState.value
        val rampId = current.selectedRampId ?: return

        // Validación obligatoria (CP-01 de la Rúbrica)
        if (current.commentDraft.isBlank()) {
            draftState.update {
                it.copy(commentError = "Campo obligatorio: escribe una observación sobre la rampa.")
            }
            return
        }

        viewModelScope.launch {
            repository.addCommentAndOptionalStatus(
                rampId = rampId,
                authorName = current.authorDraft,
                commentText = current.commentDraft,
                newStatus = current.selectedStatusDraft
            )
            draftState.update {
                it.copy(
                    commentDraft = "",
                    selectedStatusDraft = null,
                    commentError = null,
                    feedbackMessage = "Comentario guardado localmente (Pendiente de sincronizar)"
                )
            }
        }
    }

    fun clearFeedbackMessage() {
        draftState.update { it.copy(feedbackMessage = null) }
    }
    fun deleteSelectedRamp() {
        val ramp = uiState.value.selectedRamp?.ramp ?: return
        viewModelScope.launch {
            repository.deleteRamp(ramp)
            draftState.update {
                it.copy(
                    selectedRampId = null,
                    commentDraft = "",
                    selectedStatusDraft = null,
                    commentError = null,
                    feedbackMessage = "Reporte de rampa eliminado"
                )
            }
        }
    }

    fun deleteComment(comment: RampCommentEntity) {
        viewModelScope.launch {
            repository.deleteComment(comment)
            draftState.update {
                it.copy(feedbackMessage = "Comentario eliminado")
            }
        }
    }
    private fun calculateNearestAccessibleRamp(
        userLoc: LatLng?,
        ramps: List<RampWithComments>,
        selectedFilter: String
    ): NearestRampInfo? {
        if (userLoc == null) return null
        val candidateRamps = if (selectedFilter == RampStatus.MALO.name) {
            ramps
        } else {
            ramps.filter {
                it.ramp.status == RampStatus.BUENO.name || it.ramp.status == RampStatus.MODERADO.name
            }
        }
        if (candidateRamps.isEmpty()) return null

        var bestRamp: RampWithComments? = null
        var minDistance = Float.MAX_VALUE
        val results = FloatArray(1)

        for (item in candidateRamps) {
            Location.distanceBetween(
                userLoc.latitude,
                userLoc.longitude,
                item.ramp.centerLat,
                item.ramp.centerLng,
                results
            )
            if (results[0] < minDistance) {
                minDistance = results[0]
                bestRamp = item
            }
        }
        return bestRamp?.let { NearestRampInfo(it, minDistance.toInt()) }
    }

    class Factory(
        private val repository: RampRepository,
        private val preferences: UserPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(repository, preferences) as T
        }
    }
}