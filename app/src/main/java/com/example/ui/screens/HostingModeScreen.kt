package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.HostedProjectEntity
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextSecondary
import com.example.viewmodel.HostingUiState

@Composable
fun HostingModeScreen(
    uiState: HostingUiState,
    projects: List<HostedProjectEntity>,
    onBack: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onFilePermissionGranted: () -> Unit,
    onBotTokenChange: (String) -> Unit,
    onAdminChatIdChange: (String) -> Unit,
    onVerifyBotGetMe: () -> Unit,
    onVerifyBotSandbox: () -> Unit,
    onLoginChatIdDirectly: () -> Unit = {},
    onSendSixDigitOtp: () -> Unit,
    onOtpInputChange: (String) -> Unit,
    onVerifyOtpLogin: () -> Unit,
    onLogoutSession: () -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onZipUriSelected: (Uri, String) -> Unit,
    onGenerateSampleZip: () -> Unit,
    onApproveProject: (HostedProjectEntity) -> Unit,
    onRunOrStopProject: (HostedProjectEntity) -> Unit,
    onDeleteProject: (HostedProjectEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val zipDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onFilePermissionGranted()
            val nameHint = uri.lastPathSegment?.substringAfterLast('/') ?: "project_bundle.zip"
            onZipUriSelected(uri, nameHint)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onToggleForegroundService(true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 650.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("hosting_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = CyberEmerald
                        )
                    }
                    Column {
                        Text(
                            text = "Hosting Mode",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Telegram Bot OTP • Termux Runner • ZIP Upload",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberTextSecondary
                        )
                    }
                }

                if (uiState.isCurrentUserAdmin) {
                    OutlinedButton(
                        onClick = onOpenAdminPanel,
                        border = BorderStroke(1.dp, CyberPurple),
                        modifier = Modifier.testTag("hosting_open_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Panel",
                            tint = CyberPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Admin Panel", color = CyberPurple)
                    }
                }
            }

            // STEP 1: Storage / File Access Authorization
            HostingStepCard(
                stepNumber = "1",
                title = "Storage & ZIP Archive Access",
                subtitle = "Grant document picker access to import .zip bot bundles & parse requirements.txt",
                accentColor = CyberCyan
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.hasFileAccessGranted) Icons.Default.CheckCircle else Icons.Default.FolderOpen,
                            contentDescription = "Storage status",
                            tint = if (uiState.hasFileAccessGranted) CyberEmerald else CyberCyan
                        )
                        Text(
                            text = if (uiState.hasFileAccessGranted) "Document & ZIP Access Ready" else "Scoped Storage SAF Ready",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = onFilePermissionGranted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.hasFileAccessGranted) CyberEmerald else CyberCyan,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier.testTag("grant_storage_access_button")
                    ) {
                        Text(
                            text = if (uiState.hasFileAccessGranted) "Authorized" else "Authorize Files",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // STEP 2 & 3: Bot Token (@BotFather) + Admin Chat ID -> background getMe verification
            HostingStepCard(
                stepNumber = "2 & 3",
                title = "Telegram Bot Token & Admin Chat ID",
                subtitle = "Stored encrypted in Android Keystore. Background getMe verifies bot identity.",
                accentColor = CyberEmerald
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.botTokenInput,
                        onValueChange = onBotTokenChange,
                        label = { Text("Telegram Bot Token (from @BotFather)") },
                        placeholder = { Text("123456789:AAH_your_botfather_token") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        leadingIcon = {
                            Icon(Icons.Default.Key, contentDescription = null, tint = CyberEmerald)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bot_token_input")
                    )

                    OutlinedTextField(
                        value = uiState.adminChatIdInput,
                        onValueChange = onAdminChatIdChange,
                        label = { Text("Telegram Chat ID (First Registered = Admin)") },
                        placeholder = { Text("e.g. 5960319648") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = CyberCyan)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_chat_id_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onVerifyBotGetMe,
                            enabled = !uiState.isVerifyingBot,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberEmerald,
                                contentColor = CyberBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("verify_getme_button")
                        ) {
                            if (uiState.isVerifyingBot) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = CyberBackground,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Verify via getMe", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onVerifyBotSandbox,
                            border = BorderStroke(1.dp, CyberCyan),
                            modifier = Modifier.testTag("quick_sandbox_bot_button")
                        ) {
                            Text("Demo Bot", color = CyberCyan)
                        }

                        Button(
                            onClick = onLoginChatIdDirectly,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("direct_admin_login_button")
                        ) {
                            Text("Admin Login", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Show Verified Bot Name and "Start" Button once getMe succeeds
                    AnimatedVisibility(visible = uiState.isBotVerified) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verified_bot_banner"),
                            shape = RoundedCornerShape(14.dp),
                            color = CyberSurfaceElevated,
                            border = BorderStroke(1.dp, CyberEmerald)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Verified Bot",
                                        tint = CyberEmerald
                                    )
                                    Column {
                                        Text(
                                            text = uiState.verifiedBotName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "@${uiState.verifiedBotUsername} • Ready",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyberEmerald
                                        )
                                    }
                                }

                                Button(
                                    onClick = onSendSixDigitOtp,
                                    enabled = !uiState.isSendingOtp,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberCyan,
                                        contentColor = CyberBackground
                                    ),
                                    modifier = Modifier.testTag("start_send_otp_button")
                                ) {
                                    Text("Start", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // STEP 4, 7 & 8: 6-Digit OTP with Emoji Registration & Login
            HostingStepCard(
                stepNumber = "4, 7 & 8",
                title = "6-Digit Emoji OTP Verification & Login",
                subtitle = "First-time & returning Chat IDs authenticate via 6-digit OTP. First registered chat unlocks Admin Panel.",
                accentColor = CyberPurple
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (uiState.isOtpSent) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CyberSurfaceElevated,
                            border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "OTP Dispatched ${uiState.generatedOtpEmoji} • Target Chat: ${uiState.adminChatIdInput}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberPurple
                                )
                                if (uiState.otpDeliveryNote.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = uiState.otpDeliveryNote,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyberTextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Console Diagnostic Code: ${uiState.generatedOtpEmoji} ${uiState.generatedOtpCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberCyan,
                                    modifier = Modifier.testTag("generated_otp_preview")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.otpInput,
                            onValueChange = onOtpInputChange,
                            label = { Text("Enter 6-Digit OTP ${uiState.generatedOtpEmoji}") },
                            placeholder = { Text("000000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = onVerifyOtpLogin,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("verify_otp_button")
                        ) {
                            Text("Verify OTP", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (uiState.isOtpVerified) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (uiState.isCurrentUserAdmin) {
                                    "✅ Logged in: Chat #${uiState.activeChatId} (PRIMARY ADMIN)"
                                } else {
                                    "✅ Logged in: Chat #${uiState.activeChatId} (Standard Operator)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberEmerald
                            )
                            OutlinedButton(
                                onClick = onLogoutSession,
                                modifier = Modifier.testTag("logout_otp_button")
                            ) {
                                Text("Lock Session")
                            }
                        }
                    }
                }
            }

            // STEP 5: Background-Run Permission (Foreground Service + Battery Optimization Exemption)
            HostingStepCard(
                stepNumber = "5",
                title = "Background Runner & Battery Exemption",
                subtitle = "Persistent notification ForegroundService + Ignore Battery Optimizations for 24/7 bot uptime.",
                accentColor = CyberAmber
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Foreground Service",
                                tint = if (uiState.isForegroundServiceActive) CyberEmerald else CyberAmber
                            )
                            Column {
                                Text(
                                    text = "Persistent Foreground Service",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.isForegroundServiceActive) "Active in notification tray" else "Stopped",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyberTextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = uiState.isForegroundServiceActive,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleForegroundService(enable)
                                }
                            },
                            modifier = Modifier.testTag("foreground_service_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryChargingFull,
                                contentDescription = "Battery Optimization",
                                tint = if (uiState.isBatteryOptimizationExempt) CyberEmerald else CyberAmber
                            )
                            Column {
                                Text(
                                    text = "Battery Optimization Exemption",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.isBatteryOptimizationExempt) "Unrestricted background execution" else "Tap to request exemption",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyberTextSecondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onRequestBatteryExemption,
                            border = BorderStroke(1.dp, CyberAmber),
                            modifier = Modifier.testTag("battery_exemption_button")
                        ) {
                            Text(
                                text = if (uiState.isBatteryOptimizationExempt) "Exempted" else "Exempt",
                                color = CyberAmber
                            )
                        }
                    }
                }
            }

            // STEP 6: Upload ZIP / Folder -> Extract -> Read requirements.txt -> Install in Termux & Start
            HostingStepCard(
                stepNumber = "6",
                title = "Upload ZIP Bundle & Termux RUN_COMMAND",
                subtitle = "Extracts project, reads requirements.txt, installs dependencies in Termux & launches bot.",
                accentColor = CyberCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                zipDocumentLauncher.launch(
                                    arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                                )
                            },
                            enabled = !uiState.isExtractingZip,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberBackground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upload_zip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Select ZIP",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Bot ZIP", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onGenerateSampleZip,
                            enabled = !uiState.isExtractingZip,
                            border = BorderStroke(1.dp, CyberEmerald),
                            modifier = Modifier.testTag("generate_sample_zip_button")
                        ) {
                            Text("Load Sample Bot", color = CyberEmerald)
                        }
                    }

                    if (uiState.lastExtractedReportText.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CyberSurfaceElevated,
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = uiState.lastExtractedReportText,
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberCyan,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (projects.isEmpty()) {
                        Text(
                            text = "No bot projects uploaded yet. Tap 'Upload Bot ZIP' or 'Load Sample Bot' to test extraction & Termux execution.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberTextSecondary
                        )
                    } else {
                        projects.forEach { proj ->
                            HostedProjectRowCard(
                                project = proj,
                                isAdmin = uiState.isCurrentUserAdmin,
                                onApprove = { onApproveProject(proj) },
                                onToggleRun = { onRunOrStopProject(proj) },
                                onDelete = { onDeleteProject(proj) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HostingStepCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "STEP $stepNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = CyberTextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun HostedProjectRowCard(
    project: HostedProjectEntity,
    isAdmin: Boolean,
    onApprove: () -> Unit,
    onToggleRun: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_item_${project.id}"),
        shape = RoundedCornerShape(14.dp),
        color = CyberSurfaceElevated,
        border = BorderStroke(
            1.dp,
            when (project.approvalStatus) {
                "APPROVED" -> CyberEmerald.copy(alpha = 0.6f)
                "REJECTED" -> CyberRed.copy(alpha = 0.6f)
                else -> CyberAmber.copy(alpha = 0.6f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${project.name} (${project.entryFile})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Owner Chat: ${project.ownerChatId} • Size: ${project.sizeBytes / 1024} KB • Queue: ${project.approvalStatus}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberTextSecondary
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Project",
                        tint = CyberRed
                    )
                }
            }

            Text(
                text = "requirements.txt: ${project.requirementsList.ifBlank { "No dependencies listed" }}",
                style = MaterialTheme.typography.labelMedium,
                color = CyberCyan
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (project.approvalStatus != "APPROVED" && isAdmin) {
                    OutlinedButton(
                        onClick = onApprove,
                        border = BorderStroke(1.dp, CyberEmerald),
                        modifier = Modifier.testTag("quick_approve_project_${project.id}")
                    ) {
                        Text("Approve ZIP", color = CyberEmerald)
                    }
                }

                Button(
                    onClick = onToggleRun,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (project.isRunning) CyberRed else CyberEmerald,
                        contentColor = CyberBackground
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_stop_project_${project.id}")
                ) {
                    Icon(
                        imageVector = if (project.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (project.isRunning) {
                            "Stop (${project.pidOrSession})"
                        } else {
                            "Install Reqs & Start in Termux"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
