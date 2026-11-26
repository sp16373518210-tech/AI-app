package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.EntryScreen
import com.example.ui.screens.HostingModeScreen
import com.example.ui.screens.TerminalModeScreen
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.HostPanelTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HostPanelViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HostPanelTheme {
                HostPanelApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
    }
}

@Composable
fun HostPanelApp(
    viewModel: HostPanelViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (uiState.currentScreen != AppScreen.ENTRY) {
        BackHandler {
            viewModel.navigateTo(AppScreen.ENTRY)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CyberBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                containerColor = CyberSurface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = uiState.currentScreen == AppScreen.ENTRY,
                    onClick = { viewModel.navigateTo(AppScreen.ENTRY) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Entry") },
                    label = { Text("Entry") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberCyan,
                        selectedTextColor = CyberCyan,
                        indicatorColor = CyberSurfaceElevated,
                        unselectedIconColor = CyberTextSecondary,
                        unselectedTextColor = CyberTextSecondary
                    ),
                    modifier = Modifier.testTag("nav_entry")
                )
                NavigationBarItem(
                    selected = uiState.currentScreen == AppScreen.TERMINAL,
                    onClick = { viewModel.navigateTo(AppScreen.TERMINAL) },
                    icon = { Icon(Icons.Default.Terminal, contentDescription = "Terminal") },
                    label = { Text("Terminal") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberCyan,
                        selectedTextColor = CyberCyan,
                        indicatorColor = CyberSurfaceElevated,
                        unselectedIconColor = CyberTextSecondary,
                        unselectedTextColor = CyberTextSecondary
                    ),
                    modifier = Modifier.testTag("nav_terminal")
                )
                NavigationBarItem(
                    selected = uiState.currentScreen == AppScreen.HOSTING,
                    onClick = { viewModel.navigateTo(AppScreen.HOSTING) },
                    icon = { Icon(Icons.Default.CloudQueue, contentDescription = "Hosting") },
                    label = { Text("Hosting") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberEmerald,
                        selectedTextColor = CyberEmerald,
                        indicatorColor = CyberSurfaceElevated,
                        unselectedIconColor = CyberTextSecondary,
                        unselectedTextColor = CyberTextSecondary
                    ),
                    modifier = Modifier.testTag("nav_hosting")
                )
                if (uiState.isCurrentUserAdmin) {
                    NavigationBarItem(
                        selected = uiState.currentScreen == AppScreen.ADMIN,
                        onClick = { viewModel.navigateTo(AppScreen.ADMIN) },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin") },
                        label = { Text("Admin") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyberPurple,
                            selectedTextColor = CyberPurple,
                            indicatorColor = CyberSurfaceElevated,
                            unselectedIconColor = CyberTextSecondary,
                            unselectedTextColor = CyberTextSecondary
                        ),
                        modifier = Modifier.testTag("nav_admin")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Non-crashing Status / Error Banner
            AnimatedVisibility(visible = uiState.statusBannerMessage != null) {
                val msg = uiState.statusBannerMessage.orEmpty()
                val accent = if (uiState.isErrorBanner) CyberRed else CyberEmerald
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("status_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurfaceElevated,
                    border = BorderStroke(1.dp, accent)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = viewModel::dismissBanner) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss Banner",
                                tint = accent
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (uiState.currentScreen) {
                    AppScreen.ENTRY -> EntryScreen(
                        uiState = uiState,
                        projectCount = projects.size,
                        onOpenTerminal = { viewModel.navigateTo(AppScreen.TERMINAL) },
                        onOpenHosting = { viewModel.navigateTo(AppScreen.HOSTING) },
                        onOpenAdmin = {
                            if (uiState.isCurrentUserAdmin) {
                                viewModel.navigateTo(AppScreen.ADMIN)
                            } else {
                                viewModel.navigateTo(AppScreen.HOSTING)
                                viewModel.showBanner("Verify your first Admin Chat ID via 6-digit OTP to unlock the Admin Panel.")
                            }
                        }
                    )

                    AppScreen.TERMINAL -> TerminalModeScreen(
                        uiState = uiState,
                        onBack = { viewModel.navigateTo(AppScreen.ENTRY) },
                        onNewSession = viewModel::startNewTerminalSession,
                        onRunCommand = viewModel::executeTerminalCommand,
                        onSubmitManualLink = viewModel::submitManualOrTestedTunnelLink,
                        onCopiedToast = { msg -> viewModel.showBanner(msg) }
                    )

                    AppScreen.HOSTING -> HostingModeScreen(
                        uiState = uiState,
                        projects = projects,
                        onBack = { viewModel.navigateTo(AppScreen.ENTRY) },
                        onOpenAdminPanel = { viewModel.navigateTo(AppScreen.ADMIN) },
                        onFilePermissionGranted = { viewModel.markFilePermissionGranted(true) },
                        onBotTokenChange = viewModel::updateBotTokenInput,
                        onAdminChatIdChange = viewModel::updateAdminChatIdInput,
                        onVerifyBotGetMe = viewModel::verifyBotWithGetMe,
                        onVerifyBotSandbox = viewModel::verifyBotInSandboxMode,
                        onLoginChatIdDirectly = {
                            viewModel.loginWithChatIdDirectly()
                            viewModel.navigateTo(AppScreen.ADMIN)
                        },
                        onSendSixDigitOtp = viewModel::sendSixDigitOtpToTelegram,
                        onOtpInputChange = viewModel::updateOtpInput,
                        onVerifyOtpLogin = viewModel::verifyOtpAndLogin,
                        onLogoutSession = viewModel::logoutSession,
                        onToggleForegroundService = viewModel::toggleBackgroundService,
                        onRequestBatteryExemption = {
                            runCatching {
                                val intent = viewModel.buildBatteryExemptionIntent(context)
                                context.startActivity(intent)
                            }.onFailure {
                                viewModel.showBanner("Battery Optimization Settings opened.")
                            }
                            viewModel.refreshSystemPermissions()
                        },
                        onZipUriSelected = viewModel::handleZipUploadUri,
                        onGenerateSampleZip = viewModel::createAndUploadSampleBotZip,
                        onApproveProject = { proj -> viewModel.setProjectApprovalStatus(proj, "APPROVED") },
                        onRunOrStopProject = viewModel::installAndToggleProjectRun,
                        onDeleteProject = viewModel::deleteProject
                    )

                    AppScreen.ADMIN -> AdminPanelScreen(
                        uiState = uiState,
                        users = users,
                        projects = projects,
                        payments = payments,
                        auditLogs = auditLogs,
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo(AppScreen.ENTRY) }
                    )
                }
            }
        }
    }
}
