package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChileCatalog
import com.example.model.ChileDestination
import com.example.model.CommunityPost
import com.example.model.PassportStamp
import com.example.model.TravelMemory
import com.example.model.TravelerProfile
import com.example.model.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.ChilePhoto
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.SunYellow
import com.example.ui.theme.TurquoiseAccent
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RecuerdaScreen(
    currentUserId: String,
    profileState: UiState<TravelerProfile?>,
    stampsState: UiState<List<PassportStamp>>,
    memoriesState: UiState<List<TravelMemory>>,
    communityState: UiState<List<CommunityPost>>,
    onUnlockStamp: (ChileDestination, String) -> Unit,
    onAddMemory: (String, String, String, String, String?) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onPublishPost: (String, String, String, String, String, String, Int, String?) -> Unit,
    onToggleHelpfulPost: (CommunityPost) -> Unit,
    onDeletePost: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pasaporte, 1 = Comunidad
    var stampTargetDest by remember { mutableStateOf<ChileDestination?>(null) }
    var showAddMemorySheet by remember { mutableStateOf(false) }
    var showPublishPostSheet by remember { mutableStateOf(false) }
    var communityMacroFilter by remember { mutableStateOf("Todas") }

    val profile = (profileState as? UiState.Success)?.data
    val stamps = (stampsState as? UiState.Success)?.data.orEmpty()
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val posts = (communityState as? UiState.Success)?.data.orEmpty()

    val stampedIds = remember(stamps) { stamps.map { it.destinationId }.toSet() }
    val points = profile?.points ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Recuerda Tu Aventura",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pasaporte Digital, álbum de viajes y Comunidad Chile 360°",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("recuerda_tab_pasaporte")
                    ) {
                        Text("Pasaporte (${stamps.size})")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("recuerda_tab_comunidad")
                    ) {
                        Text("Comunidad (${posts.size})")
                    }
                }
            }
        }

        if (selectedTab == 0) {
            // Digital Passport Cover Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(NavyDeep, NavyPrimary, TurquoiseAccent.copy(alpha = 0.45f))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PASAPORTE DIGITAL CHILE 360°",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SunYellow,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = SunYellow,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "$points pts",
                                        color = NavyDeep,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = profile?.displayName ?: "Viajero Chile 360°",
                                style = MaterialTheme.typography.headlineSmall,
                                color = SnowWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Rango: ${profile?.level ?: "Explorador Inicial"} · ${stamps.size}/${ChileCatalog.destinations.size} sellos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SnowWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Digital Stamps Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sellos Digitales por Destino",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Toca un destino visitado para estampar tu sello y sumar puntos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 2
                    ) {
                        ChileCatalog.destinations.forEach { dest ->
                            val isStamped = dest.id in stampedIds
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth(0.48f)
                                    .clickable {
                                        if (!isStamped) stampTargetDest = dest
                                    }
                                    .testTag("stamp_card_${dest.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isStamped) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(12.dp))) {
                                        ChilePhoto(
                                            drawableRes = dest.imageRes,
                                            contentDescription = dest.name,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isStamped) {
                                            Surface(
                                                color = TurquoiseAccent,
                                                shape = CircleShape,
                                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = "Sello obtenido",
                                                    tint = NavyDeep,
                                                    modifier = Modifier.padding(4.dp).size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(dest.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(
                                        text = if (isStamped) dest.badgeTitle else "+${dest.stampPoints} pts · Tocar para sellar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isStamped) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Rewards & Badges Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Insignias y Recompensas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    ChileCatalog.rewards.forEach { reward ->
                        val unlocked = points >= reward.requiredPoints
                        val ratio = (points.toFloat() / reward.requiredPoints.toFloat()).coerceIn(0f, 1f)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.CardGiftcard,
                                            contentDescription = null,
                                            tint = if (unlocked) SunYellow else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(reward.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(
                                        text = if (unlocked) "Desbloqueada" else "${reward.requiredPoints} pts",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (unlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(reward.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    color = if (unlocked) SunYellow else TurquoiseAccent
                                )
                            }
                        }
                    }
                }
            }

            // Photo Album of Memories
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Álbum de Recuerdos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { showAddMemorySheet = true },
                        modifier = Modifier.testTag("add_memory_button")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agregar foto")
                    }
                }
            }

            if (memories.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(8.dp))
                            Text("Tu álbum está listo para tus fotos de Chile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Guarda recuerdos fotográficos con fecha y destino desde tu galería sin permisos invasivos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(memories, key = { it.id }) { mem ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column {
                            if (mem.imageBase64.isNotBlank()) {
                                Base64Photo(
                                    base64 = mem.imageBase64,
                                    contentDescription = mem.title,
                                    modifier = Modifier.fillMaxWidth().height(190.dp)
                                )
                            }
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${mem.destinationName} · ${mem.travelDate}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar recuerdo", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (mem.caption.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(mem.caption, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Community Feed Tab
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Comunidad de Viajeros", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showPublishPostSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SunYellow, contentColor = NavyDeep),
                            modifier = Modifier.testTag("publish_community_post_button")
                        ) {
                            Text("Publicar", fontWeight = FontWeight.Bold)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Todas", "Norte Grande", "Zona Central", "Sur y Lagos", "Patagonia Austral")) { macro ->
                            FilterChip(
                                selected = communityMacroFilter == macro,
                                onClick = { communityMacroFilter = macro },
                                label = { Text(macro) }
                            )
                        }
                    }
                }
            }

            val visiblePosts = posts.filter {
                communityMacroFilter == "Todas" || it.region.contains(communityMacroFilter, ignoreCase = true) ||
                    ChileCatalog.destinations.any { d -> d.name == it.destinationName && d.macrozone == communityMacroFilter }
            }

            if (visiblePosts.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Comparte la primera experiencia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Publica tus recomendaciones, fotografías y consejos reales de ruta para ayudar a otros viajeros por Chile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(visiblePosts, key = { it.id }) { post ->
                    val isMine = post.authorId == currentUserId
                    val isHelpful = currentUserId in post.likedByUids
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column {
                            if (post.imageBase64.isNotBlank()) {
                                Base64Photo(
                                    base64 = post.imageBase64,
                                    contentDescription = post.title,
                                    modifier = Modifier.fillMaxWidth().height(185.dp)
                                )
                            }
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${post.destinationName} · ${post.authorName}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        repeat(post.rating.toInt().coerceIn(1, 5)) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = SunYellow, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(post.experienceText, style = MaterialTheme.typography.bodyMedium)
                                if (post.recommendationTip.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "Recomendación: ${post.recommendationTip}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { onToggleHelpfulPost(post) }) {
                                        Icon(
                                            imageVector = if (isHelpful) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = "Recomendar experiencia",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Recomendar (${post.helpfulCount})")
                                    }
                                    if (isMine) {
                                        IconButton(onClick = { onDeletePost(post.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Eliminar publicación", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Stamp Destination Dialog
    stampTargetDest?.let { dest ->
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { stampTargetDest = null },
            title = { Text("Sellar ${dest.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Desbloquearás la insignia \"${dest.badgeTitle}\" (+${dest.stampPoints} pts) en tu Pasaporte Digital.")
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Nota de viaje (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUnlockStamp(dest, notes)
                    stampTargetDest = null
                }) {
                    Text("Estampar sello")
                }
            },
            dismissButton = {
                TextButton(onClick = { stampTargetDest = null }) { Text("Cancelar") }
            }
        )
    }

    // Add Memory Photo Sheet (Zero-permission Photo Picker)
    if (showAddMemorySheet) {
        var memDest by remember { mutableStateOf(ChileCatalog.destinations.first().name) }
        var memTitle by remember { mutableStateOf("") }
        var memCaption by remember { mutableStateOf("") }
        var memDate by remember { mutableStateOf("2026-12-25") }
        var memBase64 by remember { mutableStateOf<String?>(null) }

        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    memBase64 = ImageUtils.encodeUriToBase64Thumbnail(context, uri)
                }
            }
        }

        ModalBottomSheet(onDismissRequest = { showAddMemorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Nuevo Recuerdo en tu Álbum", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = memTitle,
                    onValueChange = { memTitle = it },
                    label = { Text("Título del recuerdo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memDest,
                    onValueChange = { memDest = it },
                    label = { Text("Destino") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memDate,
                    onValueChange = { memDate = it },
                    label = { Text("Fecha") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memCaption,
                    onValueChange = { memCaption = it },
                    label = { Text("Descripción o anécdota") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (memBase64 != null) "Foto seleccionada (cambiar)" else "Elegir fotografía de galería")
                }
                if (memBase64 != null) {
                    Base64Photo(
                        base64 = memBase64!!,
                        contentDescription = "Vista previa",
                        modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                Button(
                    onClick = {
                        onAddMemory(memDest, memTitle, memCaption, memDate, memBase64)
                        showAddMemorySheet = false
                    },
                    enabled = memTitle.isNotBlank() && memDest.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar recuerdo")
                }
            }
        }
    }

    // Publish Community Post Sheet
    if (showPublishPostSheet) {
        var postDest by remember { mutableStateOf(ChileCatalog.destinations.first().name) }
        var postRegion by remember { mutableStateOf(ChileCatalog.destinations.first().macrozone) }
        var postTitle by remember { mutableStateOf("") }
        var postBody by remember { mutableStateOf("") }
        var postTip by remember { mutableStateOf("") }
        var postRating by remember { mutableIntStateOf(5) }
        var postBase64 by remember { mutableStateOf<String?>(null) }

        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    postBase64 = ImageUtils.encodeUriToBase64Thumbnail(context, uri)
                }
            }
        }

        ModalBottomSheet(onDismissRequest = { showPublishPostSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Compartir en Comunidad", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChileCatalog.destinations, key = { it.id }) { d ->
                        FilterChip(
                            selected = postDest == d.name,
                            onClick = {
                                postDest = d.name
                                postRegion = d.macrozone
                            },
                            label = { Text(d.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = postTitle,
                    onValueChange = { postTitle = it },
                    label = { Text("Título de tu experiencia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = postBody,
                    onValueChange = { postBody = it },
                    label = { Text("Cuéntanos qué viviste") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = postTip,
                    onValueChange = { postTip = it },
                    label = { Text("Consejo útil para otros viajeros") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Calificación:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    (1..5).forEach { star ->
                        IconButton(onClick = { postRating = star }) {
                            Icon(
                                imageVector = if (star <= postRating) Icons.Default.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star estrellas",
                                tint = SunYellow
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (postBase64 != null) "Foto adjunta (cambiar)" else "Adjuntar foto (opcional)")
                }
                Button(
                    onClick = {
                        onPublishPost(
                            profile?.displayName ?: "Viajero Chile 360°",
                            postDest,
                            postRegion,
                            postTitle,
                            postBody,
                            postTip,
                            postRating,
                            postBase64
                        )
                        showPublishPostSheet = false
                    },
                    enabled = postTitle.trim().length >= 2 && postBody.trim().length >= 4,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Publicar experiencia")
                }
            }
        }
    }
}
