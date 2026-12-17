package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "equb_groups")
data class EqubGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amountPerShare: Double,
    val frequency: String, // DAILY, WEEKLY, MONTHLY
    val totalRounds: Int,
    val currentRound: Int = 1,
    val startEtYear: Int,
    val startEtMonth: Int,
    val startEtDay: Int,
    val startJdn: Long,
    val status: String = "ACTIVE", // ACTIVE, COMPLETED, PAUSED
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = EqubGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("groupId"), Index("phoneNumber")]
)
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val fullName: String,
    val phoneNumber: String,
    val shareCount: Int,
    val regEtYear: Int,
    val regEtMonth: Int,
    val regEtDay: Int,
    val regJdn: Long,
    val address: String = "",
    val guarantorName: String = "",
    val guarantorPhone: String = "",
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tickets",
    foreignKeys = [
        ForeignKey(
            entity = EqubGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("groupId"),
        Index("memberId"),
        Index(value = ["groupId", "ticketNumber"], unique = true)
    ]
)
data class TicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val memberId: Long,
    val ticketNumber: String,
    val shareIndex: Int,
    val hasWon: Boolean = false,
    val wonRound: Int? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = EqubGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("groupId"),
        Index("memberId"),
        Index("ticketId"),
        Index(value = ["receiptNumber"], unique = true)
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptNumber: String,
    val groupId: Long,
    val memberId: Long,
    val ticketId: Long,
    val roundNumber: Int,
    val amount: Double,
    val method: String, // CASH, BANK
    val etYear: Int,
    val etMonth: Int,
    val etDay: Int,
    val etTimeFormatted: String,
    val jdn: Long,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(
    tableName = "winners",
    foreignKeys = [
        ForeignKey(
            entity = EqubGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = MemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("groupId"),
        Index("memberId"),
        Index("ticketId"),
        Index(value = ["groupId", "roundNumber"], unique = true)
    ]
)
data class WinnerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val memberId: Long,
    val ticketId: Long,
    val roundNumber: Int,
    val payoutAmount: Double,
    val selectionMethod: String, // RANDOM, MANUAL
    val etYear: Int,
    val etMonth: Int,
    val etDay: Int,
    val etTimeFormatted: String,
    val jdn: Long,
    val recordedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_config")
data class SecurityConfigEntity(
    @PrimaryKey val id: Int = 1,
    val pinSalt: String,
    val pinHash: String,
    val isDefaultPin: Boolean = true,
    val biometricEnabled: Boolean = false,
    val boundDeviceId: String = "",
    val deviceBindToken: String = "",
    val preferredLanguage: String = "ti",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val details: String,
    val etDateFormatted: String,
    val etTimeFormatted: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
