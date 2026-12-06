package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TargetPlatform(val label: String, val shortBadge: String, val subtitle: String) {
    HYBRID("Hybrid APK + PWA", "APK+PWA", "Lintas platform Android & Web Progresif"),
    APK("Android APK", "APK", "Native Kotlin Jetpack Compose"),
    PWA("Web PWA", "PWA", "Service Worker + Installable Web App");

    companion object {
        fun fromRaw(raw: String): TargetPlatform =
            entries.firstOrNull { it.name == raw } ?: HYBRID
    }
}

enum class AiEngine(val label: String, val badge: String, val description: String) {
    GEMINI("Gemini AI", "GEMINI", "Dioptimalkan untuk Google AI Studio & Firebase AI Logic"),
    CLAUDE("Claude AI", "CLAUDE", "XML tags terstruktur, reasoning eksplisit & tool-use"),
    MULTI_LLM("Multi-LLM Universal", "MULTI-AI", "Kompatibel lintas Gemini, Claude, dan GPT");

    companion object {
        fun fromRaw(raw: String): AiEngine =
            entries.firstOrNull { it.name == raw } ?: GEMINI
    }
}

enum class ConnectivityMode(val label: String, val shortLabel: String, val description: String) {
    HYBRID_SYNC(
        "Online & Offline (Hybrid)",
        "Hybrid Sync",
        "Cache lokal otomatis + antrean sinkronisasi cloud real-time"
    ),
    ONLINE_ONLY(
        "Online-First (Real-Time)",
        "Online-First",
        "Streaming langsung ke cloud dengan latensi rendah"
    ),
    OFFLINE_FIRST(
        "Offline-First (Lokal + Sync)",
        "Offline-First",
        "Prioritas penyimpanan lokal, sinkronisasi saat koneksi kembali"
    );

    companion object {
        fun fromRaw(raw: String): ConnectivityMode =
            entries.firstOrNull { it.name == raw } ?: HYBRID_SYNC
    }
}

enum class PromptLanguage(val label: String) {
    BILINGUAL("Bilingual (ID + EN)"),
    ID("Bahasa Indonesia"),
    EN("English (Global)");

    companion object {
        fun fromRaw(raw: String): PromptLanguage =
            entries.firstOrNull { it.name == raw } ?: BILINGUAL
    }
}

enum class HttpMethod(val label: String) {
    GET("GET"),
    POST("POST"),
    PUT("PUT"),
    DELETE("DELETE");

    companion object {
        fun fromRaw(raw: String): HttpMethod =
            entries.firstOrNull { it.name == raw } ?: GET
    }
}

object PromptCatalog {
    val databaseBackendOptions = listOf(
        "Firebase Firestore + Cloud Functions",
        "Supabase (PostgreSQL + Realtime)",
        "PostgreSQL + FastAPI / Node.js",
        "MongoDB Atlas + Express REST",
        "Room Local SQLite + Cloud Sync"
    )

    val communicationProtocols = listOf(
        "REST API (Retrofit + Fetch JSON)",
        "REST API + WebSocket Real-Time",
        "REST API + Delta Sync & ETag",
        "REST API + GraphQL Gateway"
    )

    val firebaseIntegrationOptions = listOf(
        "Firebase Auth (Google Sign-In)",
        "FCM Push Notifications",
        "Firestore Real-Time Sync",
        "Firebase App Check",
        "Cloud Functions Webhook"
    )

    val nlpAutomationModules = listOf(
        "Natural Language Processing",
        "Task Automation Workflows",
        "Structured JSON Schema",
        "Cross-Platform Agent Sync",
        "Smart Intent Routing",
        "Multimodal Input & Voice"
    )

