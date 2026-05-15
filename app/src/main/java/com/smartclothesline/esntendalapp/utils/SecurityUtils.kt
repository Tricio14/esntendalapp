package com.smartclothesline.esntendalapp.utils // Ajusta o package se necessário

import java.security.MessageDigest

object SecurityUtils {
    fun generateSHA256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}