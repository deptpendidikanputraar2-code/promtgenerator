package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiEngine
import com.example.data.model.BuilderPreset
import com.example.data.model.ConnectivityMode
import com.example.data.model.PromptBuilderConfig
import com.example.data.model.PromptCatalog
import com.example.data.model.PromptLanguage
import com.example.data.model.TargetPlatform
import com.example.ui.components.BlueprintSectionCard
import com.example.ui.components.MonospaceCodeCard
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareTextViaIntent
import com.example.ui.viewmodel.PromptGenerationState
import com.example.ui.viewmodel.RestSpecUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioBuilderScreen(
    config: PromptBuilderConfig,
    generationState: PromptGenerationState,
    restSpecState: RestSpecUiState,
    isDeviceOnline: Boolean,
    activeConnectivityMode: ConnectivityMode,
    savingVault: Boolean,
    onApplyPreset: (BuilderPreset) -> Unit,
    onUpdateConfig: ((PromptBuilderConfig) -> PromptBuilderConfig) -> Unit,
    onGeneratePrompt: () -> Unit,
    onGenerateRestSpec: () -> Unit,
    onSaveToVault: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_architect_1796297351923),
                            contentDescription = "Banner studio arsitektur prompt APK dan PWA",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "AI STUDIO PROMPT ARCHITECT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Bangun Prompt APK & PWA",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Terintegrasi Gemini AI, Claude, REST API, Database & Firebase",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SyncStatusBanner(
                        isDeviceOnline = isDeviceOnline,
                        connectivityMode = activeConnectivityMode
                    )

                    // Quick Starter Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PromptCatalog.starterPresets.forEach { preset ->
                            AssistChip(
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("preset_${preset.name.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            // Section 1: Project Idea & Language
            item {
                BlueprintSectionCard(
                    title = "1. Tujuan Aplikasi & Bahasa Prompt",
                    subtitle = "Jelaskan konsep aplikasi agar AI langsung mengenali intent & alur kerja",
                    icon = Icons.Filled.EditNote,
                    badge = config.promptLanguage.name
                ) {
                    OutlinedTextField(
                        value = config.projectTitle,
                        onValueChange = { value ->
                            onUpdateConfig { it.copy(projectTitle = value.take(120)) }
                        },
                        label = { Text("Nama Proyek / Blueprint") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_title_input")
                    )

                    OutlinedTextField(
                        value = config.projectIdea,
                        onValueChange = { value ->
                            onUpdateConfig { it.copy(projectIdea = value.take(1500)) }
                        },
                        label = { Text("Deskripsi Fitur & Otomatisasi NLP") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_idea_input")
                    )

                    Text(
                        text = "Bahasa Output Prompt AI Studio",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PromptLanguage.entries.forEach { lang ->
                            val selected = config.promptLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig { it.copy(promptLanguage = lang) } },
                                label = { Text(lang.label) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("lang_${lang.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Section 2: Platform Target & AI Engine
            item {
                BlueprintSectionCard(
                    title = "2. Platform Target & Engine AI",
                    subtitle = "Pilih target APK/PWA dan sintaks AI agar NLP & automasi optimal",
                    icon = Icons.Filled.Devices,
                    badge = config.platform.shortBadge
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TargetPlatform.entries.forEach { platform ->
                            SelectableOptionRow(
                                title = platform.label,
                                subtitle = platform.subtitle,
                                badge = platform.shortBadge,
                                selected = config.platform == platform,
                                onClick = { onUpdateConfig { it.copy(platform = platform) } },
                                testTag = "platform_${platform.name.lowercase()}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Target Model AI (Format Prompt)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiEngine.entries.forEach { engine ->
                            SelectableOptionRow(
                                title = engine.label,
                                subtitle = engine.description,
                                badge = engine.badge,
                                selected = config.aiEngine == engine,
                                onClick = { onUpdateConfig { it.copy(aiEngine = engine) } },
                                testTag = "engine_${engine.name.lowercase()}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Modul NLP & Task Automation",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PromptCatalog.nlpAutomationModules.forEach { module ->
                            val selected = module in config.automationTags
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateConfig { current ->
                                        val updated = if (selected) {
                                            current.automationTags - module
                                        } else {
                                            current.automationTags + module
                                        }
                                        current.copy(automationTags = updated)
                                    }
                                },
                                label = { Text(module) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }

            // Section 3: Database, Backend & Online/Offline Mode
            item {
                BlueprintSectionCard(
                    title = "3. Database, Backend & Mode Online/Offline",
                    subtitle = "Penyimpanan cloud andal, sinkronisasi real-time & dukungan offline",
                    icon = Icons.Filled.Storage,
                    badge = config.connectivityMode.shortLabel
                ) {
                    Text(
                        text = "Pilihan Database & Backend",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PromptCatalog.databaseBackendOptions.forEach { dbOption ->
                            val selected = config.databaseOption == dbOption
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig { it.copy(databaseOption = dbOption) } },
                                label = { Text(dbOption) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Strategi Fitur Online & Offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConnectivityMode.entries.forEach { mode ->
                            SelectableOptionRow(
                                title = mode.label,
                                subtitle = mode.description,
                                badge = mode.shortLabel,
                                selected = config.connectivityMode == mode,
                                onClick = { onUpdateConfig { it.copy(connectivityMode = mode) } },
                                testTag = "connectivity_${mode.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Section 4: REST API Communication & Firebase Integration
            item {
                BlueprintSectionCard(
                    title = "4. Komunikasi REST API & Integrasi Firebase",
                    subtitle = "Sinkronisasi efisien antar modul sistem, Auth aman & Push Notification",
                    icon = Icons.Filled.Hub,
                    badge = "REST + FCM"
                ) {
                    Text(
                        text = "Protokol Komunikasi APK ↔ Backend & Database",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PromptCatalog.communicationProtocols.forEach { protocol ->
                            val selected = config.communicationProtocol == protocol
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig { it.copy(communicationProtocol = protocol) } },
                                label = { Text(protocol) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.SyncAlt, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Modul Integrasi Firebase",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PromptCatalog.firebaseIntegrationOptions.forEach { feature ->
                            val selected = feature in config.firebaseFeatures
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateConfig { current ->
                                        val updated = if (selected) {
                                            current.firebaseFeatures - feature
                                        } else {
                                            current.firebaseFeatures + feature
                                        }
                                        current.copy(firebaseFeatures = updated)
                                    }
                                },
                                label = { Text(feature) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Filled.LocalFireDepartment,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }

            // Primary Generation Actions
            item {
                val isGenerating = generationState is PromptGenerationState.Loading ||
                    generationState is PromptGenerationState.Streaming
                val isGeneratingRest = restSpecState is RestSpecUiState.Loading

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onGeneratePrompt,
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("generate_prompt_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Gemini AI sedang menyusun prompt…")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_generate_ai),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onGenerateRestSpec,
                        enabled = !isGeneratingRest,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_rest_spec_button")
                    ) {
                        if (isGeneratingRest) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Merancang Kontrak REST API JSON…")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Api,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Spesifikasi REST API & Sync JSON")
                        }
                    }
                }
            }

            // Generated Prompt Output Section
            item {
                AnimatedVisibility(visible = generationState !is PromptGenerationState.Idle) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (generationState) {
                            PromptGenerationState.Idle -> Unit
                            PromptGenerationState.Loading -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                        Text(
                                            text = "Menghubungkan Gemini AI via Firebase AI Logic…",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                            is PromptGenerationState.Streaming -> {
                                MonospaceCodeCard(
                                    title = "HASIL PROMPT AI STUDIO (STREAMING…)",
                                    codeText = generationState.partialText,
                                    accentTag = config.aiEngine.badge,
                                    onCopy = {
                                        copyTextToClipboard(context, config.projectTitle, generationState.partialText)
                                        onNotify("Prompt disalin ke clipboard.")
                                    }
                                )
                            }
                            is PromptGenerationState.Success -> {
                                MonospaceCodeCard(
                                    title = "MASTER PROMPT SIAP AI STUDIO",
                                    codeText = generationState.fullPrompt,
                                    accentTag = "${config.platform.shortBadge} · ${config.aiEngine.badge}",
                                    onCopy = {
                                        copyTextToClipboard(context, config.projectTitle, generationState.fullPrompt)
                                        onNotify("Master prompt berhasil disalin!")
                                    },
                                    onShare = {
                                        shareTextViaIntent(context, config.projectTitle, generationState.fullPrompt)
                                    }
                                )

                                Button(
                                    onClick = onSaveToVault,
                                    enabled = !savingVault,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("save_vault_button")
                                ) {
                                    if (savingVault) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onSecondary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Menyimpan ke Firestore Vault…")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.action_save_vault))
                                    }
                                }
                            }
                            is PromptGenerationState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Gagal Menghasilkan Prompt",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = generationState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Generated REST API Spec Card
            item {
                AnimatedVisibility(visible = restSpecState !is RestSpecUiState.Idle) {
                    when (restSpecState) {
                        RestSpecUiState.Idle -> Unit
                        RestSpecUiState.Loading -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Menyusun kontrak JSON REST API antar modul…")
                                }
                            }
                        }
                        is RestSpecUiState.Success -> {
                            MonospaceCodeCard(
                                title = "SPESIFIKASI REST API & SINKRONISASI",
                                codeText = restSpecState.formattedText,
                                accentTag = "${restSpecState.blueprint.endpoints.size} ENDPOINTS",
                                onCopy = {
                                    copyTextToClipboard(context, "REST API Spec", restSpecState.formattedText)
                                    onNotify("Kontrak REST API disalin!")
                                },
                                onShare = {
                                    shareTextViaIntent(context, "REST API Blueprint", restSpecState.formattedText)
                                }
                            )
                        }
                        is RestSpecUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = restSpecState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SelectableOptionRow(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
