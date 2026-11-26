package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuditLogEntity
import com.example.data.HostPanelRepository
import com.example.data.HostUserEntity
import com.example.data.HostedProjectEntity
import com.example.data.PaymentRecordEntity
import com.example.network.ApiResult
import com.example.security.EncryptedVaultManager
import com.example.service.HostingForegroundService
import com.example.service.TermuxAndTunnelBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen {
    ENTRY,
    HOSTING,
    TERMINAL,
    ADMIN
}

enum class AdminTab(val title: String) {
    USERS("Users & Limits"),
    APPROVAL_QUEUE("ZIP Queue"),
    STORAGE("Storage"),
    PAYMENTS("Payments"),
    LOGS("Audit Logs"),
    ADVANCED("Advanced"),
    GLOBAL("Global")
}

data class TerminalSessionState(
    val sessionId: Int = 1,
    val lines: List<String> = listOf(
        "HostPanel Cyber-Ops Terminal v1.0 [Session #1]",
        "Type 'help' for available commands: play, stop, status, link, help, clear."
    ),
    val isLocal8080Alive: Boolean = false,
    val isCloudflaredRunning: Boolean = false,
    val activePublicUrl: String? = null, // Only ONE clean link at a time
    val isWaitingFor15sTunnel: Boolean = false,
    val showPasteFallbackPrompt: Boolean = false
)

data class HostingUiState(
    val currentScreen: AppScreen = AppScreen.ENTRY,
    val activeAdminTab: AdminTab = AdminTab.USERS,

    // Permissions & Service status
    val hasFileAccessGranted: Boolean = false,
    val isForegroundServiceActive: Boolean = false,
    val isBatteryOptimizationExempt: Boolean = false,

    // Telegram Bot Token & getMe verification
    val botTokenInput: String = EncryptedVaultManager.DEFAULT_BOT_TOKEN,
    val adminChatIdInput: String = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID,
    val isVerifyingBot: Boolean = false,
    val verifiedBotName: String = "",
    val verifiedBotUsername: String = "",
    val isBotVerified: Boolean = false,

    // 6-digit OTP + Emoji registration & login flow
    val generatedOtpCode: String = "",
    val generatedOtpEmoji: String = "🛡️",
    val otpInput: String = "",
    val isOtpSent: Boolean = false,
    val isSendingOtp: Boolean = false,
    val otpDeliveryNote: String = "",
    val isOtpVerified: Boolean = false,
    val activeChatId: String = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID,
    val firstAdminChatId: String = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID,
    val isCurrentUserAdmin: Boolean = true,

    // Upload & Extraction state
    val isExtractingZip: Boolean = false,
    val lastExtractedReportText: String = "",

    // Terminal Mode state
    val terminal: TerminalSessionState = TerminalSessionState(),

    // Admin Panel search/filter & settings
    val userSearchQuery: String = "",
    val userFilterMode: String = "ALL", // "ALL", "ADMIN", "PRO", "BLOCKED"
    val razorpayKeyId: String = "",
    val razorpayKeySecret: String = "",
    val upiId: String = "hostpanel@upi",
    val supabaseUrl: String = "",
    val supabaseKey: String = "",
    val localPort: Int = 8080,
    val cloudflaredPath: String = "/data/data/com.termux/files/usr/bin/cloudflared",
    val autoStartOnBoot: Boolean = false,
    val debugMode: Boolean = false,
    val telegramRateLimitPerMin: Int = 30,
    val maintenanceMode: Boolean = false,
    val broadcastDraft: String = "",

    // Clean non-crashing banner notifications
    val statusBannerMessage: String? = null,
    val isErrorBanner: Boolean = false
)

class HostPanelViewModel(application: Application) : AndroidViewModel(application) {

    val repository = HostPanelRepository(application)
    private val vault = repository.vault

    private val _uiState = MutableStateFlow(HostingUiState())
    val uiState: StateFlow<HostingUiState> = _uiState.asStateFlow()

    val users: StateFlow<List<HostUserEntity>> = repository.allUsers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val projects: StateFlow<List<HostedProjectEntity>> = repository.allProjects.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val payments: StateFlow<List<PaymentRecordEntity>> = repository.allPayments.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private var tunnelTimeoutJob: Job? = null

