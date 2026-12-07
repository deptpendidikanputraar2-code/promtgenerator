package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ApiSyncLog
import com.example.data.model.ConnectivityMode
import com.example.data.model.HttpMethod
import com.example.ui.components.BlueprintSectionCard
import com.example.ui.components.MetricBadge
import com.example.ui.components.MonospaceCodeCard
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.AmberForge
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.RestLabUiState
import com.example.ui.viewmodel.UiState

private data class SampleRestEndpoint(
    val label: String,
    val method: HttpMethod,
    val url: String,
    val body: String = ""
)

private val SAMPLE_ENDPOINTS = listOf(
    SampleRestEndpoint(
        label = "GET Sample JSON",
        method = HttpMethod.GET,
        url = "https://jsonplaceholder.typicode.com/posts/1"
    ),
    SampleRestEndpoint(
        label = "POST Sync Echo",
        method = HttpMethod.POST,
        url = "https://jsonplaceholder.typicode.com/posts",
        body = """{"title":"APK-PWA Sync","module":"promptforge","delta":true}"""
    ),
    SampleRestEndpoint(
        label = "GET Users List",
        method = HttpMethod.GET,
        url = "https://jsonplaceholder.typicode.com/users/1"
    )
)

@Composable
fun RestApiLabScreen(
    restLabState: RestLabUiState,
    apiLogsState: UiState<List<ApiSyncLog>>,
    isDeviceOnline: Boolean,
    activeConnectivityMode: ConnectivityMode,
    onChangeConnectivityMode: (ConnectivityMode) -> Unit,
    onUpdateRestLab: ((RestLabUiState) -> RestLabUiState) -> Unit,
    onExecuteProbe: () -> Unit,
    onDeleteLog: (String) -> Unit,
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "REST API & Sync Lab",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Kontrol mode Online/Offline Firestore dan uji komunikasi REST API Retrofit secara langsung",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SyncStatusBanner(
                        isDeviceOnline = isDeviceOnline,
                        connectivityMode = activeConnectivityMode
                    )
                }
            }

            // Live Online / Offline Sync Switcher
            item {
                BlueprintSectionCard(
                    title = "Kontrol Mode Online & Offline",
                    subtitle = "Ubah strategi sinkronisasi database secara langsung (mengaktifkan/menonaktifkan jaringan Firestore)",
                    icon = Icons.Filled.CloudSync,
                    badge = activeConnectivityMode.shortLabel
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConnectivityMode.entries.forEach { mode ->
                            val selected = activeConnectivityMode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onChangeConnectivityMode(mode) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("sync_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = mode.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = if (selected) "AKTIF" else "PILIH",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Real Retrofit REST API Client
            item {
                BlueprintSectionCard(
                    title = "REST API Client (Retrofit + OkHttp)",
                    subtitle = "Uji efisiensi sinkronisasi data JSON antar modul APK, PWA & backend",
                    icon = Icons.Filled.Api,
                    badge = restLabState.method.label
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SAMPLE_ENDPOINTS.forEach { sample ->
                            AssistChip(
                                onClick = {
                                    onUpdateRestLab {
                                        it.copy(
                                            method = sample.method,
                                            endpointUrl = sample.url,
                                            jsonBody = sample.body.ifBlank { it.jsonBody }
                                        )
                                    }
                                },
                                label = { Text(sample.label) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HttpMethod.entries.forEach { method ->
                            FilterChip(
                                selected = restLabState.method == method,
                                onClick = { onUpdateRestLab { it.copy(method = method) } },
                                label = { Text(method.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("http_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = restLabState.endpointUrl,
                        onValueChange = { url -> onUpdateRestLab { it.copy(endpointUrl = url.take(500)) } },
                        label = { Text("Endpoint URL (https://…)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rest_endpoint_url_input")
                    )

                    OutlinedTextField(
                        value = restLabState.bearerToken,
                        onValueChange = { token -> onUpdateRestLab { it.copy(bearerToken = token) } },
                        label = { Text("Authorization Bearer Token (Opsional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rest_bearer_input")
                    )

                    if (restLabState.method == HttpMethod.POST || restLabState.method == HttpMethod.PUT) {
                        OutlinedTextField(
                            value = restLabState.jsonBody,
                            onValueChange = { body -> onUpdateRestLab { it.copy(jsonBody = body.take(4000)) } },
                            label = { Text("JSON Request Body") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rest_json_body_input")
                        )
                    }

                    Button(
                        onClick = onExecuteProbe,
                        enabled = !restLabState.running,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("execute_rest_api_button")
                    ) {
                        if (restLabState.running) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Mengirim Request REST API…")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Kirim ${restLabState.method.label} Request",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    restLabState.errorMessage?.let { errorMsg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    restLabState.lastResponse?.let { resp ->
                        val accent = if (resp.succeeded) EmeraldSync else MaterialTheme.colorScheme.error
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricBadge(
                                label = "HTTP Status",
                                value = "${resp.statusCode}",
                                accentColor = accent,
                                modifier = Modifier.weight(1f)
                            )
                            MetricBadge(
                                label = "Latensi",
                                value = "${resp.latencyMs} ms",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        MonospaceCodeCard(
                            title = "RESPONSE BODY",
                            codeText = resp.body,
                            accentTag = resp.contentType.substringBefore(";"),
                            onCopy = {
                                copyTextToClipboard(context, "REST Response", resp.body)
                                onNotify("Response JSON disalin!")
                            }
                        )
                    }
                }
            }

            // Sync & API Call History Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Riwayat Sinkronisasi REST API (Firestore)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            when (apiLogsState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = apiLogsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    if (apiLogsState.data.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada log uji REST API. Tekan tombol Kirim Request di atas untuk mulai merekam metrik sinkronisasi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(apiLogsState.data, key = { it.id }) { log ->
                            ApiLogRowCard(
                                log = log,
                                onReplay = {
                                    onUpdateRestLab {
                                        it.copy(
                                            method = HttpMethod.fromRaw(log.method),
                                            endpointUrl = log.endpointUrl
                                        )
                                    }
                                    onNotify("Endpoint dimuat ke formulir REST Lab.")
                                },
                                onDelete = { onDeleteLog(log.id) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ApiLogRowCard(
    log: ApiSyncLog,
    onReplay: () -> Unit,
    onDelete: () -> Unit
) {
    val statusAccent = when {
        log.succeeded -> EmeraldSync
        log.statusCode in 400..499 -> AmberForge
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onReplay)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusAccent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "${log.method} ${if (log.statusCode > 0) log.statusCode else "ERR"}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = log.endpointUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${log.latencyMs} ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Hapus log API",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
