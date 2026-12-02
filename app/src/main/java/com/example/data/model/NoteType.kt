package com.example.data.model

enum class NoteType(val labelAr: String) {
    TEXT("نص"),
    IMAGE("صورة"),
    VIDEO("فيديو"),
    AUDIO("صوت");

    companion object {
        fun fromString(value: String?): NoteType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TEXT
        }
    }
}
