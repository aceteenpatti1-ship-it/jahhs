package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClonedAppDao {
    @Query("SELECT * FROM cloned_apps ORDER BY lastLaunchedAt DESC, createdAt DESC")
    fun observeAllClones(): Flow<List<ClonedAppEntity>>

    @Query("SELECT * FROM cloned_apps WHERE id = :id LIMIT 1")
    suspend fun getCloneById(id: Long): ClonedAppEntity?

    @Query("SELECT * FROM cloned_apps WHERE packageName = :packageName AND mode = :mode LIMIT 1")
    suspend fun findByPackageAndMode(packageName: String, mode: CloneMode): ClonedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClone(entity: ClonedAppEntity): Long

    @Update
    suspend fun updateClone(entity: ClonedAppEntity)

    @Query("DELETE FROM cloned_apps WHERE id = :id")
    suspend fun deleteCloneById(id: Long)

    @Query("UPDATE cloned_apps SET launchCount = launchCount + 1, lastLaunchedAt = :timestamp WHERE id = :id")
    suspend fun recordLaunch(id: Long, timestamp: Long)
}
