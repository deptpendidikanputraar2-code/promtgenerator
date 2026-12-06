package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiEngine
import com.example.data.model.ConnectivityMode
import com.example.data.model.PromptBlueprint
import com.example.data.model.TargetPlatform
import com.example.ui.components.MonospaceCodeCard
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareTextViaIntent
import com.example.ui.theme.AmberForge
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class VaultFilter(val label: String) {
    ALL("Semua"),
    STARRED("Favorit"),
    HYBRID("APK+PWA"),
    APK("APK"),
    PWA("PWA")
}

@Composable
fun VaultScreen(
    blueprintsState: UiState<List<PromptBlueprint>>,
    onToggleStar: (PromptBlueprint) -> Unit,
    onRenameBlueprint: (String, String) -> Unit,
    onDeleteBlueprint: (String) -> Unit,
    onNavigateToStudio: () -> Unit,
    onNotify: (String) -> Unit
) {
    var selectedBlueprintId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(VaultFilter.ALL) }

    val blueprints = (blueprintsState as? UiState.Success)?.data.orEmpty()
    val activeDetail = remember(blueprints, selectedBlueprintId) {
        selectedBlueprintId?.let { id -> blueprints.firstOrNull { it.id == id } }
    }

    if (activeDetail != null) {
        BlueprintDetailView(
            blueprint = activeDetail,
            onBack = { selectedBlueprintId = null },
            onToggleStar = { onToggleStar(activeDetail) },
            onRename = { newTitle -> onRenameBlueprint(activeDetail.id, newTitle) },
            onDelete = {
                onDeleteBlueprint(activeDetail.id)
                selectedBlueprintId = null
            },
            onNotify = onNotify
        )
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Cloud Prompt Vault",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Blueprint prompt tersinkron real-time di Firestore & tersedia offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari blueprint, database, atau protokol…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vault_filter_${filter.name.lowercase()}")
                    )
                }
            }

            when (blueprintsState) {
                UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = blueprintsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val filtered = remember(blueprintsState.data, searchQuery, activeFilter) {
                        blueprintsState.data.filter { bp ->
                            val matchesFilter = when (activeFilter) {
                                VaultFilter.ALL -> true
                                VaultFilter.STARRED -> bp.starred
                                VaultFilter.HYBRID -> bp.platform == TargetPlatform.HYBRID.name
                                VaultFilter.APK -> bp.platform == TargetPlatform.APK.name
                                VaultFilter.PWA -> bp.platform == TargetPlatform.PWA.name
                            }
                            val q = searchQuery.trim().lowercase()
                            val matchesQuery = q.isEmpty() ||
                                bp.title.lowercase().contains(q) ||
                                bp.databaseOption.lowercase().contains(q) ||
                                bp.communicationProtocol.lowercase().contains(q) ||
                                bp.generatedPrompt.lowercase().contains(q)
                            matchesFilter && matchesQuery
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyVaultState(
                            hasAnyBlueprints = blueprintsState.data.isNotEmpty(),
                            onOpenStudio = onNavigateToStudio,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { blueprint ->
                                BlueprintVaultCard(
                                    blueprint = blueprint,
                                    onClick = { selectedBlueprintId = blueprint.id },
                                    onToggleStar = { onToggleStar(blueprint) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    hasAnyBlueprints: Boolean,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_vault_1796297351796),
            contentDescription = "Ilustrasi Vault Blueprint kosong",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(190.dp)
                .clip(RoundedCornerShape(22.dp))
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasAnyBlueprints) "Tidak ada blueprint yang cocok" else stringResource(R.string.empty_vault_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasAnyBlueprints) {
                "Coba ubah kata kunci pencarian atau pilih filter platform lain."
            } else {
                stringResource(R.string.empty_vault_subtitle)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        if (!hasAnyBlueprints) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onOpenStudio,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_vault_open_studio_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.empty_vault_cta))
            }
        }
    }
}

@Composable
private fun BlueprintVaultCard(
    blueprint: PromptBlueprint,
    onClick: () -> Unit,
    onToggleStar: () -> Unit
) {
    val platform = TargetPlatform.fromRaw(blueprint.platform)
    val aiEngine = AiEngine.fromRaw(blueprint.aiEngine)
    val connectivity = ConnectivityMode.fromRaw(blueprint.connectivityMode)
    val dateText = formatTimestampSafely(blueprint.updatedAt ?: blueprint.createdAt)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("vault_blueprint_card_${blueprint.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallTagBadge(platform.shortBadge, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    SmallTagBadge(aiEngine.badge, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    SmallTagBadge(connectivity.shortLabel, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                }
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("star_blueprint_${blueprint.id}")
                ) {
                    Icon(
                        imageVector = if (blueprint.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (blueprint.starred) "Hapus dari favorit" else "Tandai favorit",
                        tint = if (blueprint.starred) AmberForge else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = blueprint.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${blueprint.databaseOption} · ${blueprint.communicationProtocol}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = blueprint.generatedPrompt.replace("\n", " "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "Diperbarui $dateText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlueprintDetailView(
    blueprint: PromptBlueprint,
    onBack: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var draftTitle by remember(blueprint.title) { mutableStateOf(blueprint.title) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val platform = TargetPlatform.fromRaw(blueprint.platform)
    val aiEngine = AiEngine.fromRaw(blueprint.aiEngine)
    val connectivity = ConnectivityMode.fromRaw(blueprint.connectivityMode)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Vault"
                        )
                    }
                    Text(
                        text = blueprint.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(
                        onClick = onToggleStar,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (blueprint.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorit",
                            tint = if (blueprint.starred) AmberForge else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showRenameDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_rename_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Ubah judul")
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Hapus blueprint",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallTagBadge(platform.label, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        SmallTagBadge(aiEngine.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        SmallTagBadge(connectivity.label, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Text(
                        text = "Database & Backend: ${blueprint.databaseOption}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Komunikasi: ${blueprint.communicationProtocol}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (blueprint.firebaseFeatures.isNotEmpty()) {
                        Text(
                            text = "Firebase: ${blueprint.firebaseFeatures.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            MonospaceCodeCard(
                title = "PROMPT AI STUDIO LENGKAP",
                codeText = blueprint.generatedPrompt,
                accentTag = aiEngine.badge,
                onCopy = {
                    copyTextToClipboard(context, blueprint.title, blueprint.generatedPrompt)
                    onNotify("Prompt disalin ke clipboard!")
                },
                onShare = {
                    shareTextViaIntent(context, blueprint.title, blueprint.generatedPrompt)
                }
            )

            if (!blueprint.restApiSpec.isNullOrBlank()) {
                MonospaceCodeCard(
                    title = "KONTRAK REST API & SINKRONISASI",
                    codeText = blueprint.restApiSpec,
                    accentTag = "REST JSON",
                    onCopy = {
                        copyTextToClipboard(context, "${blueprint.title} REST Spec", blueprint.restApiSpec)
                        onNotify("Spesifikasi REST API disalin!")
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Ubah Judul Blueprint") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it.take(120) },
                    label = { Text("Judul baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (draftTitle.isNotBlank()) {
                            onRename(draftTitle.trim())
                            showRenameDialog = false
                        }
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Blueprint?") },
            text = { Text("Blueprint \"${blueprint.title}\" akan dihapus permanen dari Firestore Vault.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SmallTagBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun formatTimestampSafely(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    return formatter.format(date)
}
