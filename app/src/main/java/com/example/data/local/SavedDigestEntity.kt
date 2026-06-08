package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_digests")
data class SavedDigestEntity(
    @PrimaryKey val date: String,
    val topStoryTitle: String,
    val topStorySummary: String,
    val topStoryImplications: String?,
    val top5Json: String,
    val launchesJson: String,
    val fundingJson: String,
    val researchJson: String,
    val socialJson: String,
    val quickBitesJson: String,
    val timestamp: Long = System.currentTimeMillis()
)
