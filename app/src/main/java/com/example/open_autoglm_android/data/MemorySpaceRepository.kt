package com.example.open_autoglm_android.data

import com.example.open_autoglm_android.data.database.MemoryAppDao
import com.example.open_autoglm_android.data.database.MemoryAppEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class MemorySpaceRepository(
    private val memoryAppDao: MemoryAppDao
) {
    val memoryApps: Flow<List<MemoryAppEntity>> = memoryAppDao.getAll()

    suspend fun replaceAll(entries: List<MemoryAppEntity>) {
        memoryAppDao.upsertAll(entries)
    }

    suspend fun addOrUpdate(
        appName: String,
        pageIndex: Int,
        alias: String? = null,
        folder: String? = null,
        tags: String? = null,
        note: String? = null,
        source: String = "manual"
    ) {
        val existing = memoryAppDao.getByAppName(appName)
        val timestamp = System.currentTimeMillis()
        val entity = (existing ?: MemoryAppEntity(appName = appName, pageIndex = pageIndex, source = source))
            .copy(
                appName = appName,
                pageIndex = pageIndex,
                alias = alias?.takeIf { it.isNotBlank() },
                folder = folder?.takeIf { it.isNotBlank() },
                row = null,
                column = null,
                tags = tags?.takeIf { it.isNotBlank() },
                note = note?.takeIf { it.isNotBlank() },
                source = source,
                updatedAt = timestamp
            )
        memoryAppDao.upsert(entity)
    }

    suspend fun updateEntry(entry: MemoryAppEntity) {
        memoryAppDao.update(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteEntry(id: Long) {
        memoryAppDao.deleteById(id)
    }

    suspend fun clear() {
        memoryAppDao.clearAll()
    }

    suspend fun getSnapshot(): List<MemoryAppEntity> {
        return memoryApps.first()
    }

    suspend fun getAllOnce(): List<MemoryAppEntity> {
        return memoryAppDao.getAllOnce()
    }
}
