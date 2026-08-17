package com.example.ainewsfilter.domain

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiSummarizer @Inject constructor() {

    fun generateSummary(title: String, description: String?, content: String?): SummaryResult {
        val bodyText = content ?: description ?: title
        val cleanText = bodyText.replace(Regex("<[^>]*>"), "")
        val words = cleanText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val readTime = (words.size / 150).coerceIn(1, 4)

        val sentences = cleanText.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() && it.length > 10 }
        
        val summary = if (sentences.isNotEmpty()) {
            sentences.take(3).joinToString(" ")
        } else {
            "$title. ${description ?: ""}"
        }

        val keyPoints = mutableListOf<String>()
        if (sentences.isNotEmpty()) {
            keyPoints.add(sentences[0].trim())
        }
        if (sentences.size > 1) {
            keyPoints.add(sentences[1].trim())
        } else {
            keyPoints.add("Key advancements and shifts noticed in the category.")
        }
        if (sentences.size > 2) {
            keyPoints.add(sentences[2].trim())
        } else {
            keyPoints.add("Strategic initiatives and outcomes remain a primary focal point.")
        }

        val insights = listOf(
            "Indicates a growing trend towards specialized domain integrations.",
            "Marks a milestone that could impact general business models.",
            "Stresses the importance of keeping abreast of tech advancements."
        )

        return SummaryResult(
            summary = summary,
            keyPoints = keyPoints.take(3),
            insights = insights,
            readTimeMin = readTime
        )
    }
}

data class SummaryResult(
    val summary: String,
    val keyPoints: List<String>,
    val insights: List<String>,
    val readTimeMin: Int
)
