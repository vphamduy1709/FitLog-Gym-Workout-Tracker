package com.example.fitlog.data.model

/**
 * Chế độ giao diện Sáng / Tối của ứng dụng (OPT-03 — Lesson 3: enum class).
 */
enum class ThemeMode(val displayName: String) {
    SYSTEM("Theo máy"),
    LIGHT("Sáng"),
    DARK("Tối");

    companion object {
        fun fromStorageValue(value: String?): ThemeMode {
            return entries.firstOrNull { it.name == value } ?: SYSTEM
        }
    }
}
