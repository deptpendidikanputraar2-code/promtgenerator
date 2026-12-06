package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.network.RestApiSyncClient
import com.example.data.prefs.SyncPreferencesRepository
import com.example.data.repository.FirestoreRepository
import com.example.data.repository.GeminiPromptRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFromGoogle
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FirebaseHubScreen
import com.example.ui.screens.RestApiLabScreen
import com.example.ui.screens.StudioBuilderScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.PromptForgeTheme
import com.example.ui.viewmodel.PromptForgeViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.NetworkMonitor
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    STUDIO(
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_studio"
    ),
    VAULT(
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Filled.FolderSpecial,
        unselectedIcon = Icons.Outlined.FolderSpecial,
        testTag = "nav_tab_vault"
    ),
    API_LAB(
        labelRes = R.string.nav_api_lab,
        selectedIcon = Icons.Filled.Api,
        unselectedIcon = Icons.Outlined.Api,
        testTag = "nav_tab_api_lab"
    ),
    FIREBASE(
        labelRes = R.string.nav_firebase,
        selectedIcon = Icons.Filled.LocalFireDepartment,
        unselectedIcon = Icons.Outlined.LocalFireDepartment,
        testTag = "nav_tab_firebase"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)

        setContent {
            PromptForgeRoot()
        }
    }
}

@Composable
private fun PromptForgeRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val context = LocalContext.current
    val prefsRepo = remember(context) { SyncPreferencesRepository(context) }
    val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.prefs.UserSyncPreferences()
    )

    PromptForgeTheme(darkTheme = prefs.darkTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = {})
            } else {
                key(user.uid) {
                    AuthenticatedPromptForgeShell(currentUser = user)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedPromptForgeShell(currentUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PromptForgeViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PromptForgeViewModel(
                    firestoreRepository = FirestoreRepository(db),
                    geminiRepository = GeminiPromptRepository(),
                    restApiClient = RestApiSyncClient(),
                    prefsRepository = SyncPreferencesRepository(app),
                    networkMonitor = NetworkMonitor(app),
                    currentUserId = currentUser.uid
                )
            }
        }
    )

    val builderConfig by viewModel.builderConfig.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val restSpecState by viewModel.restSpecState.collectAsStateWithLifecycle()
    val blueprintsState by viewModel.blueprintsState.collectAsStateWithLifecycle()
    val apiLogsState by viewModel.apiLogsState.collectAsStateWithLifecycle()
    val restLabState by viewModel.restLabState.collectAsStateWithLifecycle()
    val syncPreferences by viewModel.syncPreferences.collectAsStateWithLifecycle()
    val isDeviceOnline by viewModel.isDeviceOnline.collectAsStateWithLifecycle()
    val savingVault by viewModel.savingVault.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (currentDestination != AppDestination.STUDIO) {
        BackHandler {
            currentDestination = AppDestination.STUDIO
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentDestination) {
                        AppDestination.STUDIO -> StudioBuilderScreen(
                            config = builderConfig,
                            generationState = generationState,
                            restSpecState = restSpecState,
                            isDeviceOnline = isDeviceOnline,
                            activeConnectivityMode = syncPreferences.connectivityMode,
                            savingVault = savingVault,
                            onApplyPreset = viewModel::applyPreset,
                            onUpdateConfig = viewModel::updateConfig,
                            onGeneratePrompt = viewModel::generatePromptWithGemini,
                            onGenerateRestSpec = viewModel::generateRestApiSpecWithGemini,
                            onSaveToVault = viewModel::saveCurrentPromptToVault,
                            onNotify = viewModel::showSnackbar
                        )
                        AppDestination.VAULT -> VaultScreen(
                            blueprintsState = blueprintsState,
                            onToggleStar = viewModel::toggleBlueprintStar,
                            onRenameBlueprint = viewModel::updateBlueprintTitle,
                            onDeleteBlueprint = viewModel::deleteBlueprint,
                            onNavigateToStudio = { currentDestination = AppDestination.STUDIO },
                            onNotify = viewModel::showSnackbar
                        )
                        AppDestination.API_LAB -> RestApiLabScreen(
                            restLabState = restLabState,
                            apiLogsState = apiLogsState,
                            isDeviceOnline = isDeviceOnline,
                            activeConnectivityMode = syncPreferences.connectivityMode,
                            onChangeConnectivityMode = viewModel::changeConnectivityMode,
                            onUpdateRestLab = viewModel::updateRestLab,
                            onExecuteProbe = viewModel::executeRestApiProbe,
                            onDeleteLog = viewModel::deleteApiLog,
                            onNotify = viewModel::showSnackbar
                        )
                        AppDestination.FIREBASE -> FirebaseHubScreen(
                            currentUser = currentUser,
                            darkTheme = syncPreferences.darkTheme,
                            blueprintCount = (blueprintsState as? UiState.Success)?.data?.size ?: 0,
                            onToggleDarkTheme = viewModel::toggleDarkTheme,
                            onSignOut = {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            },
                            onNotify = viewModel::showSnackbar
                        )
                    }
                }
            }
        }
    }
}
