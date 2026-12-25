package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.location.GeoPointData
import com.example.location.LocationHelper
import com.example.model.ChileCatalog
import com.example.model.ChileDestination
import com.example.model.ChilePoi
import com.example.model.PoiCategory
import com.example.model.TripPlan
import com.example.model.UiState
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.SunYellow
import com.example.ui.theme.TurquoiseAccent
import com.example.viewmodel.AssistantMessage
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ViveScreen(
    preselectedDestination: ChileDestination?,
    userLocation: GeoPointData?,
    tripsState: UiState<List<TripPlan>>,
    chatMessages: List<AssistantMessage>,
    streamingReply: String,
    isChatLoading: Boolean,
    chatError: String?,
    onUpdateLocation: (GeoPointData) -> Unit,
    onSendAssistantMessage: (String, String) -> Unit,
    onOpenSavedTrip: (TripPlan) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedDest by remember { mutableStateOf(preselectedDestination ?: ChileCatalog.destinations[2]) }
    var selectedCategory by remember { mutableStateOf<PoiCategory?>(null) }
    var selectedPoi by remember { mutableStateOf<ChilePoi?>(null) }
    var locationPermissionMessage by remember { mutableStateOf<String?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var showAssistantSheet by remember { mutableStateOf(false) }
    var showSavedTripsSheet by remember { mutableStateOf(false) }
    var showUsefulInfo by remember { mutableStateOf(false) }

    LaunchedEffect(preselectedDestination) {
        if (preselectedDestination != null) {
            selectedDest = preselectedDestination
        }
    }

    val requestLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            locationPermissionMessage = null
            isFetchingGps = true
            scope.launch {
                val gps = LocationHelper.fetchCurrentLocation(context)
                isFetchingGps = false
                if (gps != null) {
                    onUpdateLocation(gps)
                } else {
                    locationPermissionMessage = "Permiso concedido, pero no se pudo obtener señal GPS en este momento."
                }
            }
        } else {
            locationPermissionMessage = "Permiso de ubicación denegado. Mostrando distancias desde ${selectedDest.name}."
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted && userLocation == null) {
            val gps = LocationHelper.fetchCurrentLocation(context)
            if (gps != null) onUpdateLocation(gps)
        }
    }

    val referenceLat = userLocation?.latitude ?: selectedDest.latitude
    val referenceLon = userLocation?.longitude ?: selectedDest.longitude

    val filteredPois = remember(selectedDest, selectedCategory, referenceLat, referenceLon) {
        ChileCatalog.pois
            .filter { poi ->
                (selectedCategory == null || poi.category == selectedCategory)
            }
            .sortedBy { poi ->
                val sameDestBoost = if (poi.destinationId == selectedDest.id) -10000.0 else 0.0
                sameDestBoost + LocationHelper.distanceKm(referenceLat, referenceLon, poi.latitude, poi.longitude)
            }
    }

    val savedTrips = (tripsState as? UiState.Success)?.data.orEmpty()

    if (showAssistantSheet) {
        BackHandler { showAssistantSheet = false }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vive Tu Aventura",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (userLocation != null) {
                            "GPS activo (${String.format("%.3f", userLocation.latitude)}, ${String.format("%.3f", userLocation.longitude)})"
                        } else {
                            "Base seleccionada: ${selectedDest.name}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            isFetchingGps = true
                            scope.launch {
                                val gps = LocationHelper.fetchCurrentLocation(context)
                                isFetchingGps = false
                                if (gps != null) onUpdateLocation(gps)
                                else locationPermissionMessage = "No se pudo actualizar tu posición GPS actual."
                            }
                        } else {
                            requestLocationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    modifier = Modifier.testTag("gps_locate_button")
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = "Activar mi ubicación GPS", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (locationPermissionMessage != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = locationPermissionMessage ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Interactive Chile Tourist Map
        item {
            InteractiveChileMapCard(
                destinations = ChileCatalog.destinations,
                selectedDestination = selectedDest,
                userLocation = userLocation,
                onSelectDestination = { dest -> selectedDest = dest }
            )
        }

        // Quick Actions Bar: AI Assistant + Saved Itineraries + Useful Info
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAssistantSheet = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunYellow,
                        contentColor = NavyDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("open_ai_assistant_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Asistente IA", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showSavedTripsSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("open_saved_trips_vive_button")
                ) {
                    Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mis viajes (${savedTrips.size})")
                }
            }
        }

        // Useful Traveler Info Collapsible Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showUsefulInfo = !showUsefulInfo },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Información útil para el viajero en Chile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(if (showUsefulInfo) "Ocultar" else "Ver", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                    }
                    if (showUsefulInfo) {
                        Spacer(Modifier.height(10.dp))
                        ChileCatalog.travelerTips.forEach { tip ->
                            Text("• $tip", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 6.dp))
                        }
                    }
                }
            }
        }

        // Destination Chips Selector & Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lugares, restaurantes y excursiones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChileCatalog.destinations, key = { it.id }) { dest ->
                        FilterChip(
                            selected = selectedDest.id == dest.id,
                            onClick = { selectedDest = dest },
                            label = { Text(dest.name) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todos") }
                    )
                    PoiCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        // POI Cards with Real Distance & Route Intent
        items(filteredPois, key = { it.id }) { poi ->
            val distKm = LocationHelper.distanceKm(referenceLat, referenceLon, poi.latitude, poi.longitude)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.clickable { selectedPoi = poi }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (poi.category) {
                                    PoiCategory.RESTAURANTE -> Icons.Default.Restaurant
                                    PoiCategory.EXCURSION -> Icons.Default.Terrain
                                    PoiCategory.ATRACTIVO -> Icons.Default.LocationOn
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(poi.category.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${distKm.roundToInt()} km",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(poi.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${poi.destinationName} · ${poi.estimatedDuration} · ${poi.priceHintClp}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(poi.description, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val geoUri = Uri.parse("geo:${poi.latitude},${poi.longitude}?q=${poi.latitude},${poi.longitude}(${Uri.encode(poi.name)})")
                                val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                runCatching { context.startActivity(mapIntent) }
                                    .onFailure {
                                        val webIntent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://www.google.com/maps/search/?api=1&query=${poi.latitude},${poi.longitude}")
                                        )
                                        context.startActivity(webIntent)
                                    }
                            }
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cómo llegar")
                        }
                    }
                }
            }
        }
    }

    if (showAssistantSheet) {
        ModalBottomSheet(onDismissRequest = { showAssistantSheet = false }) {
            var inputText by remember { mutableStateOf("") }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Asistente Turístico IA", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Contexto actual: ${selectedDest.name}" +
                        if (userLocation != null) " (GPS activo)" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("¿Qué comer cerca?", "Ruta de medio día", "Clima y vestimenta", "Seguridad CONAF")) { promptChip ->
                        AssistChip(
                            onClick = {
                                onSendAssistantMessage(promptChip, "Destino: ${selectedDest.name}, Región ${selectedDest.region}")
                            },
                            label = { Text(promptChip) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chatMessages, key = { it.id }) { msg ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                Text(
                                    text = msg.text,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    if (streamingReply.isNotBlank()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(0.86f)
                            ) {
                                Text(
                                    text = streamingReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                if (chatError != null) {
                    Text(chatError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Pregunta sobre rutas, clima o lugares...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("ai_chat_input")
                    )
                    IconButton(
                        onClick = {
                            onSendAssistantMessage(inputText, "Destino: ${selectedDest.name}, Región ${selectedDest.region}")
                            inputText = ""
                        },
                        enabled = !isChatLoading && inputText.isNotBlank(),
                        modifier = Modifier.testTag("ai_chat_send_button")
                    ) {
                        if (isChatLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar pregunta")
                        }
                    }
                }
            }
        }
    }

    if (showSavedTripsSheet) {
        ModalBottomSheet(onDismissRequest = { showSavedTripsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tus Itinerarios Guardados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (savedTrips.isEmpty()) {
                    Text("No tienes itinerarios guardados aún. Crea uno en la pestaña Crea.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    savedTrips.forEach { trip ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showSavedTripsSheet = false
                                    onOpenSavedTrip(trip)
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(trip.destination, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${trip.daysCount} días · ${ChileCatalog.formatClp(trip.budgetClp)}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPoi?.let { poi ->
        ModalBottomSheet(onDismissRequest = { selectedPoi = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(poi.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${poi.destinationName} · ${poi.category.label}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text(poi.description, style = MaterialTheme.typography.bodyLarge)
                Text("Duración sugerida: ${poi.estimatedDuration}", style = MaterialTheme.typography.bodyMedium)
                Text("Referencia de valor: ${poi.priceHintClp}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        val webIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.google.com/maps/search/?api=1&query=${poi.latitude},${poi.longitude}")
                        )
                        context.startActivity(webIntent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Directions, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir ruta en Google Maps")
                }
            }
        }
    }
}

@Composable
private fun InteractiveChileMapCard(
    destinations: List<ChileDestination>,
    selectedDestination: ChileDestination,
    userLocation: GeoPointData?,
    onSelectDestination: (ChileDestination) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = NavyDeep),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mapa Turístico Interactivo de Chile",
                    style = MaterialTheme.typography.titleMedium,
                    color = SnowWhite,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { scale = if (scale > 1.2f) 1f else 1.4f }) {
                    Text(if (scale > 1.2f) "Zoom 1x" else "Zoom 1.4x", color = SunYellow)
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0A2A4A), Color(0xFF071B30))
                        )
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 2.2f)
                        }
                    }
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                // Map longitude (-76..-66.5) -> x, latitude (-17.5..-55.5) -> y
                // Note: Chile is drawn horizontally-tilted or vertical strip; to fit mobile aspect comfortably,
                // we map North (-17.5) on Left to South (-55.5) on Right as a panoramic scenic route!
                fun project(lat: Double, lon: Double): Offset {
                    val nx = ((-17.5 - lat) / (-17.5 - (-55.5))).toFloat().coerceIn(0.06f, 0.94f)
                    val ny = ((lon - (-75.5)) / (-66.5 - (-75.5))).toFloat().coerceIn(0.18f, 0.82f)
                    return Offset(x = nx * widthPx, y = (1f - ny) * heightPx)
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle grid lines
                    for (i in 1..4) {
                        val x = size.width * (i / 5f)
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                    }
                    // Scenic spine connecting Chilean destinations North -> South
                    val sorted = destinations.sortedByDescending { it.latitude }
                    if (sorted.size >= 2) {
                        val path = Path()
                        sorted.forEachIndexed { idx, dest ->
                            val pt = project(dest.latitude, dest.longitude)
                            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                        }
                        drawPath(
                            path = path,
                            color = TurquoiseAccent.copy(alpha = 0.65f),
                            style = Stroke(width = 4f)
                        )
                    }
                }

                // Destination interactive pins
                destinations.forEach { dest ->
                    val pt = project(dest.latitude, dest.longitude)
                    val isSelected = dest.id == selectedDestination.id
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((pt.x - 24.dp.toPx()).roundToInt(), (pt.y - 24.dp.toPx()).roundToInt()) }
                            .size(48.dp)
                            .clickable { onSelectDestination(dest) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) SunYellow else TurquoiseAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = dest.name,
                                tint = NavyDeep,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // User GPS pin if available
                userLocation?.let { gps ->
                    val pt = project(gps.latitude, gps.longitude)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((pt.x - 14.dp.toPx()).roundToInt(), (pt.y - 14.dp.toPx()).roundToInt()) }
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00E676)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.GpsFixed, contentDescription = "Tu ubicación", tint = NavyDeep, modifier = Modifier.size(16.dp))
                    }
                }

                Surface(
                    color = NavyDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${selectedDestination.name} · ${selectedDestination.macrozone}",
                        color = SunYellow,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "Norte ➔ Patagonia",
                    color = SnowWhite.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                )
            }
        }
    }
}
