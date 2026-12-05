package com.example.data.model

enum class AppThemeMode(val labelBn: String, val labelEn: String) {
    SYSTEM("সিস্টেম", "System"),
    LIGHT("লাইট", "Light"),
    DARK("ডার্ক", "Dark")
}

enum class AppLanguage(val code: String, val labelBn: String, val labelEn: String) {
    BN("bn", "বাংলা", "Bengali"),
    EN("en", "English", "English")
}

enum class UserRole(val labelBn: String, val labelEn: String) {
    OWNER("মালিক (Owner)", "Owner"),
    MANAGER("ম্যানেজার (Manager)", "Manager"),
    STAFF("সেলস স্টাফ (Staff)", "Sales Staff"),
    RETAILER("রিটেইলার (Retailer)", "Retailer")
}

enum class DashboardMode(val labelBn: String, val labelEn: String) {
    AUTO("অটো (রোল অনুযায়ী)", "Auto (By Role)"),
    ADMIN("অ্যাডমিন ড্যাশবোর্ড", "Admin Dashboard"),
    USER("ইউজার ড্যাশবোর্ড", "User Dashboard")
}

enum class CloudSyncStatus(val labelBn: String, val labelEn: String) {
    NOT_CONFIGURED("ক্লাউড কনফিগার বাকি", "Cloud Not Configured"),
    SIGNED_OUT("সাইন-ইন করা নেই", "Signed Out"),
    IDLE("প্রস্তুত (অনলাইন)", "Online Ready"),
    SYNCING("সিংক হচ্ছে...", "Syncing..."),
    SYNCED("সব ডিভাইসে সিংকড", "Synced Across Devices"),
    OFFLINE_QUEUED("অফলাইন কিউতে অপেক্ষমাণ", "Queued Offline"),
    ERROR("সিংক ত্রুটি", "Sync Error")
}

data class CloudMemberProfile(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String = "",
    val shopId: String = "",
    val role: UserRole = UserRole.STAFF,
    val permissions: Map<String, Boolean> = emptyMap(),
    val assignedBrandId: String = "",
    val branchOrShop: String = "",
    val deviceTag: String = "",
    val isActive: Boolean = true,
    val updatedAtIso: String = ""
)

data class CloudSessionState(
    val isConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val shopJoinCode: String = "",
    val role: UserRole = UserRole.OWNER,
    val permissions: Map<String, Boolean> = emptyMap(),
    val assignedBrandId: String = "",
    val branchOrShop: String = "",
    val isActive: Boolean = true,
    val deviceTag: String = "",
    val lastCloudSyncMillis: Long? = null,
    val syncStatus: CloudSyncStatus = CloudSyncStatus.NOT_CONFIGURED,
    val realtimeConnected: Boolean = false,
    val lastSyncError: String? = null
) {
    val hasWorkspace: Boolean
        get() = isSignedIn && shopId.isNotBlank()
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.BN,
    val autoLockOnBackground: Boolean = true,
    val activeStaffName: String = "মালিক",
    val activeRole: UserRole = UserRole.OWNER,
    val lastSyncTransferAtMillis: Long? = null,
    val preferredDashboardMode: DashboardMode = DashboardMode.AUTO,
    val activeStaffPermissionsJson: String = "",
    val activeUserIsActive: Boolean = true,
    val activeAssignedBrandId: String = "",
    val widgetMaskSensitive: Boolean = false
)

