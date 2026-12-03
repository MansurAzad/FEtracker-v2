package com.example.core.utils

object ValidationUtils {
    fun isValidPhoneOrBlank(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty()) return true
        val normalized = clean.replace(" ", "").replace("-", "")
        return Regex("^\\+?\\d{6,15}$").matches(normalized)
    }

    fun isValidBdPhoneOrBlank(raw: String): Boolean = isValidPhoneOrBlank(raw)

    fun parseNonNegativeDouble(raw: String): Double? {
        val parsed = raw.trim().toDoubleOrNull() ?: return null
        return parsed.takeIf { it >= 0.0 && it.isFinite() }
    }

    fun parsePositiveDouble(raw: String): Double? {
        val parsed = raw.trim().toDoubleOrNull() ?: return null
        return parsed.takeIf { it > 0.0 && it.isFinite() }
    }

    fun isValidNonNegativeAmount(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        val parsed = trimmed.toDoubleOrNull() ?: return false
        return parsed >= 0.0 && parsed.isFinite()
    }

    fun isValidPositiveAmount(raw: String): Boolean {
        val parsed = raw.trim().toDoubleOrNull() ?: return false
        return parsed > 0.0 && parsed.isFinite()
    }
}
