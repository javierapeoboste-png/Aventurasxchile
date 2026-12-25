package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.core.signOut
import com.example.model.ChileCatalog
import com.example.model.TravelerProfile
import com.example.model.TripPlan
import com.example.model.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.SunYellow
import com.example.ui.theme.TurquoiseAccent
import com.example.util.ImageUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerfilScreen(
    profileState: UiState<TravelerProfile?>,
    tripsState: UiState<List<TripPlan>>,
    onSaveProfile: (
        displayName: String,
        city: String,
        emergencyContact: String,
        bio: String,
        preferredTypes: List<String>,
        remindersEnabled: Boolean,
        offersEnabled: Boolean,
        communityAlertsEnabled: Boolean,
        avatarBase64: String?
    ) -> Unit,
    onOpenSavedTrip: (TripPlan) -> Unit,
    onDeleteTrip: (String) -> Unit,
    onCreateReminder: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseUser = Firebase.auth.currentUser
    val profile = (profileState as? UiState.Success)?.data
    val savedTrips = (tripsState as? UiState.Success)?.data.orEmpty()

    var displayName by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var preferredTypes by remember { mutableStateOf<List<String>>(emptyList()) }
    var remindersEnabled by remember { mutableStateOf(true) }
    var offersEnabled by remember { mutableStateOf(true) }
    var communityAlertsEnabled by remember { mutableStateOf(true) }
    var newAvatarBase64 by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName
            city = profile.city
            emergencyContact = profile.emergencyContact
            bio = profile.bio
            preferredTypes = profile.preferredTourismTypes
            remindersEnabled = profile.remindersEnabled
            offersEnabled = profile.offersEnabled
            communityAlertsEnabled = profile.communityAlertsEnabled
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = ImageUtils.encodeUriToBase64Thumbnail(context, uri, maxDimension = 360, quality = 70)
                if (encoded != null) {
                    newAvatarBase64 = encoded
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDeep)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val effectiveAvatar = newAvatarBase64 ?: profile?.avatarBase64.orEmpty()
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(TurquoiseAccent.copy(alpha = 0.25f))
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            effectiveAvatar.isNotBlank() -> {
                                Base64Photo(
                                    base64 = effectiveAvatar,
                                    contentDescription = "Foto de perfil",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            !profile?.photoUrl.isNullOrBlank() -> {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = "Foto de perfil Google",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            else -> {
                                Icon(Icons.Default.Person, contentDescription = null, tint = SnowWhite, modifier = Modifier.size(36.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: firebaseUser?.displayName ?: "Viajero Chile 360°",
                            style = MaterialTheme.typography.titleLarge,
                            color = SnowWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = firebaseUser?.email ?: "Sesión Google verificada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SnowWhite.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(color = SunYellow, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "${profile?.level ?: "Explorador Inicial"} · ${profile?.points ?: 0L} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    IconButton(onClick = {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Cambiar foto de perfil", tint = SunYellow)
                    }
                }
            }
        }

        // Personal Info & Preferences Form
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Datos Personales y Preferencias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nombre del viajero") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("Ciudad de origen") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emergencyContact,
                        onValueChange = { emergencyContact = it },
                        label = { Text("Contacto de emergencia (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Sobre mí") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Preferencias turísticas", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChileCatalog.tourismTypes.forEach { type ->
                            val selected = type in preferredTypes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    preferredTypes = if (selected) preferredTypes - type else (preferredTypes + type).take(10)
                                },
                                label = { Text(type) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName,
                                city,
                                emergencyContact,
                                bio,
                                preferredTypes,
                                remindersEnabled,
                                offersEnabled,
                                communityAlertsEnabled,
                                newAvatarBase64
                            )
                        },
                        enabled = displayName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button")
                    ) {
                        Text("Guardar cambios")
                    }
                }
            }
        }

        // Notification Settings
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("Sistema de Notificaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    NotificationToggleRow("Recordatorios de viajes y salidas", remindersEnabled) { remindersEnabled = it }
                    NotificationToggleRow("Nuevas experiencias y beneficios", offersEnabled) { offersEnabled = it }
                    NotificationToggleRow("Avisos de la comunidad", communityAlertsEnabled) { communityAlertsEnabled = it }

                    OutlinedButton(
                        onClick = {
                            onCreateReminder(
                                "Checklist de equipaje Chile 360°",
                                "Revisa documentos, reserva CONAF y abrigo por capas antes de salir.",
                                "Próximo viaje"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Crear recordatorio rápido")
                    }
                }
            }
        }

        // Saved Trips Quick Manager
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Viajes Guardados (${savedTrips.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (savedTrips.isEmpty()) {
                        Text("Aún no has guardado itinerarios.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        savedTrips.forEach { trip ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSavedTrip(trip) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trip.destination, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${trip.daysCount} días · ${ChileCatalog.formatClp(trip.budgetClp)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteTrip(trip.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar viaje", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Account Security & Sign Out
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("Seguridad y Cuenta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Tu cuenta utiliza autenticación federada con Google. La recuperación de contraseña y verificación en dos pasos se administran directamente desde tu Cuenta de Google.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Gestionar recuperación y contraseña Google")
                    }
                    Button(
                        onClick = {
                            signOut(credentialManager = credentialManager, scope = scope)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cerrar sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
