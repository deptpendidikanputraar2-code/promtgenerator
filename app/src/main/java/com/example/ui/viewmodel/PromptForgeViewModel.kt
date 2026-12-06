package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApiSyncLog
import com.example.data.model.BuilderPreset
import com.example.data.model.ConnectivityMode
import com.example.data.model.HttpMethod
import com.example.data.model.PromptBlueprint
import com.example.data.model.PromptBuilderConfig
import com.example.data.network.RestApiResponse
import com.example.data.network.RestApiSyncClient
import com.example.data.prefs.SyncPreferencesRepository
import com.example.data.prefs.UserSyncPreferences
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.GeminiPromptRepository
import com.example.data.repository.GeneratedRestApiBlueprint
import com.example.util.NetworkMonitor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PromptForgeVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface PromptGenerationState {
    data object Idle : PromptGenerationState
    data object Loading : PromptGenerationState
    data class Streaming(val partialText: String) : PromptGenerationState
    data class Success(val fullPrompt: String) : PromptGenerationState
    data class Error(val message: String) : PromptGenerationState
}

sealed interface RestSpecUiState {
    data object Idle : RestSpecUiState
    data object Loading : RestSpecUiState
    data class Success(val blueprint: GeneratedRestApiBlueprint, val formattedText: String) : RestSpecUiState
    data class Error(val message: String) : RestSpecUiState
}

data class RestLabUiState(
    val method: HttpMethod = HttpMethod.GET,
    val endpointUrl: String = "https://jsonplaceholder.typicode.com/posts/1",
    val bearerToken: String = "",
    val jsonBody: String = """{"module":"sync","platform":"APK_PWA","delta":true}""",
    val running: Boolean = false,
    val lastResponse: RestApiResponse? = null,
    val errorMessage: String? = null
)

