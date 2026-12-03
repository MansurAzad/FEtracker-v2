package com.example.core.utils

import java.util.UUID

object IdGenerator {
    fun newId(prefix: String = ""): String {
        val raw = UUID.randomUUID().toString()
        return if (prefix.isBlank()) raw else "${prefix}_$raw"
    }
}
