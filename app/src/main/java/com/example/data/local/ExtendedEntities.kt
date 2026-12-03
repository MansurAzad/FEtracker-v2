package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.security.RoleAccessControl
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLogEntry
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.data.model.CustomerProfile
import com.example.data.model.PolicyCategory
import com.example.data.model.PolicyDocument
import com.example.data.model.ReconciliationStatus
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderItem
import com.example.data.model.StaffMember
import com.example.data.model.UserRole

@Entity(
    tableName = "customer_profiles",
    indices = [Index(value = ["phone"])]
)
data class CustomerProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String = "",
    val address: String = "",
    @ColumnInfo(name = "nid_or_id") val nidOrId: String = "",
    @ColumnInfo(name = "credit_note") val creditNote: String = "",
    @ColumnInfo(name = "updated_at") val updatedAtMillis: Long = 0L
)

@Entity(tableName = "staff_members")
data class StaffMemberEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val role: String = UserRole.STAFF.name,
    @ColumnInfo(name = "branch_or_shop") val branchOrShop: String = "",
    @ColumnInfo(name = "assigned_brand_id") val assignedBrandId: String = "",
    val active: Boolean = true,
    val note: String = "",
    @ColumnInfo(name = "permissions_json") val permissionsJson: String = "",
    @ColumnInfo(name = "device_tag") val deviceTag: String = "",
    @ColumnInfo(name = "created_at") val createdAtMillis: Long = 0L
)

@Entity(
    tableName = "policy_documents",
    indices = [Index(value = ["brand_id"])]
)
data class PolicyDocumentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "brand_id") val brandId: String = "",
    val title: String,
    val category: String = PolicyCategory.GENERAL.name,
    val period: String = "",
    val content: String = "",
    val pinned: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAtMillis: Long = 0L
)

@Entity(
    tableName = "bank_reconciliations",
    indices = [Index(value = ["source_id"])]
)
data class BankReconciliationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "source_type") val sourceType: String = "EMI_RECEIPT",
    @ColumnInfo(name = "source_id") val sourceId: String = "",
    @ColumnInfo(name = "partner_or_bank") val partnerOrBank: String = "",
    @ColumnInfo(name = "bank_reference") val bankReference: String = "",
    @ColumnInfo(name = "expected_amount") val expectedAmount: Double = 0.0,
    @ColumnInfo(name = "bank_amount") val bankAmount: Double = 0.0,
    val status: String = ReconciliationStatus.PENDING.name,
    @ColumnInfo(name = "entry_date") val entryDateMillis: Long = 0L,
    val note: String = ""
)

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["due_at"])]
)
data class ReminderItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val category: String = ReminderCategory.GENERAL.name,
    @ColumnInfo(name = "due_at") val dueAtMillis: Long = 0L,
    @ColumnInfo(name = "brand_id") val brandId: String = "",
    val completed: Boolean = false
)

@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["created_at"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "action_type") val actionType: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_id") val entityId: String = "",
    val summary: String,
    @ColumnInfo(name = "actor_name") val actorName: String = "",
    @ColumnInfo(name = "actor_role") val actorRole: String = "",
    @ColumnInfo(name = "created_at") val createdAtMillis: Long = 0L
)

@Entity(
    tableName = "cash_book_entries",
    indices = [Index(value = ["entry_date"])]
)
data class CashBookEntryEntity(
    @PrimaryKey val id: String,
    val type: String = CashEntryType.CASH_IN.name,
    val category: String = "",
    val amount: Double = 0.0,
    @ColumnInfo(name = "payment_method") val paymentMethod: String = "নগদ",
    @ColumnInfo(name = "party_or_ref") val partyOrRef: String = "",
    val note: String = "",
    @ColumnInfo(name = "entry_date") val entryDateMillis: Long = 0L
)

fun CustomerProfileEntity.toDomain() = CustomerProfile(
    id = id,
    name = name,
    phone = phone,
    address = address,
    nidOrId = nidOrId,
    creditNote = creditNote,
    updatedAtMillis = updatedAtMillis
)

fun CustomerProfile.toEntity() = CustomerProfileEntity(
    id = id,
    name = name,
    phone = phone,
    address = address,
    nidOrId = nidOrId,
    creditNote = creditNote,
    updatedAtMillis = updatedAtMillis
)

