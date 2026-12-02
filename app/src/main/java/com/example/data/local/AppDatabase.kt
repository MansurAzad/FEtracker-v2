package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BrandTargetEntity::class,
        BrandPolicyNoteEntity::class,
        IncentiveRuleEntity::class,
        ClaimEntity::class,
        DailySaleEntity::class,
        InstallmentSaleEntity::class,
        SettlementReceiptEntity::class,
        ScanHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao

    companion object {
        const val DB_FILE_NAME = "firoza_tracker.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS brand_policy_notes (
                        brand_id TEXT NOT NULL PRIMARY KEY,
                        note TEXT NOT NULL DEFAULT '',
                        updated_at INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_sales (
                        id TEXT NOT NULL PRIMARY KEY,
                        brand_id TEXT NOT NULL,
                        model TEXT NOT NULL,
                        imei TEXT NOT NULL DEFAULT '',
                        quantity INTEGER NOT NULL DEFAULT 1,
                        unit_price REAL NOT NULL DEFAULT 0.0,
                        total_amount REAL NOT NULL DEFAULT 0.0,
                        payment_method TEXT NOT NULL DEFAULT 'নগদ',
                        customer_name TEXT NOT NULL DEFAULT '',
                        customer_phone TEXT NOT NULL DEFAULT '',
                        sale_date TEXT NOT NULL,
                        note TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS scan_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        raw_value TEXT NOT NULL,
                        format_name TEXT NOT NULL,
                        semantic_type TEXT NOT NULL,
                        signal_name TEXT NOT NULL,
                        headline_bn TEXT NOT NULL,
                        detail_bn TEXT NOT NULL DEFAULT '',
                        scanned_at INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_FILE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
