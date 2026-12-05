package com.example.data

import com.example.data.local.CloneMode
import com.example.data.local.ClonedAppDao
import com.example.data.local.ClonedAppEntity
import kotlinx.coroutines.flow.Flow

class TwinRepository(private val dao: ClonedAppDao) {

    val allClones: Flow<List<ClonedAppEntity>> = dao.observeAllClones()

    suspend fun getCloneById(id: Long): ClonedAppEntity? = dao.getCloneById(id)

    suspend fun findByPackageAndMode(packageName: String, mode: CloneMode): ClonedAppEntity? =
        dao.findByPackageAndMode(packageName, mode)

    suspend fun addClone(entity: ClonedAppEntity): Long = dao.insertClone(entity)

    suspend fun updateClone(entity: ClonedAppEntity) = dao.updateClone(entity)

    suspend fun removeClone(id: Long) = dao.deleteCloneById(id)

    suspend fun recordLaunch(id: Long) = dao.recordLaunch(id, System.currentTimeMillis())
}
