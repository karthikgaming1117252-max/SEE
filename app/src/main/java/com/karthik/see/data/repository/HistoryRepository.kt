package com.karthik.see.data.repository

import com.karthik.see.data.local.AnalysisDao
import com.karthik.see.data.local.AnalysisEntity
import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.domain.model.ChatMessage
import com.karthik.see.domain.model.HistoryRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class ChatMessageDto(
    val id: Long,
    val isUser: Boolean,
    val content: String,
    val timestampMillis: Long,
    val isError: Boolean = false
)

class HistoryRepository(
    private val dao: AnalysisDao
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeAll(): Flow<List<HistoryRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeRecent(limit: Int = 5): Flow<List<HistoryRecord>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    fun observeCount(): Flow<Int> = dao.observeCount()

    suspend fun getById(id: Long): HistoryRecord? = dao.getById(id)?.toDomain()

    suspend fun saveRecord(record: HistoryRecord): Long {
        val entity = record.toEntity()
        return if (record.id > 0L) {
            dao.update(entity)
            record.id
        } else {
            dao.insert(entity)
        }
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    private fun AnalysisEntity.toDomain(): HistoryRecord {
        val messages = runCatching {
            json.decodeFromString<List<ChatMessageDto>>(questionsJson).map {
                ChatMessage(
                    id = it.id,
                    isUser = it.isUser,
                    content = it.content,
                    timestampMillis = it.timestampMillis,
                    isError = it.isError
                )
            }
        }.getOrDefault(emptyList())

        return HistoryRecord(
            id = id,
            title = title,
            category = AnalysisCategory.fromId(categoryId),
            imageUri = imageUri,
            aiDescription = aiDescription,
            ocrText = ocrText,
            questionsJson = messages,
            timestampMillis = timestampMillis
        )
    }

    private fun HistoryRecord.toEntity(): AnalysisEntity {
        val encoded = json.encodeToString(
            questionsJson.map {
                ChatMessageDto(
                    id = it.id,
                    isUser = it.isUser,
                    content = it.content,
                    timestampMillis = it.timestampMillis,
                    isError = it.isError
                )
            }
        )
        return AnalysisEntity(
            id = id,
            title = title,
            categoryId = category.id,
            imageUri = imageUri,
            aiDescription = aiDescription,
            ocrText = ocrText,
            questionsJson = encoded,
            timestampMillis = timestampMillis
        )
    }
}
