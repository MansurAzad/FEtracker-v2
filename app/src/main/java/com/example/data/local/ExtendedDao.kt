package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtendedDao {
    // ---- Customers ----
    @Query("SELECT * FROM customer_profiles ORDER BY updated_at DESC")
    fun observeCustomers(): Flow<List<CustomerProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomers(customers: List<CustomerProfileEntity>)

    @Query("DELETE FROM customer_profiles WHERE id = :id")
    suspend fun deleteCustomer(id: String)

    @Query("DELETE FROM customer_profiles")
    suspend fun clearAllCustomers()

    // ---- Staff & Retailers ----
    @Query("SELECT * FROM staff_members ORDER BY active DESC, created_at DESC")
    fun observeStaffMembers(): Flow<List<StaffMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffMember(member: StaffMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaffMembers(members: List<StaffMemberEntity>)

    @Query("DELETE FROM staff_members WHERE id = :id")
    suspend fun deleteStaffMember(id: String)

    @Query("DELETE FROM staff_members")
    suspend fun clearAllStaffMembers()

    // ---- Policy Store ----
    @Query("SELECT * FROM policy_documents ORDER BY pinned DESC, updated_at DESC")
    fun observePolicyDocuments(): Flow<List<PolicyDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicyDocument(doc: PolicyDocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPolicyDocuments(docs: List<PolicyDocumentEntity>)

    @Query("DELETE FROM policy_documents WHERE id = :id")
    suspend fun deletePolicyDocument(id: String)

    @Query("DELETE FROM policy_documents")
    suspend fun clearAllPolicyDocuments()

    // ---- Bank Reconciliation ----
    @Query("SELECT * FROM bank_reconciliations ORDER BY entry_date DESC")
    fun observeBankReconciliations(): Flow<List<BankReconciliationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBankReconciliation(entry: BankReconciliationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBankReconciliations(entries: List<BankReconciliationEntity>)

    @Query("DELETE FROM bank_reconciliations WHERE id = :id")
    suspend fun deleteBankReconciliation(id: String)

    @Query("DELETE FROM bank_reconciliations")
    suspend fun clearAllBankReconciliations()

    // ---- Reminders ----
    @Query("SELECT * FROM reminders ORDER BY completed ASC, due_at ASC")
    fun observeReminders(): Flow<List<ReminderItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(item: ReminderItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminders(items: List<ReminderItemEntity>)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    @Query("DELETE FROM reminders")
    suspend fun clearAllReminders()

    // ---- Audit Logs ----
    @Query("SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 500")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entry: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(entries: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAllAuditLogs()

    // ---- Cash Book ----
    @Query("SELECT * FROM cash_book_entries ORDER BY entry_date DESC")
    fun observeCashBookEntries(): Flow<List<CashBookEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashBookEntry(entry: CashBookEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashBookEntries(entries: List<CashBookEntryEntity>)

    @Query("DELETE FROM cash_book_entries WHERE id = :id")
    suspend fun deleteCashBookEntry(id: String)

    @Query("DELETE FROM cash_book_entries")
    suspend fun clearAllCashBookEntries()

    @Transaction
    suspend fun replaceExtendedAll(
        customers: List<CustomerProfileEntity>,
        staff: List<StaffMemberEntity>,
        policyDocs: List<PolicyDocumentEntity>,
        reconciliations: List<BankReconciliationEntity>,
        reminders: List<ReminderItemEntity>,
        auditLogs: List<AuditLogEntity>,
        cashBook: List<CashBookEntryEntity>
    ) {
        clearAllCustomers()
        clearAllStaffMembers()
        clearAllPolicyDocuments()
        clearAllBankReconciliations()
        clearAllReminders()
        clearAllAuditLogs()
        clearAllCashBookEntries()

        if (customers.isNotEmpty()) upsertCustomers(customers)
        if (staff.isNotEmpty()) upsertStaffMembers(staff)
        if (policyDocs.isNotEmpty()) upsertPolicyDocuments(policyDocs)
        if (reconciliations.isNotEmpty()) upsertBankReconciliations(reconciliations)
        if (reminders.isNotEmpty()) upsertReminders(reminders)
        if (auditLogs.isNotEmpty()) insertAuditLogs(auditLogs)
        if (cashBook.isNotEmpty()) upsertCashBookEntries(cashBook)
    }

    @Transaction
    suspend fun mergeExtendedAll(
        customers: List<CustomerProfileEntity>,
        staff: List<StaffMemberEntity>,
        policyDocs: List<PolicyDocumentEntity>,
        reconciliations: List<BankReconciliationEntity>,
        reminders: List<ReminderItemEntity>,
        auditLogs: List<AuditLogEntity>,
        cashBook: List<CashBookEntryEntity>
    ) {
        if (customers.isNotEmpty()) upsertCustomers(customers)
        if (staff.isNotEmpty()) upsertStaffMembers(staff)
        if (policyDocs.isNotEmpty()) upsertPolicyDocuments(policyDocs)
        if (reconciliations.isNotEmpty()) upsertBankReconciliations(reconciliations)
        if (reminders.isNotEmpty()) upsertReminders(reminders)
        if (auditLogs.isNotEmpty()) insertAuditLogs(auditLogs)
        if (cashBook.isNotEmpty()) upsertCashBookEntries(cashBook)
    }

    // ---- Sync Outbox Queue ----
    @Query("SELECT COUNT(*) FROM sync_outbox")
    fun observeOutboxCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox ORDER BY created_at ASC")
    suspend fun getPendingOutbox(): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutboxItem(item: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE id = :id")
    suspend fun deleteOutboxById(id: String)

    @Query("DELETE FROM sync_outbox WHERE table_name = :tableName AND record_id = :recordId")
    suspend fun deleteOutboxForRecord(tableName: String, recordId: String)

    @Query("UPDATE sync_outbox SET retry_count = retry_count + 1, last_error = :error WHERE id = :id")
    suspend fun markOutboxRetryError(id: String, error: String)

    @Query("DELETE FROM audit_logs WHERE id = :id")
    suspend fun deleteAuditLogById(id: String)

    @Query("SELECT id FROM audit_logs")
    suspend fun getAllAuditLogIdsOnce(): List<String>

    @Query("DELETE FROM sync_outbox")
    suspend fun clearSyncOutbox()
}
