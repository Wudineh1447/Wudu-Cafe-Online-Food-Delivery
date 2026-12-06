package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MenuProduct
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "WuduAiVM"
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

data class AiChatMessage(
    val isUser: Boolean,
    val text: String
)

data class AiComboRecommendation(
    val comboTitle: String,
    val rationale: String,
    val productNames: List<String>
)

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialReply: String) : AiChatUiState
    data object Ready : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

sealed interface AiComboUiState {
    data object Idle : AiComboUiState
    data object Loading : AiComboUiState
    data class Success(val combo: AiComboRecommendation) : AiComboUiState
    data class Error(val message: String) : AiComboUiState
}

sealed interface AdminBriefUiState {
    data object Idle : AdminBriefUiState
    data object Loading : AdminBriefUiState
    data class Streaming(val text: String) : AdminBriefUiState
    data class Success(val text: String) : AdminBriefUiState
    data class Error(val message: String) : AdminBriefUiState
}

class WuduAiViewModel : ViewModel() {

    private val sharedSystemInstruction = content {
        text(
            "You are the friendly, knowledgeable Wudu Cafe Barista & Kitchen AI Concierge in Addis Ababa, Ethiopia. " +
                "Help customers explore Ethiopian coffee (Jebena Buna), breakfast (Chechebsa, Ful), sandwiches, juices, and pastries, " +
                "and assist cafe admins with order operations. Keep replies concise, warm, accurate to the provided menu prices in ETB, " +
                "and support both English and Amharic when asked."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val comboSchema = Schema.obj(
        properties = mapOf(
            "comboTitle" to Schema.string(description = "Catchy short title for the Wudu Cafe combo"),
            "rationale" to Schema.string(description = "One-sentence explanation of why these items pair well"),
            "productNames" to Schema.array(
                items = Schema.string(),
                description = "Exact product names chosen from the provided menu catalog (1 to 3 items)"
            )
        )
    )

    private fun comboConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = comboSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryComboModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = comboConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackComboModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = comboConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val chatHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _comboState = MutableStateFlow<AiComboUiState>(AiComboUiState.Idle)
    val comboState: StateFlow<AiComboUiState> = _comboState.asStateFlow()

    private val _adminBriefState = MutableStateFlow<AdminBriefUiState>(AdminBriefUiState.Idle)
    val adminBriefState: StateFlow<AdminBriefUiState> = _adminBriefState.asStateFlow()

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
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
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

    fun sendBaristaMessage(userText: String, menuProducts: List<MenuProduct>) {
        val cleanInput = userText.trim()
        if (cleanInput.isEmpty()) return

        val menuSummary = if (menuProducts.isEmpty()) {
            "No menu items loaded yet."
        } else {
            menuProducts.filter { it.active }.joinToString("\n") { p ->
                "- ${p.name} (${p.categoryName}): ${p.priceEtb.toInt()} ETB — ${p.description}"
            }
        }

        val promptWithCatalog = buildString {
            if (chatHistory.isEmpty()) {
                appendLine("Current Wudu Cafe Menu:")
                appendLine(menuSummary)
                appendLine()
            }
            append(cleanInput)
        }

        _messages.value = _messages.value + AiChatMessage(isUser = true, text = cleanInput)
        _chatState.value = AiChatUiState.Loading

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    val chat = model.startChat(history = chatHistory.toList())
                    val buffer = StringBuilder()
                    var emittedChunk = false
                    chat.sendMessageStream(promptWithCatalog).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            emittedChunk = true
                            _chatState.value = AiChatUiState.Streaming(buffer.toString())
                        }
                    }
                    if (!emittedChunk) "" else buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    chatHistory.add(content("user") { text(promptWithCatalog) })
                    chatHistory.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + AiChatMessage(isUser = false, text = replyText)
                    _chatState.value = AiChatUiState.Ready
                } else {
                    _chatState.value = AiChatUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Barista AI timed out", e)
                _chatState.value = AiChatUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Barista AI failed", e)
                _chatState.value = AiChatUiState.Error(e.localizedMessage ?: "Failed to reach Gemini AI.")
            }
        }
    }

    fun generateSmartCombo(moodOrBudget: String, menuProducts: List<MenuProduct>) {
        val activeMenu = menuProducts.filter { it.active }
        if (activeMenu.isEmpty()) {
            _comboState.value = AiComboUiState.Error("Menu is empty. Load menu items first.")
            return
        }

        val catalogLines = activeMenu.joinToString("\n") { p ->
            "- ${p.name} (${p.priceEtb.toInt()} ETB, ${p.categoryName})"
        }
        val prompt = """
            Pick 2 or 3 complementary items from this exact Wudu Cafe menu for: "$moodOrBudget".
            Use ONLY exact product names from the list below:
            $catalogLines
        """.trimIndent()

        _comboState.value = AiComboUiState.Loading
        viewModelScope.launch {
            try {
                val jsonString = runWithFallback(
                    primary = primaryComboModel,
                    fallback = fallbackComboModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _comboState.value = AiComboUiState.Error("Model returned empty JSON.")
                    return@launch
                }
                val json = JSONObject(jsonString)
                val title = json.getString("comboTitle")
                val rationale = json.getString("rationale")
                val namesArray = json.getJSONArray("productNames")
                val names = (0 until namesArray.length()).map { namesArray.getString(it) }
                _comboState.value = AiComboUiState.Success(
                    AiComboRecommendation(
                        comboTitle = title,
                        rationale = rationale,
                        productNames = names
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Combo generation timed out", e)
                _comboState.value = AiComboUiState.Error("Combo generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Combo generation failed", e)
                _comboState.value = AiComboUiState.Error(e.localizedMessage ?: "Failed to build combo.")
            }
        }
    }

    fun generateAdminBrief(orders: List<Order>) {
        val pendingCount = orders.count { it.parsedStatus() == OrderStatus.PENDING }
        val preparingCount = orders.count { it.parsedStatus() in listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING) }
        val readyCount = orders.count { it.parsedStatus() == OrderStatus.READY_FOR_PICKUP }
        val outCount = orders.count { it.parsedStatus() == OrderStatus.OUT_FOR_DELIVERY }
        val deliveredCount = orders.count { it.parsedStatus() == OrderStatus.DELIVERED }
        val unverifiedPay = orders.count { it.parsedPaymentStatus() == PaymentStatus.PENDING_VERIFICATION }
        val totalRevenue = orders.filter { it.parsedStatus() != OrderStatus.CANCELLED }.sumOf { it.totalEtb }.toInt()

        val prompt = """
            Provide a crisp 3-bullet operational briefing for the Wudu Cafe Admin based on live data:
            - Total Orders: ${orders.size}
            - Pending Confirmation: $pendingCount
            - Unverified Telebirr/CBE/CBE Birr Payments: $unverifiedPay
            - In Kitchen (Confirmed/Preparing): $preparingCount
            - Ready for Rider Pickup: $readyCount
            - Out for Delivery: $outCount
            - Delivered: $deliveredCount
            - Total Active Revenue: $totalRevenue ETB
            Highlight the most urgent next action for kitchen, payment verification, or rider dispatch.
        """.trimIndent()

        _adminBriefState.value = AdminBriefUiState.Loading
        viewModelScope.launch {
            try {
                val fullText = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _adminBriefState.value = AdminBriefUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _adminBriefState.value = AdminBriefUiState.Success(fullText)
                } else {
                    _adminBriefState.value = AdminBriefUiState.Error("Empty brief returned.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Admin brief timed out", e)
                _adminBriefState.value = AdminBriefUiState.Error("Brief timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Admin brief failed", e)
                _adminBriefState.value = AdminBriefUiState.Error(e.localizedMessage ?: "Failed to generate brief.")
            }
        }
    }

    fun clearChat() {
        chatHistory.clear()
        _messages.value = emptyList()
        _chatState.value = AiChatUiState.Idle
    }
}
