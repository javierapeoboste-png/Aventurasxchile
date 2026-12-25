package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.TravelAiService
import com.example.data.AventurasRepository
import com.example.location.GeoPointData
import com.example.model.ChileDestination
import com.example.model.CommunityPost
import com.example.model.NotificationCategory
import com.example.model.PassportStamp
import com.example.model.TravelMemory
import com.example.model.TravelNotification
import com.example.model.TravelerProfile
import com.example.model.TripDay
import com.example.model.TripPlan
import com.example.model.UiState
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AssistantMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

sealed interface PlannerUiState {
    data object Idle : PlannerUiState
    data object Loading : PlannerUiState
    data class Ready(val trip: TripPlan, val isSavedInCloud: Boolean = false) : PlannerUiState
    data class Error(val message: String) : PlannerUiState
}

class AventurasViewModel(
    private val repository: AventurasRepository,
    private val aiService: TravelAiService,
    val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private fun <T> Flow<T>.asUiStateFlow(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Error al cargar $tagLabel"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<TravelerProfile?>> =
        repository.observeProfile(currentUserId).asUiStateFlow("perfil")

    val tripsState: StateFlow<UiState<List<TripPlan>>> =
        repository.observeTrips(currentUserId).asUiStateFlow("itinerarios")

    val stampsState: StateFlow<UiState<List<PassportStamp>>> =
        repository.observeStamps(currentUserId).asUiStateFlow("sellos")

    val memoriesState: StateFlow<UiState<List<TravelMemory>>> =
        repository.observeMemories(currentUserId).asUiStateFlow("recuerdos")

    val notificationsState: StateFlow<UiState<List<TravelNotification>>> =
        repository.observeNotifications(currentUserId).asUiStateFlow("notificaciones")

    val communityState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts().asUiStateFlow("comunidad")

    private val _plannerState = MutableStateFlow<PlannerUiState>(PlannerUiState.Idle)
    val plannerState: StateFlow<PlannerUiState> = _plannerState.asStateFlow()

    private val _isSavingTrip = MutableStateFlow(false)
    val isSavingTrip: StateFlow<Boolean> = _isSavingTrip.asStateFlow()

    private val _userLocation = MutableStateFlow<GeoPointData?>(null)
    val userLocation: StateFlow<GeoPointData?> = _userLocation.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private val _chatMessages = MutableStateFlow(
        listOf(
            AssistantMessage(
                id = "welcome_ai",
                isUser = false,
                text = "¡Hola viajero! Soy tu asistente de Aventuras X Chile 360°. Pregúntame sobre rutas cercanas, clima en montaña, horarios CONAF, gastronomía local o cómo ajustar tu presupuesto en CLP."
            )
        )
    )
    val chatMessages: StateFlow<List<AssistantMessage>> = _chatMessages.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfileInitialized(currentUserId)
            if (result.isFailure) {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo inicializar tu perfil en la nube."
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun postFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun updateUserLocation(geoPoint: GeoPointData) {
        _userLocation.value = geoPoint
    }

    fun generateItinerary(
        destination: String,
        region: String,
        startDate: String,
        endDate: String,
        daysCount: Int,
        travelersCount: Int,
        budgetClp: Long,
        tourismType: String,
        preferences: String
    ) {
        viewModelScope.launch {
            _plannerState.value = PlannerUiState.Loading
            try {
                val trip = aiService.generateStructuredItinerary(
                    userId = currentUserId,
                    destination = destination,
                    region = region,
                    startDate = startDate,
                    endDate = endDate,
                    daysCount = daysCount,
                    travelersCount = travelersCount,
                    budgetClp = budgetClp,
                    tourismType = tourismType,
                    preferences = preferences
                )
                _plannerState.value = PlannerUiState.Ready(trip = trip, isSavedInCloud = false)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Itinerary generation timed out", e)
                _plannerState.value = PlannerUiState.Error(
                    "La generación tardó demasiado. Verifica tu conexión e intenta nuevamente."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Itinerary generation failed", e)
                _plannerState.value = PlannerUiState.Error(
                    e.localizedMessage ?: "No se pudo generar el itinerario con IA."
                )
            }
        }
    }

    fun loadTripIntoEditor(trip: TripPlan) {
        _plannerState.value = PlannerUiState.Ready(trip = trip, isSavedInCloud = trip.id.isNotBlank())
    }

    fun updateDraftTrip(transform: (TripPlan) -> TripPlan) {
        val current = _plannerState.value
        if (current is PlannerUiState.Ready) {
            _plannerState.value = current.copy(trip = transform(current.trip), isSavedInCloud = false)
        }
    }

    fun addActivityToDay(dayIndex: Int, activityText: String) {
        val clean = activityText.trim()
        if (clean.isEmpty()) return
        updateDraftTrip { trip ->
            val updatedDays = trip.days.mapIndexed { idx, day ->
                if (idx == dayIndex) day.copy(activities = day.activities + clean) else day
            }
            trip.copy(days = updatedDays)
        }
    }

    fun removeActivityFromDay(dayIndex: Int, activityIndex: Int) {
        updateDraftTrip { trip ->
            val updatedDays = trip.days.mapIndexed { idx, day ->
                if (idx == dayIndex) {
                    day.copy(activities = day.activities.filterIndexed { aIdx, _ -> aIdx != activityIndex })
                } else day
            }
            trip.copy(days = updatedDays)
        }
    }

    fun updateDayTitle(dayIndex: Int, newTitle: String) {
        updateDraftTrip { trip ->
            val updatedDays = trip.days.mapIndexed { idx, day ->
                if (idx == dayIndex) day.copy(title = newTitle) else day
            }
            trip.copy(days = updatedDays)
        }
    }

    fun addCustomDay() {
        updateDraftTrip { trip ->
            if (trip.days.size >= 30) return@updateDraftTrip trip
            val nextNum = trip.days.size + 1
            val newDay = TripDay(
                dayNumber = nextNum,
                title = "Día $nextNum: Exploración libre",
                estimatedDuration = "4 horas",
                activities = listOf("Recorrido local y fotografía"),
                tips = "Ajusta tus horarios según clima local."
            )
            trip.copy(days = trip.days + newDay, daysCount = (trip.days.size + 1).toLong())
        }
    }

    fun saveDraftTrip() {
        val current = _plannerState.value as? PlannerUiState.Ready ?: return
        viewModelScope.launch {
            _isSavingTrip.value = true
            val result = repository.saveTrip(currentUserId, current.trip)
            _isSavingTrip.value = false
            result.onSuccess { docId ->
                _plannerState.value = PlannerUiState.Ready(
                    trip = current.trip.copy(id = docId),
                    isSavedInCloud = true
                )
                _feedbackMessage.value = "Itinerario guardado en tu cuenta."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo guardar el itinerario."
            }
        }
    }

    fun toggleTripFavorite(trip: TripPlan) {
        viewModelScope.launch {
            repository.toggleTripFavorite(currentUserId, trip.id, !trip.favorite)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al actualizar favorito." }
        }
    }

    fun deleteTrip(tripId: String) {
        viewModelScope.launch {
            repository.deleteTrip(currentUserId, tripId)
                .onSuccess { _feedbackMessage.value = "Itinerario eliminado." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "No se pudo eliminar el itinerario." }
        }
    }

    fun sendAssistantMessage(userText: String, locationContext: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _isChatLoading.value) return
        viewModelScope.launch {
            _chatError.value = null
            _isChatLoading.value = true
            _streamingReply.value = ""
            val userMsg = AssistantMessage(
                id = "u_${System.currentTimeMillis()}",
                isUser = true,
                text = clean
            )
            _chatMessages.value = _chatMessages.value + userMsg
            val contextualPrompt = if (locationContext.isNotBlank()) {
                "[Contexto viajero: $locationContext]\nPregunta: $clean"
            } else clean

            try {
                val reply = aiService.sendAssistantMessageStream(
                    history = chatHistory.toList(),
                    userMessage = contextualPrompt,
                    onPartialText = { partial -> _streamingReply.value = partial }
                )
                chatHistory.add(content("user") { text(contextualPrompt) })
                chatHistory.add(content("model") { text(reply) })
                _chatMessages.value = _chatMessages.value + AssistantMessage(
                    id = "m_${System.currentTimeMillis()}",
                    isUser = false,
                    text = reply
                )
                _streamingReply.value = ""
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant stream timed out", e)
                _chatError.value = "El asistente tardó demasiado en responder. Intenta de nuevo."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant stream failed", e)
                _chatError.value = e.localizedMessage ?: "Error al consultar al asistente IA."
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun unlockDestinationStamp(destination: ChileDestination, notes: String) {
        val currentPoints = (profileState.value as? UiState.Success)?.data?.points ?: 0L
        viewModelScope.launch {
            repository.unlockStamp(
                userId = currentUserId,
                destinationId = destination.id,
                destinationName = destination.name,
                region = destination.region,
                badgeTitle = destination.badgeTitle,
                pointsAwarded = destination.stampPoints,
                notes = notes,
                currentTotalPoints = currentPoints
            ).onSuccess {
                _feedbackMessage.value = "¡Sello de ${destination.name} agregado (+${destination.stampPoints} pts)!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "No se pudo registrar el sello."
            }
        }
    }

    fun addTravelMemory(
        destinationName: String,
        title: String,
        caption: String,
        travelDate: String,
        imageBase64: String?
    ) {
        viewModelScope.launch {
            repository.addMemory(currentUserId, destinationName, title, caption, travelDate, imageBase64)
                .onSuccess { _feedbackMessage.value = "Recuerdo guardado en tu álbum." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "No se pudo guardar el recuerdo." }
        }
    }

    fun deleteTravelMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
                .onSuccess { _feedbackMessage.value = "Recuerdo eliminado." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar recuerdo." }
        }
    }

    fun publishCommunityPost(
        authorName: String,
        destinationName: String,
        region: String,
        title: String,
        experienceText: String,
        tip: String,
        rating: Int,
        imageBase64: String?
    ) {
        viewModelScope.launch {
            repository.publishCommunityPost(
                userId = currentUserId,
                authorName = authorName,
                destinationName = destinationName,
                region = region,
                title = title,
                experienceText = experienceText,
                recommendationTip = tip,
                rating = rating,
                imageBase64 = imageBase64
            ).onSuccess {
                _feedbackMessage.value = "Experiencia publicada en la comunidad."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "No se pudo publicar la experiencia."
            }
        }
    }

    fun toggleHelpfulPost(post: CommunityPost) {
        viewModelScope.launch {
            repository.toggleHelpfulPost(post)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al recomendar." }
        }
    }

    fun deleteCommunityPost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess { _feedbackMessage.value = "Publicación eliminada." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Error al eliminar publicación." }
        }
    }

    fun updateProfile(
        displayName: String,
        city: String,
        emergencyContact: String,
        bio: String,
        preferredTourismTypes: List<String>,
        remindersEnabled: Boolean,
        offersEnabled: Boolean,
        communityAlertsEnabled: Boolean,
        avatarBase64: String?
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                city = city,
                emergencyContact = emergencyContact,
                bio = bio,
                preferredTourismTypes = preferredTourismTypes,
                remindersEnabled = remindersEnabled,
                offersEnabled = offersEnabled,
                communityAlertsEnabled = communityAlertsEnabled,
                avatarBase64 = avatarBase64
            ).onSuccess {
                _feedbackMessage.value = "Perfil y preferencias actualizados."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "No se pudo actualizar el perfil."
            }
        }
    }

    fun createReminderNotification(title: String, message: String, scheduledLabel: String) {
        viewModelScope.launch {
            repository.createNotification(
                userId = currentUserId,
                title = title,
                message = message,
                category = NotificationCategory.REMINDER,
                scheduledLabel = scheduledLabel
            ).onSuccess {
                _feedbackMessage.value = "Recordatorio programado en tus avisos."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "No se pudo crear el recordatorio."
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    private companion object {
        const val TAG = "AventurasVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
