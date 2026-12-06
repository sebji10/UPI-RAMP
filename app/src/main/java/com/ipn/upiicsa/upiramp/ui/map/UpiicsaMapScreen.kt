package com.ipn.upiicsa.upiramp.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibleForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.GroundOverlay
import com.google.maps.android.compose.GroundOverlayPosition
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.ipn.upiicsa.upiramp.data.local.AppDatabase
import com.ipn.upiicsa.upiramp.data.local.RampStatus
import com.ipn.upiicsa.upiramp.data.local.UpiicsaBuildings
import com.ipn.upiicsa.upiramp.data.local.UpiicsaMapGeometry
import com.ipn.upiicsa.upiramp.ui.components.BentoRampSheet
import com.ipn.upiicsa.upiramp.ui.theme.MapDarkStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class RampFilterMode {
    ALL,
    BUENO,
    MODERADO,
    MALO,
    STEEP_SLOPE
}

private val STEEP_SLOPE_CODES = setOf("R-14", "R-15", "R-16", "R.14", "R.15", "R.16")

private fun normalizeRampCode(code: String): String {
    return code.trim().uppercase().replace(".", "-")
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpiicsaMapScreen(
    viewModel: MapViewModel,
    onOpenNewRampReport: (LatLng?) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilterMode by remember { mutableStateOf(RampFilterMode.ALL) }
    var statusMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(350)
        if (viewModel.uiState.value.ramps.isEmpty()) {
            withContext(Dispatchers.IO) {
                AppDatabase.getInstance(context)
                    .rampDao()
                    .insertRamps(AppDatabase.initial29UpiicsaRamps())
            }
        }
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.onUserLocationUpdated(LatLng(location.latitude, location.longitude))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.onUserLocationUpdated(LatLng(location.latitude, location.longitude))
                }
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val message = uiState.feedbackMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedbackMessage()
        }
    }

    val matchingBuildings = remember(searchQuery) {
        UpiicsaBuildings.searchBuildings(searchQuery)
    }

    val visibleRamps = remember(uiState.ramps, searchQuery, matchingBuildings, activeFilterMode) {
        val searchFiltered = if (searchQuery.isBlank() || matchingBuildings.isNotEmpty()) {
            uiState.ramps
        } else {
            uiState.ramps.filter { item ->
                UpiicsaBuildings.matchesRamp(item.ramp, searchQuery)
            }
        }

        when (activeFilterMode) {
            RampFilterMode.ALL -> searchFiltered
            RampFilterMode.BUENO -> searchFiltered.filter { it.ramp.status == RampStatus.BUENO.name }
            RampFilterMode.MODERADO -> searchFiltered.filter { it.ramp.status == RampStatus.MODERADO.name }
            RampFilterMode.MALO -> searchFiltered.filter { it.ramp.status == RampStatus.MALO.name }
            RampFilterMode.STEEP_SLOPE -> searchFiltered.filter { item ->
                normalizeRampCode(item.ramp.code) in setOf("R-14", "R-15", "R-16")
            }
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.Builder()
            .target(UpiicsaMapGeometry.CAMPUS_CENTER)
            .zoom(17.1f)
            .bearing(0f)
            .tilt(0f)
            .build()
    }

    // 1. Cargamos ambas versiones del plano de UPIICSA
    val lightOverlayDescriptor = remember { loadCleanCampusOverlay(context, "upiicsa_map_base") }
    val darkOverlayDescriptor = remember { loadCleanCampusOverlay(context, "upiicsa_map_dark") }
    val activeOverlayDescriptor = if (uiState.highContrast) {
        darkOverlayDescriptor ?: lightOverlayDescriptor
    } else {
        lightOverlayDescriptor
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        scope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(UpiicsaMapGeometry.CAMPUS_CENTER)
                                        .zoom(17.1f)
                                        .bearing(0f)
                                        .build()
                                )
                            )
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Centrar mapa en UPIICSA"
                    )
                }

                ExtendedFloatingActionButton(
                    onClick = {
                        if (hasLocationPermission) {
                            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                val latest = loc?.let { LatLng(it.latitude, it.longitude) }
                                    ?: uiState.userLocation
                                if (latest != null) {
                                    viewModel.onUserLocationUpdated(latest)
                                }
                                onOpenNewRampReport(latest)
                            }.addOnFailureListener {
                                onOpenNewRampReport(uiState.userLocation)
                            }
                        } else {
                            onOpenNewRampReport(uiState.userLocation)
                        }
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Reportar rampa", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    mapType = MapType.NORMAL,
                    isMyLocationEnabled = hasLocationPermission,
                    minZoomPreference = 15.5f,
                    maxZoomPreference = 21.0f,
                    mapStyleOptions = if (uiState.highContrast) MapDarkStyle.darkMapStyleOptions else null
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false,
                    compassEnabled = true,
                    mapToolbarEnabled = false
                ),
                onMapClick = {
                    if (uiState.selectedRampId != null) {
                        viewModel.onDismissSheet()
                    }
                }
            ) {
                // 2. Plano de UPIICSA en exactamente la misma posición y ángulo
                activeOverlayDescriptor?.let { descriptor ->
                    GroundOverlay(
                        position = GroundOverlayPosition.create(
                            location = UpiicsaMapGeometry.CAMPUS_CENTER,
                            width = UpiicsaMapGeometry.CAMPUS_WIDTH_METERS,
                            height = UpiicsaMapGeometry.CAMPUS_HEIGHT_METERS
                        ),
                        image = descriptor,
                        bearing = UpiicsaMapGeometry.CAMPUS_BEARING,
                        transparency = 0.0f,
                        zIndex = 1f
                    )
                }

                visibleRamps.forEach { item ->
                    val ramp = item.ramp
                    val isSelected = uiState.selectedRampId == ramp.id
                    val strokeColor = when (activeFilterMode) {
                        RampFilterMode.ALL -> Color(0xFF2563EB)
                        RampFilterMode.STEEP_SLOPE -> Color(0xFFF97316)
                        RampFilterMode.BUENO, RampFilterMode.MODERADO, RampFilterMode.MALO -> {
                            when (ramp.status) {
                                RampStatus.BUENO.name -> Color(0xFF16A34A)
                                RampStatus.MODERADO.name -> Color(0xFFEAB308)
                                RampStatus.MALO.name -> Color(0xFFDC2626)
                                else -> Color(0xFF16A34A)
                            }
                        }
                    }

                    val rampPoints = listOf(
                        LatLng(ramp.startLat, ramp.startLng),
                        LatLng(ramp.endLat, ramp.endLng)
                    )
                    val baseZ = if (isSelected) 10f else 4f

                    if (isSelected) {
                        Polyline(
                            points = rampPoints,
                            color = strokeColor.copy(alpha = 0.35f),
                            width = 44f,
                            startCap = RoundCap(),
                            endCap = RoundCap(),
                            jointType = JointType.ROUND,
                            zIndex = baseZ
                        )
                    }

                    Polyline(
                        points = rampPoints,
                        color = Color(0xFF0B1120),
                        width = if (isSelected) 34f else 25f,
                        startCap = RoundCap(),
                        endCap = RoundCap(),
                        jointType = JointType.ROUND,
                        clickable = true,
                        zIndex = baseZ + 0.1f,
                        onClick = { viewModel.onRampClicked(item) }
                    )

                    Polyline(
                        points = rampPoints,
                        color = Color.White,
                        width = if (isSelected) 27f else 19f,
                        startCap = RoundCap(),
                        endCap = RoundCap(),
                        jointType = JointType.ROUND,
                        clickable = true,
                        zIndex = baseZ + 0.2f,
                        onClick = { viewModel.onRampClicked(item) }
                    )

                    Polyline(
                        points = rampPoints,
                        color = strokeColor,
                        width = if (isSelected) 19f else 12f,
                        startCap = RoundCap(),
                        endCap = RoundCap(),
                        jointType = JointType.ROUND,
                        clickable = true,
                        zIndex = baseZ + 0.3f,
                        onClick = { viewModel.onRampClicked(item) }
                    )

                    rampPoints.forEach { endpoint ->
                        Circle(
                            center = endpoint,
                            radius = if (isSelected) 1.35 else 0.95,
                            fillColor = Color.White,
                            strokeColor = strokeColor,
                            strokeWidth = if (isSelected) 6f else 4.5f,
                            clickable = true,
                            zIndex = baseZ + 0.4f,
                            onClick = { viewModel.onRampClicked(item) }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = {
                                Text("Buscar Rampa (Ej. R.01) o Edificio (Ej. Edificio de Gobierno)")
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            )
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = { viewModel.onToggleHighContrast(!uiState.highContrast) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Contrast,
                                contentDescription = "Alternar mapa oscuro de UPIICSA",
                                tint = if (uiState.highContrast) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                if (matchingBuildings.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        matchingBuildings.forEach { building ->
                            FilterChip(
                                selected = UpiicsaBuildings.normalize(searchQuery) ==
                                        UpiicsaBuildings.normalize(building.name),
                                onClick = {
                                    searchQuery = building.name
                                    scope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(building.centerLatLng, 19.2f)
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Apartment,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(building.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f)
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = activeFilterMode == RampFilterMode.ALL,
                        onClick = { activeFilterMode = RampFilterMode.ALL },
                        label = {
                            Text(
                                text = "Todas (${visibleRamps.size})",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            selectedContainerColor = Color(0xFF2563EB).copy(alpha = 0.22f),
                            selectedLabelColor = Color(0xFF1D4ED8)
                        )
                    )

                    FilterChip(
                        selected = activeFilterMode == RampFilterMode.STEEP_SLOPE,
                        onClick = {
                            activeFilterMode = if (activeFilterMode == RampFilterMode.STEEP_SLOPE) {
                                RampFilterMode.ALL
                            } else {
                                RampFilterMode.STEEP_SLOPE
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Pendiente pronunciada") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            selectedContainerColor = Color(0xFFF97316).copy(alpha = 0.24f),
                            selectedLabelColor = Color(0xFFC2410C)
                        )
                    )

                    Box {
                        val isStatusSelected = activeFilterMode == RampFilterMode.BUENO ||
                                activeFilterMode == RampFilterMode.MODERADO ||
                                activeFilterMode == RampFilterMode.MALO
                        FilterChip(
                            selected = isStatusSelected,
                            onClick = { statusMenuExpanded = true },
                            label = {
                                Text(
                                    text = when (activeFilterMode) {
                                        RampFilterMode.BUENO -> "Estado: Bueno"
                                        RampFilterMode.MODERADO -> "Estado: Moderado"
                                        RampFilterMode.MALO -> "Estado: Malo"
                                        else -> "Estado"
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                                selectedContainerColor = when (activeFilterMode) {
                                    RampFilterMode.BUENO -> Color(0xFF16A34A).copy(alpha = 0.22f)
                                    RampFilterMode.MODERADO -> Color(0xFFEAB308).copy(alpha = 0.25f)
                                    RampFilterMode.MALO -> Color(0xFFDC2626).copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                selectedLabelColor = when (activeFilterMode) {
                                    RampFilterMode.BUENO -> Color(0xFF16A34A)
                                    RampFilterMode.MODERADO -> Color(0xFFEAB308)
                                    RampFilterMode.MALO -> Color(0xFFDC2626)
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        )

                        DropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Bueno") },
                                onClick = {
                                    activeFilterMode = RampFilterMode.BUENO
                                    statusMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Moderado") },
                                onClick = {
                                    activeFilterMode = RampFilterMode.MODERADO
                                    statusMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Malo") },
                                onClick = {
                                    activeFilterMode = RampFilterMode.MALO
                                    statusMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                uiState.nearestAccessibleRamp?.let { nearest ->
                    Surface(
                        onClick = {
                            viewModel.onRampClicked(nearest.rampWithComments)
                            scope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(
                                        LatLng(
                                            nearest.rampWithComments.ramp.centerLat,
                                            nearest.rampWithComments.ramp.centerLng
                                        ),
                                        18.2f
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 4.dp,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessibleForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Más cercana: ${nearest.rampWithComments.ramp.code} (${nearest.distanceMeters} m)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            uiState.selectedRamp?.let { selected ->
                BentoRampSheet(
                    rampWithComments = selected,
                    highContrast = uiState.highContrast,
                    commentDraft = uiState.commentDraft,
                    authorDraft = uiState.authorDraft,
                    selectedStatusDraft = uiState.selectedStatusDraft,
                    commentError = uiState.commentError,
                    onCommentChanged = viewModel::onCommentDraftChanged,
                    onAuthorChanged = viewModel::onAuthorDraftChanged,
                    onStatusSelected = viewModel::onStatusDraftSelected,
                    onSubmitComment = viewModel::submitComment,
                    onDeleteRamp = viewModel::deleteSelectedRamp,
                    onDeleteComment = viewModel::deleteComment,
                    onDismiss = viewModel::onDismissSheet
                )
            }
        }
    }
}

@SuppressLint("DiscouragedApi")
private fun loadCleanCampusOverlay(context: Context, baseName: String): BitmapDescriptor? {
    return try {
        MapsInitializer.initialize(context.applicationContext)

        val decodeOptions = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        var rawBitmap: Bitmap? = null
        for (fileName in listOf("$baseName.png", "$baseName.jpg", "$baseName.webp")) {
            rawBitmap = try {
                context.assets.open(fileName).use {
                    BitmapFactory.decodeStream(it, null, decodeOptions)
                }
            } catch (_: Exception) {
                null
            }
            if (rawBitmap != null) break
        }

        if (rawBitmap == null) {
            val resId = context.resources.getIdentifier(baseName, "drawable", context.packageName)
            if (resId != 0) {
                rawBitmap = BitmapFactory.decodeResource(context.resources, resId, decodeOptions)
            }
        }

        if (rawBitmap == null) return null

        val maxSide = 1600
        val scaledBitmap = if (rawBitmap.width > maxSide || rawBitmap.height > maxSide) {
            val ratio = minOf(maxSide.toFloat() / rawBitmap.width, maxSide.toFloat() / rawBitmap.height)
            val newW = (rawBitmap.width * ratio).toInt().coerceAtLeast(1)
            val newH = (rawBitmap.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rawBitmap, newW, newH, true)
        } else {
            rawBitmap
        }

        val bmp = scaledBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val w = bmp.width
        val h = bmp.height
        val total = w * h
        val pixels = IntArray(total)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        fun isOuterBg(c: Int): Boolean {
            val a = (c ushr 24) and 0xFF
            if (a < 30) return true
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            return (r < 24 && g < 24 && b < 24) || (r > 240 && g > 240 && b > 240)
        }

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        for (idx in listOf(0, w - 1, (h - 1) * w, total - 1)) {
            if (idx in 0 until total && isOuterBg(pixels[idx]) && !visited[idx]) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        while (head < tail) {
            val curr = queue[head++]
            pixels[curr] = android.graphics.Color.TRANSPARENT
            val x = curr % w
            val y = curr / w
            if (x > 0 && !visited[curr - 1] && isOuterBg(pixels[curr - 1])) {
                visited[curr - 1] = true
                queue[tail++] = curr - 1
            }
            if (x + 1 < w && !visited[curr + 1] && isOuterBg(pixels[curr + 1])) {
                visited[curr + 1] = true
                queue[tail++] = curr + 1
            }
            if (y > 0 && !visited[curr - w] && isOuterBg(pixels[curr - w])) {
                visited[curr - w] = true
                queue[tail++] = curr - w
            }
            if (y + 1 < h && !visited[curr + w] && isOuterBg(pixels[curr + w])) {
                visited[curr + w] = true
                queue[tail++] = curr + w
            }
        }

        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        BitmapDescriptorFactory.fromBitmap(bmp)
    } catch (_: Throwable) {
        null
    }
}