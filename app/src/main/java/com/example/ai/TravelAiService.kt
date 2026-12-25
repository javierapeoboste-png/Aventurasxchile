package com.example.ai

import android.util.Log
import com.example.model.TripDay
import com.example.model.TripPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TravelAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class TravelAiService {
    private val itinerarySchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Resumen breve del itinerario personalizado en Chile"),
            "estimatedTotalTime" to Schema.string(description = "Tiempo estimado total de recorridos, ej. '18 horas de recorridos'"),
            "recommendedHotels" to Schema.array(
                items = Schema.string(),
                description = "Lista de 2 a 4 alojamientos recomendados acorde al presupuesto en CLP"
            ),
            "recommendedRestaurants" to Schema.array(
                items = Schema.string(),
                description = "Lista de 2 a 4 restaurantes o picadas recomendadas"
            ),
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer(description = "Número secuencial del día"),
                        "title" to Schema.string(description = "Título de la jornada"),
                        "estimatedDuration" to Schema.string(description = "Duración estimada de los recorridos del día"),
                        "activities" to Schema.array(
                            items = Schema.string(),
                            description = "Lista de 2 a 4 actividades ordenadas del día"
                        ),
                        "tips" to Schema.string(description = "Consejo práctico de logística, horario o presupuesto en CLP")
                    )
                ),
                description = "Distribución de actividades día por día"
            )
        )
    )

    private fun itineraryConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = itinerarySchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryItineraryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = itineraryConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "Eres un planificador turístico experto en Chile para la app Aventuras X Chile 360°. " +
                        "Responde SIEMPRE en español de Chile, con recomendaciones realistas según el presupuesto en pesos chilenos (CLP), " +
                        "horarios y distancias reales. Aclara cuando una sugerencia requiere confirmar reservas o valores vigentes."
                )
            }
        )
    }

    private val fallbackItineraryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = itineraryConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "Eres un planificador turístico experto en Chile para la app Aventuras X Chile 360°. " +
                        "Responde SIEMPRE en español de Chile, con recomendaciones realistas según el presupuesto en pesos chilenos (CLP)."
                )
            }
        )
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val chatSystemInstruction = content {
        text(
            "Eres el asistente turístico en terreno de Aventuras X Chile 360° ('Tú eliges el destino, nosotros te ayudamos a vivir la aventura'). " +
                "Ayuda a viajeros en Chile con rutas, tiempos de traslado, gastronomía local, clima, seguridad en montaña/parques (CONAF, 131/132/133), " +
                "presupuestos en CLP y recomendaciones cercanas. No inventes reservas confirmadas ni precios exactos en tiempo real; indica siempre si conviene verificar horarios vigentes."
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = chatSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = chatSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateStructuredItinerary(
        userId: String,
        destination: String,
        region: String,
        startDate: String,
        endDate: String,
        daysCount: Int,
        travelersCount: Int,
        budgetClp: Long,
        tourismType: String,
        preferences: String
    ): TripPlan {
        val prompt = """
            Diseña un itinerario turístico completo por Chile con los siguientes datos:
            - Destino: $destination ($region)
            - Fechas: $startDate hasta $endDate ($daysCount días)
            - Cantidad de viajeros: $travelersCount
            - Presupuesto total estimado: $budgetClp CLP
            - Tipo de turismo: $tourismType
            - Preferencias y gustos: ${preferences.ifBlank { "Lugares imperdibles, gastronomía local y paisajes" }}

            Distribuye las actividades para exactamente $daysCount días, indicando duración estimada de recorridos, recomendaciones reales de sectores/hoteles y restaurantes acordes al presupuesto en CLP, y consejos prácticos de viaje.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryItineraryModel,
            fallback = fallbackItineraryModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("La IA devolvió una respuesta vacía. Intenta nuevamente.")
        }

        val json = JSONObject(jsonString)
        val summary = json.optString("summary", "Itinerario personalizado para $destination.")
        val estimatedTotalTime = json.optString("estimatedTotalTime", "${daysCount * 5} horas estimadas")

        val hotelsArray = json.optJSONArray("recommendedHotels")
        val hotels = mutableListOf<String>()
        if (hotelsArray != null) {
            for (i in 0 until hotelsArray.length()) {
                hotelsArray.optString(i).takeIf { it.isNotBlank() }?.let { hotels.add(it) }
            }
        }

        val restaurantsArray = json.optJSONArray("recommendedRestaurants")
        val restaurants = mutableListOf<String>()
        if (restaurantsArray != null) {
            for (i in 0 until restaurantsArray.length()) {
                restaurantsArray.optString(i).takeIf { it.isNotBlank() }?.let { restaurants.add(it) }
            }
        }

        val daysArray = json.optJSONArray("days")
        val daysList = mutableListOf<TripDay>()
        if (daysArray != null) {
            for (i in 0 until daysArray.length()) {
                val obj = daysArray.optJSONObject(i) ?: continue
                val actArr = obj.optJSONArray("activities")
                val acts = mutableListOf<String>()
                if (actArr != null) {
                    for (j in 0 until actArr.length()) {
                        actArr.optString(j).takeIf { it.isNotBlank() }?.let { acts.add(it) }
                    }
                }
                daysList.add(
                    TripDay(
                        dayNumber = obj.optInt("dayNumber", i + 1),
                        title = obj.optString("title", "Día ${i + 1}"),
                        estimatedDuration = obj.optString("estimatedDuration", "5 horas"),
                        activities = acts,
                        tips = obj.optString("tips", "")
                    )
                )
            }
        }

        return TripPlan(
            userId = userId,
            destination = destination,
            region = region,
            startDate = startDate,
            endDate = endDate,
            daysCount = daysCount.toLong(),
            travelersCount = travelersCount.toLong(),
            budgetClp = budgetClp,
            tourismType = tourismType,
            preferences = preferences,
            summary = summary,
            recommendedHotels = hotels,
            recommendedRestaurants = restaurants,
            days = daysList,
            estimatedTotalTime = estimatedTotalTime,
            favorite = false
        )
    }

    suspend fun sendAssistantMessageStream(
        history: List<Content>,
        userMessage: String,
        onPartialText: (String) -> Unit
    ): String {
        val replyText = runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
        if (replyText.isBlank()) {
            throw IllegalStateException("El asistente no pudo generar respuesta. Intenta nuevamente.")
        }
        return replyText
    }
}
