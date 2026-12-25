package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChileCatalog
import com.example.model.ChileDestination
import com.example.model.TripPlan
import com.example.model.UiState
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SunYellow
import com.example.viewmodel.PlannerUiState
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreaScreen(
    preselectedDestination: ChileDestination?,
    plannerState: PlannerUiState,
    isSavingTrip: Boolean,
    tripsState: UiState<List<TripPlan>>,
    onGenerateItinerary: (
        destination: String,
        region: String,
        startDate: String,
        endDate: String,
        daysCount: Int,
        travelersCount: Int,
        budgetClp: Long,
        tourismType: String,
        preferences: String
    ) -> Unit,
    onAddActivityToDay: (Int, String) -> Unit,
    onRemoveActivityFromDay: (Int, Int) -> Unit,
    onUpdateDayTitle: (Int, String) -> Unit,
    onAddCustomDay: () -> Unit,
    onSaveDraftTrip: () -> Unit,
    onLoadTripIntoEditor: (TripPlan) -> Unit,
    onToggleFavorite: (TripPlan) -> Unit,
    onDeleteTrip: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Planificador IA, 1 = Guardados

    var destination by remember { mutableStateOf(preselectedDestination?.name ?: "San Pedro de Atacama") }
    var region by remember { mutableStateOf(preselectedDestination?.region ?: "Antofagasta") }
    var startDate by remember { mutableStateOf("2027-02-10") }
    var endDate by remember { mutableStateOf("2027-02-13") }
    var daysCount by remember { mutableIntStateOf(3) }
    var travelersCount by remember { mutableIntStateOf(2) }
    var budgetSlider by remember { mutableFloatStateOf(450_000f) }
    var tourismType by remember { mutableStateOf(ChileCatalog.tourismTypes.first()) }
    var preferences by remember { mutableStateOf("Miradores fotográficos, gastronomía local y senderos accesibles") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(preselectedDestination) {
        if (preselectedDestination != null) {
            destination = preselectedDestination.name
            region = preselectedDestination.region
            selectedTab = 0
        }
    }

    val savedTrips = (tripsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Crea Tu Aventura",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Planificador inteligente con IA y presupuesto en CLP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("crea_tab_planner")
                    ) {
                        Text("Planificador IA")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("crea_tab_saved")
                    ) {
                        Text("Guardados (${savedTrips.size})")
                    }
                }
            }
        }

        if (selectedTab == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("1. Elige tu destino en Chile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChileCatalog.destinations.forEach { dest ->
                                FilterChip(
                                    selected = destination.equals(dest.name, ignoreCase = true),
                                    onClick = {
                                        destination = dest.name
                                        region = dest.region
                                    },
                                    label = { Text(dest.name) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = destination,
                            onValueChange = { destination = it },
                            label = { Text("Destino o ciudad") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("crea_destination_input")
                        )
                        OutlinedTextField(
                            value = region,
                            onValueChange = { region = it },
                            label = { Text("Región") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("2. Fechas y viajeros", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("Inicio") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = { endDate = it },
                                label = { Text("Término") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepperRow(
                                label = "Días",
                                value = daysCount,
                                onDecrement = { if (daysCount > 1) daysCount-- },
                                onIncrement = { if (daysCount < 15) daysCount++ }
                            )
                            StepperRow(
                                label = "Viajeros",
                                value = travelersCount,
                                onDecrement = { if (travelersCount > 1) travelersCount-- },
                                onIncrement = { if (travelersCount < 15) travelersCount++ }
                            )
                        }

                        Text("3. Presupuesto estimado (CLP)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val budgetLong = (budgetSlider / 10_000f).roundToLong() * 10_000L
                        Text(
                            text = ChileCatalog.formatClp(budgetLong),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = budgetSlider,
                            onValueChange = { budgetSlider = it },
                            valueRange = 80_000f..3_000_000f
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(250_000L, 500_000L, 950_000L, 1_800_000L).forEach { preset ->
                                FilterChip(
                                    selected = budgetLong == preset,
                                    onClick = { budgetSlider = preset.toFloat() },
                                    label = { Text(ChileCatalog.formatClp(preset).replace(" CLP", "")) }
                                )
                            }
                        }

                        Text("4. Tipo de turismo y gustos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ChileCatalog.tourismTypes.forEach { type ->
                                FilterChip(
                                    selected = tourismType == type,
                                    onClick = { tourismType = type },
                                    label = { Text(type) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = preferences,
                            onValueChange = { preferences = it },
                            label = { Text("Preferencias, ritmo o intereses") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("crea_preferences_input")
                        )

                        if (validationError != null) {
                            Text(
                                text = validationError ?: "",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Button(
                            onClick = {
                                val cleanDest = destination.trim()
                                val cleanStart = startDate.trim()
                                val cleanEnd = endDate.trim()
                                if (cleanDest.length < 2) {
                                    validationError = "Ingresa un destino válido en Chile (mínimo 2 caracteres)."
                                    return@Button
                                }
                                if (cleanStart.isEmpty() || cleanEnd.isEmpty()) {
                                    validationError = "Completa las fechas de inicio y término."
                                    return@Button
                                }
                                validationError = null
                                onGenerateItinerary(
                                    cleanDest,
                                    region.trim().ifBlank { "Chile" },
                                    cleanStart,
                                    cleanEnd,
                                    daysCount,
                                    travelersCount,
                                    budgetLong,
                                    tourismType,
                                    preferences.trim()
                                )
                            },
                            enabled = plannerState !is PlannerUiState.Loading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SunYellow,
                                contentColor = NavyDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generate_itinerary_button")
                        ) {
                            if (plannerState is PlannerUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NavyDeep, strokeWidth = 2.5.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Diseñando ruta con IA...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generar Itinerario con IA", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            when (plannerState) {
                is PlannerUiState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = plannerState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is PlannerUiState.Ready -> {
                    val trip = plannerState.trip
                    item {
                        EditableItinerarySection(
                            trip = trip,
                            isSavedInCloud = plannerState.isSavedInCloud,
                            isSaving = isSavingTrip,
                            onAddActivityToDay = onAddActivityToDay,
                            onRemoveActivityFromDay = onRemoveActivityFromDay,
                            onUpdateDayTitle = onUpdateDayTitle,
                            onAddCustomDay = onAddCustomDay,
                            onSave = onSaveDraftTrip,
                            onShare = {
                                val shareBody = buildShareText(trip)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Mi viaje a ${trip.destination} - Aventuras X Chile 360°")
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Compartir itinerario"))
                            }
                        )
                    }
                }

                else -> Unit
            }
        } else {
            if (savedTrips.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Sin viajes guardados aún", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Genera un itinerario en el Planificador IA y presiona Guardar para tenerlo siempre disponible.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(savedTrips, key = { it.id }) { trip ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trip.destination, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${trip.startDate} → ${trip.endDate} · ${trip.daysCount} días",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(onClick = { onToggleFavorite(trip) }) {
                                    Icon(
                                        imageVector = if (trip.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Marcar favorito",
                                        tint = if (trip.favorite) SunYellow else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(trip.summary, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Presupuesto: ${ChileCatalog.formatClp(trip.budgetClp)} · ${trip.travelersCount} viajeros",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onLoadTripIntoEditor(trip)
                                        selectedTab = 0
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Editar")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, buildShareText(trip))
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Compartir viaje"))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Compartir")
                                }
                                IconButton(onClick = { onDeleteTrip(trip.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar itinerario", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onDecrement) {
            Icon(Icons.Default.Remove, contentDescription = "Reducir $label")
        }
        Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        IconButton(onClick = onIncrement) {
            Icon(Icons.Default.Add, contentDescription = "Aumentar $label")
        }
    }
}

@Composable
private fun EditableItinerarySection(
    trip: TripPlan,
    isSavedInCloud: Boolean,
    isSaving: Boolean,
    onAddActivityToDay: (Int, String) -> Unit,
    onRemoveActivityFromDay: (Int, Int) -> Unit,
    onUpdateDayTitle: (Int, String) -> Unit,
    onAddCustomDay: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Itinerario: ${trip.destination}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = if (isSavedInCloud) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isSavedInCloud) "Guardado" else "Borrador editable",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSavedInCloud) MaterialTheme.colorScheme.onSecondary else NavyDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(trip.summary, style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Recorridos estimados: ${trip.estimatedTotalTime} · Presupuesto: ${ChileCatalog.formatClp(trip.budgetClp)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Text(
                    "Nota: Las recomendaciones de hoteles, restaurantes y tiempos son sugerencias generadas por IA; confirma reservas y tarifas vigentes.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (trip.recommendedHotels.isNotEmpty()) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Hotel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Alojamientos sugeridos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    trip.recommendedHotels.forEach { hotel ->
                        Text("• $hotel", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (trip.recommendedRestaurants.isNotEmpty()) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurantes sugeridos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    trip.recommendedRestaurants.forEach { rest ->
                        Text("• $rest", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        trip.days.forEachIndexed { dayIndex, day ->
            var editingTitle by remember(dayIndex, day.title) { mutableStateOf(false) }
            var draftTitle by remember(dayIndex, day.title) { mutableStateOf(day.title) }
            var newActivity by remember(dayIndex) { mutableStateOf("") }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (editingTitle) {
                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = { draftTitle = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                onUpdateDayTitle(dayIndex, draftTitle)
                                editingTitle = false
                            }) {
                                Icon(Icons.Default.Check, contentDescription = "Guardar título")
                            }
                        } else {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Día ${day.dayNumber}: ${day.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (day.estimatedDuration.isNotBlank()) {
                                    Text(
                                        text = "Duración estimada: ${day.estimatedDuration}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            IconButton(onClick = { editingTitle = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar título del día")
                            }
                        }
                    }

                    day.activities.forEachIndexed { actIndex, act ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("• $act", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveActivityFromDay(dayIndex, actIndex) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Quitar actividad", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (day.tips.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Consejo: ${day.tips}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newActivity,
                            onValueChange = { newActivity = it },
                            label = { Text("Agregar actividad") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                onAddActivityToDay(dayIndex, newActivity)
                                newActivity = ""
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar actividad al día")
                        }
                    }
                }
            }
        }

        TextButton(onClick = onAddCustomDay, modifier = Modifier.align(Alignment.End)) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Agregar día extra")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.weight(1f).height(50.dp).testTag("share_trip_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Compartir")
            }
            Button(
                onClick = onSave,
                enabled = !isSaving,
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_trip_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Bookmark, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar viaje")
                }
            }
        }
    }
}

private fun buildShareText(trip: TripPlan): String {
    val sb = StringBuilder()
    sb.appendLine("🇨🇱 Mi aventura en ${trip.destination} (${trip.region})")
    sb.appendLine("Fechas: ${trip.startDate} al ${trip.endDate} (${trip.daysCount} días · ${trip.travelersCount} viajeros)")
    sb.appendLine("Presupuesto: ${ChileCatalog.formatClp(trip.budgetClp)}")
    sb.appendLine()
    sb.appendLine(trip.summary)
    sb.appendLine()
    trip.days.forEach { day ->
        sb.appendLine("Día ${day.dayNumber}: ${day.title} (${day.estimatedDuration})")
        day.activities.forEach { act -> sb.appendLine("  - $act") }
    }
    sb.appendLine()
    sb.appendLine("Planificado con Aventuras X Chile 360°")
    return sb.toString()
}