    val starterPresets = listOf(
        BuilderPreset(
            name = "Smart Ops APK+PWA",
            title = "Smart Field Operations & Automation",
            idea = "Aplikasi operasional lapangan lintas APK & PWA dengan asisten perintah bahasa alami untuk otomatisasi laporan, manajemen inventaris, sinkronisasi REST API antar modul, dan notifikasi tugas instan.",
            platform = TargetPlatform.HYBRID,
            aiEngine = AiEngine.GEMINI,
            databaseOption = databaseBackendOptions[0],
            connectivityMode = ConnectivityMode.HYBRID_SYNC,
            communicationProtocol = communicationProtocols[0]
        ),
        BuilderPreset(
            name = "Omnichannel Commerce",
            title = "AI Commerce & Inventory Sync",
            idea = "Sistem toko dan kasir omnichannel (APK kasir + PWA admin) dengan analitik NLP berbasis Claude & Gemini, sinkronisasi stok real-time via REST API, mode kasir offline, serta notifikasi pesanan Firebase.",
            platform = TargetPlatform.HYBRID,
            aiEngine = AiEngine.MULTI_LLM,
            databaseOption = databaseBackendOptions[1],
            connectivityMode = ConnectivityMode.OFFLINE_FIRST,
            communicationProtocol = communicationProtocols[2]
        ),
        BuilderPreset(
            name = "AI Workflow Studio",
            title = "Automated NLP Task Hub",
            idea = "Platform otomatisasi tugas cerdas berbasis bahasa alami yang mengubah instruksi harian pengguna menjadi jadwal, webhook REST API, dan aksi lintas perangkat Android serta web PWA secara aman.",
            platform = TargetPlatform.PWA,
            aiEngine = AiEngine.CLAUDE,
            databaseOption = databaseBackendOptions[2],
            connectivityMode = ConnectivityMode.ONLINE_ONLY,
            communicationProtocol = communicationProtocols[1]
        )
    )
}

data class BuilderPreset(
    val name: String,
    val title: String,
    val idea: String,
    val platform: TargetPlatform,
    val aiEngine: AiEngine,
    val databaseOption: String,
    val connectivityMode: ConnectivityMode,
    val communicationProtocol: String
)

data class PromptBuilderConfig(
    val projectTitle: String = "Smart Task Automation Suite",
    val projectIdea: String = "Aplikasi asisten otomatisasi tugas lintas APK dan PWA yang memahami perintah bahasa alami untuk manajemen workflow, sinkronisasi modul via REST API, penyimpanan cloud real-time, serta notifikasi push Firebase.",
    val platform: TargetPlatform = TargetPlatform.HYBRID,
    val aiEngine: AiEngine = AiEngine.GEMINI,
    val databaseOption: String = PromptCatalog.databaseBackendOptions.first(),
    val connectivityMode: ConnectivityMode = ConnectivityMode.HYBRID_SYNC,
    val communicationProtocol: String = PromptCatalog.communicationProtocols.first(),
    val firebaseFeatures: Set<String> = setOf(
        "Firebase Auth (Google Sign-In)",
        "FCM Push Notifications",
        "Firestore Real-Time Sync",
        "Firebase App Check"
    ),
    val automationTags: Set<String> = setOf(
        "Natural Language Processing",
        "Task Automation Workflows",
        "Structured JSON Schema",
        "Cross-Platform Agent Sync"
    ),
    val promptLanguage: PromptLanguage = PromptLanguage.BILINGUAL
)

@Keep
@IgnoreExtraProperties
data class PromptBlueprint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val platform: String = TargetPlatform.HYBRID.name,
    val aiEngine: String = AiEngine.GEMINI.name,
    val databaseOption: String = "",
    val connectivityMode: String = ConnectivityMode.HYBRID_SYNC.name,
    val communicationProtocol: String = "",
    val firebaseFeatures: List<String> = emptyList(),
    val automationTags: List<String> = emptyList(),
    val promptLanguage: String = PromptLanguage.BILINGUAL.name,
    val generatedPrompt: String = "",
    val restApiSpec: String? = null,
    val starred: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApiSyncLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val method: String = HttpMethod.GET.name,
    val endpointUrl: String = "",
    val statusCode: Long = 0L,
    val latencyMs: Long = 0L,
    val responsePreview: String = "",
    val succeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