class PromptForgeViewModel(
    private val firestoreRepository: FirestoreRepository,
    private val geminiRepository: GeminiPromptRepository,
    private val restApiClient: RestApiSyncClient,
    private val prefsRepository: SyncPreferencesRepository,
    private val networkMonitor: NetworkMonitor,
    private val currentUserId: String
) : ViewModel() {

    val blueprintsState: StateFlow<UiState<List<PromptBlueprint>>> =
        firestoreRepository.observeBlueprints(currentUserId)
            .map<List<PromptBlueprint>, UiState<List<PromptBlueprint>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing blueprints", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat Vault Blueprint."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val apiLogsState: StateFlow<UiState<List<ApiSyncLog>>> =
        firestoreRepository.observeApiLogs(currentUserId)
            .map<List<ApiSyncLog>, UiState<List<ApiSyncLog>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing API logs", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat riwayat REST API."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val syncPreferences: StateFlow<UserSyncPreferences> =
        prefsRepository.preferencesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserSyncPreferences()
        )

    val isDeviceOnline: StateFlow<Boolean> =
        networkMonitor.isOnlineFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = true
        )

    private val _builderConfig = MutableStateFlow(PromptBuilderConfig())
    val builderConfig: StateFlow<PromptBuilderConfig> = _builderConfig.asStateFlow()

    private val _generationState = MutableStateFlow<PromptGenerationState>(PromptGenerationState.Idle)
    val generationState: StateFlow<PromptGenerationState> = _generationState.asStateFlow()

    private val _restSpecState = MutableStateFlow<RestSpecUiState>(RestSpecUiState.Idle)
    val restSpecState: StateFlow<RestSpecUiState> = _restSpecState.asStateFlow()

    private val _restLabState = MutableStateFlow(RestLabUiState())
    val restLabState: StateFlow<RestLabUiState> = _restLabState.asStateFlow()

    private val _savingVault = MutableStateFlow(false)
    val savingVault: StateFlow<Boolean> = _savingVault.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _restLabState.update { current ->
                    if (current.endpointUrl == "https://jsonplaceholder.typicode.com/posts/1" &&
                        prefs.defaultRestEndpoint.isNotBlank()
                    ) {
                        current.copy(endpointUrl = prefs.defaultRestEndpoint)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun updateConfig(transform: (PromptBuilderConfig) -> PromptBuilderConfig) {
        _builderConfig.update(transform)
    }

    fun applyPreset(preset: BuilderPreset) {
        _builderConfig.update { current ->
            current.copy(
                projectTitle = preset.title,
                projectIdea = preset.idea,
                platform = preset.platform,
                aiEngine = preset.aiEngine,
                databaseOption = preset.databaseOption,
                connectivityMode = preset.connectivityMode,
                communicationProtocol = preset.communicationProtocol
            )
        }
        showSnackbar("Preset \"${preset.name}\" diterapkan.")
    }

    fun generatePromptWithGemini() {
        val config = _builderConfig.value
        if (config.projectTitle.isBlank() || config.projectIdea.isBlank()) {
            showSnackbar("Isi nama proyek dan deskripsi tujuan aplikasi terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _generationState.value = PromptGenerationState.Loading
            try {
                val fullText = geminiRepository.generateOptimizedPromptStream(
                    config = config,
                    onChunk = { accumulated ->
                        _generationState.value = PromptGenerationState.Streaming(accumulated)
                    }
                )
                if (fullText.isNotBlank()) {
                    _generationState.value = PromptGenerationState.Success(fullText)
                } else {
                    _generationState.value =
                        PromptGenerationState.Error("Gemini AI mengembalikan respons kosong.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini prompt streaming timed out", e)
                _generationState.value = PromptGenerationState.Error(
                    "Permintaan Gemini AI melewati batas waktu. Periksa koneksi lalu coba lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini prompt generation failed", e)
                _generationState.value = PromptGenerationState.Error(
                    e.localizedMessage ?: "Gagal menghasilkan prompt dari Gemini AI."
                )
            }
        }
    }

    fun generateRestApiSpecWithGemini() {
        val config = _builderConfig.value
        viewModelScope.launch {
            _restSpecState.value = RestSpecUiState.Loading
            try {
                val spec = geminiRepository.generateStructuredRestSpec(config)
                val formatted = geminiRepository.formatRestBlueprintAsText(spec)
                _restSpecState.value = RestSpecUiState.Success(spec, formatted)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "REST spec generation timed out", e)
                _restSpecState.value = RestSpecUiState.Error(
                    "Pembuatan spesifikasi REST API melewati batas waktu. Coba lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "REST spec generation failed", e)
                _restSpecState.value = RestSpecUiState.Error(
                    e.localizedMessage ?: "Gagal membuat kontrak REST API."
                )
            }
        }
    }

    fun saveCurrentPromptToVault() {
        val promptText = when (val state = _generationState.value) {
            is PromptGenerationState.Success -> state.fullPrompt
            is PromptGenerationState.Streaming -> state.partialText
            else -> ""
        }
        if (promptText.isBlank()) {
            showSnackbar("Generate prompt dengan Gemini AI terlebih dahulu sebelum menyimpan.")
            return
        }
        val restSpecText = (_restSpecState.value as? RestSpecUiState.Success)?.formattedText

        viewModelScope.launch {
            _savingVault.value = true
            val result = firestoreRepository.saveBlueprint(
                userId = currentUserId,
                config = _builderConfig.value,
                generatedPrompt = promptText,
                restApiSpec = restSpecText
            )
            _savingVault.value = false
            result.onSuccess {
                val modeMsg = if (syncPreferences.value.connectivityMode == ConnectivityMode.OFFLINE_FIRST) {
                    "Tersimpan di cache lokal (akan sinkron saat Online)."
                } else {
                    "Blueprint tersimpan & tersinkron ke Firestore Vault!"
                }
                showSnackbar(modeMsg)
            }.onFailure { err ->
                showSnackbar("Gagal menyimpan: ${err.localizedMessage ?: "Periksa koneksi/izin."}")
            }
        }
    }

    fun toggleBlueprintStar(blueprint: PromptBlueprint) {
        viewModelScope.launch {
            firestoreRepository.toggleStar(currentUserId, blueprint.id, !blueprint.starred)
                .onFailure { err ->
                    showSnackbar("Gagal memperbarui pin: ${err.localizedMessage ?: "Error"}")
                }
        }
    }

    fun updateBlueprintTitle(blueprintId: String, newTitle: String) {
        viewModelScope.launch {
            firestoreRepository.updateBlueprintTitle(currentUserId, blueprintId, newTitle)
                .onSuccess { showSnackbar("Judul blueprint diperbarui.") }
                .onFailure { err ->
                    showSnackbar("Gagal memperbarui judul: ${err.localizedMessage ?: "Error"}")
                }
        }
    }

    fun deleteBlueprint(blueprintId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteBlueprint(currentUserId, blueprintId)
                .onSuccess { showSnackbar("Blueprint dihapus dari Vault.") }
                .onFailure { err ->
                    showSnackbar("Gagal menghapus blueprint: ${err.localizedMessage ?: "Error"}")
                }
        }
    }

    fun updateRestLab(transform: (RestLabUiState) -> RestLabUiState) {
        _restLabState.update(transform)
    }

    fun executeRestApiProbe() {
        val state = _restLabState.value
        if (state.endpointUrl.isBlank()) {
            showSnackbar("Masukkan URL endpoint REST API terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _restLabState.update { it.copy(running = true, errorMessage = null) }
            prefsRepository.setDefaultRestEndpoint(state.endpointUrl)

            val result = restApiClient.executeRequest(
                method = state.method,
                endpointUrl = state.endpointUrl,
                bearerToken = state.bearerToken,
                jsonBody = state.jsonBody
            )

            result.onSuccess { response ->
                _restLabState.update {
                    it.copy(running = false, lastResponse = response, errorMessage = null)
                }
                firestoreRepository.saveApiLog(
                    userId = currentUserId,
                    method = state.method,
                    endpointUrl = state.endpointUrl,
                    statusCode = response.statusCode,
                    latencyMs = response.latencyMs,
                    responsePreview = response.body,
                    succeeded = response.succeeded
                )
            }.onFailure { error ->
                val message = error.localizedMessage ?: "Gagal menghubungi endpoint REST API."
                _restLabState.update {
                    it.copy(running = false, errorMessage = message)
                }
                firestoreRepository.saveApiLog(
                    userId = currentUserId,
                    method = state.method,
                    endpointUrl = state.endpointUrl,
                    statusCode = 0,
                    latencyMs = 0L,
                    responsePreview = message,
                    succeeded = false
                )
            }
        }
    }

    fun deleteApiLog(logId: String) {
        viewModelScope.launch {
            firestoreRepository.deleteApiLog(currentUserId, logId)
                .onFailure { err ->
                    showSnackbar("Gagal menghapus log: ${err.localizedMessage ?: "Error"}")
                }
        }
    }

    fun changeConnectivityMode(mode: ConnectivityMode) {
        viewModelScope.launch {
            prefsRepository.setConnectivityMode(mode)
            _builderConfig.update { it.copy(connectivityMode = mode) }
            firestoreRepository.applyConnectivityMode(mode)
                .onSuccess {
                    showSnackbar("Mode konektivitas diubah ke ${mode.label}.")
                }
                .onFailure { err ->
                    showSnackbar("Mode tersimpan; sinkronisasi jaringan: ${err.localizedMessage ?: "Tertunda"}")
                }
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDarkTheme(enabled)
        }
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
