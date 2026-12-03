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
        OfferActionEntity::class,
        MonthlyTargetSnapshotEntity::class,
        StockItemEntity::class,
        CustomerProfileEntity::class,
        StaffMemberEntity::class,
        PolicyDocumentEntity::class,
        BankReconciliationEntity::class,
        ReminderItemEntity::class,
        AuditLogEntity::class,
        CashBookEntryEntity::class,
        SyncOutboxEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao
    abstract fun extendedDao(): ExtendedDao

    companion object {
        const val DB_FILE_NAME = "firoza_tracker.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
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

        val MIGRATION_3_4 = object : Migration(3, 4) {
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

        val MIGRATION_4_5 = object : Migration(4, 5) {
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

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_sales ADD COLUMN synced_to_target INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE installment_sales ADD COLUMN synced_to_target INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS monthly_target_snapshots (
                        id TEXT NOT NULL PRIMARY KEY,
                        month_label TEXT NOT NULL,
                        brand_id TEXT NOT NULL,
                        target_qty INTEGER NOT NULL DEFAULT 0,
                        achieved_qty INTEGER NOT NULL DEFAULT 0,
                        target_amount REAL NOT NULL DEFAULT 0.0,
                        achieved_amount REAL NOT NULL DEFAULT 0.0,
                        archived_at INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_target_snapshots_month_label ON monthly_target_snapshots(month_label)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_monthly_target_snapshots_brand_id ON monthly_target_snapshots(brand_id)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        brand_id TEXT NOT NULL,
                        model TEXT NOT NULL,
                        variant TEXT NOT NULL DEFAULT '',
                        imei TEXT NOT NULL DEFAULT '',
                        buy_price REAL NOT NULL DEFAULT 0.0,
                        lifting_id TEXT NOT NULL DEFAULT '',
                        status TEXT NOT NULL DEFAULT 'inStock',
                        sold_sale_id TEXT NOT NULL DEFAULT '',
                        note TEXT NOT NULL DEFAULT '',
                        added_at INTEGER NOT NULL DEFAULT 0,
                        sold_at INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_items_brand_id ON stock_items(brand_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_items_imei ON stock_items(imei)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS customer_profiles (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        address TEXT NOT NULL,
                        nid_or_id TEXT NOT NULL,
                        credit_note TEXT NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_customer_profiles_phone ON customer_profiles(phone)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS staff_members (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        role TEXT NOT NULL,
                        branch_or_shop TEXT NOT NULL,
                        assigned_brand_id TEXT NOT NULL,
                        active INTEGER NOT NULL,
                        note TEXT NOT NULL,
                        created_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS policy_documents (
                        id TEXT NOT NULL PRIMARY KEY,
                        brand_id TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        period TEXT NOT NULL,
                        content TEXT NOT NULL,
                        pinned INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_policy_documents_brand_id ON policy_documents(brand_id)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bank_reconciliations (
                        id TEXT NOT NULL PRIMARY KEY,
                        source_type TEXT NOT NULL,
                        source_id TEXT NOT NULL,
                        partner_or_bank TEXT NOT NULL,
                        bank_reference TEXT NOT NULL,
                        expected_amount REAL NOT NULL,
                        bank_amount REAL NOT NULL,
                        status TEXT NOT NULL,
                        entry_date INTEGER NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bank_reconciliations_source_id ON bank_reconciliations(source_id)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reminders (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        category TEXT NOT NULL,
                        due_at INTEGER NOT NULL,
                        brand_id TEXT NOT NULL,
                        completed INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminders_due_at ON reminders(due_at)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS audit_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        action_type TEXT NOT NULL,
                        entity_type TEXT NOT NULL,
                        entity_id TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        actor_name TEXT NOT NULL,
                        actor_role TEXT NOT NULL,
                        created_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_audit_logs_created_at ON audit_logs(created_at)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cash_book_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        type TEXT NOT NULL,
                        category TEXT NOT NULL,
                        amount REAL NOT NULL,
                        payment_method TEXT NOT NULL,
                        party_or_ref TEXT NOT NULL,
                        note TEXT NOT NULL,
                        entry_date INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cash_book_entries_entry_date ON cash_book_entries(entry_date)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE staff_members ADD COLUMN email TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE staff_members ADD COLUMN permissions_json TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE staff_members ADD COLUMN device_tag TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_outbox (
                        id TEXT NOT NULL PRIMARY KEY,
                        table_name TEXT NOT NULL,
                        record_id TEXT NOT NULL,
                        operation TEXT NOT NULL,
                        payload_json TEXT NOT NULL DEFAULT '',
                        created_at INTEGER NOT NULL DEFAULT 0,
                        retry_count INTEGER NOT NULL DEFAULT 0,
                        last_error TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_outbox_created_at ON sync_outbox(created_at)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_outbox_table_name_record_id ON sync_outbox(table_name, record_id)")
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun setInstanceForTesting(db: AppDatabase?) {
            synchronized(this) {
                INSTANCE = db
            }
        }
    }
}
