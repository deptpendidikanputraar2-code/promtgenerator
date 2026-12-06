package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BlueprintSectionCard
import com.example.ui.components.MonospaceCodeCard
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.EmeraldSync
import com.example.util.NotificationHelper
import com.google.firebase.auth.FirebaseUser

@Composable
fun FirebaseHubScreen(
    currentUser: FirebaseUser,
    darkTheme: Boolean,
    blueprintCount: Int,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }

    var pushTitle by remember { mutableStateOf("Sinkronisasi Blueprint Selesai") }
    var pushBody by remember {
        mutableStateOf("Modul REST API APK & PWA berhasil disinkronkan dengan Firestore secara real-time.")
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val sent = NotificationHelper.sendLocalPushPreview(context, pushTitle, pushBody)
            onNotify(
                if (sent) "Notifikasi push pratinjau berhasil dikirim!"
                else "Izin diberikan, tetapi gagal menampilkan notifikasi."
            )
        } else {
            onNotify("Izin notifikasi ditolak. Aktifkan di Pengaturan sistem untuk menguji push.")
        }
    }

    val fcmRestPayloadSample = remember(pushTitle, pushBody, currentUser.uid) {
        """
        POST https://fcm.googleapis.com/v1/projects/<PROJECT_ID>/messages:send
        Authorization: Bearer <OAUTH2_ACCESS_TOKEN>
        Content-Type: application/json

        {
          "message": {
            "topic": "user_${currentUser.uid.take(8)}_sync",
            "notification": {
              "title": "${pushTitle.replace("\"", "'")}",
              "body": "${pushBody.replace("\"", "'")}"
            },
            "data": {
              "target": "APK_AND_PWA",
              "action": "SYNC_BLUEPRINT",
              "priority": "high"
            }
          }
        }
        """.trimIndent()
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Firebase & Keamanan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Autentikasi Google Sign-In, status cloud Firestore, App Check, dan notifikasi push",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Authenticated User Profile Card
            item {
                BlueprintSectionCard(
                    title = "Autentikasi Pengguna Aman",
                    subtitle = "Firebase Auth · Google Sign-In via Jetpack Credential Manager",
                    icon = Icons.Filled.VerifiedUser,
                    badge = "TERVERIFIKASI"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Avatar pengguna",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Pengguna Google",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUser.email ?: "Email terverifikasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UID: ${currentUser.uid.take(12)}… · $blueprintCount Blueprint",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }

            // Push Notification Preview & FCM REST Blueprint
            item {
                BlueprintSectionCard(
                    title = "Notifikasi Push (FCM Ready)",
                    subtitle = "Uji saluran notifikasi Android langsung di perangkat dan salin payload FCM HTTP v1",
                    icon = Icons.Filled.NotificationsActive,
                    badge = "FCM v1"
                ) {
                    OutlinedTextField(
                        value = pushTitle,
                        onValueChange = { pushTitle = it.take(80) },
                        label = { Text("Judul Notifikasi Push") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("push_title_input")
                    )

                    OutlinedTextField(
                        value = pushBody,
                        onValueChange = { pushBody = it.take(240) },
                        label = { Text("Isi Pesan Notifikasi") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("push_body_input")
                    )

                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = NotificationHelper.sendLocalPushPreview(context, pushTitle, pushBody)
                                onNotify(
                                    if (sent) "Notifikasi push pratinjau terkirim ke perangkat!"
                                    else "Gagal mengirim notifikasi. Periksa izin sistem."
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("send_push_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kirim Pratinjau Push Notification",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    MonospaceCodeCard(
                        title = "TEMPLATE PAYLOAD FCM HTTP v1",
                        codeText = fcmRestPayloadSample,
                        accentTag = "REST PUSH",
                        onCopy = {
                            copyTextToClipboard(context, "FCM Payload", fcmRestPayloadSample)
                            onNotify("Payload FCM HTTP v1 disalin!")
                        }
                    )

                    Text(
                        text = "Catatan: Untuk pengiriman push jarak jauh (remote FCM) di produksi, aktifkan Firebase Cloud Messaging dan Service Account pada Firebase Console proyek Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Firebase Architecture Health + Theme Preference
            item {
                BlueprintSectionCard(
                    title = "Status Layanan Firebase & Tampilan",
                    subtitle = "Diagnostik modul cloud yang aktif pada proyek Android ini",
                    icon = Icons.Filled.LocalFireDepartment
                ) {
                    StatusItemRow("Firebase AI Logic", "Gemini 4 Hydrogen + 3.5 Flash-Lite Failover")
                    StatusItemRow("Firestore Named DB", databaseId.take(28) + "…")
                    StatusItemRow("Firebase App Check", "Aktif (Debug Token / reCAPTCHA Enterprise)")
                    StatusItemRow("Zero-Trust Rules", "Isolasi /users/{uid}/blueprints & apiLogs")

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DarkMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Tema Gelap Blueprint Studio",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Tersimpan lokal via Jetpack DataStore",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = darkTheme,
                                onCheckedChange = onToggleDarkTheme,
                                modifier = Modifier.testTag("dark_theme_switch")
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
private fun StatusItemRow(label: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Aktif",
            tint = EmeraldSync,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