@Entity(
    tableName = "sync_outbox",
    indices = [
        Index(value = ["created_at"]),
        Index(value = ["table_name", "record_id"])
    ]
)
data class SyncOutboxEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "table_name") val tableName: String,
    @ColumnInfo(name = "record_id") val recordId: String,
    val operation: String,
    @ColumnInfo(name = "payload_json") val payloadJson: String = "",
    @ColumnInfo(name = "created_at") val createdAtMillis: Long = 0L,
    @ColumnInfo(name = "retry_count") val retryCount: Int = 0,
    @ColumnInfo(name = "last_error") val lastError: String = ""
)

fun StaffMemberEntity.toDomain() = StaffMember(
    id = id,
    name = name,
    phone = phone,
    email = email,
    role = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.STAFF,
    branchOrShop = branchOrShop,
    assignedBrandId = assignedBrandId,
    active = active,
    note = note,
    permissionsOverride = RoleAccessControl.decodeOverridesJson(permissionsJson),
    deviceTag = deviceTag,
    createdAtMillis = createdAtMillis
)

fun StaffMember.toEntity() = StaffMemberEntity(
    id = id,
    name = name,
    phone = phone,
    email = email,
    role = role.name,
    branchOrShop = branchOrShop,
    assignedBrandId = assignedBrandId,
    active = active,
    note = note,
    permissionsJson = RoleAccessControl.encodeOverridesJson(permissionsOverride),
    deviceTag = deviceTag,
    createdAtMillis = createdAtMillis
)

fun PolicyDocumentEntity.toDomain() = PolicyDocument(
    id = id,
    brandId = brandId,
    title = title,
    category = PolicyCategory.entries.firstOrNull { it.name == category } ?: PolicyCategory.GENERAL,
    period = period,
    content = content,
    pinned = pinned,
    updatedAtMillis = updatedAtMillis
)

fun PolicyDocument.toEntity() = PolicyDocumentEntity(
    id = id,
    brandId = brandId,
    title = title,
    category = category.name,
    period = period,
    content = content,
    pinned = pinned,
    updatedAtMillis = updatedAtMillis
)

fun BankReconciliationEntity.toDomain() = BankReconciliationEntry(
    id = id,
    sourceType = sourceType,
    sourceId = sourceId,
    partnerOrBank = partnerOrBank,
    bankReference = bankReference,
    expectedAmount = expectedAmount,
    bankAmount = bankAmount,
    status = ReconciliationStatus.entries.firstOrNull { it.name == status } ?: ReconciliationStatus.PENDING,
    entryDateMillis = entryDateMillis,
    note = note
)

fun BankReconciliationEntry.toEntity() = BankReconciliationEntity(
    id = id,
    sourceType = sourceType,
    sourceId = sourceId,
    partnerOrBank = partnerOrBank,
    bankReference = bankReference,
    expectedAmount = expectedAmount,
    bankAmount = bankAmount,
    status = status.name,
    entryDateMillis = entryDateMillis,
    note = note
)

fun ReminderItemEntity.toDomain() = ReminderItem(
    id = id,
    title = title,
    description = description,
    category = ReminderCategory.entries.firstOrNull { it.name == category } ?: ReminderCategory.GENERAL,
    dueAtMillis = dueAtMillis,
    brandId = brandId,
    completed = completed
)

fun ReminderItem.toEntity() = ReminderItemEntity(
    id = id,
    title = title,
    description = description,
    category = category.name,
    dueAtMillis = dueAtMillis,
    brandId = brandId,
    completed = completed
)

fun AuditLogEntity.toDomain() = AuditLogEntry(
    id = id,
    actionType = AuditActionType.entries.firstOrNull { it.name == actionType } ?: AuditActionType.UPDATE,
    entityType = entityType,
    entityId = entityId,
    summary = summary,
    actorName = actorName,
    actorRole = actorRole,
    createdAtMillis = createdAtMillis
)

fun AuditLogEntry.toEntity() = AuditLogEntity(
    id = id,
    actionType = actionType.name,
    entityType = entityType,
    entityId = entityId,
    summary = summary,
    actorName = actorName,
    actorRole = actorRole,
    createdAtMillis = createdAtMillis
)

fun CashBookEntryEntity.toDomain() = CashBookEntry(
    id = id,
    type = CashEntryType.entries.firstOrNull { it.name == type } ?: CashEntryType.CASH_IN,
    category = category,
    amount = amount,
    paymentMethod = paymentMethod,
    partyOrRef = partyOrRef,
    note = note,
    entryDateMillis = entryDateMillis
)

fun CashBookEntry.toEntity() = CashBookEntryEntity(
    id = id,
    type = type.name,
    category = category,
    amount = amount,
    paymentMethod = paymentMethod,
    partyOrRef = partyOrRef,
    note = note,
    entryDateMillis = entryDateMillis
)
