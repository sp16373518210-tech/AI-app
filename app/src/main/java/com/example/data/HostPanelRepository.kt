package com.example.data

import android.content.Context
import com.example.network.ApiResult
import com.example.network.TelegramAndSupabaseClient
import com.example.network.TelegramBotInfo
import com.example.security.EncryptedVaultManager
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class HostPanelRepository(
    context: Context,
    private val dao: HostPanelDao = HostPanelDatabase.getInstance(context).dao(),
    val vault: EncryptedVaultManager = EncryptedVaultManager(context),
    val apiClient: TelegramAndSupabaseClient = TelegramAndSupabaseClient()
) {
    private val appContext = context.applicationContext

    val allUsers: Flow<List<HostUserEntity>> = dao.observeAllUsers()
    val allProjects: Flow<List<HostedProjectEntity>> = dao.observeAllProjects()
    val allPayments: Flow<List<PaymentRecordEntity>> = dao.observeAllPayments()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()

    suspend fun logAudit(category: String, actorChatId: String, message: String) {
        dao.insertAuditLog(
            AuditLogEntity(
                category = category,
                actorChatId = actorChatId.ifBlank { "system" },
                message = message
            )
        )
    }

    suspend fun seedInitialDataIfEmpty() {
        val superAdminId = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID
        val savedFirstAdmin = vault.getSecret(EncryptedVaultManager.KEY_FIRST_ADMIN_CHAT_ID)
        if (savedFirstAdmin.isBlank()) {
            vault.putSecret(EncryptedVaultManager.KEY_FIRST_ADMIN_CHAT_ID, superAdminId)
        }
        val existingSuperAdmin = dao.getUserByChatId(superAdminId)
        if (existingSuperAdmin == null) {
            dao.upsertUser(
                HostUserEntity(
                    chatId = superAdminId,
                    displayName = "Super Admin ($superAdminId)",
                    isAdmin = true,
                    plan = "Pro",
                    maxProjects = 50,
                    maxStorageMb = 4096,
                    maxSessionHours = 720,
                    maxUploadMb = 200
                )
            )
            logAudit("SYSTEM", superAdminId, "Super Admin Chat ID $superAdminId pre-authorized with full Admin Panel privileges.")
        } else if (!existingSuperAdmin.isAdmin) {
            dao.updateUser(existingSuperAdmin.copy(isAdmin = true, isBlocked = false, plan = "Pro"))
        }
    }

    /**
     * Registers or logs in a Chat ID after OTP or Admin login.
     * Chat ID 5960319648 (or the first registered admin chat) ALWAYS gets full Admin Panel access.
     */
    suspend fun registerOrLoginVerifiedChat(chatId: String, displayNameHint: String = ""): HostUserEntity {
        val cleanChatId = chatId.trim().ifBlank { EncryptedVaultManager.SUPER_ADMIN_CHAT_ID }
        val superAdminId = EncryptedVaultManager.SUPER_ADMIN_CHAT_ID
        var firstAdminChatId = vault.getSecret(EncryptedVaultManager.KEY_FIRST_ADMIN_CHAT_ID)
        val totalUsers = dao.getUserCount()

        val isAdminUser = cleanChatId == superAdminId ||
            firstAdminChatId.isBlank() ||
            firstAdminChatId == cleanChatId ||
            totalUsers == 0

        if (firstAdminChatId.isBlank() || cleanChatId == superAdminId) {
            vault.putSecret(EncryptedVaultManager.KEY_FIRST_ADMIN_CHAT_ID, superAdminId)
            firstAdminChatId = superAdminId
        }

        vault.putSecret(EncryptedVaultManager.KEY_ACTIVE_CHAT_ID, cleanChatId)
        vault.putBoolean(EncryptedVaultManager.KEY_IS_OTP_VERIFIED, true)

        val existing = dao.getUserByChatId(cleanChatId)
        val updatedUser = if (existing != null) {
            existing.copy(
                isAdmin = existing.isAdmin || isAdminUser,
                isBlocked = if (cleanChatId == superAdminId) false else existing.isBlocked
            )
        } else {
            HostUserEntity(
                chatId = cleanChatId,
                displayName = displayNameHint.ifBlank {
                    if (isAdminUser) "Super Admin #$cleanChatId" else "Operator #$cleanChatId"
                },
                isAdmin = isAdminUser,
                plan = if (isAdminUser) "Pro" else "Free",
                maxProjects = if (isAdminUser) 50 else 3,
                maxStorageMb = if (isAdminUser) 4096 else 250,
                maxSessionHours = if (isAdminUser) 720 else 24,
                maxUploadMb = if (isAdminUser) 200 else 20
            )
        }
        dao.upsertUser(updatedUser)
        logAudit(
            category = "LOGIN",
            actorChatId = cleanChatId,
            message = if (updatedUser.isAdmin) {
                "Admin Chat ID $cleanChatId authenticated (Full Admin Panel unlocked)."
            } else {
                "User Chat ID $cleanChatId authenticated via OTP."
            }
        )
        return updatedUser
    }

    suspend fun getUser(chatId: String): HostUserEntity? = dao.getUserByChatId(chatId)

    suspend fun updateUser(user: HostUserEntity, actorChatId: String) {
        dao.updateUser(user)
        logAudit(
            category = "BLOCK",
            actorChatId = actorChatId,
            message = "Updated user ${user.chatId} (blocked=${user.isBlocked}, plan=${user.plan}, maxProjects=${user.maxProjects}, storage=${user.maxStorageMb}MB)"
        )
    }

    suspend fun addNewUserFromAdmin(chatId: String, displayName: String, plan: String, actorChatId: String) {
        val clean = chatId.trim()
        if (clean.isEmpty()) return
        val existing = dao.getUserByChatId(clean)
        if (existing == null) {
            dao.upsertUser(
                HostUserEntity(
                    chatId = clean,
                    displayName = displayName.ifBlank { "Operator #$clean" },
                    isAdmin = false,
                    plan = plan,
                    maxProjects = if (plan == "Pro") 15 else 3,
                    maxStorageMb = if (plan == "Pro") 1024 else 250,
                    maxSessionHours = if (plan == "Pro") 168 else 24,
                    maxUploadMb = if (plan == "Pro") 50 else 20
                )
            )
            logAudit("LOGIN", actorChatId, "Admin pre-registered user $clean ($plan plan).")
        }
    }

    suspend fun addHostedProject(project: HostedProjectEntity): Long {
        val id = dao.insertProject(project)
        logAudit(
            category = "UPLOAD",
            actorChatId = project.ownerChatId,
            message = "Uploaded ZIP '${project.zipFileName}' (${project.sizeBytes / 1024} KB) • Status: ${project.approvalStatus}"
        )
        return id
    }

    suspend fun updateProject(project: HostedProjectEntity, actorChatId: String, auditNote: String) {
        dao.updateProject(project)
        logAudit("START_STOP", actorChatId, auditNote)
    }

    suspend fun deleteProjectAndFiles(project: HostedProjectEntity, actorChatId: String) {
        runCatching {
            val dir = File(project.extractedPath)
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
        dao.deleteProjectById(project.id)
        logAudit("UPLOAD", actorChatId, "Deleted project '${project.name}' and cleaned up storage.")
    }

    suspend fun cleanupOldProjectFiles(actorChatId: String): Long {
        var freedBytes = 0L
        val projects = dao.getAllProjectsSnapshot()
        for (p in projects) {
            if (p.approvalStatus == "REJECTED" || !p.isRunning) {
                val dir = File(p.extractedPath)
                if (dir.exists()) {
                    val size = p.sizeBytes
                    dir.deleteRecursively()
                    freedBytes += size
                }
                if (p.approvalStatus == "REJECTED") {
                    dao.deleteProjectById(p.id)
                }
            }
        }
        logAudit("SYSTEM", actorChatId, "Storage cleanup finished • Freed ${freedBytes / 1024} KB.")
        return freedBytes
    }

    suspend fun recordPaymentAndActivatePlan(
        chatId: String,
        planName: String,
        amountInr: Int,
        method: String,
        transactionRef: String,
        actorChatId: String
    ) {
        dao.insertPayment(
            PaymentRecordEntity(
                chatId = chatId,
                planName = planName,
                amountInr = amountInr,
                method = method,
                transactionRef = transactionRef,
                status = "ACTIVE"
            )
        )
        val user = dao.getUserByChatId(chatId)
        if (user != null) {
            dao.updateUser(
                user.copy(
                    plan = planName,
                    maxProjects = if (planName == "Pro") 15 else 3,
                    maxStorageMb = if (planName == "Pro") 1024 else 250,
                    maxSessionHours = if (planName == "Pro") 168 else 24,
                    maxUploadMb = if (planName == "Pro") 50 else 20
                )
            )
        }
        logAudit(
            "SYSTEM",
            actorChatId,
            "Activated $planName plan for chat $chatId via $method (Ref: $transactionRef, ₹$amountInr)"
        )
    }

    suspend fun verifyTelegramBot(token: String): ApiResult<TelegramBotInfo> {
        return apiClient.verifyBotToken(token)
    }

    suspend fun exportSupabaseSnapshotJson(): JSONObject {
        val usersArr = JSONArray()
        dao.getAllUsersSnapshot().forEach { u ->
            usersArr.put(
                JSONObject().apply {
                    put("chatId", u.chatId)
                    put("displayName", u.displayName)
                    put("isAdmin", u.isAdmin)
                    put("isBlocked", u.isBlocked)
                    put("plan", u.plan)
                    put("maxProjects", u.maxProjects)
                    put("maxStorageMb", u.maxStorageMb)
                    put("maxSessionHours", u.maxSessionHours)
                    put("maxUploadMb", u.maxUploadMb)
                    put("canUpload", u.canUpload)
                    put("canUseTerminal", u.canUseTerminal)
                    put("canStartStop", u.canStartStop)
                    put("canBackgroundRun", u.canBackgroundRun)
                    put("canPublicLink", u.canPublicLink)
                }
            )
        }
        val projectsArr = JSONArray()
        dao.getAllProjectsSnapshot().forEach { p ->
            projectsArr.put(
                JSONObject().apply {
                    put("ownerChatId", p.ownerChatId)
                    put("name", p.name)
                    put("zipFileName", p.zipFileName)
                    put("extractedPath", p.extractedPath)
                    put("entryFile", p.entryFile)
                    put("requirementsList", p.requirementsList)
                    put("sizeBytes", p.sizeBytes)
                    put("approvalStatus", p.approvalStatus)
                }
            )
        }
        return JSONObject().apply {
            put("app", "HostPanel")
            put("exportedAt", System.currentTimeMillis())
            put("users", usersArr)
            put("projects", projectsArr)
        }
    }

    suspend fun importSupabaseSnapshotJson(payload: JSONObject, actorChatId: String): Int {
        var restoredCount = 0
        val usersArr = payload.optJSONArray("users")
        if (usersArr != null) {
            for (i in 0 until usersArr.length()) {
                val obj = usersArr.getJSONObject(i)
                dao.upsertUser(
                    HostUserEntity(
                        chatId = obj.optString("chatId"),
                        displayName = obj.optString("displayName", "Restored User"),
                        isAdmin = obj.optBoolean("isAdmin", false),
                        isBlocked = obj.optBoolean("isBlocked", false),
                        plan = obj.optString("plan", "Free"),
                        maxProjects = obj.optInt("maxProjects", 3),
                        maxStorageMb = obj.optInt("maxStorageMb", 250),
                        maxSessionHours = obj.optInt("maxSessionHours", 24),
                        maxUploadMb = obj.optInt("maxUploadMb", 20),
                        canUpload = obj.optBoolean("canUpload", true),
                        canUseTerminal = obj.optBoolean("canUseTerminal", true),
                        canStartStop = obj.optBoolean("canStartStop", true),
                        canBackgroundRun = obj.optBoolean("canBackgroundRun", true),
                        canPublicLink = obj.optBoolean("canPublicLink", true)
                    )
                )
                restoredCount++
            }
        }
        logAudit("SYSTEM", actorChatId, "Restored $restoredCount user profiles from Supabase snapshot.")
        return restoredCount
    }
}
