package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EqubGroupDao {
    @Query("SELECT * FROM equb_groups ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<EqubGroupEntity>>

    @Query("SELECT * FROM equb_groups ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<EqubGroupEntity>

    @Query("SELECT * FROM equb_groups WHERE id = :id")
    suspend fun getById(id: Long): EqubGroupEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(group: EqubGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<EqubGroupEntity>)

    @Update
    suspend fun update(group: EqubGroupEntity)

    @Query("DELETE FROM equb_groups")
    suspend fun deleteAll()
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<MemberEntity>

    @Query("SELECT * FROM members WHERE id = :id")
    suspend fun getById(id: Long): MemberEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(member: MemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<MemberEntity>)

    @Update
    suspend fun update(member: MemberEntity)

    @Query("DELETE FROM members")
    suspend fun deleteAll()
}

@Dao
interface TicketDao {
    @Query("SELECT * FROM tickets ORDER BY id ASC")
    fun observeAll(): Flow<List<TicketEntity>>

    @Query("SELECT * FROM tickets ORDER BY id ASC")
    suspend fun getAllOnce(): List<TicketEntity>

    @Query("SELECT * FROM tickets WHERE groupId = :groupId ORDER BY id ASC")
    suspend fun getByGroupOnce(groupId: Long): List<TicketEntity>

    @Query("SELECT * FROM tickets WHERE id = :id")
    suspend fun getById(id: Long): TicketEntity?

    @Query("SELECT COUNT(*) FROM tickets WHERE groupId = :groupId")
    suspend fun countInGroup(groupId: Long): Int

    @Query("SELECT ticketNumber FROM tickets WHERE groupId = :groupId")
    suspend fun getTicketNumbersInGroup(groupId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(tickets: List<TicketEntity>)

    @Update
    suspend fun update(ticket: TicketEntity)

    @Query("DELETE FROM tickets")
    suspend fun deleteAll()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY recordedAtMillis DESC")
    suspend fun getAllOnce(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE ticketId = :ticketId ORDER BY recordedAtMillis DESC")
    suspend fun getByTicketOnce(ticketId: Long): List<PaymentEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments WHERE ticketId = :ticketId")
    suspend fun sumPaidForTicket(ticketId: Long): Double

    @Query(
        "SELECT * FROM payments WHERE ticketId = :ticketId AND ABS(amount - :amount) < 0.01 AND recordedAtMillis >= :sinceMillis LIMIT 1"
    )
    suspend fun findRecentDuplicate(ticketId: Long, amount: Double, sinceMillis: Long): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}

@Dao
interface WinnerDao {
    @Query("SELECT * FROM winners ORDER BY recordedAtMillis DESC")
    fun observeAll(): Flow<List<WinnerEntity>>

    @Query("SELECT * FROM winners ORDER BY recordedAtMillis DESC")
    suspend fun getAllOnce(): List<WinnerEntity>

    @Query("SELECT * FROM winners WHERE groupId = :groupId AND roundNumber = :roundNumber LIMIT 1")
    suspend fun getByGroupAndRound(groupId: Long, roundNumber: Int): WinnerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(winner: WinnerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(winners: List<WinnerEntity>)

    @Query("DELETE FROM winners")
    suspend fun deleteAll()
}

@Dao
interface SecurityConfigDao {
    @Query("SELECT * FROM security_config WHERE id = 1")
    fun observeConfig(): Flow<SecurityConfigEntity?>

    @Query("SELECT * FROM security_config WHERE id = 1")
    suspend fun getConfigOnce(): SecurityConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: SecurityConfigEntity)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 300")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC")
    suspend fun getAllOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAll()
}
