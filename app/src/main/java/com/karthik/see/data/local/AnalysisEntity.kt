package com.karthik.see.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "analyses")
data class AnalysisEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val categoryId: String,
    val imageUri: String?,
    val aiDescription: String,
    val ocrText: String?,
    val questionsJson: String,
    val timestampMillis: Long
)
