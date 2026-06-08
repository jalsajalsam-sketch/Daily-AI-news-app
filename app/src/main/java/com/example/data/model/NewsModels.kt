package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TopStory(
    val title: String,
    val summary: String,
    val implications: String? = null
)

@JsonClass(generateAdapter = true)
data class NewsItem(
    val title: String,
    val source: String,
    val summary: String,
    val whyItMatters: String
)

@JsonClass(generateAdapter = true)
data class LaunchItem(
    val title: String,
    val developer: String,
    val summary: String,
    val significance: String
)

@JsonClass(generateAdapter = true)
data class FundingItem(
    val company: String,
    val amount: String,
    val investor: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class ResearchItem(
    val title: String,
    val authors: String,
    val summary: String,
    val linkOrSource: String? = null
)

@JsonClass(generateAdapter = true)
data class SocialItem(
    val topic: String,
    val platform: String,
    val summary: String,
    val keyVoices: String? = null
)

@JsonClass(generateAdapter = true)
data class NewsDigest(
    val date: String,
    val topStory: TopStory,
    val top5: List<NewsItem> = emptyList(),
    val launches: List<LaunchItem> = emptyList(),
    val funding: List<FundingItem> = emptyList(),
    val research: List<ResearchItem> = emptyList(),
    val social: List<SocialItem> = emptyList(),
    val quickBites: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)
