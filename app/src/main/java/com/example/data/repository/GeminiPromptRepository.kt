package com.example.data.repository

import android.util.Log
import com.example.data.model.AiEngine
import com.example.data.model.PromptBuilderConfig
import com.example.data.model.PromptLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "GeminiPromptRepo"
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
    "deadline exceeded"
)

data class GeneratedRestApiBlueprint(
    val baseUrlPattern: String,
    val authHeaderScheme: String,
    val syncStrategy: String,
    val endpoints: List<RestEndpointSpec>
)

data class RestEndpointSpec(
    val method: String,
    val path: String,
    val purpose: String,
    val samplePayload: String
)

class GeminiPromptRepository {

    private val promptArchitectSystemInstruction = content {
        text(
            """
            You are a Principal AI Solutions Architect specializing in crafting high-precision,
            machine-readable application prompts for Google AI Studio, Gemini AI, Claude AI, and Multi-LLM builders.
            Your generated prompts MUST be directly pasteable into AI Studio or an AI coding assistant so the AI immediately understands:
            1. Cross-platform APK (Android Kotlin/Compose) and/or PWA (Web Service Worker + Manifest) deliverables.
            2. Natural Language Processing (NLP) and automated workflow pipelines across platforms.
            3. Database & Backend architecture for reliable cloud storage and real-time data synchronization.
            4. Online, Offline-First, or Hybrid Sync caching & conflict resolution.
            5. Explicit APK <-> Backend/Database communication via efficient REST API endpoints & JSON schemas.
            6. Secure Firebase integration (Authentication, Firestore Security Rules, Push Notifications / FCM, App Check).
            Use clear markdown headings, explicit constraints, and unambiguous technical terminology. Never include conversational filler before or after the prompt.
            """.trimIndent()
        )
    }

