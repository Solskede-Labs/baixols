package br.com.solskedelabs.baixols.data.repository

import br.com.solskedelabs.baixols.core.storage.MediaStorageManager
import br.com.solskedelabs.baixols.data.local.LibraryItemDao
import br.com.solskedelabs.baixols.data.local.LibraryItemEntity
import br.com.solskedelabs.baixols.domain.model.LibraryItem
import br.com.solskedelabs.baixols.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryRepositoryImpl(
    private val dao: LibraryItemDao,
    private val storageManager: MediaStorageManager,
) : LibraryRepository {

    override fun observeItems(): Flow<List<LibraryItem>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun insert(item: LibraryItem) {
        dao.upsert(LibraryItemEntity.fromDomain(item))
    }

    override suspend fun delete(item: LibraryItem): Result<Unit> {
        runCatching { storageManager.deleteMedia(item.contentUri) }
        dao.deleteById(item.id)
        return Result.success(Unit)
    }

    override suspend fun reconcileWithStorage(): Int {
        var missingCount = 0
        val all = dao.getAllOnce()
        for (item in all) {
            val exists = storageManager.exists(item.contentUri)
            if (item.existsOnDevice != exists) {
                dao.updateExists(item.id, exists)
            }
            if (!exists) missingCount++
        }
        return missingCount
    }
}