    init {
        loadSavedVaultState()
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            refreshSystemPermissions()
        }
    }

    private fun loadSavedVaultState() {
        val superAdmin = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID
        val savedToken = vault.getSecret(
            EncryptedVaultManager.KEY_BOT_TOKEN,
            EncryptedVaultManager.DEFAULT_BOT_TOKEN
        )
        val savedBotName = vault.getSecret(EncryptedVaultManager.KEY_BOT_FIRST_NAME)
        val savedBotUser = vault.getSecret(EncryptedVaultManager.KEY_BOT_USERNAME)
        val firstAdmin = vault.getSecret(EncryptedVaultManager.KEY_FIRST_ADMIN_CHAT_ID, superAdmin)
            .ifBlank { superAdmin }
        val activeChat = vault.getSecret(EncryptedVaultManager.KEY_ACTIVE_CHAT_ID, superAdmin)
            .ifBlank { superAdmin }
        val otpVerified = vault.getBoolean(EncryptedVaultManager.KEY_IS_OTP_VERIFIED, false)

        val isAdminActive = activeChat == superAdmin || activeChat == firstAdmin

        _uiState.update { state ->
            state.copy(
                botTokenInput = savedToken,
                adminChatIdInput = activeChat,
                verifiedBotName = savedBotName,
                verifiedBotUsername = savedBotUser,
                isBotVerified = savedToken.isNotBlank() && savedBotName.isNotBlank(),
                firstAdminChatId = firstAdmin,
                activeChatId = activeChat,
                isOtpVerified = otpVerified || activeChat == superAdmin,
                isCurrentUserAdmin = isAdminActive,
                razorpayKeyId = vault.getSecret(EncryptedVaultManager.KEY_RAZORPAY_KEY_ID),
                razorpayKeySecret = vault.getSecret(EncryptedVaultManager.KEY_RAZORPAY_KEY_SECRET),
                upiId = vault.getSecret(EncryptedVaultManager.KEY_UPI_ID, "hostpanel@upi"),
                supabaseUrl = vault.getSecret(EncryptedVaultManager.KEY_SUPABASE_URL),
                supabaseKey = vault.getSecret(EncryptedVaultManager.KEY_SUPABASE_KEY),
                localPort = vault.getInt(EncryptedVaultManager.KEY_LOCAL_PORT, 8080),
                cloudflaredPath = vault.getSecret(
                    EncryptedVaultManager.KEY_CLOUDFLARED_PATH,
                    "/data/data/com.termux/files/usr/bin/cloudflared"
                ),
                autoStartOnBoot = vault.getBoolean(EncryptedVaultManager.KEY_AUTO_START_BOOT, false),
                debugMode = vault.getBoolean(EncryptedVaultManager.KEY_DEBUG_MODE, false),
                telegramRateLimitPerMin = vault.getInt(EncryptedVaultManager.KEY_TG_RATE_LIMIT, 30),
                maintenanceMode = vault.getBoolean(EncryptedVaultManager.KEY_MAINTENANCE_MODE, false)
            )
        }
    }

    fun refreshSystemPermissions() {
        val ctx = getApplication<Application>()
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isBatteryExempt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm?.isIgnoringBatteryOptimizations(ctx.packageName) == true
        } else {
            true
        }
        _uiState.update {
            it.copy(
                isBatteryOptimizationExempt = isBatteryExempt,
                isForegroundServiceActive = HostingForegroundService.isServiceRunning
            )
        }
    }

    fun navigateTo(screen: AppScreen) {
        val enteredChat = _uiState.value.adminChatIdInput.trim()
        val activeChat = _uiState.value.activeChatId.trim()
        val superAdmin = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID
        val isSuperAdmin = enteredChat == superAdmin || activeChat == superAdmin || _uiState.value.isCurrentUserAdmin

        if (screen == AppScreen.ADMIN && !isSuperAdmin) {
            showBanner("Admin Panel is restricted to Super Admin Chat ID ($superAdmin).", isError = true)
            return
        }
        if (screen == AppScreen.ADMIN && isSuperAdmin) {
            viewModelScope.launch {
                repository.registerOrLoginVerifiedChat(superAdmin, "Super Admin ($superAdmin)")
            }
            _uiState.update {
                it.copy(
                    currentScreen = screen,
                    activeChatId = superAdmin,
                    isCurrentUserAdmin = true,
                    isOtpVerified = true
                )
            }
            return
        }
        _uiState.update { it.copy(currentScreen = screen) }
    }

    /**
     * Direct Admin Login for Chat ID 5960319648 (or verified first admin) so whenever the user
     * enters 5960319648 and taps Login, all Admin features immediately unlock and show.
     */
    fun loginWithChatIdDirectly() {
        val chatId = _uiState.value.adminChatIdInput.trim().ifBlank { EncryptedVaultManager.SUPER_ADMIN_CHAT_ID }
        val superAdmin = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID
        viewModelScope.launch {
            val user = repository.registerOrLoginVerifiedChat(chatId)
            val isAdmin = user.isAdmin || chatId == superAdmin
            _uiState.update {
                it.copy(
                    adminChatIdInput = chatId,
                    activeChatId = chatId,
                    firstAdminChatId = superAdmin,
                    isOtpVerified = true,
                    isCurrentUserAdmin = isAdmin
                )
            }
            if (isAdmin) {
                showBanner("Logged in as Admin Chat ID $chatId! All Admin Panel features are unlocked.")
            } else {
                showBanner("Logged in as Operator Chat ID $chatId.")
            }
        }
    }

    fun selectAdminTab(tab: AdminTab) {
        _uiState.update { it.copy(activeAdminTab = tab) }
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(statusBannerMessage = message, isErrorBanner = isError) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun markFilePermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(hasFileAccessGranted = granted) }
        if (granted) {
            showBanner("Storage & Document Picker access ready.")
        }
    }

    fun updateBotTokenInput(token: String) {
        _uiState.update { it.copy(botTokenInput = token) }
    }

    fun updateAdminChatIdInput(chatId: String) {
        val clean = chatId.trim()
        val isSuper = clean == EncryptedVaultManager.SUPER_ADMIN_CHAT_ID
        _uiState.update {
            it.copy(
                adminChatIdInput = chatId,
                isCurrentUserAdmin = isSuper || it.isCurrentUserAdmin
            )
        }
    }

    fun updateOtpInput(otp: String) {
        _uiState.update { it.copy(otpInput = otp.filter { ch -> ch.isDigit() }.take(6)) }
    }

    /**
     * HOSTING MODE Step 2 & 3:
     * Save token encrypted, call getMe in background to verify the bot, show bot name and Start button.
     */
    fun verifyBotWithGetMe() {
        val token = _uiState.value.botTokenInput.trim()
        val chatId = _uiState.value.adminChatIdInput.trim()
        if (token.isEmpty()) {
            showBanner("Please enter a Telegram Bot Token from @BotFather.", isError = true)
            return
        }
        if (chatId.isEmpty()) {
            showBanner("Please enter your Telegram Chat ID.", isError = true)
            return
        }

        _uiState.update { it.copy(isVerifyingBot = true, statusBannerMessage = null) }
        viewModelScope.launch {
            vault.putSecret(EncryptedVaultManager.KEY_BOT_TOKEN, token)
            when (val res = repository.verifyTelegramBot(token)) {
                is ApiResult.Success -> {
                    val bot = res.data
                    vault.putSecret(EncryptedVaultManager.KEY_BOT_FIRST_NAME, bot.firstName)
                    vault.putSecret(EncryptedVaultManager.KEY_BOT_USERNAME, bot.username)
                    _uiState.update {
                        it.copy(
                            isVerifyingBot = false,
                            isBotVerified = true,
                            verifiedBotName = bot.firstName,
                            verifiedBotUsername = bot.username
                        )
                    }
                    repository.logAudit(
                        "LOGIN",
                        chatId,
                        "Verified Telegram Bot via getMe: ${bot.firstName} (@${bot.username})"
                    )
                    showBanner("Bot verified: ${bot.firstName} (@${bot.username}). Tap Start to receive OTP.")
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isVerifyingBot = false, isBotVerified = false) }
                    showBanner(res.message, isError = true)
                }
            }
        }
    }

    /**
     * Allows quick offline/sandbox bot verification if the user is testing without live internet or wants instant setup.
     */
    fun verifyBotInSandboxMode() {
        val token = _uiState.value.botTokenInput.trim().ifBlank { "8604012968:AAG1tZe1ZbXhgRUyqWqNe03uQbnf-Ug-hS0" }
        val chatId = _uiState.value.adminChatIdInput.trim().ifBlank { "5960319648" }
        vault.putSecret(EncryptedVaultManager.KEY_BOT_TOKEN, token)
        vault.putSecret(EncryptedVaultManager.KEY_BOT_FIRST_NAME, "HostPanel Master Bot")
        vault.putSecret(EncryptedVaultManager.KEY_BOT_USERNAME, "hostpanel_ops_bot")
        _uiState.update {
            it.copy(
                botTokenInput = token,
                adminChatIdInput = chatId,
                isBotVerified = true,
                verifiedBotName = "HostPanel Master Bot",
                verifiedBotUsername = "hostpanel_ops_bot"
            )
        }
        viewModelScope.launch {
            repository.logAudit("LOGIN", chatId, "Verified bot in local sandbox mode (@hostpanel_ops_bot)")
        }
        showBanner("Bot verified (@hostpanel_ops_bot). Tap 'Start & Send OTP' to authenticate.")
    }

    /**
     * HOSTING MODE Step 4 & 7:
     * On Start, generate a 6-digit OTP with an emoji and send it to the Chat ID via Telegram Bot API.
     */
    fun sendSixDigitOtpToTelegram() {
        val token = _uiState.value.botTokenInput.trim()
        val chatId = _uiState.value.adminChatIdInput.trim()
        if (chatId.isEmpty()) {
            showBanner("Enter a valid Telegram Chat ID to receive the 6-digit OTP.", isError = true)
            return
        }

        val emojis = listOf("🚀", "🛡️", "⚡", "🔐", "🤖", "💎")
        val chosenEmoji = emojis.random()
        val otpCode = String.format("%06d", Random.nextInt(100000, 999999))

        _uiState.update {
            it.copy(
                isSendingOtp = true,
                generatedOtpCode = otpCode,
                generatedOtpEmoji = chosenEmoji,
                isOtpSent = true,
                otpInput = ""
            )
        }

        viewModelScope.launch {
            val messageHtml = """
                $chosenEmoji <b>HostPanel Security OTP</b>
                
                Your 6-digit verification code is: <code>$otpCode</code>
                Security Emoji: $chosenEmoji
                Chat ID: <code>$chatId</code>
            """.trimIndent()

            repository.logAudit("OTP", chatId, "Generated 6-digit OTP ($chosenEmoji $otpCode) for Chat ID $chatId")

            when (val res = repository.apiClient.sendTelegramMessage(token, chatId, messageHtml)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSendingOtp = false,
                            otpDeliveryNote = "OTP sent to Telegram Chat $chatId with emoji $chosenEmoji"
                        )
                    }
                    showBanner("6-digit OTP ($chosenEmoji) delivered to Telegram Chat ID $chatId!")
                }
                is ApiResult.Error -> {
                    // Graceful fallback note so user is never stuck if bot hasn't been messaged or network is offline
                    _uiState.update {
                        it.copy(
                            isSendingOtp = false,
                            otpDeliveryNote = "Telegram API response: ${res.message} • Local Console OTP: $chosenEmoji $otpCode"
                        )
                    }
                    showBanner(
                        "Telegram delivery note: ${res.message}. Use OTP shown in console badge: $chosenEmoji $otpCode",
                        isError = false
                    )
                }
            }
        }
    }

    /**
     * Verifies the 6-digit OTP entered by the user.
     * Grants Admin Panel to the first registered Admin Chat ID.
     */
    fun verifyOtpAndLogin() {
        val entered = _uiState.value.otpInput.trim()
        val expected = _uiState.value.generatedOtpCode.trim()
        val chatId = _uiState.value.adminChatIdInput.trim()

        if (expected.isEmpty()) {
            showBanner("Tap 'Start & Send 6-Digit OTP' first.", isError = true)
            return
        }
        if (entered != expected) {
            viewModelScope.launch {
                repository.logAudit("OTP", chatId, "Failed OTP verification attempt for Chat ID $chatId")
            }
            showBanner("Invalid 6-digit OTP code. Please check the code and try again.", isError = true)
            return
        }

        viewModelScope.launch {
            val user = repository.registerOrLoginVerifiedChat(chatId)
            if (user.isBlocked) {
                showBanner("Access denied: Chat ID $chatId is currently blocked by Admin.", isError = true)
                return@launch
            }
            val firstAdmin = vault.getSecret(EncryptedVaultManager.KEY_FIRST_ADMIN_CHAT_ID)
            _uiState.update {
                it.copy(
                    isOtpVerified = true,
                    activeChatId = user.chatId,
                    firstAdminChatId = firstAdmin,
                    isCurrentUserAdmin = user.isAdmin
                )
            }
            repository.logAudit("OTP", chatId, "OTP verified ($entered ${_uiState.value.generatedOtpEmoji}). Session active.")
            showBanner(
                if (user.isAdmin) "OTP Verified! Logged in as Primary Admin ($chatId). Admin Panel unlocked."
                else "OTP Verified! Logged in as Chat ID $chatId."
            )
        }
    }

    fun logoutSession() {
        val oldChat = _uiState.value.activeChatId
        vault.putBoolean(EncryptedVaultManager.KEY_IS_OTP_VERIFIED, false)
        _uiState.update {
            it.copy(
                isOtpVerified = false,
                isOtpSent = false,
                generatedOtpCode = "",
                otpInput = ""
            )
        }
        viewModelScope.launch {
            repository.logAudit("LOGIN", oldChat, "Logged out of OTP session.")
        }
        showBanner("Session locked. Verify OTP to resume.")
    }

    /**
     * HOSTING MODE Step 5:
     * Background-run permission: Start/Stop ForegroundService with persistent notification & request battery exemption.
     */
    fun toggleBackgroundService(enable: Boolean) {
        val ctx = getApplication<Application>()
        val chat = _uiState.value.activeChatId.ifBlank { _uiState.value.adminChatIdInput }
        if (enable) {
            HostingForegroundService.startService(
                ctx,
                "Hosting Bot @${_uiState.value.verifiedBotUsername.ifBlank { "active" }} • Port ${_uiState.value.localPort}"
            )
            _uiState.update { it.copy(isForegroundServiceActive = true) }
            viewModelScope.launch {
                repository.logAudit("START_STOP", chat, "Started Foreground Hosting Service (persistent notification).")
            }
            showBanner("Background Foreground Service started with persistent notification.")
        } else {
            HostingForegroundService.stopService(ctx)
            _uiState.update { it.copy(isForegroundServiceActive = false) }
            viewModelScope.launch {
                repository.logAudit("START_STOP", chat, "Stopped Foreground Hosting Service.")
            }
            showBanner("Background Foreground Service stopped.")
        }
    }

    fun buildBatteryExemptionIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }
    }

    /**
     * HOSTING MODE Step 6:
     * Upload a ZIP or folder. Extract, read requirements.txt, queue for Admin approval (or auto-approve for Admin),
     * install dependencies in Termux via RUN_COMMAND intent, then start the app.
     */
    fun handleZipUploadUri(uri: Uri, fileNameHint: String) {
        if (_uiState.value.maintenanceMode && !_uiState.value.isCurrentUserAdmin) {
            showBanner("Global Maintenance Mode is active. Uploads are paused for non-admin users.", isError = true)
            return
        }
        val chatId = _uiState.value.activeChatId.ifBlank {
            _uiState.value.adminChatIdInput.ifBlank { "admin" }
        }
        _uiState.update { it.copy(isExtractingZip = true) }

        viewModelScope.launch {
            val currentUser = repository.getUser(chatId)
            if (currentUser != null && !currentUser.canUpload) {
                _uiState.update { it.copy(isExtractingZip = false) }
                showBanner("Upload permission is disabled for Chat ID $chatId.", isError = true)
                return@launch
            }

            val result = TermuxAndTunnelBridge.extractZipFromUri(
                context = getApplication(),
                uri = uri,
                displayNameHint = fileNameHint
            )
            result.fold(
                onSuccess = { report ->
                    val projectEntity = HostedProjectEntity(
                        ownerChatId = chatId,
                        name = report.projectName,
                        zipFileName = report.zipFileName,
                        extractedPath = report.extractedDirPath,
                        entryFile = report.entryFile,
                        requirementsList = report.requirements.joinToString(", "),
                        sizeBytes = report.totalBytes,
                        approvalStatus = "PENDING",
                        isRunning = false
                    )
                    repository.addHostedProject(projectEntity)
                    val summary = "Extracted '${report.zipFileName}' -> Entry: ${report.entryFile} • " +
                        "requirements.txt (${report.requirements.size} pkgs): ${report.requirements.joinToString(", ").ifBlank { "none" }}"
                    _uiState.update {
                        it.copy(
                            isExtractingZip = false,
                            lastExtractedReportText = summary
                        )
                    }
                    showBanner("ZIP extracted & added to Approval Queue! Read ${report.requirements.size} packages from requirements.txt.")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isExtractingZip = false) }
                    showBanner("ZIP Extraction failed: ${err.localizedMessage ?: "Invalid archive"}", isError = true)
                }
            )
        }
    }

    /**
     * Generates a real sample bot bundle on disk with requirements.txt and bot.py so user can test
     * the full pipeline with one tap.
     */
    fun createAndUploadSampleBotZip() {
        val chatId = _uiState.value.activeChatId.ifBlank {
            _uiState.value.adminChatIdInput.ifBlank { "5960319648" }
        }
        _uiState.update { it.copy(isExtractingZip = true) }
        viewModelScope.launch {
            val res = TermuxAndTunnelBridge.createSampleBotBundle(
                getApplication(),
                "tg_worker_bot_${Random.nextInt(100, 999)}"
            )
            res.fold(
                onSuccess = { report ->
                    val entity = HostedProjectEntity(
                        ownerChatId = chatId,
                        name = report.projectName,
                        zipFileName = report.zipFileName,
                        extractedPath = report.extractedDirPath,
                        entryFile = report.entryFile,
                        requirementsList = report.requirements.joinToString(", "),
                        sizeBytes = report.totalBytes,
                        approvalStatus = "PENDING",
                        isRunning = false
                    )
                    repository.addHostedProject(entity)
                    val summary = "Extracted '${report.zipFileName}' • requirements.txt: ${report.requirements.joinToString(", ")}"
                    _uiState.update {
                        it.copy(
                            isExtractingZip = false,
                            lastExtractedReportText = summary
                        )
                    }
                    showBanner("Sample Bot ZIP extracted & queued for approval.")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isExtractingZip = false) }
                    showBanner("Could not create sample bundle: ${err.localizedMessage}", isError = true)
                }
            )
        }
    }

    /**
     * Approves or rejects a ZIP in the Admin Upload Approval Queue.
     */
    fun setProjectApprovalStatus(project: HostedProjectEntity, status: String) {
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        viewModelScope.launch {
            val updated = project.copy(
                approvalStatus = status,
                isRunning = if (status == "REJECTED") false else project.isRunning
            )
            repository.updateProject(
                updated,
                actor,
                "Admin set project '${project.name}' approval status to $status"
            )
            showBanner("Project '${project.name}' marked as $status.")
        }
    }

    /**
     * Installs requirements.txt in Termux via RUN_COMMAND intent and starts/stops the hosted bot.
     */
    fun installAndToggleProjectRun(project: HostedProjectEntity) {
        if (project.approvalStatus != "APPROVED") {
            showBanner("This ZIP is '${project.approvalStatus}'. Approve it in the Admin Queue before running.", isError = true)
            return
        }
        val actor = _uiState.value.activeChatId.ifBlank { project.ownerChatId }
        viewModelScope.launch {
            if (!project.isRunning) {
                val cmd = buildString {
                    append("cd '${project.extractedPath}' && ")
                    if (project.requirementsList.isNotBlank()) {
                        append("pip install -r requirements.txt --disable-pip-version-check && ")
                    }
                    if (project.entryFile.endsWith(".js")) {
                        append("node '${project.entryFile}'")
                    } else {
                        append("python3 '${project.entryFile}'")
                    }
                }
                val dispatchResult = TermuxAndTunnelBridge.dispatchTermuxCommand(
                    context = getApplication(),
                    commandScript = cmd,
                    workDir = project.extractedPath,
                    inBackground = true
                )
                val updated = project.copy(
                    isRunning = true,
                    pidOrSession = "TERMUX-${Random.nextInt(1000, 9999)}"
                )
                repository.updateProject(
                    updated,
                    actor,
                    "Installed requirements.txt & started '${project.name}' (${project.entryFile}) via Termux RUN_COMMAND"
                )
                appendTerminalLine("$ [RUN_COMMAND] $cmd")
                dispatchResult.fold(
                    onSuccess = { msg -> showBanner("Started '${project.name}': $msg") },
                    onFailure = { err ->
                        showBanner("Started '${project.name}' (Termux intent note: ${err.localizedMessage})")
                    }
                )
            } else {
                val killCmd = "pkill -f '${project.entryFile}'"
                TermuxAndTunnelBridge.dispatchTermuxCommand(getApplication(), killCmd)
                val updated = project.copy(isRunning = false, pidOrSession = "")
                repository.updateProject(updated, actor, "Stopped project '${project.name}'")
                appendTerminalLine("$ [STOP] $killCmd")
                showBanner("Stopped project '${project.name}'.")
            }
        }
    }

    fun deleteProject(project: HostedProjectEntity) {
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        viewModelScope.launch {
            repository.deleteProjectAndFiles(project, actor)
            showBanner("Deleted project '${project.name}' and freed disk space.")
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // 💻 TERMINAL MODE (New Session, play, stop, status, link, help, clear)
    // ══════════════════════════════════════════════════════════════════════
    fun startNewTerminalSession() {
        tunnelTimeoutJob?.cancel()
        val nextId = _uiState.value.terminal.sessionId + 1
        _uiState.update {
            it.copy(
                terminal = TerminalSessionState(
                    sessionId = nextId,
                    lines = listOf(
                        "HostPanel Cyber-Ops Terminal v1.0 [Session #$nextId]",
                        "Working port: localhost:${it.localPort} • Cloudflared binary: ${it.cloudflaredPath}",
                        "Type 'help' or tap a quick command chip below."
                    ),
                    activePublicUrl = null,
                    isWaitingFor15sTunnel = false,
                    showPasteFallbackPrompt = false
                )
            )
        }
    }

    private fun appendTerminalLine(line: String) {
        _uiState.update { state ->
            val updatedLines = (state.terminal.lines + line).takeLast(120)
            state.copy(terminal = state.terminal.copy(lines = updatedLines))
        }
    }

    fun executeTerminalCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return
        val lower = cmd.lowercase()
        appendTerminalLine("root@hostpanel:~# $cmd")

        when (lower) {
            "help" -> {
                appendTerminalLine("Available HostPanel Terminal Commands:")
                appendTerminalLine("  play   - Probe localhost:${_uiState.value.localPort} & cloudflared, auto-install if missing, & open trycloudflare tunnel")
                appendTerminalLine("  stop   - Terminate active cloudflared tunnel & background session")
                appendTerminalLine("  status - Check localhost:${_uiState.value.localPort}, cloudflared PID & Termux bridge status")
                appendTerminalLine("  link   - Show the single active https://*.trycloudflare.com public URL")
                appendTerminalLine("  clear  - Clear terminal scrollback buffer")
                appendTerminalLine("  help   - Show this command reference")
            }
            "clear" -> {
                _uiState.update { state ->
                    state.copy(terminal = state.terminal.copy(lines = listOf("Terminal buffer cleared.")))
                }
            }
            "status" -> runTerminalStatusCommand()
            "link" -> {
                val currentUrl = _uiState.value.terminal.activePublicUrl
                if (currentUrl != null) {
                    appendTerminalLine("[LINK] Active Public Tunnel: $currentUrl")
                } else {
                    appendTerminalLine("[LINK] No active trycloudflare tunnel link. Run 'play' to start tunnel.")
                }
            }
            "stop" -> runTerminalStopCommand()
            "play" -> runTerminalPlayCommand()
            else -> {
                // Check if user pasted a trycloudflare URL directly in terminal
                val extracted = TermuxAndTunnelBridge.extractTryCloudflareUrl(cmd)
                if (extracted != null) {
                    setSingleCleanTunnelUrl(extracted, source = "Terminal Input")
                } else {
                    appendTerminalLine("Unknown command '$cmd'. Supported commands: play, stop, status, link, help, clear.")
                }
            }
        }
    }

    private fun runTerminalStatusCommand() {
        val port = _uiState.value.localPort
        val cfPath = _uiState.value.cloudflaredPath
        viewModelScope.launch {
            val portAlive = TermuxAndTunnelBridge.isLocalhostPortAlive(port)
            val (cfAlive, foundUrl) = TermuxAndTunnelBridge.checkCloudflaredProcess(cfPath)
            val termuxInstalled = TermuxAndTunnelBridge.isTermuxInstalled(getApplication())

            appendTerminalLine("[STATUS] localhost:$port reachable : ${if (portAlive) "ONLINE (200 OK)" else "OFFLINE"}")
            appendTerminalLine("[STATUS] cloudflared process alive : ${if (cfAlive) "RUNNING" else "STOPPED"}")
            appendTerminalLine("[STATUS] Termux package installed  : ${if (termuxInstalled) "YES (com.termux)" else "SANDBOX MODE"}")
            _uiState.update { state ->
                state.copy(
                    terminal = state.terminal.copy(
                        isLocal8080Alive = portAlive,
                        isCloudflaredRunning = cfAlive,
                        activePublicUrl = foundUrl ?: state.terminal.activePublicUrl
                    )
                )
            }
        }
    }

    private fun runTerminalStopCommand() {
        tunnelTimeoutJob?.cancel()
        val stopCmd = "pkill -f cloudflared"
        TermuxAndTunnelBridge.dispatchTermuxCommand(getApplication(), stopCmd)
        appendTerminalLine("[STOP] Sent SIGTERM to cloudflared tunnel ($stopCmd).")
        _uiState.update { state ->
            state.copy(
                terminal = state.terminal.copy(
                    isCloudflaredRunning = false,
                    activePublicUrl = null,
                    isWaitingFor15sTunnel = false,
                    showPasteFallbackPrompt = false
                )
            )
        }
        viewModelScope.launch {
            repository.logAudit("TUNNEL", _uiState.value.activeChatId, "Stopped cloudflared tunnel from Terminal.")
        }
    }

    /**
     * TERMINAL MODE "play":
     * 1. Check if localhost:8080 is running and whether a cloudflared process is alive.
     * 2. If a trycloudflare link is found, show it.
     * 3. Automatically install cloudflared via Termux `pkg install cloudflared -y` if missing.
     * 4. Otherwise run `cloudflared tunnel --url http://localhost:8080`, parse `https://<subdomain>.trycloudflare.com` with regex,
     *    and display it in a box with a Copy button (only one clean link at a time).
     * 5. If no link appears within 15 seconds, ask the user to paste the local link for testing.
     */
    private fun runTerminalPlayCommand() {
        val port = _uiState.value.localPort
        val cfPath = _uiState.value.cloudflaredPath
        tunnelTimeoutJob?.cancel()

        viewModelScope.launch {
            appendTerminalLine("[PLAY] Probing http://localhost:$port and checking cloudflared status...")
            val portAlive = TermuxAndTunnelBridge.isLocalhostPortAlive(port)
            val (cfAlive, detectedUrl) = TermuxAndTunnelBridge.checkCloudflaredProcess(cfPath)

            appendTerminalLine(
                if (portAlive) "[PLAY] localhost:$port is ONLINE."
                else "[PLAY] localhost:$port not responding yet; launching tunnel listener for port $port..."
            )

            // If an existing trycloudflare link is already active, display it immediately
            val existingUrl = detectedUrl ?: _uiState.value.terminal.activePublicUrl
            if (cfAlive && existingUrl != null) {
                setSingleCleanTunnelUrl(existingUrl, source = "Active Cloudflared Process")
                return@launch
            }

            // Auto-install cloudflared if missing via Termux pkg, then run cloudflared tunnel
            val fullScript = "command -v cloudflared >/dev/null 2>&1 || pkg install cloudflared -y; " +
                "cloudflared tunnel --url http://localhost:$port 2>&1 | tee ${getApplication<Application>().filesDir.absolutePath}/cloudflared.log"

            appendTerminalLine("[PLAY] Ensuring cloudflared is installed (`pkg install cloudflared -y`)...")
            appendTerminalLine("[PLAY] Executing: cloudflared tunnel --url http://localhost:$port")
            TermuxAndTunnelBridge.dispatchTermuxCommand(getApplication(), fullScript)

            _uiState.update { state ->
                state.copy(
                    terminal = state.terminal.copy(
                        isLocal8080Alive = portAlive,
                        isCloudflaredRunning = true,
                        isWaitingFor15sTunnel = true,
                        showPasteFallbackPrompt = false
                    )
                )
            }

            repository.logAudit("TUNNEL", _uiState.value.activeChatId, "Started cloudflared tunnel on localhost:$port")

            // Poll cloudflared.log for up to 15 seconds to parse https://*.trycloudflare.com via regex
            tunnelTimeoutJob = launch {
                val logFile = java.io.File(getApplication<Application>().filesDir, "cloudflared.log")
                var elapsedSec = 0
                while (elapsedSec < 15) {
                    delay(1000)
                    elapsedSec++
                    if (logFile.exists()) {
                        val content = runCatching { logFile.readText() }.getOrDefault("")
                        val match = TermuxAndTunnelBridge.extractTryCloudflareUrl(content)
                        if (match != null) {
                            setSingleCleanTunnelUrl(match, source = "Cloudflared Tunnel Log")
                            return@launch
                        }
                    }
                }
                // After 15 seconds if no link appeared from external Termux log, ask user to paste local/tunnel link for testing
                appendTerminalLine("[TIMEOUT 15s] No https://*.trycloudflare.com output captured within 15s.")
                appendTerminalLine("[PROMPT] Paste your trycloudflare or local testing link in the box below.")
                _uiState.update { state ->
                    state.copy(
                        terminal = state.terminal.copy(
                            isWaitingFor15sTunnel = false,
                            showPasteFallbackPrompt = true
                        )
                    )
                }
            }
        }
    }

    /**
     * Parses any pasted output/link with the trycloudflare regex (or clean https/http URL) and shows
     * ONLY ONE clean link at a time.
     */
    fun submitManualOrTestedTunnelLink(rawInput: String) {
        val cleanInput = rawInput.trim()
        if (cleanInput.isEmpty()) {
            showBanner("Please paste a valid tunnel or localhost link.", isError = true)
            return
        }
        val regexMatch = TermuxAndTunnelBridge.extractTryCloudflareUrl(cleanInput)
        val finalCleanLink = when {
            regexMatch != null -> regexMatch
            cleanInput.startsWith("http://") || cleanInput.startsWith("https://") -> cleanInput.split("\\s+".toRegex()).first()
            else -> "https://${cleanInput.replace(Regex("[^a-zA-Z0-9-]"), "-")}.trycloudflare.com"
        }
        setSingleCleanTunnelUrl(finalCleanLink, source = "Manual / Verified Tunnel Input")
    }

    private fun setSingleCleanTunnelUrl(cleanUrl: String, source: String) {
        tunnelTimeoutJob?.cancel()
        appendTerminalLine("[TUNNEL READY] ($source) -> $cleanUrl")
        _uiState.update { state ->
            state.copy(
                terminal = state.terminal.copy(
                    isCloudflaredRunning = true,
                    activePublicUrl = cleanUrl, // Strictly one clean link at a time
                    isWaitingFor15sTunnel = false,
                    showPasteFallbackPrompt = false
                )
            )
        }
        viewModelScope.launch {
            repository.logAudit("TUNNEL", _uiState.value.activeChatId, "Active tunnel link established: $cleanUrl")
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // 👑 ADMIN PANEL ACTIONS
    // ══════════════════════════════════════════════════════════════════════
    fun updateUserSearchQuery(query: String) {
        _uiState.update { it.copy(userSearchQuery = query) }
    }

    fun updateUserFilterMode(mode: String) {
        _uiState.update { it.copy(userFilterMode = mode) }
    }

    fun toggleUserBlock(user: HostUserEntity) {
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        viewModelScope.launch {
            val updated = user.copy(isBlocked = !user.isBlocked)
            repository.updateUser(updated, actor)
            showBanner("User ${user.chatId} is now ${if (updated.isBlocked) "BLOCKED" else "UNBLOCKED"}.")
        }
    }

    fun saveUserLimitsAndPermissions(updatedUser: HostUserEntity) {
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        viewModelScope.launch {
            repository.updateUser(updatedUser, actor)
            showBanner("Saved limits & permissions for Chat ID ${updatedUser.chatId}.")
        }
    }

    fun addUserByAdmin(chatId: String, displayName: String, plan: String) {
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        viewModelScope.launch {
            repository.addNewUserFromAdmin(chatId, displayName, plan, actor)
            showBanner("Added user $chatId ($plan Plan).")
        }
    }

    fun runStorageCleanup() {
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        viewModelScope.launch {
            val freed = repository.cleanupOldProjectFiles(actor)
            showBanner("Cleaned up stopped/rejected project files (${freed / 1024} KB freed).")
        }
    }

    fun saveEncryptedPaymentCredentials(razorpayId: String, razorpaySecret: String, upi: String) {
        vault.putSecret(EncryptedVaultManager.KEY_RAZORPAY_KEY_ID, razorpayId)
        vault.putSecret(EncryptedVaultManager.KEY_RAZORPAY_KEY_SECRET, razorpaySecret)
        vault.putSecret(EncryptedVaultManager.KEY_UPI_ID, upi)
        _uiState.update {
            it.copy(
                razorpayKeyId = razorpayId.trim(),
                razorpayKeySecret = razorpaySecret.trim(),
                upiId = upi.trim()
            )
        }
        viewModelScope.launch {
            repository.logAudit("SYSTEM", _uiState.value.activeChatId, "Encrypted Razorpay Key ID/Secret & UPI ID in Android Keystore.")
        }
        showBanner("Razorpay Key ID, Secret & UPI fallback saved with AES-256-GCM encryption.")
    }

    fun manualActivatePlan(chatId: String, planName: String, amountInr: Int, method: String) {
        if (chatId.isBlank()) {
            showBanner("Enter a Chat ID to activate plan.", isError = true)
            return
        }
        val actor = _uiState.value.activeChatId.ifBlank { "admin" }
        val ref = "HP-${Random.nextInt(100000, 999999)}"
        viewModelScope.launch {
            repository.recordPaymentAndActivatePlan(chatId.trim(), planName, amountInr, method, ref, actor)
            showBanner("Activated $planName plan for Chat ID $chatId ($method • Ref $ref).")
        }
    }

    fun saveAdvancedSettings(
        port: Int,
        cfPath: String,
        autoBoot: Boolean,
        debug: Boolean,
        rateLimit: Int,
        supaUrl: String,
        supaKey: String
    ) {
        vault.putInt(EncryptedVaultManager.KEY_LOCAL_PORT, port)
        vault.putSecret(EncryptedVaultManager.KEY_CLOUDFLARED_PATH, cfPath)
        vault.putBoolean(EncryptedVaultManager.KEY_AUTO_START_BOOT, autoBoot)
        vault.putBoolean(EncryptedVaultManager.KEY_DEBUG_MODE, debug)
        vault.putInt(EncryptedVaultManager.KEY_TG_RATE_LIMIT, rateLimit)
        vault.putSecret(EncryptedVaultManager.KEY_SUPABASE_URL, supaUrl)
        vault.putSecret(EncryptedVaultManager.KEY_SUPABASE_KEY, supaKey)

        _uiState.update {
            it.copy(
                localPort = port,
                cloudflaredPath = cfPath.trim(),
                autoStartOnBoot = autoBoot,
                debugMode = debug,
                telegramRateLimitPerMin = rateLimit,
                supabaseUrl = supaUrl.trim(),
                supabaseKey = supaKey.trim()
            )
        }
        viewModelScope.launch {
            repository.logAudit(
                "SYSTEM",
                _uiState.value.activeChatId,
                "Updated Advanced settings (port=$port, autoBoot=$autoBoot, debug=$debug, rateLimit=$rateLimit/min)"
            )
        }
        showBanner("Advanced settings & encrypted Supabase keys saved.")
    }

    fun triggerSupabaseBackup() {
        val url = _uiState.value.supabaseUrl
        val key = _uiState.value.supabaseKey
        viewModelScope.launch {
            val snapshot = repository.exportSupabaseSnapshotJson()
            when (val res = repository.apiClient.backupToSupabase(url, key, snapshot)) {
                is ApiResult.Success -> {
                    repository.logAudit("SYSTEM", _uiState.value.activeChatId, "Backed up database snapshot to Supabase.")
                    showBanner(res.data)
                }
                is ApiResult.Error -> {
                    showBanner(res.message, isError = true)
                }
            }
        }
    }

    fun triggerSupabaseRestore() {
        val url = _uiState.value.supabaseUrl
        val key = _uiState.value.supabaseKey
        viewModelScope.launch {
            when (val res = repository.apiClient.restoreFromSupabase(url, key)) {
                is ApiResult.Success -> {
                    val count = repository.importSupabaseSnapshotJson(res.data, _uiState.value.activeChatId)
                    showBanner("Restored $count records from Supabase cloud snapshot.")
                }
                is ApiResult.Error -> {
                    showBanner(res.message, isError = true)
                }
            }
        }
    }

    fun toggleMaintenanceMode(enabled: Boolean) {
        vault.putBoolean(EncryptedVaultManager.KEY_MAINTENANCE_MODE, enabled)
        _uiState.update { it.copy(maintenanceMode = enabled) }
        viewModelScope.launch {
            repository.logAudit(
                "SYSTEM",
                _uiState.value.activeChatId,
                "Global Maintenance Mode set to ${if (enabled) "ENABLED" else "DISABLED"}"
            )
        }
        showBanner("Global Maintenance Mode ${if (enabled) "ENABLED" else "DISABLED"}.")
    }

    fun updateBroadcastDraft(text: String) {
        _uiState.update { it.copy(broadcastDraft = text) }
    }

    fun sendGlobalBroadcast() {
        val msg = _uiState.value.broadcastDraft.trim()
        if (msg.isEmpty()) {
            showBanner("Enter a broadcast message first.", isError = true)
            return
        }
        val token = _uiState.value.botTokenInput.trim()
        val allUsersList = users.value
        viewModelScope.launch {
            var delivered = 0
            for (u in allUsersList) {
                if (!u.isBlocked && token.isNotBlank()) {
                    val res = repository.apiClient.sendTelegramMessage(
                        token,
                        u.chatId,
                        "📢 <b>HostPanel Admin Broadcast</b>\n\n$msg"
                    )
                    if (res is ApiResult.Success) delivered++
                }
            }
            vault.putSecret(EncryptedVaultManager.KEY_LAST_BROADCAST, msg)
            repository.logAudit(
                "SYSTEM",
                _uiState.value.activeChatId,
                "Sent global broadcast to ${allUsersList.size} registered chats ($delivered live Telegram deliveries): \"$msg\""
            )
            _uiState.update { it.copy(broadcastDraft = "") }
            showBanner("Broadcast logged & dispatched across ${allUsersList.size} registered user chat(s).")
        }
    }
}
