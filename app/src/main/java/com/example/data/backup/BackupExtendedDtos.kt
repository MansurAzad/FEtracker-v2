package com.example.data.backup

import com.example.core.security.RoleAccessControl
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLogEntry
import com.example.data.model.BankReconciliationEntry
import com.example.data.model.CashBookEntry
import com.example.data.model.CashEntryType
import com.example.data.model.CustomerProfile
import com.example.data.model.DashboardMode
import com.example.data.model.PolicyCategory
import com.example.data.model.PolicyDocument
import com.example.data.model.ReconciliationStatus
import com.example.data.model.ReminderCategory
import com.example.data.model.ReminderItem
import com.example.data.model.StaffMember
import com.example.data.model.UserRole
import kotlinx.serialization.Serializable

@Serializable
data class CustomerProfileDto(
    val id: String,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val nidOrId: String = "",
    val creditNote: String = "",
    val updatedAtMillis: Long = 0L
)

@Serializable
data class StaffMemberDto(
    val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val role: String = UserRole.STAFF.name,
    val branchOrShop: String = "",
    val assignedBrandId: String = "",
    val active: Boolean = true,
    val note: String = "",
    val permissionsJson: String = "",
    val deviceTag: String = "",
    val createdAtMillis: Long = 0L
)

@Serializable
data class PolicyDocumentDto(
    val id: String,
    val brandId: String = "",
    val title: String,
    val category: String = PolicyCategory.GENERAL.name,
    val period: String = "",
    val content: String = "",
    val pinned: Boolean = false,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class BankReconciliationDto(
    val id: String,
    val sourceType: String = "EMI_RECEIPT",
    val sourceId: String = "",
    val partnerOrBank: String = "",
    val bankReference: String = "",
    val expectedAmount: Double = 0.0,
    val bankAmount: Double = 0.0,
    val status: String = ReconciliationStatus.PENDING.name,
    val entryDateMillis: Long = 0L,
    val note: String = ""
)

@Serializable
data class ReminderItemDto(
    val id: String,
    val title: String,
    val description: String = "",
    val category: String = ReminderCategory.GENERAL.name,
    val dueAtMillis: Long = 0L,
    val brandId: String = "",
    val completed: Boolean = false
)

@Serializable
data class AuditLogDto(
    val id: String,
    val actionType: String,
    val entityType: String,
    val entityId: String = "",
    val summary: String,
    val actorName: String = "",
    val actorRole: String = "",
    val createdAtMillis: Long = 0L
)

@Serializable
data class CashBookEntryDto(
    val id: String,
    val type: String = CashEntryType.CASH_IN.name,
    val category: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = "নগদ",
    val partyOrRef: String = "",
    val note: String = "",
    val entryDateMillis: Long = 0L
)

@Serializable
data class AppPreferencesDto(
    val themeMode: String = AppThemeMode.SYSTEM.name,
    val language: String = AppLanguage.BN.name,
    val autoLockOnBackground: Boolean = true,
    val activeStaffName: String = "মালিক",
    val activeRole: String = UserRole.OWNER.name,
    val preferredDashboardMode: String = DashboardMode.AUTO.name,
    val activeStaffPermissionsJson: String = "",
    val activeUserIsActive: Boolean = true,
    val activeAssignedBrandId: String = "",
    val widgetMaskSensitive: Boolean = false
)

fun CustomerProfile.toDto() = CustomerProfileDto(id, name, phone, address, nidOrId, creditNote, updatedAtMillis)
fun CustomerProfileDto.toDomain() = CustomerProfile(id, name, phone, address, nidOrId, creditNote, updatedAtMillis)

fun StaffMember.toDto() = StaffMemberDto(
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

fun StaffMemberDto.toDomain() = StaffMember(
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

fun PolicyDocument.toDto() = PolicyDocumentDto(id, brandId, title, category.name, period, content, pinned, updatedAtMillis)
fun PolicyDocumentDto.toDomain() = PolicyDocument(
    id, brandId, title,
    PolicyCategory.entries.firstOrNull { it.name == category } ?: PolicyCategory.GENERAL,
    period, content, pinned, updatedAtMillis
)

fun BankReconciliationEntry.toDto() = BankReconciliationDto(
    id, sourceType, sourceId, partnerOrBank, bankReference, expectedAmount, bankAmount, status.name, entryDateMillis, note
)
fun BankReconciliationDto.toDomain() = BankReconciliationEntry(
    id, sourceType, sourceId, partnerOrBank, bankReference, expectedAmount, bankAmount,
    ReconciliationStatus.entries.firstOrNull { it.name == status } ?: ReconciliationStatus.PENDING,
    entryDateMillis, note
)

fun ReminderItem.toDto() = ReminderItemDto(id, title, description, category.name, dueAtMillis, brandId, completed)
fun ReminderItemDto.toDomain() = ReminderItem(
    id, title, description,
    ReminderCategory.entries.firstOrNull { it.name == category } ?: ReminderCategory.GENERAL,
    dueAtMillis, brandId, completed
)

fun AuditLogEntry.toDto() = AuditLogDto(id, actionType.name, entityType, entityId, summary, actorName, actorRole, createdAtMillis)
fun AuditLogDto.toDomain() = AuditLogEntry(
    id,
    AuditActionType.entries.firstOrNull { it.name == actionType } ?: AuditActionType.UPDATE,
    entityType, entityId, summary, actorName, actorRole, createdAtMillis
)

fun CashBookEntry.toDto() = CashBookEntryDto(id, type.name, category, amount, paymentMethod, partyOrRef, note, entryDateMillis)
fun CashBookEntryDto.toDomain() = CashBookEntry(
    id,
    CashEntryType.entries.firstOrNull { it.name == type } ?: CashEntryType.CASH_IN,
    category, amount, paymentMethod, partyOrRef, note, entryDateMillis
)

fun AppPreferences.toDto() = AppPreferencesDto(
    themeMode = themeMode.name,
    language = language.name,
    autoLockOnBackground = autoLockOnBackground,
    activeStaffName = activeStaffName,
    activeRole = activeRole.name,
    preferredDashboardMode = preferredDashboardMode.name,
    activeStaffPermissionsJson = activeStaffPermissionsJson,
    activeUserIsActive = activeUserIsActive,
    activeAssignedBrandId = activeAssignedBrandId,
    widgetMaskSensitive = widgetMaskSensitive
)

fun AppPreferencesDto.toDomain() = AppPreferences(
    themeMode = AppThemeMode.entries.firstOrNull { it.name == themeMode } ?: AppThemeMode.SYSTEM,
    language = AppLanguage.entries.firstOrNull { it.name == language } ?: AppLanguage.BN,
    autoLockOnBackground = autoLockOnBackground,
    activeStaffName = activeStaffName.ifBlank { "মালিক" },
    activeRole = UserRole.entries.firstOrNull { it.name == activeRole } ?: UserRole.OWNER,
    preferredDashboardMode = DashboardMode.entries.firstOrNull { it.name == preferredDashboardMode } ?: DashboardMode.AUTO,
    activeStaffPermissionsJson = activeStaffPermissionsJson,
    activeUserIsActive = activeUserIsActive,
    activeAssignedBrandId = activeAssignedBrandId,
    widgetMaskSensitive = widgetMaskSensitive
)
