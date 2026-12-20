package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "api_keys")
data class ApiKeyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val apiKey: String,
    val modelId: String,
    val serverIssued: Boolean,
    val endpointUrl: String,
    val createdAt: Long = System.currentTimeMillis()
)
