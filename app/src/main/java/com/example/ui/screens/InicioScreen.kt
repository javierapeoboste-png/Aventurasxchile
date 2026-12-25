package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChileCatalog
import com.example.model.ChileDestination
import com.example.model.CommunityPost
import com.example.model.PassportStamp
import com.example.model.TravelNotification
import com.example.model.TravelerProfile
import com.example.model.TripPlan
import com.example.model.UiState
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.ChilePhoto
import com.example.ui.components.NotificationsSheet
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.SunYellow
import com.example.ui.theme.TurquoiseAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    profileState: UiState<TravelerProfile?>,
    tripsState: UiState<List<TripPlan>>,
    stampsState: UiState<List<PassportStamp>>,
    notificationsState: UiState<List<TravelNotification>>,
    communityState: UiState<List<CommunityPost>>,
    onNavigateToCrea: (ChileDestination?) -> Unit,
    onNavigateToVive: (ChileDestination?) -> Unit,
    onNavigateToRecuerda: () -> Unit,
    onOpenSavedTrip: (TripPlan) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onCreateReminder: (String, String, String) -> Unit
) {
    var showNotifications by remember { mutableStateOf(false) }
    var selectedDestination by remember { mutableStateOf<ChileDestination?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val trips = (tripsState as? UiState.Success)?.data.orEmpty()
    val stamps = (stampsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val posts = (communityState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.readFlag }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            // Branded Hero Top Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(NavyDeep, NavyPrimary)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SnowWhite,
                                modifier = Modifier.size(width = 56.dp, height = 42.dp)
                            ) {
                                BrandLogoImage(modifier = Modifier.padding(4.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "AVENTURAS X CHILE 360°",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SunYellow,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hola, ${profile?.displayName?.split(" ")?.firstOrNull() ?: "Viajero"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SnowWhite.copy(alpha = 0.85f)
                                )
                            }
                        }

                        IconButton(
                            onClick = { showNotifications = true },
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(containerColor = SunYellow, contentColor = NavyDeep) {
                                            Text("$unreadCount")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Abrir notificaciones",
                                    tint = SnowWhite
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    // Hero Banner Image Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        ChilePhoto(
                            drawableRes = R.drawable.img_hero_chile,
                            contentDescription = "Cordillera y lagos de Chile",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            NavyDeep.copy(alpha = 0.85f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(18.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column {
                                Text(
                                    text = "Tú eliges el destino,\nnosotros te ayudamos a vivir la aventura",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SnowWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onNavigateToCrea(null) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SunYellow,
                                        contentColor = NavyDeep
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("hero_plan_trip_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Planear con IA", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    icon = Icons.Default.AutoAwesome,
                    label = "Crea",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).testTag("quick_action_crea"),
                    onClick = { onNavigateToCrea(null) }
                )
                QuickActionPill(
                    icon = Icons.Default.Explore,
                    label = "Mapa",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).testTag("quick_action_vive"),
                    onClick = { onNavigateToVive(null) }
                )
                QuickActionPill(
                    icon = Icons.Default.Verified,
                    label = "Pasaporte",
                    tint = Color(0xFFB38600),
                    modifier = Modifier.weight(1f).testTag("quick_action_pasaporte"),
                    onClick = onNavigateToRecuerda
                )
                QuickActionPill(
                    icon = Icons.Default.Groups,
                    label = "Comunidad",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).testTag("quick_action_comunidad"),
                    onClick = onNavigateToRecuerda
                )
            }
        }

        // Digital Passport Progress Card
        item {
            val points = profile?.points ?: 0L
            val nextGoal = when {
                points < 150 -> 150f
                points < 300 -> 300f
                else -> 600f
            }
            val progress = (points.toFloat() / nextGoal).coerceIn(0.05f, 1f)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable(onClick = onNavigateToRecuerda),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = profile?.level ?: "Explorador Inicial",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${stamps.size} de ${ChileCatalog.destinations.size} sellos · $points pts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = TurquoiseAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Pasaporte",
                                color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = TurquoiseAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // Featured Chilean Destinations Carousel
        item {
            Column {
                Text(
                    text = "Destinos Imperdibles de Chile",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(ChileCatalog.destinations, key = { it.id }) { dest ->
                        val stamped = stamps.any { it.destinationId == dest.id }
                        Card(
                            modifier = Modifier
                                .width(248.dp)
                                .clickable { selectedDestination = dest }
                                .testTag("destination_card_${dest.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth().height(138.dp)) {
                                    ChilePhoto(
                                        drawableRes = dest.imageRes,
                                        contentDescription = dest.name,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = NavyDeep.copy(alpha = 0.78f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = dest.macrozone,
                                            color = SunYellow,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (stamped) {
                                        Surface(
                                            color = TurquoiseAccent,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = "Destino sellado",
                                                tint = NavyDeep,
                                                modifier = Modifier.padding(5.dp).size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = dest.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Región de ${dest.region}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = dest.shortSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Trips Snapshot
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tus Próximas Aventuras",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (trips.isNotEmpty()) {
                        Text(
                            text = "${trips.size} guardados",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (trips.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Aún no tienes itinerarios guardados", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Usa Crea Tu Aventura para generar una ruta personalizada con IA según tu presupuesto en CLP.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    trips.take(2).forEach { trip ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clickable { onOpenSavedTrip(trip) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trip.destination, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${trip.daysCount} días · ${ChileCatalog.formatClp(trip.budgetClp)} · ${trip.tourismType}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Community Highlights Preview
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Comunidad de Viajeros",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                if (posts.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToRecuerda)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Sé el primero en compartir tu ruta", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Publica fotos y recomendaciones de tus viajes en la pestaña Recuerda > Comunidad.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    posts.take(2).forEach { post ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clickable(onClick = onNavigateToRecuerda)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(post.destinationName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = SunYellow, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("${post.rating}/5", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    post.experienceText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onDismiss = { showNotifications = false },
            onMarkRead = onMarkNotificationRead,
            onCreateReminder = onCreateReminder
        )
    }

    selectedDestination?.let { dest ->
        ModalBottomSheet(onDismissRequest = { selectedDestination = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChilePhoto(
                    drawableRes = dest.imageRes,
                    contentDescription = dest.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Text(dest.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${dest.macrozone} · Región de ${dest.region}", style = MaterialTheme.typography.labelLarge)
                }
                Text(dest.shortSummary, style = MaterialTheme.typography.bodyLarge)
                Text("Mejor época: ${dest.bestSeason}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Imperdibles: ${dest.highlights.joinToString(" · ")}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val d = dest
                            selectedDestination = null
                            onNavigateToVive(d)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ver en mapa")
                    }
                    Button(
                        onClick = {
                            val d = dest
                            selectedDestination = null
                            onNavigateToCrea(d)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Planificar con IA")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
