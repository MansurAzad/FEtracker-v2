package com.example.data.remote

import com.example.core.security.RoleAccessControl
import com.example.data.model.CloudMemberProfile
import com.example.data.model.ShopProfile
import com.example.data.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class SupabaseHttpException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

data class SupabaseAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val fullName: String
)

data class ShopJoinOutcome(
    val shopId: String,
    val shopName: String,
    val joinCode: String,
    val role: UserRole
)

data class CloudShopInfo(
    val id: String,
    val name: String,
    val ownerName: String,
    val shopPhone: String,
    val activeMonth: String,
    val joinCode: String
)

class SupabaseClient(
    private val baseUrl: String = SupabaseConfig.supabaseUrl,
    private val anonKey: String = SupabaseConfig.supabaseAnonKey,
    private val httpClient: OkHttpClient = defaultOkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val isReady: Boolean
        get() = baseUrl.isNotBlank() && anonKey.isNotBlank()

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String
    ): Result<SupabaseAuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(listOf("auth", "v1", "signup"))
            val bodyJson = buildJsonObject {
                put("email", email.trim())
                put("password", password)
                put("data", buildJsonObject { put("full_name", fullName.trim()) })
            }
            val raw = executeRequest(
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody(jsonMediaType))
                    .build()
            )
            parseAuthSession(raw, fallbackEmail = email.trim(), fallbackName = fullName.trim())
        }
    }

    suspend fun signIn(
        email: String,
        password: String
    ): Result<SupabaseAuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(
                segments = listOf("auth", "v1", "token"),
                queryParams = mapOf("grant_type" to "password")
            )
            val bodyJson = buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }
            val raw = executeRequest(
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody(jsonMediaType))
                    .build()
            )
            parseAuthSession(raw, fallbackEmail = email.trim(), fallbackName = "")
        }
    }

    suspend fun refreshSession(refreshToken: String): Result<SupabaseAuthSession> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(
                segments = listOf("auth", "v1", "token"),
                queryParams = mapOf("grant_type" to "refresh_token")
            )
            val bodyJson = buildJsonObject {
                put("refresh_token", refreshToken)
            }
            val raw = executeRequest(
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody(jsonMediaType))
                    .build()
            )
            parseAuthSession(raw, fallbackEmail = "", fallbackName = "")
        }
    }

    suspend fun signOut(accessToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(listOf("auth", "v1", "logout"))
            executeRequest(
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
            )
            Unit
        }
    }

    suspend fun createShopAndClaimOwner(
        accessToken: String,
        shopName: String,
        ownerName: String,
        phone: String,
        activeMonth: String,
        deviceTag: String
    ): Result<ShopJoinOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(listOf("rest", "v1", "rpc", "create_shop_and_claim_owner"))
            val body = buildJsonObject {
                put("p_shop_name", shopName.trim())
                put("p_owner_name", ownerName.trim())
                put("p_phone", phone.trim())
                put("p_active_month", activeMonth.trim())
                put("p_device_tag", deviceTag.trim())
            }
            val raw = executeRequest(
                authorizedPost(url, accessToken, body.toString())
            )
            val obj = json.parseToJsonElement(raw).jsonObject
            ShopJoinOutcome(
                shopId = obj.str("shop_id"),
                shopName = obj.str("shop_name").ifBlank { shopName.trim() },
                joinCode = obj.str("join_code"),
                role = UserRole.entries.firstOrNull { it.name == obj.str("role") } ?: UserRole.OWNER
            )
        }
    }

    suspend fun joinShopByCode(
        accessToken: String,
        joinCode: String,
        fullName: String,
        phone: String,
        deviceTag: String
    ): Result<ShopJoinOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(listOf("rest", "v1", "rpc", "join_shop_by_code"))
            val body = buildJsonObject {
                put("p_join_code", joinCode.trim().uppercase())
                put("p_full_name", fullName.trim())
                put("p_phone", phone.trim())
                put("p_device_tag", deviceTag.trim())
            }
            val raw = executeRequest(
                authorizedPost(url, accessToken, body.toString())
            )
            val obj = json.parseToJsonElement(raw).jsonObject
            ShopJoinOutcome(
                shopId = obj.str("shop_id"),
                shopName = obj.str("shop_name"),
                joinCode = obj.str("join_code"),
                role = UserRole.entries.firstOrNull { it.name == obj.str("role") } ?: UserRole.STAFF
            )
        }
    }

    suspend fun adminUpdateMemberAccess(
        accessToken: String,
        targetUserId: String,
        role: UserRole,
        permissions: Map<String, Boolean>,
        assignedBrandId: String,
        branchOrShop: String,
        isActive: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(listOf("rest", "v1", "rpc", "admin_update_member_access"))
            val permsObj = buildJsonObject {
                permissions.forEach { (k, v) -> put(k, v) }
            }
            val body = buildJsonObject {
                put("p_target_user_id", targetUserId)
                put("p_role", role.name)
                put("p_permissions", permsObj)
                put("p_assigned_brand_id", assignedBrandId)
                put("p_branch_or_shop", branchOrShop)
                put("p_is_active", isActive)
            }
            executeRequest(authorizedPost(url, accessToken, body.toString()))
            Unit
        }
    }

    suspend fun fetchMyProfile(accessToken: String, userId: String): Result<CloudMemberProfile?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(
                    segments = listOf("rest", "v1", SupabaseTables.USER_PROFILES),
                    queryParams = mapOf(
                        "id" to "eq.$userId",
                        "select" to "*"
                    )
                )
                val raw = executeRequest(authorizedGet(url, accessToken))
                val arr = json.parseToJsonElement(raw).jsonArray
                arr.firstOrNull()?.jsonObject?.let(::parseMemberProfile)
            }
        }

    suspend fun fetchShopTeamProfiles(accessToken: String, shopId: String): Result<List<CloudMemberProfile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(
                    segments = listOf("rest", "v1", SupabaseTables.USER_PROFILES),
                    queryParams = mapOf(
                        "shop_id" to "eq.$shopId",
                        "select" to "*",
                        "order" to "created_at.asc"
                    )
                )
                val raw = executeRequest(authorizedGet(url, accessToken))
                json.parseToJsonElement(raw).jsonArray.mapNotNull { el ->
                    (el as? JsonObject)?.let(::parseMemberProfile)
                }
            }
        }

    suspend fun fetchShopInfo(accessToken: String, shopId: String): Result<CloudShopInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(
                    segments = listOf("rest", "v1", SupabaseTables.SHOPS),
                    queryParams = mapOf(
                        "id" to "eq.$shopId",
                        "select" to "*"
                    )
                )
                val raw = executeRequest(authorizedGet(url, accessToken))
                val obj = json.parseToJsonElement(raw).jsonArray.firstOrNull()?.jsonObject ?: return@runCatching null
                CloudShopInfo(
                    id = obj.str("id"),
                    name = obj.str("name", "Firoza Enterprise"),
                    ownerName = obj.str("owner_name"),
                    shopPhone = obj.str("shop_phone"),
                    activeMonth = obj.str("active_month", "চলতি মাস"),
                    joinCode = obj.str("join_code")
                )
            }
        }

    suspend fun updateShopInfo(accessToken: String, shopId: String, profile: ShopProfile): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(
                    segments = listOf("rest", "v1", SupabaseTables.SHOPS),
                    queryParams = mapOf("id" to "eq.$shopId")
                )
                val body = buildJsonObject {
                    put("name", profile.shopName)
                    put("owner_name", profile.ownerName)
                    put("shop_phone", profile.shopPhone)
                    put("active_month", profile.activeMonth)
                }
                executeRequest(
                    Request.Builder()
                        .url(url)
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $accessToken")
                        .header("Prefer", "return=minimal")
                        .patch(body.toString().toRequestBody(jsonMediaType))
                        .build()
                )
                Unit
            }
        }

    suspend fun upsertRows(
        accessToken: String,
        table: String,
        rows: List<JsonObject>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (rows.isEmpty()) return@runCatching Unit
            val url = buildUrl(
                segments = listOf("rest", "v1", table),
                queryParams = mapOf("on_conflict" to "id")
            )
            val arr = buildJsonArray { rows.forEach { add(it) } }
            executeRequest(
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(arr.toString().toRequestBody(jsonMediaType))
                    .build()
            )
            Unit
        }
    }

    suspend fun fetchTableRows(
        accessToken: String,
        table: String,
        shopId: String
    ): Result<List<JsonObject>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildUrl(
                segments = listOf("rest", "v1", table),
                queryParams = mapOf(
                    "shop_id" to "eq.$shopId",
                    "select" to "*",
                    "limit" to "2500"
                )
            )
            val raw = executeRequest(authorizedGet(url, accessToken))
            json.parseToJsonElement(raw).jsonArray.mapNotNull { it as? JsonObject }
        }
    }

    suspend fun deleteRowAndTombstone(
        accessToken: String,
        table: String,
        shopId: String,
        recordId: String,
        userId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val deleteUrl = buildUrl(
                segments = listOf("rest", "v1", table),
                queryParams = mapOf(
                    "shop_id" to "eq.$shopId",
                    "id" to "eq.$recordId"
                )
            )
            executeRequest(
                Request.Builder()
                    .url(deleteUrl)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .delete()
                    .build()
            )
            val tombUrl = buildUrl(
                segments = listOf("rest", "v1", SupabaseTables.SYNC_TOMBSTONES),
                queryParams = mapOf("on_conflict" to "id")
            )
            val tombObj = buildJsonObject {
                put("id", "tomb_${table}_${recordId}")
                put("shop_id", shopId)
                put("table_name", table)
                put("record_id", recordId)
                if (userId.isNotBlank()) put("deleted_by", userId)
            }
            executeRequest(
                Request.Builder()
                    .url(tombUrl)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(buildJsonArray { add(tombObj) }.toString().toRequestBody(jsonMediaType))
                    .build()
            )
            Unit
        }
    }

    suspend fun fetchTombstones(accessToken: String, shopId: String): Result<List<Pair<String, String>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(
                    segments = listOf("rest", "v1", SupabaseTables.SYNC_TOMBSTONES),
                    queryParams = mapOf(
                        "shop_id" to "eq.$shopId",
                        "select" to "table_name,record_id",
                        "order" to "deleted_at.desc",
                        "limit" to "500"
                    )
                )
                val raw = executeRequest(authorizedGet(url, accessToken))
                json.parseToJsonElement(raw).jsonArray.mapNotNull { el ->
                    (el as? JsonObject)?.let(SupabaseDtoMappers::parseTombstone)
                }
            }
        }

    private fun parseMemberProfile(obj: JsonObject): CloudMemberProfile {
        val permsEl = obj["permissions"]
        val permsMap = if (permsEl is JsonObject) {
            permsEl.mapNotNull { (k, v) ->
                v.jsonPrimitive.booleanOrNull?.let { k to it }
            }.toMap()
        } else {
            RoleAccessControl.decodeOverridesJson(obj.str("permissions"))
        }
        return CloudMemberProfile(
            id = obj.str("id"),
            email = obj.str("email"),
            fullName = obj.str("full_name", "স্টাফ"),
            phone = obj.str("phone"),
            shopId = obj.str("shop_id"),
            role = UserRole.entries.firstOrNull { it.name == obj.str("role") } ?: UserRole.STAFF,
            permissions = permsMap,
            assignedBrandId = obj.str("assigned_brand_id"),
            branchOrShop = obj.str("branch_or_shop"),
            deviceTag = obj.str("device_tag"),
            isActive = obj.boolVal("is_active", true),
            updatedAtIso = obj.str("updated_at")
        )
    }

    private fun parseAuthSession(
        raw: String,
        fallbackEmail: String,
        fallbackName: String
    ): SupabaseAuthSession {
        val root = json.parseToJsonElement(raw).jsonObject
        val userObj = root["user"] as? JsonObject
        val accessToken = root.str("access_token")
        val refreshToken = root.str("refresh_token")
        val userId = userObj?.str("id").orEmpty().ifBlank { root.str("id") }
        val email = userObj?.str("email").orEmpty().ifBlank { fallbackEmail }
        val meta = userObj?.get("user_metadata") as? JsonObject
        val fullName = meta?.str("full_name").orEmpty().ifBlank { fallbackName }
        if (accessToken.isBlank()) {
            throw SupabaseHttpException(
                400,
                "অ্যাকাউন্ট তৈরি হয়েছে — ইমেইল ভেরিফিকেশন লিংক নিশ্চিত করে সাইন ইন করুন।"
            )
        }
        return SupabaseAuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            email = email,
            fullName = fullName
        )
    }

    private fun buildUrl(segments: List<String>, queryParams: Map<String, String> = emptyMap()): String {
        val parsed = baseUrl.toHttpUrlOrNull()
            ?: throw IllegalStateException("সঠিক SUPABASE_URL কনফিগার করা হয়নি")
        val builder = parsed.newBuilder()
        segments.forEach { builder.addPathSegment(it) }
        queryParams.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private fun authorizedGet(url: String, accessToken: String): Request =
        Request.Builder()
            .url(url)
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

    private fun authorizedPost(url: String, accessToken: String, body: String): Request =
        Request.Builder()
            .url(url)
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $accessToken")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

    private fun executeRequest(request: Request): String {
        httpClient.newCall(request).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errMsg = extractErrorMessage(bodyStr, resp.code)
                throw SupabaseHttpException(resp.code, errMsg)
            }
            return bodyStr.ifBlank { "{}" }
        }
    }

    private fun extractErrorMessage(body: String, code: Int): String {
        if (body.isBlank()) return "HTTP $code"
        return runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            listOf("msg", "message", "error_description", "error", "hint")
                .firstNotNullOfOrNull { key ->
                    obj[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                } ?: "HTTP $code"
        }.getOrDefault("HTTP $code")
    }

    private fun JsonObject.str(key: String, default: String = ""): String {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.content }.getOrDefault(default)
    }

    private fun JsonObject.boolVal(key: String, default: Boolean = false): Boolean {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        return runCatching { el.jsonPrimitive.booleanOrNull ?: default }.getOrDefault(default)
    }

    companion object {
        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
