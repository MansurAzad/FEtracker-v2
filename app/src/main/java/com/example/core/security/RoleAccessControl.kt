package com.example.core.security

import com.example.data.model.UserRole
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive

enum class AppPermission(
    val key: String,
    val labelBn: String,
    val labelEn: String,
    val descriptionBn: String
) {
    ADMIN_DASHBOARD(
        key = "ADMIN_DASHBOARD",
        labelBn = "অ্যাডমিন কন্ট্রোল ড্যাশবোর্ড",
        labelEn = "Admin Dashboard",
        descriptionBn = "মালিকের সম্পূর্ণ কমান্ড সেন্টার, টিম অ্যাক্সেস ও ক্লাউড সিংক নিয়ন্ত্রণ"
    ),
    VIEW_PROFIT_LOSS(
        key = "VIEW_PROFIT_LOSS",
        labelBn = "লাভ-ক্ষতি (P&L) দেখা",
        labelEn = "View Profit & Loss",
        descriptionBn = "প্রোডাক্টের কেনা দাম, মার্জিন, লিফটিং ও নিট মুনাফা দেখা"
    ),
    MANAGE_SALES(
        key = "MANAGE_SALES",
        labelBn = "বিক্রি ও রিসিট এন্ট্রি",
        labelEn = "Record Sales",
        descriptionBn = "নগদ, মাল্টি-প্রোডাক্ট ও কিস্তি বিক্রি এবং রিসিট যোগ করা"
    ),
    EDIT_DELETE_SALES(
        key = "EDIT_DELETE_SALES",
        labelBn = "বিক্রি এডিট ও ডিলিট",
        labelEn = "Edit & Delete Sales",
        descriptionBn = "আগের বিক্রি বা রিসিট পরিবর্তন কিংবা মুছে ফেলা"
    ),
    MANAGE_STOCK(
        key = "MANAGE_STOCK",
        labelBn = "স্টক ও ব্যাচ যোগ/আপডেট",
        labelEn = "Manage Stock",
        descriptionBn = "দোকানের স্টক ও IMEI ইনভেন্টরি যোগ এবং এডিট করা"
    ),
    DELETE_STOCK(
        key = "DELETE_STOCK",
        labelBn = "স্টক মুছে ফেলা",
        labelEn = "Delete Stock",
        descriptionBn = "স্টক তালিকা থেকে হ্যান্ডসেট বা IMEI মুছে ফেলা"
    ),
    MANAGE_TARGETS(
        key = "MANAGE_TARGETS",
        labelBn = "টার্গেট সেট ও মাস আর্কাইভ",
        labelEn = "Manage Targets",
        descriptionBn = "ব্র্যান্ডের মাসিক টার্গেট এডিট এবং মাস সংরক্ষণ/রিসেট"
    ),
    MANAGE_CLAIMS_INCENTIVES(
        key = "MANAGE_CLAIMS_INCENTIVES",
        labelBn = "ইনসেনটিভ ও ক্লেইম পরিচালনা",
        labelEn = "Manage Incentives & Claims",
        descriptionBn = "ইনসেনটিভ নিয়ম এবং ক্লেইম তৈরি, অনুমোদন বা পরিশোধ"
    ),
    MANAGE_LIFTINGS_ACTIONS(
        key = "MANAGE_LIFTINGS_ACTIONS",
        labelBn = "লিফটিং ও অফার অ্যাকশন",
        labelEn = "Manage Liftings & Actions",
        descriptionBn = "স্টক লিফটিং ব্যাচ ও অফার অ্যাকশন যোগ/সম্পাদনা"
    ),
    VIEW_CASH_BOOK(
        key = "VIEW_CASH_BOOK",
        labelBn = "ক্যাশ বুক দেখা",
        labelEn = "View Cash Book",
        descriptionBn = "দোকানের নগদ জমা-খরচ ও ক্যাশ ব্যালেন্স দেখা"
    ),
    MANAGE_CASH_BOOK(
        key = "MANAGE_CASH_BOOK",
        labelBn = "ক্যাশ বুক জমা-খরচ",
        labelEn = "Manage Cash Book",
        descriptionBn = "ক্যাশ বুকে নতুন জমা বা খরচ যোগ এবং মুছে ফেলা"
    ),
    MANAGE_CUSTOMERS(
        key = "MANAGE_CUSTOMERS",
        labelBn = "গ্রাহক প্রোফাইল পরিচালনা",
        labelEn = "Manage Customers",
        descriptionBn = "গ্রাহক তালিকা ও লেজার তথ্য যোগ, এডিট ও ডিলিট"
    ),
    MANAGE_BANK_RECONCILIATION(
        key = "MANAGE_BANK_RECONCILIATION",
        labelBn = "ব্যাংক ও MFS মিলান",
        labelEn = "Bank Reconciliation",
        descriptionBn = "ব্যাংক/MFS স্টেটমেন্ট ও EMI সেটেলমেন্ট মিলানো"
    ),
    MANAGE_POLICIES(
        key = "MANAGE_POLICIES",
        labelBn = "পলিসি স্টোর সম্পাদনা",
        labelEn = "Manage Policies",
        descriptionBn = "ব্র্যান্ড সার্কুলার, স্ল্যাব ও প্রাইস প্রোটেকশন পলিসি লেখা"
    ),
    MANAGE_STAFF_ROLES(
        key = "MANAGE_STAFF_ROLES",
        labelBn = "স্টাফ, রোল ও অ্যাক্সেস রুল",
        labelEn = "Manage Staff & Roles",
        descriptionBn = "মাল্টি-ডিভাইস স্টাফ, রোল ও পারমিশন রুল পরিবর্তন করা"
    ),
    VIEW_AUDIT_LOG(
        key = "VIEW_AUDIT_LOG",
        labelBn = "অডিট লগ দেখা",
        labelEn = "View Audit Log",
        descriptionBn = "সব ডিভাইসের কাজের অডিট ইতিহাস দেখা ও পরিষ্কার করা"
    ),
    MANAGE_BACKUP_SYNC(
        key = "MANAGE_BACKUP_SYNC",
        labelBn = "ব্যাকআপ, রিস্টোর ও সিংক",
        labelEn = "Backup & Cloud Sync",
        descriptionBn = "ব্যাকআপ, রিস্টোর, রিসেট ও ক্লাউড সিংক কনফিগার করা"
    ),
    USE_SCANNER(
        key = "USE_SCANNER",
        labelBn = "৩৬০° বারকোড ও IMEI স্ক্যানার",
        labelEn = "Barcode & IMEI Scanner",
        descriptionBn = "ক্যামেরা ও গ্যালারি থেকে বারকোড/IMEI স্ক্যান করা"
    ),
    VIEW_ANALYTICS_REPORTS(
        key = "VIEW_ANALYTICS_REPORTS",
        labelBn = "রিপোর্ট ও অ্যানালিটিক্স দেখা",
        labelEn = "Analytics & Reports",
        descriptionBn = "মাসিক রিপোর্ট, চার্ট ও CSV এক্সপোর্ট দেখা"
    );

    companion object {
        fun fromKey(key: String): AppPermission? = entries.firstOrNull { it.key == key }
    }
}

