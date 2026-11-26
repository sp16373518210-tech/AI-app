package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HostPanelDao {

    // ── Users ──
    @Query("SELECT * FROM host_users ORDER BY isAdmin DESC, createdAt ASC")
    fun observeAllUsers(): Flow<List<HostUserEntity>>

    @Query("SELECT * FROM host_users WHERE chatId = :chatId LIMIT 1")
    suspend fun getUserByChatId(chatId: String): HostUserEntity?

    @Query("SELECT COUNT(*) FROM host_users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: HostUserEntity)

    @Update
    suspend fun updateUser(user: HostUserEntity)

    // ── Hosted Projects & Upload Approval Queue ──
    @Query("SELECT * FROM hosted_projects ORDER BY createdAt DESC")
    fun observeAllProjects(): Flow<List<HostedProjectEntity>>

    @Query("SELECT * FROM hosted_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Int): HostedProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: HostedProjectEntity): Long

    @Update
    suspend fun updateProject(project: HostedProjectEntity)

    @Query("DELETE FROM hosted_projects WHERE id = :id")
    suspend fun deleteProjectById(id: Int)

    // ── Payments ──
    @Query("SELECT * FROM payment_records ORDER BY timestamp DESC")
    fun observeAllPayments(): Flow<List<PaymentRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentRecordEntity)

    // ── Audit Logs ──
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 250")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 100")
    suspend fun getRecentAuditLogsSnapshot(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    // ── Snapshot helpers for Supabase Backup & Restore ──
    @Query("SELECT * FROM host_users")
    suspend fun getAllUsersSnapshot(): List<HostUserEntity>

    @Query("SELECT * FROM hosted_projects")
    suspend fun getAllProjectsSnapshot(): List<HostedProjectEntity>

    @Query("SELECT * FROM payment_records")
    suspend fun getAllPaymentsSnapshot(): List<PaymentRecordEntity>
}
