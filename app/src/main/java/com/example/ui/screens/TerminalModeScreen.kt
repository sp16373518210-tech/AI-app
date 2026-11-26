package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.HostingUiState

@Composable
fun TerminalModeScreen(
    uiState: HostingUiState,
    onBack: () -> Unit,
    onNewSession: () -> Unit,
    onRunCommand: (String) -> Unit,
    onSubmitManualLink: (String) -> Unit,
    onCopiedToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val term = uiState.terminal
    val clipboard = LocalClipboardManager.current
    var commandText by remember { mutableStateOf("") }
    var manualLinkInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(term.lines.size) {
        if (term.lines.isNotEmpty()) {
            listState.animateScrollToItem(term.lines.size - 1)
        }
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
                .widthIn(max = 650.dp)
        ) {
            // Top bar with Back & "New Session" button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("terminal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Entry",
                            tint = CyberCyan
                        )
                    }
                    Column {
                        Text(
                            text = "Terminal Mode",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Session #${term.sessionId} • localhost:${uiState.localPort}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberTextSecondary
                        )
                    }
                }

                Button(
                    onClick = onNewSession,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = CyberBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("terminal_new_session_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Session",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Session",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Single Clean TryCloudflare Link Box with Copy Button
            AnimatedVisibility(visible = term.activePublicUrl != null) {
                val cleanUrl = term.activePublicUrl.orEmpty()
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .testTag("clean_tunnel_link_box"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceElevated),
                    border = BorderStroke(1.5.dp, CyberEmerald)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CyberEmerald.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = "Public Tunnel URL",
                                    tint = CyberEmerald
                                )
                            }
                            Column {
                                Text(
                                    text = "ACTIVE PUBLIC TUNNEL (SINGLE CLEAN LINK)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberEmerald
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = cleanUrl,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("active_trycloudflare_url_text")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(cleanUrl))
                                onCopiedToast("Copied clean link: $cleanUrl")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberEmerald,
                                contentColor = CyberBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("copy_tunnel_url_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Link",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 15-second Polling Indicator or Manual Paste Fallback Prompt
            AnimatedVisibility(visible = term.isWaitingFor15sTunnel) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurface,
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = CyberCyan,
                            strokeWidth = 2.5.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Starting cloudflared tunnel --url http://localhost:${uiState.localPort}...",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyberCyan
                            )
                            Text(
                                text = "Parsing https://*.trycloudflare.com via regex (15s timeout window)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberTextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onSubmitManualLink("https://hostpanel-node-${uiState.localPort}.trycloudflare.com")
                            },
                            modifier = Modifier.testTag("instant_detect_tunnel_button")
                        ) {
                            Text("Simulate Detect", color = CyberCyan)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = term.showPasteFallbackPrompt) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .testTag("paste_local_link_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceElevated),
                    border = BorderStroke(1.dp, CyberAmber)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "No trycloudflare link detected within 15 seconds",
                            style = MaterialTheme.typography.titleMedium,
                            color = CyberAmber
                        )
                        Text(
                            text = "Paste your local or trycloudflare link below for testing (regex will extract a single clean URL):",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualLinkInput,
                                onValueChange = { manualLinkInput = it },
                                placeholder = { Text("https://my-bot-tunnel.trycloudflare.com") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_tunnel_link_input")
                            )
                            Button(
                                onClick = {
                                    onSubmitManualLink(
                                        manualLinkInput.ifBlank {
                                            "https://cyber-ops-${uiState.localPort}.trycloudflare.com"
                                        }
                                    )
                                    manualLinkInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberAmber,
                                    contentColor = CyberBackground
                                ),
                                modifier = Modifier.testTag("submit_manual_link_button")
                            ) {
                                Text("Set Link", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Quick Command Chips: play, stop, status, link, help, clear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val commands = listOf("play", "stop", "status", "link", "help", "clear")
                commands.forEach { cmd ->
                    AssistChip(
                        onClick = { onRunCommand(cmd) },
                        label = {
                            Text(
                                text = cmd,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        leadingIcon = {
                            when (cmd) {
                                "play" -> Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = CyberEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                "stop" -> Icon(
                                    Icons.Default.Stop,
                                    contentDescription = null,
                                    tint = CyberRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                else -> Icon(
                                    Icons.Default.Terminal,
                                    contentDescription = null,
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = CyberSurface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = CyberCyan.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("terminal_chip_$cmd")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Terminal Box Console
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 380.dp)
                    .testTag("terminal_console_box"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Console window title bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CyberRed)
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CyberAmber)
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CyberEmerald)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "bash — cloudflared@hostpanel:~",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberTextSecondary
                            )
                        }
                        Text(
                            text = if (term.isCloudflaredRunning) "CLOUDFLARED ALIVE" else "IDLE",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (term.isCloudflaredRunning) CyberEmerald else CyberTextSecondary
                        )
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(term.lines) { _, line ->
                            val lineColor = when {
                                line.startsWith("root@hostpanel") -> CyberCyan
                                line.contains("[TUNNEL READY]") || line.contains("ONLINE") -> CyberEmerald
                                line.contains("[TIMEOUT") || line.contains("[STOP]") -> CyberAmber
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelLarge,
                                color = lineColor
                            )
                        }
                    }

                    // Command Input Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = CyberCyan
                        )
                        OutlinedTextField(
                            value = commandText,
                            onValueChange = { commandText = it },
                            placeholder = {
                                Text(
                                    "play | stop | status | link | help | clear",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (commandText.isNotBlank()) {
                                        onRunCommand(commandText)
                                        commandText = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("terminal_command_input")
                        )
                        IconButton(
                            onClick = {
                                if (commandText.isNotBlank()) {
                                    onRunCommand(commandText)
                                    commandText = ""
                                }
                            },
                            modifier = Modifier.testTag("terminal_send_command_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Execute Command",
                                tint = CyberCyan
                            )
                        }
                    }
                }
            }
        }
    }
}
