package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AuditLogEntity
import com.example.data.HostUserEntity
import com.example.data.HostedProjectEntity
import com.example.data.PaymentRecordEntity
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextSecondary
import com.example.viewmodel.AdminTab
import com.example.viewmodel.HostPanelViewModel
import com.example.viewmodel.HostingUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminPanelScreen(
    uiState: HostingUiState,
    users: List<HostUserEntity>,
    projects: List<HostedProjectEntity>,
    payments: List<PaymentRecordEntity>,
    auditLogs: List<AuditLogEntity>,
    viewModel: HostPanelViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = CyberPurple
                        )
                    }
                    Column {
                        Text(
                            text = "Admin Control Panel",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Admin Chat #${uiState.firstAdminChatId.ifBlank { uiState.activeChatId }} • Hardware Encrypted",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberPurple
                        )
                    }
                }
            }

            // Horizontal Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminTab.entries.forEach { tab ->
                    val selected = uiState.activeAdminTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectAdminTab(tab) },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberPurple,
                            selectedLabelColor = Color.White,
                            containerColor = CyberSurface,
                            labelColor = CyberTextSecondary
                        ),
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (uiState.activeAdminTab) {
                AdminTab.USERS -> AdminUsersTab(uiState, users, viewModel)
                AdminTab.APPROVAL_QUEUE -> AdminApprovalQueueTab(projects, viewModel)
                AdminTab.STORAGE -> AdminStorageTab(projects, viewModel)
                AdminTab.PAYMENTS -> AdminPaymentsTab(uiState, payments, viewModel)
                AdminTab.LOGS -> AdminLogsTab(auditLogs)
                AdminTab.ADVANCED -> AdminAdvancedTab(uiState, viewModel)
                AdminTab.GLOBAL -> AdminGlobalTab(uiState, viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersTab(
    uiState: HostingUiState,
    users: List<HostUserEntity>,
    viewModel: HostPanelViewModel
) {
    var newChatId by remember { mutableStateOf("") }
    var newDisplayName by remember { mutableStateOf("") }
    var newPlan by remember { mutableStateOf("Free") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Search & Filter Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.userSearchQuery,
                    onValueChange = viewModel::updateUserSearchQuery,
                    label = { Text("Search users by Chat ID or Name") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = CyberCyan)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_user_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "ADMIN", "PRO", "BLOCKED").forEach { mode ->
                        FilterChip(
                            selected = uiState.userFilterMode == mode,
                            onClick = { viewModel.updateUserFilterMode(mode) },
                            label = { Text(mode) },
                            modifier = Modifier.testTag("user_filter_$mode")
                        )
                    }
                }

                // Quick add user row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newChatId,
                        onValueChange = { newChatId = it },
                        label = { Text("New Chat ID") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_user_chat_input")
                    )
                    OutlinedTextField(
                        value = newDisplayName,
                        onValueChange = { newDisplayName = it },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newChatId.isNotBlank()) {
                                viewModel.addUserByAdmin(newChatId, newDisplayName, newPlan)
                                newChatId = ""
                                newDisplayName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBackground),
                        modifier = Modifier.testTag("admin_add_user_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Add User", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        val filteredUsers = users.filter { u ->
            val matchesQuery = uiState.userSearchQuery.isBlank() ||
                u.chatId.contains(uiState.userSearchQuery, ignoreCase = true) ||
                u.displayName.contains(uiState.userSearchQuery, ignoreCase = true)
            val matchesFilter = when (uiState.userFilterMode) {
                "ADMIN" -> u.isAdmin
                "PRO" -> u.plan.equals("Pro", ignoreCase = true)
                "BLOCKED" -> u.isBlocked
                else -> true
            }
            matchesQuery && matchesFilter
        }

        filteredUsers.forEach { user ->
            UserLimitsAndPermissionsCard(
                user = user,
                onToggleBlock = { viewModel.toggleUserBlock(user) },
                onSaveUser = { updated -> viewModel.saveUserLimitsAndPermissions(updated) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserLimitsAndPermissionsCard(
    user: HostUserEntity,
    onToggleBlock: () -> Unit,
    onSaveUser: (HostUserEntity) -> Unit
) {
    var maxProjects by remember(user.maxProjects) { mutableStateOf(user.maxProjects.toString()) }
    var maxStorageMb by remember(user.maxStorageMb) { mutableStateOf(user.maxStorageMb.toString()) }
    var maxSessionHours by remember(user.maxSessionHours) { mutableStateOf(user.maxSessionHours.toString()) }
    var maxUploadMb by remember(user.maxUploadMb) { mutableStateOf(user.maxUploadMb.toString()) }

    var canUpload by remember(user.canUpload) { mutableStateOf(user.canUpload) }
    var canUseTerminal by remember(user.canUseTerminal) { mutableStateOf(user.canUseTerminal) }
    var canStartStop by remember(user.canStartStop) { mutableStateOf(user.canStartStop) }
    var canBackgroundRun by remember(user.canBackgroundRun) { mutableStateOf(user.canBackgroundRun) }
    var canPublicLink by remember(user.canPublicLink) { mutableStateOf(user.canPublicLink) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${user.chatId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurfaceElevated),
        border = BorderStroke(
            1.dp,
            if (user.isBlocked) CyberRed else if (user.isAdmin) CyberPurple else CyberCyan.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${user.displayName} (Chat #${user.chatId})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Plan: ${user.plan} • ${if (user.isAdmin) "PRIMARY ADMIN" else "Operator"} • ${if (user.isBlocked) "BLOCKED" else "ACTIVE"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (user.isBlocked) CyberRed else CyberEmerald
                    )
                }

                OutlinedButton(
                    onClick = onToggleBlock,
                    border = BorderStroke(1.dp, if (user.isBlocked) CyberEmerald else CyberRed),
                    modifier = Modifier.testTag("toggle_block_${user.chatId}")
                ) {
                    Icon(
                        imageVector = if (user.isBlocked) Icons.Default.CheckCircle else Icons.Default.Block,
                        contentDescription = null,
                        tint = if (user.isBlocked) CyberEmerald else CyberRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (user.isBlocked) "Unblock" else "Block",
                        color = if (user.isBlocked) CyberEmerald else CyberRed
                    )
                }
            }

            // Per-User Limits (project count, storage MB, session hours, upload size)
            Text(
                text = "Per-User Resource Limits",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = maxProjects,
                    onValueChange = { maxProjects = it },
                    label = { Text("Projects") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxStorageMb,
                    onValueChange = { maxStorageMb = it },
                    label = { Text("Storage MB") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxSessionHours,
                    onValueChange = { maxSessionHours = it },
                    label = { Text("Session Hrs") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxUploadMb,
                    onValueChange = { maxUploadMb = it },
                    label = { Text("Upload MB") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            // Granular Permission Toggles (upload, terminal, start/stop, background run, public link)
            Text(
                text = "Permission Toggles",
                style = MaterialTheme.typography.labelLarge,
                color = CyberPurple
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = canUpload,
                    onClick = { canUpload = !canUpload },
                    label = { Text("Upload ZIP") }
                )
                FilterChip(
                    selected = canUseTerminal,
                    onClick = { canUseTerminal = !canUseTerminal },
                    label = { Text("Terminal") }
                )
                FilterChip(
                    selected = canStartStop,
                    onClick = { canStartStop = !canStartStop },
                    label = { Text("Start/Stop") }
                )
                FilterChip(
                    selected = canBackgroundRun,
                    onClick = { canBackgroundRun = !canBackgroundRun },
                    label = { Text("Background Run") }
                )
                FilterChip(
                    selected = canPublicLink,
                    onClick = { canPublicLink = !canPublicLink },
                    label = { Text("Public Link") }
                )
            }

            Button(
                onClick = {
                    onSaveUser(
                        user.copy(
                            maxProjects = maxProjects.toIntOrNull() ?: user.maxProjects,
                            maxStorageMb = maxStorageMb.toIntOrNull() ?: user.maxStorageMb,
                            maxSessionHours = maxSessionHours.toIntOrNull() ?: user.maxSessionHours,
                            maxUploadMb = maxUploadMb.toIntOrNull() ?: user.maxUploadMb,
                            canUpload = canUpload,
                            canUseTerminal = canUseTerminal,
                            canStartStop = canStartStop,
                            canBackgroundRun = canBackgroundRun,
                            canPublicLink = canPublicLink
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White),
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("save_user_limits_${user.chatId}")
            ) {
                Text("Save User Limits & Permissions", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminApprovalQueueTab(
    projects: List<HostedProjectEntity>,
    viewModel: HostPanelViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ZIP Upload Approval Queue",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Inspect each uploaded ZIP archive, entry script, and requirements.txt before approving it to run in Termux.",
                style = MaterialTheme.typography.bodyMedium,
                color = CyberTextSecondary
            )

            if (projects.isEmpty()) {
                Text(
                    text = "No uploaded ZIP archives in queue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextSecondary
                )
            } else {
                projects.forEach { proj ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("queue_item_${proj.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = CyberSurfaceElevated,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${proj.zipFileName} • Status: ${proj.approvalStatus}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Owner Chat ID: ${proj.ownerChatId} • Entry: ${proj.entryFile} • Size: ${proj.sizeBytes / 1024} KB",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberTextSecondary
                            )
                            Text(
                                text = "requirements.txt: ${proj.requirementsList.ifBlank { "None" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberCyan
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { viewModel.setProjectApprovalStatus(proj, "APPROVED") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberEmerald,
                                        contentColor = CyberBackground
                                    ),
                                    modifier = Modifier.testTag("approve_zip_${proj.id}")
                                ) {
                                    Text("Approve ZIP", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.setProjectApprovalStatus(proj, "REJECTED") },
                                    border = BorderStroke(1.dp, CyberRed),
                                    modifier = Modifier.testTag("reject_zip_${proj.id}")
                                ) {
                                    Text("Reject", color = CyberRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStorageTab(
    projects: List<HostedProjectEntity>,
    viewModel: HostPanelViewModel
) {
    val totalBytes = projects.sumOf { it.sizeBytes }
    val quotaBytes = 500L * 1024L * 1024L
    val progress = (totalBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0.02f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Storage Telemetry & Cleanup",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Total Usage: ${totalBytes / 1024} KB across ${projects.size} project(s) (Quota: 500 MB)",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = CyberCyan,
                trackColor = CyberSurfaceElevated
            )

            projects.forEach { proj ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${proj.name} (${proj.approvalStatus})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${proj.sizeBytes / 1024} KB",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyberEmerald
                    )
                }
            }

            Button(
                onClick = { viewModel.runStorageCleanup() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberAmber,
                    contentColor = CyberBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_storage_cleanup_button")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cleanup Stopped & Rejected Project Files", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminPaymentsTab(
    uiState: HostingUiState,
    payments: List<PaymentRecordEntity>,
    viewModel: HostPanelViewModel
) {
    var rzpKeyId by remember(uiState.razorpayKeyId) { mutableStateOf(uiState.razorpayKeyId) }
    var rzpSecret by remember(uiState.razorpayKeySecret) { mutableStateOf(uiState.razorpayKeySecret) }
    var upiId by remember(uiState.upiId) { mutableStateOf(uiState.upiId) }
    var manualChatId by remember { mutableStateOf(uiState.activeChatId) }
    var selectedPlan by remember { mutableStateOf("Pro") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Encrypted Razorpay + UPI QR Fallback Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = CyberEmerald)
                    Text(
                        text = "Encrypted Razorpay Keys & UPI QR Fallback",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedTextField(
                    value = rzpKeyId,
                    onValueChange = { rzpKeyId = it },
                    label = { Text("Razorpay Key ID (AES-256 Encrypted)") },
                    placeholder = { Text("rzp_live_xxxxxxxxxxxx") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("razorpay_key_id_input")
                )

                OutlinedTextField(
                    value = rzpSecret,
                    onValueChange = { rzpSecret = it },
                    label = { Text("Razorpay Key Secret (AES-256 Encrypted)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("razorpay_key_secret_input")
                )

                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI VPA ID (for QR Fallback)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upi_id_input")
                )

                Button(
                    onClick = {
                        viewModel.saveEncryptedPaymentCredentials(rzpKeyId, rzpSecret, upiId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberEmerald, contentColor = CyberBackground),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_payment_keys_button")
                ) {
                    Text("Encrypt & Save Razorpay / UPI Config", fontWeight = FontWeight.Bold)
                }

                // Visual UPI QR Fallback Matrix
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurfaceElevated,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        UpiQrCodeGraphic(seedText = upiId)
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, tint = CyberCyan)
                                Text(
                                    text = "UPI QR Fallback Active",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CyberCyan
                                )
                            }
                            Text(
                                text = "upi://pay?pa=$upiId&pn=HostPanel&cu=INR",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberTextSecondary
                            )
                            Text(
                                text = "Plans: Free (₹0 / 3 Bots) • Pro (₹499 / 15 Bots, 1GB)",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberEmerald
                            )
                        }
                    }
                }
            }
        }

        // Manual Plan Activation & Payment History
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Manual Plan Activation (Free / Pro)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualChatId,
                        onValueChange = { manualChatId = it },
                        label = { Text("Target Chat ID") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_activate_chat_input")
                    )
                    FilterChip(
                        selected = selectedPlan == "Free",
                        onClick = { selectedPlan = "Free" },
                        label = { Text("Free") }
                    )
                    FilterChip(
                        selected = selectedPlan == "Pro",
                        onClick = { selectedPlan = "Pro" },
                        label = { Text("Pro ₹499") }
                    )
                }

                Button(
                    onClick = {
                        val amt = if (selectedPlan == "Pro") 499 else 0
                        viewModel.manualActivatePlan(manualChatId, selectedPlan, amt, "Manual Admin / UPI")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_activate_plan_button")
                ) {
                    Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Activate $selectedPlan Plan Now", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Payment History (${payments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = CyberCyan
                )
                if (payments.isEmpty()) {
                    Text(
                        text = "No payments recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberTextSecondary
                    )
                } else {
                    payments.forEach { pay ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CyberSurfaceElevated
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Chat #${pay.chatId} • ${pay.planName} (${pay.method})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "₹${pay.amountInr} • ${pay.transactionRef}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberEmerald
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
private fun UpiQrCodeGraphic(seedText: String) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .background(Color.White, RoundedCornerShape(10.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val grid = 9
            val cellW = size.width / grid
            val cellH = size.height / grid
            val hash = seedText.hashCode()
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val isCorner = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                    val bit = ((hash shr ((r * grid + c) % 28)) and 1) == 1
                    if (isCorner || bit) {
                        drawRect(
                            color = Color(0xFF0A0E17),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW * 0.9f, cellH * 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLogsTab(auditLogs: List<AuditLogEntity>) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss • MMM dd", Locale.US) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Security Logs & Audit Trail (${auditLogs.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tracks logins, 6-digit OTP dispatches, start/stop events, ZIP uploads, and user block actions.",
                style = MaterialTheme.typography.bodyMedium,
                color = CyberTextSecondary
            )

            auditLogs.forEach { log ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = CyberSurfaceElevated
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "[${log.category}] Actor: ${log.actorChatId}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberCyan
                            )
                            Text(
                                text = formatter.format(Date(log.timestamp)),
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = log.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAdvancedTab(
    uiState: HostingUiState,
    viewModel: HostPanelViewModel
) {
    var portStr by remember(uiState.localPort) { mutableStateOf(uiState.localPort.toString()) }
    var cfPath by remember(uiState.cloudflaredPath) { mutableStateOf(uiState.cloudflaredPath) }
    var autoBoot by remember(uiState.autoStartOnBoot) { mutableStateOf(uiState.autoStartOnBoot) }
    var debugMode by remember(uiState.debugMode) { mutableStateOf(uiState.debugMode) }
    var rateLimitStr by remember(uiState.telegramRateLimitPerMin) {
        mutableStateOf(uiState.telegramRateLimitPerMin.toString())
    }
    var supaUrl by remember(uiState.supabaseUrl) { mutableStateOf(uiState.supabaseUrl) }
    var supaKey by remember(uiState.supabaseKey) { mutableStateOf(uiState.supabaseKey) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Advanced Engine & Supabase Cloud Sync",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = portStr,
                    onValueChange = { portStr = it },
                    label = { Text("Local Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("advanced_local_port_input")
                )
                OutlinedTextField(
                    value = rateLimitStr,
                    onValueChange = { rateLimitStr = it },
                    label = { Text("TG Rate Limit / min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("advanced_rate_limit_input")
                )
            }

            OutlinedTextField(
                value = cfPath,
                onValueChange = { cfPath = it },
                label = { Text("Cloudflared Binary Path") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("advanced_cloudflared_path_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Auto-Start Foreground Engine on Boot", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = autoBoot,
                    onCheckedChange = { autoBoot = it },
                    modifier = Modifier.testTag("advanced_autoboot_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Verbose Debug Mode", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = debugMode,
                    onCheckedChange = { debugMode = it },
                    modifier = Modifier.testTag("advanced_debug_switch")
                )
            }

            OutlinedTextField(
                value = supaUrl,
                onValueChange = { supaUrl = it },
                label = { Text("Supabase Project URL") },
                placeholder = { Text("https://xyzcompany.supabase.co") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supabase_url_input")
            )

            OutlinedTextField(
                value = supaKey,
                onValueChange = { supaKey = it },
                label = { Text("Supabase Service / Anon Key (Encrypted)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supabase_key_input")
            )

            Button(
                onClick = {
                    viewModel.saveAdvancedSettings(
                        port = portStr.toIntOrNull() ?: 8080,
                        cfPath = cfPath,
                        autoBoot = autoBoot,
                        debug = debugMode,
                        rateLimit = rateLimitStr.toIntOrNull() ?: 30,
                        supaUrl = supaUrl,
                        supaKey = supaKey
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = CyberBackground),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_advanced_settings_button")
            ) {
                Text("Save Advanced Config", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.triggerSupabaseBackup() },
                    border = BorderStroke(1.dp, CyberEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supabase_backup_button")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Backup to Supabase", color = CyberEmerald)
                }

                OutlinedButton(
                    onClick = { viewModel.triggerSupabaseRestore() },
                    border = BorderStroke(1.dp, CyberPurple),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supabase_restore_button")
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = CyberPurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore", color = CyberPurple)
                }
            }
        }
    }
}

@Composable
private fun AdminGlobalTab(
    uiState: HostingUiState,
    viewModel: HostPanelViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Global Maintenance & Telegram Broadcast",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Global Maintenance Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberAmber
                    )
                    Text(
                        text = "Temporarily pauses non-admin ZIP uploads and new tunnel sessions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberTextSecondary
                    )
                }
                Switch(
                    checked = uiState.maintenanceMode,
                    onCheckedChange = viewModel::toggleMaintenanceMode,
                    modifier = Modifier.testTag("global_maintenance_switch")
                )
            }

            OutlinedTextField(
                value = uiState.broadcastDraft,
                onValueChange = viewModel::updateBroadcastDraft,
                label = { Text("Broadcast Message to All Registered Chat IDs") },
                placeholder = { Text("Scheduled server maintenance at 02:00 UTC...") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_broadcast_input")
            )

            Button(
                onClick = viewModel::sendGlobalBroadcast,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberAmber,
                    contentColor = CyberBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("send_global_broadcast_button")
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Dispatch Global Telegram Broadcast", fontWeight = FontWeight.Bold)
            }
        }
    }
}