    private fun createPromptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = promptArchitectSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryPromptModel by lazy {
        createPromptModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackPromptModel by lazy {
        createPromptModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val restSpecSchema = Schema.obj(
        properties = mapOf(
            "baseUrlPattern" to Schema.string(description = "Recommended REST API base URL pattern, e.g. https://api.example.com/v1"),
            "authHeaderScheme" to Schema.string(description = "Authentication header strategy, e.g. Authorization: Bearer <Firebase_ID_Token>"),
            "syncStrategy" to Schema.string(description = "Brief explanation of online/offline delta sync and conflict resolution"),
            "endpoints" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "method" to Schema.enumeration(listOf("GET", "POST", "PUT", "DELETE")),
                        "path" to Schema.string(description = "REST endpoint path"),
                        "purpose" to Schema.string(description = "Module sync or automation purpose"),
                        "samplePayload" to Schema.string(description = "Compact JSON request or response sample")
                    )
                ),
                description = "4 to 6 core REST API endpoints for cross-module synchronization"
            )
        )
    )

    private fun createRestSpecModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = restSpecSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryRestModel by lazy {
        createRestSpecModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackRestModel by lazy {
        createRestSpecModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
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

    suspend fun generateOptimizedPromptStream(
        config: PromptBuilderConfig,
        onChunk: (String) -> Unit
    ): String {
        val metaPrompt = buildMetaPrompt(config)
        return runWithFallback(primaryPromptModel, fallbackPromptModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(metaPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateStructuredRestSpec(
        config: PromptBuilderConfig
    ): GeneratedRestApiBlueprint {
        val restPrompt = """
            Design a concise REST API synchronization specification for the following application:
            Project: ${config.projectTitle}
            Idea: ${config.projectIdea}
            Platform: ${config.platform.label}
            Database & Backend: ${config.databaseOption}
            Connectivity: ${config.connectivityMode.label}
            Communication Protocol: ${config.communicationProtocol}
            Firebase Integration: ${config.firebaseFeatures.joinToString(", ")}
            NLP & Automation: ${config.automationTags.joinToString(", ")}
            Return 5 essential REST API endpoints covering authentication token verification, real-time module sync, offline delta push, NLP automation trigger, and push notification registration.
        """.trimIndent()

        val jsonString = runWithFallback(primaryRestModel, fallbackRestModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(restPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val endpointsArray = json.getJSONArray("endpoints")
        val endpoints = (0 until endpointsArray.length()).map { idx ->
            val item = endpointsArray.getJSONObject(idx)
            RestEndpointSpec(
                method = item.optString("method", "GET"),
                path = item.optString("path", "/api/v1/sync"),
                purpose = item.optString("purpose", "Module synchronization"),
                samplePayload = item.optString("samplePayload", "{}")
            )
        }
        return GeneratedRestApiBlueprint(
            baseUrlPattern = json.optString("baseUrlPattern", "https://api.app.dev/v1"),
            authHeaderScheme = json.optString("authHeaderScheme", "Authorization: Bearer <token>"),
            syncStrategy = json.optString("syncStrategy", "Delta sync with offline queue"),
            endpoints = endpoints
        )
    }

    fun formatRestBlueprintAsText(spec: GeneratedRestApiBlueprint): String {
        val sb = StringBuilder()
        sb.appendLine("BASE URL: ${spec.baseUrlPattern}")
        sb.appendLine("AUTH: ${spec.authHeaderScheme}")
        sb.appendLine("SYNC: ${spec.syncStrategy}")
        sb.appendLine()
        spec.endpoints.forEach { ep ->
            sb.appendLine("[${ep.method}] ${ep.path}")
            sb.appendLine("  -> ${ep.purpose}")
            sb.appendLine("  Payload: ${ep.samplePayload}")
        }
        return sb.toString().trim()
    }

    private fun buildMetaPrompt(config: PromptBuilderConfig): String {
        val styleNote = when (config.aiEngine) {
            AiEngine.GEMINI -> "Optimize structure specifically for Google AI Studio & Gemini (clear system role, numbered architecture sections, explicit JSON schemas, Firebase AI Logic & Android/Web constraints)."
            AiEngine.CLAUDE -> "Optimize structure specifically for Claude using semantic XML section tags (<role>, <platform_targets>, <nlp_automation>, <backend_database>, <connectivity>, <rest_api_contract>, <firebase_security>, <acceptance_criteria>)."
            AiEngine.MULTI_LLM -> "Optimize structure for universal Multi-LLM portability (Gemini, Claude, GPT) using clean Markdown headers, explicit input/output contracts, and zero ambiguous instructions."
        }
        val languageNote = when (config.promptLanguage) {
            PromptLanguage.ID -> "Write the final prompt in clear, precise Indonesian while keeping standard English technical terms (REST API, JWT, Service Worker, Firestore, FCM, Jetpack Compose)."
            PromptLanguage.EN -> "Write the final prompt in crisp, production-grade English."
            PromptLanguage.BILINGUAL -> "Write the final prompt in Indonesian with English architectural terms and bilingual AI-trigger directives so any LLM recognizes every intent seamlessly."
        }

        return """
            Craft a complete, ready-to-paste AI Studio Master Prompt for building the following application:

            - Project Title: ${config.projectTitle}
            - Core Vision & User Goal: ${config.projectIdea}
            - Target Platform: ${config.platform.label} (${config.platform.subtitle})
            - Target AI Engine Syntax: ${config.aiEngine.label}
            - NLP & Task Automation Modules: ${config.automationTags.joinToString(", ").ifBlank { "Natural Language Processing, Task Automation" }}
            - Database & Backend Stack: ${config.databaseOption}
            - Online/Offline Connectivity Mode: ${config.connectivityMode.label} (${config.connectivityMode.description})
            - APK <-> Backend Communication & REST API: ${config.communicationProtocol}
            - Firebase Integrations: ${config.firebaseFeatures.joinToString(", ").ifBlank { "Firebase Auth, Firestore, FCM Push" }}

            Formatting directives:
            - $styleNote
            - $languageNote
            - Include explicit sections for:
              1. Role & Cross-Platform Objective (APK & PWA parity)
              2. AI/NLP Prompt Recognition & Task Automation Pipeline
              3. Database Schema & Backend Real-Time Sync Architecture
              4. Online / Offline Mode & Conflict Resolution Flow
              5. APK <-> Backend Communication & REST API Endpoints (JSON contract + Retrofit/Fetch)
              6. Firebase Authentication, Push Notifications (FCM), & Zero-Trust Security Rules
              7. UI/UX & Verification Checklist
        """.trimIndent()
    }
}
