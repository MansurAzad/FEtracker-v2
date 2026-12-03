package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AppLanguage

data class AppStrings(
    val navDashboard: String,
    val navBrands: String,
    val navTargets: String,
    val navInstallments: String,
    val navMore: String,
    val moreTitle: String,
    val settingsTitle: String,
    val appearanceLanguageSection: String,
    val themeModeLabel: String,
    val languageLabel: String,
    val autoLockLabel: String,
    val autoLockSubtitle: String,
    val backupSectionTitle: String,
    val restoreSectionTitle: String,
    val customersTitle: String,
    val staffShopTitle: String,
    val policyStoreTitle: String,
    val bankReconciliationTitle: String,
    val remindersTitle: String,
    val auditLogTitle: String,
    val backupManagerTitle: String,
    val cashBookTitle: String,
    val analyticsTitle: String,
    val cloudSyncRolesTitle: String,
    val adminDashboardTitle: String,
    val userDashboardTitle: String,
    val saveLabel: String,
    val cancelLabel: String,
    val deleteLabel: String,
    val exportCsvLabel: String
)

val BnStrings = AppStrings(
    navDashboard = "ড্যাশবোর্ড",
    navBrands = "ব্র্যান্ড",
    navTargets = "টার্গেট",
    navInstallments = "কিস্তি",
    navMore = "আরও",
    moreTitle = "আরও",
    settingsTitle = "ডেটা, থিম ও নিরাপত্তা",
    appearanceLanguageSection = "থিম, ভাষা ও নিরাপত্তা",
    themeModeLabel = "থিম মোড",
    languageLabel = "অ্যাপের ভাষা",
    autoLockLabel = "ব্যাকগ্রাউন্ডে গেলে অটো লক",
    autoLockSubtitle = "অ্যাপ মিনিমাইজ করলে পিন লক চালু হবে",
    backupSectionTitle = "ব্যাকআপ ও এক্সপোর্ট",
    restoreSectionTitle = "রিস্টোর ও রিসেট",
    customersTitle = "গ্রাহক তালিকা ও লেজার",
    staffShopTitle = "দোকান, স্টাফ ও রিটেইলার",
    policyStoreTitle = "পলিসি স্টোর",
    bankReconciliationTitle = "ব্যাংক ও MFS মিলান",
    remindersTitle = "রিমাইন্ডার ও অ্যালার্ট",
    auditLogTitle = "অডিট লগ",
    backupManagerTitle = "লোকাল ব্যাকআপ ম্যানেজার",
    cashBookTitle = "ক্যাশ বুক (জমা-খরচ)",
    analyticsTitle = "অ্যানালিটিক্স ও চার্ট",
    cloudSyncRolesTitle = "ক্লাউড সিংক ও ইউজার রোল",
    adminDashboardTitle = "অ্যাডমিন কন্ট্রোল ড্যাশবোর্ড",
    userDashboardTitle = "ইউজার ও স্টাফ ড্যাশবোর্ড",
    saveLabel = "সেভ করুন",
    cancelLabel = "বাতিল",
    deleteLabel = "মুছে ফেলুন",
    exportCsvLabel = "CSV ডাউনলোড"
)

val EnStrings = AppStrings(
    navDashboard = "Dashboard",
    navBrands = "Brands",
    navTargets = "Targets",
    navInstallments = "Installments",
    navMore = "More",
    moreTitle = "More Tools",
    settingsTitle = "Data, Theme & Security",
    appearanceLanguageSection = "Appearance, Language & Security",
    themeModeLabel = "Theme Mode",
    languageLabel = "App Language",
    autoLockLabel = "Auto-lock in Background",
    autoLockSubtitle = "Require PIN when returning from background",
    backupSectionTitle = "Backup & Export",
    restoreSectionTitle = "Restore & Reset",
    customersTitle = "Customers & Ledger",
    staffShopTitle = "Shop, Staff & Retailers",
    policyStoreTitle = "Policy Store",
    bankReconciliationTitle = "Bank Reconciliation",
    remindersTitle = "Reminders & Alerts",
    auditLogTitle = "Audit Log",
    backupManagerTitle = "Local Backup Manager",
    cashBookTitle = "Cash Book",
    analyticsTitle = "Analytics & Charts",
    cloudSyncRolesTitle = "Cloud Sync & User Roles",
    adminDashboardTitle = "Admin Control Dashboard",
    userDashboardTitle = "User & Staff Dashboard",
    saveLabel = "Save",
    cancelLabel = "Cancel",
    deleteLabel = "Delete",
    exportCsvLabel = "Export CSV"
)

val LocalAppStrings = staticCompositionLocalOf { BnStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.BN -> BnStrings
    AppLanguage.EN -> EnStrings
}