object RoleAccessControl {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun defaultPermissionsFor(role: UserRole): Set<AppPermission> = when (role) {
        UserRole.OWNER -> AppPermission.entries.toSet()
        UserRole.MANAGER -> AppPermission.entries.filter {
            it != AppPermission.MANAGE_STAFF_ROLES && it != AppPermission.ADMIN_DASHBOARD
        }.toSet()
        UserRole.STAFF -> setOf(
            AppPermission.MANAGE_SALES,
            AppPermission.MANAGE_STOCK,
            AppPermission.MANAGE_CUSTOMERS,
            AppPermission.USE_SCANNER
        )
        UserRole.RETAILER -> setOf(
            AppPermission.USE_SCANNER
        )
    }

    fun resolvePermissions(
        role: UserRole,
        overrides: Map<String, Boolean> = emptyMap(),
        isActive: Boolean = true
    ): Set<AppPermission> {
        if (!isActive) return emptySet()
        if (role == UserRole.OWNER) return AppPermission.entries.toSet()

        val resolved = defaultPermissionsFor(role).toMutableSet()
        overrides.forEach { (key, allowed) ->
            val perm = AppPermission.fromKey(key) ?: return@forEach
            if (allowed) {
                resolved.add(perm)
            } else {
                resolved.remove(perm)
            }
        }
        return resolved
    }

    fun encodeOverridesJson(overrides: Map<String, Boolean>): String {
        if (overrides.isEmpty()) return ""
        return runCatching { json.encodeToString(overrides) }.getOrDefault("")
    }

    fun decodeOverridesJson(raw: String?): Map<String, Boolean> {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean == "{}") return emptyMap()
        return runCatching {
            val element = json.parseToJsonElement(clean)
            if (element is JsonObject) {
                element.mapNotNull { (k, v) ->
                    v.jsonPrimitive.booleanOrNull?.let { k to it }
                }.toMap()
            } else {
                emptyMap()
            }
        }.getOrDefault(emptyMap())
    }

    fun overridesToJsonObjectString(overrides: Map<String, Boolean>): String {
        if (overrides.isEmpty()) return "{}"
        return runCatching { json.encodeToString(overrides) }.getOrDefault("{}")
    }

    fun roleSummaryBn(role: UserRole): String = when (role) {
        UserRole.OWNER -> "পূর্ণ অ্যাডমিন অধিকার — সকল ফিচার, লাভ-ক্ষতি, ইউজার রোল ও মাল্টি-ডিভাইস কন্ট্রোল।"
        UserRole.MANAGER -> "অপারেশন ম্যানেজার — বিক্রি, স্টক, টার্গেট, ক্লেইম, ব্যাংক মিলান ও রিপোর্ট নিয়ন্ত্রণ।"
        UserRole.STAFF -> "সেলস স্টাফ — নগদ/কিস্তি বিক্রি, স্টক যোগ, গ্রাহক এন্ট্রি ও বারকোড স্ক্যানিং।"
        UserRole.RETAILER -> "রিটেইলার ভিউ — নির্ধারিত ব্র্যান্ডের টার্গেট, পলিসি ও স্ক্যানার দেখা।"
    }
}
