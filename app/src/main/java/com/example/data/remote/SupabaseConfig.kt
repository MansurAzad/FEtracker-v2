package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    private const val URL_PLACEHOLDER = "SUPABASE_URL_DEFAULT_VALUE"
    private const val KEY_PLACEHOLDER = "SUPABASE_ANON_KEY_DEFAULT_VALUE"

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val supabaseAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() {
            val u = supabaseUrl
            val k = supabaseAnonKey
            return u.isNotBlank() &&
                k.isNotBlank() &&
                u != URL_PLACEHOLDER &&
                k != KEY_PLACEHOLDER &&
                (u.startsWith("https://") || u.startsWith("http://"))
        }
}
