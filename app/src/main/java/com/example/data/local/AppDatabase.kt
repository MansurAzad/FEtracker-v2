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
        ScanHistoryEntity::class,
        LiftingBatchEntity::class,
        OfferActionEntity::class
    ],
    version = 5,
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

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_sales ADD COLUMN cost_price REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE daily_sales ADD COLUMN extra_cost REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE daily_sales ADD COLUMN lifting_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE installment_sales ADD COLUMN cost_price REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE installment_sales ADD COLUMN extra_cost REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE installment_sales ADD COLUMN lifting_id TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS lifting_batches (
                        id TEXT NOT NULL PRIMARY KEY,
                        brand_id TEXT NOT NULL,
                        title TEXT NOT NULL,
                        model_name TEXT NOT NULL DEFAULT '',
                        supplier_name TEXT NOT NULL DEFAULT '',
                        lifting_date TEXT NOT NULL,
                        lifted_qty INTEGER NOT NULL DEFAULT 1,
                        unit_buy_price REAL NOT NULL DEFAULT 0.0,
                        total_buy_cost REAL NOT NULL DEFAULT 0.0,
                        extra_expense REAL NOT NULL DEFAULT 0.0,
                        instant_rebate REAL NOT NULL DEFAULT 0.0,
                        price_drop_loss REAL NOT NULL DEFAULT 0.0,
                        sold_qty_override INTEGER NOT NULL DEFAULT 0,
                        direct_sales_revenue REAL NOT NULL DEFAULT 0.0,
                        claimed_bonus REAL NOT NULL DEFAULT 0.0,
                        action_id TEXT NOT NULL DEFAULT '',
                        status TEXT NOT NULL DEFAULT 'active',
                        note TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS offer_actions (
                        id TEXT NOT NULL PRIMARY KEY,
                        brand_id TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'salesSlab',
                        period_label TEXT NOT NULL DEFAULT '',
                        start_date TEXT NOT NULL,
                        end_date TEXT,
                        target_qty INTEGER NOT NULL DEFAULT 0,
                        achieved_qty_override INTEGER NOT NULL DEFAULT 0,
                        target_amount REAL NOT NULL DEFAULT 0.0,
                        achieved_amount_override REAL NOT NULL DEFAULT 0.0,
                        expected_reward_amount REAL NOT NULL DEFAULT 0.0,
                        received_reward_amount REAL NOT NULL DEFAULT 0.0,
                        action_cost REAL NOT NULL DEFAULT 0.0,
                        status TEXT NOT NULL DEFAULT 'inProgress',
                        what_happened_note TEXT NOT NULL DEFAULT ''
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
