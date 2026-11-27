package com.slm.slmai.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.slm.slmai.ui.components.GlassCard
import com.slm.slmai.ui.theme.LocalSlmColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(
    installedAppsCount: Int,
    speechRecognitionAvailable: Boolean,
    accessibilityEnabled: Boolean,
    onBack: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val slmColors = LocalSlmColors.current

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    var notificationGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micGranted = granted
        onRefreshDiagnostics()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationGranted = granted
        onRefreshDiagnostics()
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Permissions & Accessibility", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("permissions_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
        )

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PermissionStatusCard(
                icon = Icons.Rounded.Mic,
                title = "Microphone (RECORD_AUDIO)",
                description = "Required for listening to your Bangla, English, and mixed voice commands.",
                isReady = micGranted,
                readyLabel = "Granted",
                missingLabel = "Required",
                actionContent = {
                    if (!micGranted) {
                        Button(
                            onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            colors = ButtonDefaults.buttonColors(containerColor = slmColors.neonPrimary),
                            modifier = Modifier.testTag("permissions_grant_mic_button"),
                        ) {
                            Text("Grant Microphone", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                },
            )

            PermissionStatusCard(
                icon = Icons.Rounded.AccessibilityNew,
                title = "Accessibility Service (Voice Control)",
                description = "Enables hands-free global commands like Go Back, Go Home, Recents, Notifications, and Screenshot.",
                isReady = accessibilityEnabled,
                readyLabel = "Enabled",
                missingLabel = "Not Enabled",
                actionContent = {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.testTag("permissions_accessibility_button"),
                    ) {
                        Text(if (accessibilityEnabled) "Manage Accessibility" else "Enable Accessibility Service")
                    }
                },
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionStatusCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notifications (POST_NOTIFICATIONS)",
                    description = "Allows assistant alerts and status updates.",
                    isReady = notificationGranted,
                    readyLabel = "Granted",
                    missingLabel = "Optional",
                    actionContent = {
                        if (!notificationGranted) {
                            OutlinedButton(
                                onClick = {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.testTag("permissions_grant_notif_button"),
                            ) {
                                Text("Allow Notifications")
                            }
                        }
                    },
                )
            }

            PermissionStatusCard(
                icon = Icons.Rounded.RecordVoiceOver,
                title = "Android Speech Recognition Engine",
                description = "Uses the device's system speech recognizer with automatic Bangla/English fallback.",
                isReady = speechRecognitionAvailable,
                readyLabel = "Available",
                missingLabel = "Setup Needed",
                actionContent = {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    ) {
                        Text("Open Voice Input Settings")
                    }
                },
            )

            PermissionStatusCard(
                icon = Icons.Rounded.Apps,
                title = "Launchable Apps Visibility",
                description = "Play-compliant <queries> filter discovered $installedAppsCount launchable apps without restricted QUERY_ALL_PACKAGES permission.",
                isReady = installedAppsCount > 0,
                readyLabel = "$installedAppsCount apps ready",
                missingLabel = "Tap refresh",
                actionContent = {
                    OutlinedButton(
                        onClick = onRefreshDiagnostics,
                        modifier = Modifier.testTag("refresh_apps_button"),
                    ) {
                        Text("Refresh App Index")
                    }
                },
            )

            PermissionStatusCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Battery & Lifecycle Optimization",
                description = "SLM AI releases the SpeechRecognizer automatically when paused and uses zero always-on wake-word loops.",
                isReady = true,
                readyLabel = "Optimized",
                missingLabel = "Optimized",
            )

            OutlinedButton(
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_app_settings_button"),
            ) {
                Text("Open Android App Settings")
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    icon: ImageVector,
    title: String,
    description: String,
    isReady: Boolean,
    readyLabel: String,
    missingLabel: String,
    actionContent: (@Composable () -> Unit)? = null,
) {
    val slmColors = LocalSlmColors.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = slmColors.neonPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (isReady) slmColors.successGlow else slmColors.warningGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isReady) readyLabel else missingLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isReady) slmColors.successGlow else slmColors.warningGlow,
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            actionContent?.invoke()
        }
    }
}
