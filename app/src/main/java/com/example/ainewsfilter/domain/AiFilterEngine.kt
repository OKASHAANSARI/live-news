package com.example.ainewsfilter.domain

import com.example.ainewsfilter.data.local.BookmarkEntity
import com.example.ainewsfilter.data.local.ReadingHistoryEntity
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiFilterEngine @Inject constructor() {

    fun calculateRelevance(
        title: String,
        description: String?,
        category: String,
        selectedInterests: Set<String>,
        readingHistory: List<ReadingHistoryEntity> = emptyList(),
        bookmarks: List<BookmarkEntity> = emptyList()
    ): Pair<Int, String> {
        val textToSearch = "${title.lowercase(Locale.ROOT)} ${description?.lowercase(Locale.ROOT) ?: ""}"
        var score = 15 // Base score

        // 1. Matches user selected interests
        val matchedInterests = selectedInterests.filter { interest ->
            textToSearch.contains(interest.lowercase(Locale.ROOT)) || 
            category.lowercase(Locale.ROOT) == interest.lowercase(Locale.ROOT)
        }
        score += matchedInterests.size * 25

        // 2. Priority words / Keywords matching
        val priorityKeywords = listOf("ai", "artificial intelligence", "startup", "cybersecurity", "space", "programming", "technology")
        val priorityMatches = priorityKeywords.filter { keyword ->
            textToSearch.contains(keyword)
        }
        score += priorityMatches.size * 10

        // 3. User Reading History weights
        if (readingHistory.isNotEmpty()) {
            val historyCategoryCounts = readingHistory.groupingBy { it.category }.eachCount()
            val totalRead = readingHistory.size
            val categoryRatio = (historyCategoryCounts[category] ?: 0).toFloat() / totalRead
            score += (categoryRatio * 30).toInt()
        }

        // 4. Bookmarks similarity
        if (bookmarks.isNotEmpty()) {
            val bookmarkedCategories = bookmarks.map { it.category }.toSet()
            if (bookmarkedCategories.contains(category)) {
                score += 15
            }
        }

        // Clip score to [0..100]
        score = score.coerceIn(0, 100)

        // Classify relevance level
        val relevanceLevel = when {
            score >= 70 -> "Highly Relevant"
            score >= 35 -> "Relevant"
            else -> "Low Relevance"
        }

        return Pair(score, relevanceLevel)
    }
}
