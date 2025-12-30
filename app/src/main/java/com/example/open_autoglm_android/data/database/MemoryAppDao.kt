package com.example.open_autoglm_android.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * memory_space 数据访问
 */
@Dao
interface MemoryAppDao {
    @Query("SELECT * FROM memory_apps ORDER BY pageIndex ASC, appName ASC")
    fun getAll(): Flow<List<MemoryAppEntity>>

    @Query("SELECT * FROM memory_apps ORDER BY pageIndex ASC, appName ASC")
    suspend fun getAllOnce(): List<MemoryAppEntity>

    @Query("SELECT * FROM memory_apps WHERE appName = :appName LIMIT 1")
    suspend fun getByAppName(appName: String): MemoryAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MemoryAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MemoryAppEntity): Long

    @Update
    suspend fun update(entry: MemoryAppEntity)

    @Delete
    suspend fun delete(entry: MemoryAppEntity)

    @Query("DELETE FROM memory_apps WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memory_apps")
    suspend fun clearAll()
}
