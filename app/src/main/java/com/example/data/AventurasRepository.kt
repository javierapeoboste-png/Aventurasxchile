package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.ChileCatalog
import com.example.model.CommunityPost
import com.example.model.NotificationCategory
import com.example.model.PassportStamp
import com.example.model.TravelMemory
import com.example.model.TravelNotification
import com.example.model.TravelerProfile
import com.example.model.TripDay
import com.example.model.TripPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AventurasRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a la nube.")
    }

    private fun unwrapAndThrowIfNeeded(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String? = null
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureUserProfileInitialized(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión cambiada; operación cancelada." }
            val userDoc = db.collection("users").document(uid)
            val snapshot = userDoc.get().await()
            if (!snapshot.exists()) {
                val firebaseUser = auth.currentUser
                val safeName = (firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: "Viajero Chile 360°").take(80)
                val photoUrl = firebaseUser?.photoUrl?.toString().orEmpty().take(500)
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "city" to "Santiago",
                    "emergencyContact" to "",
                    "bio" to "Explorando Chile de norte a sur con Aventuras X Chile 360°.",
                    "photoUrl" to photoUrl,
                    "avatarBase64" to "",
                    "preferredTourismTypes" to listOf("Naturaleza y Parques", "Aventura y Trekking"),
                    "points" to 50L,
                    "level" to "Explorador Inicial",
                    "remindersEnabled" to true,
                    "offersEnabled" to true,
                    "communityAlertsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc.set(profilePayload).await()

                val welcomeNotif = mapOf(
                    "userId" to uid,
                    "title" to "¡Bienvenido a Aventuras X Chile 360°!",
                    "message" to "Has recibido 50 puntos iniciales en tu Pasaporte Digital. Crea tu primer itinerario o sella un destino chileno.",
                    "category" to NotificationCategory.BENEFIT.name,
                    "readFlag" to false,
                    "scheduledLabel" to "Hoy",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                userDoc.collection("notifications").document("notif_welcome").set(welcomeNotif).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<TravelerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión no coincide." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(TravelerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> unwrapAndThrowIfNeeded(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        city: String,
        emergencyContact: String,
        bio: String,
        preferredTourismTypes: List<String>,
        remindersEnabled: Boolean,
        offersEnabled: Boolean,
        communityAlertsEnabled: Boolean,
        avatarBase64: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión no coincide." }
            val cleanName = displayName.trim().ifBlank { "Viajero Chile 360°" }.take(80)
            val payload = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "city" to city.trim().take(80),
                "emergencyContact" to emergencyContact.trim().take(120),
                "bio" to bio.trim().take(250),
                "preferredTourismTypes" to preferredTourismTypes.take(10),
                "remindersEnabled" to remindersEnabled,
                "offersEnabled" to offersEnabled,
                "communityAlertsEnabled" to communityAlertsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarBase64 != null) {
                payload["avatarBase64"] = avatarBase64.take(350_000)
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTrips(userId: String): Flow<List<TripPlan>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión no coincide." }
        val path = "users/$uid/trips"
        emitAll(
            db.collection("users").document(uid).collection("trips")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> parseTripDoc(doc) }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapAndThrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    private fun parseTripDoc(doc: DocumentSnapshot): TripPlan? {
        val data = doc.data ?: return null
        val rawDays = (data["days"] as? List<*>) ?: emptyList<Any>()
        val parsedDays = rawDays.mapIndexedNotNull { idx, item ->
            val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
            TripDay(
                dayNumber = (map["dayNumber"] as? Number)?.toInt() ?: (idx + 1),
                title = map["title"] as? String ?: "Día ${idx + 1}",
                estimatedDuration = map["estimatedDuration"] as? String ?: "",
                activities = (map["activities"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                tips = map["tips"] as? String ?: ""
            )
        }
        return TripPlan(
            id = doc.id,
            userId = data["userId"] as? String ?: "",
            destination = data["destination"] as? String ?: "",
            region = data["region"] as? String ?: "",
            startDate = data["startDate"] as? String ?: "",
            endDate = data["endDate"] as? String ?: "",
            daysCount = (data["daysCount"] as? Number)?.toLong() ?: parsedDays.size.toLong().coerceAtLeast(1L),
            travelersCount = (data["travelersCount"] as? Number)?.toLong() ?: 1L,
            budgetClp = (data["budgetClp"] as? Number)?.toLong() ?: 0L,
            tourismType = data["tourismType"] as? String ?: "",
            preferences = data["preferences"] as? String ?: "",
            summary = data["summary"] as? String ?: "",
            recommendedHotels = (data["recommendedHotels"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            recommendedRestaurants = (data["recommendedRestaurants"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            days = parsedDays,
            estimatedTotalTime = data["estimatedTotalTime"] as? String ?: "",
            favorite = data["favorite"] as? Boolean ?: false,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    suspend fun saveTrip(userId: String, trip: TripPlan): Result<String> {
        val basePath = "users/$userId/trips"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión no coincide." }
            val collection = db.collection("users").document(uid).collection("trips")
            val isNew = trip.id.isBlank()
            val docRef = if (isNew) collection.document() else collection.document(trip.id)

            val daysMaps = trip.days.take(30).map { it.toFirestoreMap() }
            val commonPayload = mapOf(
                "destination" to trip.destination.trim().take(100).ifBlank { "Chile" },
                "region" to trip.region.trim().take(80).ifBlank { "Chile" },
                "startDate" to trip.startDate.trim().take(40).ifBlank { "Por definir" },
                "endDate" to trip.endDate.trim().take(40).ifBlank { "Por definir" },
                "daysCount" to trip.daysCount.coerceIn(1L, 30L),
                "travelersCount" to trip.travelersCount.coerceIn(1L, 30L),
                "budgetClp" to trip.budgetClp.coerceIn(0L, 100_000_000L),
                "tourismType" to trip.tourismType.trim().take(60).ifBlank { "Aventura" },
                "preferences" to trip.preferences.trim().take(400),
                "summary" to trip.summary.trim().take(1500).ifBlank { "Itinerario personalizado por Chile." },
                "recommendedHotels" to trip.recommendedHotels.take(10),
                "recommendedRestaurants" to trip.recommendedRestaurants.take(10),
                "days" to daysMaps,
                "estimatedTotalTime" to trip.estimatedTotalTime.trim().take(80),
                "favorite" to trip.favorite,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isNew) {
                val createPayload = commonPayload + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
                createNotificationInternal(
                    uid = uid,
                    title = "Itinerario guardado: ${trip.destination}",
                    message = "Tu plan de ${trip.daysCount} días (${ChileCatalog.formatClp(trip.budgetClp)}) ya está disponible en Vive Tu Aventura.",
                    category = NotificationCategory.ACTIVITY,
                    scheduledLabel = trip.startDate
                )
            } else {
                docRef.update(commonPayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (trip.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun toggleTripFavorite(userId: String, tripId: String, favorite: Boolean): Result<Unit> {
        val path = "users/$userId/trips/$tripId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión no coincide." }
            require(tripId.isNotBlank())
            db.collection("users").document(uid).collection("trips").document(tripId)
                .update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrip(userId: String, tripId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(tripId.isNotBlank())
            db.collection("users").document(uid).collection("trips").document(tripId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeStamps(userId: String): Flow<List<PassportStamp>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/stamps"
        emitAll(
            db.collection("users").document(uid).collection("stamps")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PassportStamp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.unlockedAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapAndThrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun unlockStamp(
        userId: String,
        destinationId: String,
        destinationName: String,
        region: String,
        badgeTitle: String,
        pointsAwarded: Int,
        notes: String,
        currentTotalPoints: Long
    ): Result<Unit> {
        val safeStampId = "stamp_${destinationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}".take(100)
        val path = "users/$userId/stamps/$safeStampId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val stampRef = db.collection("users").document(uid).collection("stamps").document(safeStampId)
            val existing = stampRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Ya tienes el sello de $destinationName en tu pasaporte."))
            }
            val safePoints = pointsAwarded.coerceIn(10, 1000)
            val stampPayload = mapOf(
                "userId" to uid,
                "destinationId" to destinationId.take(80),
                "destinationName" to destinationName.take(100),
                "region" to region.take(80),
                "badgeTitle" to badgeTitle.take(80),
                "pointsAwarded" to safePoints,
                "notes" to notes.trim().take(300),
                "unlockedAt" to FieldValue.serverTimestamp()
            )
            stampRef.set(stampPayload).await()

            val updatedPoints = (currentTotalPoints + safePoints).coerceAtMost(1_000_000L)
            val newLevel = ChileCatalog.levelForPoints(updatedPoints)
            db.collection("users").document(uid).update(
                mapOf(
                    "points" to FieldValue.increment(safePoints.toLong()),
                    "level" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            createNotificationInternal(
                uid = uid,
                title = "¡Nuevo sello: $destinationName!",
                message = "Desbloqueaste la insignia \"$badgeTitle\" y sumaste +$safePoints pts en tu Pasaporte Digital.",
                category = NotificationCategory.BENEFIT,
                scheduledLabel = "Recién desbloqueado"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMemories(userId: String): Flow<List<TravelMemory>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TravelMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapAndThrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addMemory(
        userId: String,
        destinationName: String,
        title: String,
        caption: String,
        travelDate: String,
        imageBase64: String?
    ): Result<Unit> {
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("memories").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "destinationName" to destinationName.trim().take(100).ifBlank { "Chile" },
                "title" to title.trim().take(100).ifBlank { "Recuerdo de viaje" },
                "caption" to caption.trim().take(400),
                "travelDate" to travelDate.trim().take(40).ifBlank { "2026" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!imageBase64.isNullOrBlank()) {
                payload["imageBase64"] = imageBase64.take(450_000)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val path = "users/$userId/memories/$memoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<TravelNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TravelNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapAndThrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    private suspend fun createNotificationInternal(
        uid: String,
        title: String,
        message: String,
        category: NotificationCategory,
        scheduledLabel: String
    ) {
        val docRef = db.collection("users").document(uid).collection("notifications").document()
        val payload = mapOf(
            "userId" to uid,
            "title" to title.trim().take(120),
            "message" to message.trim().take(400),
            "category" to category.name,
            "readFlag" to false,
            "scheduledLabel" to scheduledLabel.trim().take(60),
            "createdAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
    }

    suspend fun createNotification(
        userId: String,
        title: String,
        message: String,
        category: NotificationCategory,
        scheduledLabel: String
    ): Result<Unit> {
        val path = "users/$userId/notifications"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            createNotificationInternal(uid, title, message, category, scheduledLabel)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update(mapOf("readFlag" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        val path = "community_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapAndThrowIfNeeded(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun publishCommunityPost(
        userId: String,
        authorName: String,
        destinationName: String,
        region: String,
        title: String,
        experienceText: String,
        recommendationTip: String,
        rating: Int,
        imageBase64: String?
    ): Result<Unit> {
        val path = "community_posts"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTitle = title.trim()
            val cleanBody = experienceText.trim()
            require(cleanTitle.length >= 2) { "El título debe tener al menos 2 caracteres." }
            require(cleanBody.length >= 4) { "Cuéntanos al menos unas palabras de tu experiencia." }

            val docRef = db.collection(path).document()
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Viajero Chile 360°" }.take(80),
                "destinationName" to destinationName.trim().take(100).ifBlank { "Chile" },
                "region" to region.trim().take(80).ifBlank { "Chile" },
                "title" to cleanTitle.take(120),
                "experienceText" to cleanBody.take(1000),
                "recommendationTip" to recommendationTip.trim().take(300),
                "rating" to rating.coerceIn(1, 5),
                "helpfulCount" to 0,
                "likedByUids" to emptyList<String>(),
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!imageBase64.isNullOrBlank()) {
                payload["imageBase64"] = imageBase64.take(450_000)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHelpfulPost(post: CommunityPost): Result<Unit> {
        val path = "community_posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank())
            val alreadyLiked = uid in post.likedByUids
            val newLiked = if (alreadyLiked) {
                post.likedByUids.filterNot { it == uid }
            } else {
                (post.likedByUids + uid).distinct().take(200)
            }
            val newCount = if (alreadyLiked) (post.helpfulCount - 1L).coerceAtLeast(0L) else post.helpfulCount + 1L
            db.collection("community_posts").document(post.id).update(
                mapOf(
                    "helpfulCount" to newCount,
                    "likedByUids" to newLiked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val path = "community_posts/$postId"
        return try {
            requireUserId()
            db.collection("community_posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
