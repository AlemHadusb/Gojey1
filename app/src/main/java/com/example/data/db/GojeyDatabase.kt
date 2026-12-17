package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EqubGroupEntity::class,
        MemberEntity::class,
        TicketEntity::class,
        PaymentEntity::class,
        WinnerEntity::class,
        SecurityConfigEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GojeyDatabase : RoomDatabase() {
    abstract fun groupDao(): EqubGroupDao
    abstract fun memberDao(): MemberDao
    abstract fun ticketDao(): TicketDao
    abstract fun paymentDao(): PaymentDao
    abstract fun winnerDao(): WinnerDao
    abstract fun securityConfigDao(): SecurityConfigDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        const val DB_NAME = "gojey_equb.db"

        @Volatile
        private var INSTANCE: GojeyDatabase? = null

        fun getInstance(context: Context): GojeyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GojeyDatabase::class.java,
                    DB_NAME
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
