package com.karthik.see

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.karthik.see.data.local.SeeDatabase
import com.karthik.see.data.repository.HistoryRepository
import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.domain.model.ChatMessage
import com.karthik.see.domain.model.HistoryRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryRepositoryTest {

    private lateinit var db: SeeDatabase
    private lateinit var repository: HistoryRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SeeDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = HistoryRepository(db.analysisDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun insertAndRetrieveHistoryRecordWithChatMessages() = runTest {
        val record = HistoryRecord(
            title = "USB-C Cable",
            category = AnalysisCategory.TECHNOLOGY,
            imageUri = "file:///tmp/usb.jpg",
            aiDescription = "Appears to be a USB Type-C connector.",
            ocrText = "100W",
            questionsJson = listOf(
                ChatMessage(id = 1L, isUser = true, content = "What is this used for?"),
                ChatMessage(id = 2L, isUser = false, content = "Charging and data transfer.")
            )
        )

        val id = repository.saveRecord(record)
        val loaded = repository.getById(id)

        assertNotNull(loaded)
        assertEquals("USB-C Cable", loaded!!.title)
        assertEquals(AnalysisCategory.TECHNOLOGY, loaded.category)
        assertEquals("100W", loaded.ocrText)
        assertEquals(2, loaded.questionsJson.size)
        assertEquals("Charging and data transfer.", loaded.questionsJson[1].content)
    }

    @Test
    fun deleteAndClearAllHistory() = runTest {
        val id1 = repository.saveRecord(
            HistoryRecord(
                title = "Hibiscus",
                category = AnalysisCategory.NATURE,
                imageUri = null,
                aiDescription = "Red flower",
                ocrText = null
            )
        )
        repository.saveRecord(
            HistoryRecord(
                title = "Coffee Mug",
                category = AnalysisCategory.EVERYDAY,
                imageUri = null,
                aiDescription = "Ceramic mug",
                ocrText = null
            )
        )

        assertEquals(2, repository.observeCount().first())

        repository.deleteById(id1)
        assertNull(repository.getById(id1))
        assertEquals(1, repository.observeCount().first())

        repository.clearAll()
        assertEquals(0, repository.observeAll().first().size)
    }
}