data class CustomerProfile(
    val id: String,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val nidOrId: String = "",
    val creditNote: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class StaffMember(
    val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val role: UserRole = UserRole.STAFF,
    val branchOrShop: String = "",
    val assignedBrandId: String = "",
    val active: Boolean = true,
    val note: String = "",
    val permissionsOverride: Map<String, Boolean> = emptyMap(),
    val deviceTag: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class PolicyCategory(val labelBn: String, val labelEn: String) {
    TARGET_SLAB("টার্গেট স্ল্যাব", "Target Slab"),
    INCENTIVE("ইনসেনটিভ", "Incentive"),
    PRICE_PROTECTION("প্রাইস প্রোটেকশন", "Price Protection"),
    DEMO("ডেমো ও ডিসপ্লে", "Demo & Display"),
    EMI("কিস্তি / EMI", "Installment / EMI"),
    GENERAL("সাধারণ পলিসি", "General Policy")
}

data class PolicyDocument(
    val id: String,
    val brandId: String = "",
    val title: String,
    val category: PolicyCategory = PolicyCategory.GENERAL,
    val period: String = "",
    val content: String = "",
    val pinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class ReconciliationStatus(val labelBn: String, val labelEn: String) {
    PENDING("অপেক্ষমাণ", "Pending"),
    MATCHED("ব্যাংক মিলেছে", "Matched"),
    DISCREPANCY("টাকার গড়মিল", "Discrepancy")
}

data class BankReconciliationEntry(
    val id: String,
    val sourceType: String = "EMI_RECEIPT",
    val sourceId: String = "",
    val partnerOrBank: String = "",
    val bankReference: String = "",
    val expectedAmount: Double = 0.0,
    val bankAmount: Double = 0.0,
    val status: ReconciliationStatus = ReconciliationStatus.PENDING,
    val entryDateMillis: Long = System.currentTimeMillis(),
    val note: String = ""
) {
    val differenceAmount: Double
        get() = bankAmount - expectedAmount
}

enum class ReminderCategory(val labelBn: String, val labelEn: String) {
    EMI_SETTLEMENT("কিস্তি সেটেলমেন্ট", "EMI Settlement"),
    CLAIM("ক্লেইম ফলোআপ", "Claim Follow-up"),
    LIFTING("লিফটিং ও অ্যাকশন", "Lifting & Action"),
    GENERAL("সাধারণ রিমাইন্ডার", "General Reminder")
}

data class ReminderItem(
    val id: String,
    val title: String,
    val description: String = "",
    val category: ReminderCategory = ReminderCategory.GENERAL,
    val dueAtMillis: Long = System.currentTimeMillis(),
    val brandId: String = "",
    val completed: Boolean = false
)

enum class AuditActionType(val labelBn: String, val labelEn: String) {
    CREATE("যোগ", "Create"),
    UPDATE("আপডেট", "Update"),
    DELETE("মুছে ফেলা", "Delete"),
    STATUS("স্ট্যাটাস", "Status"),
    ARCHIVE("আর্কাইভ", "Archive"),
    RESTORE("রিস্টোর", "Restore"),
    SECURITY("নিরাপত্তা", "Security"),
    SYNC("সিংক", "Sync")
}

data class AuditLogEntry(
    val id: String,
    val actionType: AuditActionType,
    val entityType: String,
    val entityId: String = "",
    val summary: String,
    val actorName: String = "",
    val actorRole: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class CashEntryType(val labelBn: String, val labelEn: String) {
    CASH_IN("নগদ জমা (In)", "Cash In"),
    CASH_OUT("নগদ খরচ (Out)", "Cash Out")
}

data class CashBookEntry(
    val id: String,
    val type: CashEntryType,
    val category: String,
    val amount: Double,
    val paymentMethod: String = "নগদ",
    val partyOrRef: String = "",
    val note: String = "",
    val entryDateMillis: Long = System.currentTimeMillis()
)

data class LocalBackupFileInfo(
    val fileName: String,
    val path: String,
    val sizeBytes: Long,
    val modifiedAtMillis: Long,
    val kind: BackupFileKind
)

enum class BackupFileKind(val labelBn: String) {
    JSON_BACKUP("JSON ব্যাকআপ"),
    ENCRYPTED_BACKUP("এনক্রিপ্টেড ব্যাকআপ"),
    SYNC_PACKAGE("ডিভাইস সিংক প্যাকেজ"),
    DATABASE_COPY("ডাটাবেজ (.db)"),
    CSV_EXPORT("CSV এক্সপোর্ট"),
    SAFETY_SNAPSHOT("অটো সেফটি স্ন্যাপশট")
}
