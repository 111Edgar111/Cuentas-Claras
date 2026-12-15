package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DebtEntity::class, PaymentEntity::class],
    version = 3,
    exportSchema = false,
)
@TypeConverters(DebtConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun debtDao(): DebtDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Non-destructive migration v1 -> v2 adding Offline-First sync metadata
         * (RFC-4122 UUID v4 remoteId, updatedAtMillis, deletedAtMillis tombstones, syncStatus).
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Debts sync columns
                db.execSQL("ALTER TABLE debts ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE debts ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE debts ADD COLUMN deletedAtMillis INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE debts ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING_UPSERT'")

                db.execSQL(
                    """
                    UPDATE debts
                    SET remoteId = lower(
                        hex(randomblob(4)) || '-' ||
                        hex(randomblob(2)) || '-4' ||
                        substr(hex(randomblob(2)), 2) || '-a' ||
                        substr(hex(randomblob(2)), 2) || '-' ||
                        hex(randomblob(6))
                    ),
                    updatedAtMillis = createdAtMillis
                    WHERE remoteId = ''
                    """.trimIndent()
                )

                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_debts_remoteId ON debts(remoteId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_syncStatus ON debts(syncStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_debts_deletedAtMillis ON debts(deletedAtMillis)")

                // Payments sync columns
                db.execSQL("ALTER TABLE payments ADD COLUMN remoteId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payments ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE payments ADD COLUMN deletedAtMillis INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE payments ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING_UPSERT'")

                db.execSQL(
                    """
                    UPDATE payments
                    SET remoteId = lower(
                        hex(randomblob(4)) || '-' ||
                        hex(randomblob(2)) || '-4' ||
                        substr(hex(randomblob(2)), 2) || '-a' ||
                        substr(hex(randomblob(2)), 2) || '-' ||
                        hex(randomblob(6))
                    ),
                    updatedAtMillis = createdAtMillis
                    WHERE remoteId = ''
                    """.trimIndent()
                )

                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_payments_remoteId ON payments(remoteId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_syncStatus ON payments(syncStatus)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_deletedAtMillis ON payments(deletedAtMillis)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE debts ADD COLUMN direction TEXT NOT NULL DEFAULT 'YO_DEBO'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cuentas_claras.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
