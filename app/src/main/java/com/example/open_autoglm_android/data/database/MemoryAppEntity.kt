package com.example.open_autoglm_android.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * memory_space 中存储的应用信息
 */
@Entity(
    tableName = "memory_apps",
    indices = [Index(value = ["appName"], unique = true)]
)
data class MemoryAppEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val appName: String,
    val pageIndex: Int,
    val alias: String? = null,
    val folder: String? = null,
    val row: Int? = null,
    val column: Int? = null,
    val tags: String? = null,
    val note: String? = null,
    val source: String = "manual",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
