package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "host_users")
data class HostUserEntity(
    @PrimaryKey val chatId: String,
    val displayName: String,
    val isAdmin: Boolean = false,
    val isBlocked: Boolean = false,
    val plan: String = "Free", // "Free" or "Pro"
    val maxProjects: Int = 3,
    val maxStorageMb: Int = 250,
    val maxSessionHours: Int = 24,
    val maxUploadMb: Int = 20,
    val canUpload: Boolean = true,
    val canUseTerminal: Boolean = true,
    val canStartStop: Boolean = true,
    val canBackgroundRun: Boolean = true,
    val canPublicLink: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hosted_projects")
data class HostedProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ownerChatId: String,
    val name: String,
    val zipFileName: String,
    val extractedPath: String,
    val entryFile: String,
    val requirementsList: String, // newline or comma-separated packages from requirements.txt
    val sizeBytes: Long,
    val approvalStatus: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val isRunning: Boolean = false,
    val pidOrSession: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payment_records")
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val chatId: String,
    val planName: String, // "Free" or "Pro"
    val amountInr: Int,
    val method: String, // "Razorpay", "UPI QR", "Manual Admin"
    val transactionRef: String,
    val status: String, // "ACTIVE", "PENDING", "VERIFIED"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String, // "LOGIN", "OTP", "START_STOP", "BLOCK", "UPLOAD", "TUNNEL", "SYSTEM"
    val actorChatId: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
