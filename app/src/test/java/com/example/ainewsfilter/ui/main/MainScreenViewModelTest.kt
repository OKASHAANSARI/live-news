package com.example.ainewsfilter.ui.main

import com.example.ainewsfilter.data.local.BookmarkEntity
import com.example.ainewsfilter.data.local.ReadingHistoryEntity
import com.example.ainewsfilter.domain.AiFilterEngine
import com.example.ainewsfilter.domain.AiSummarizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainEngineTest {

    private val filterEngine = AiFilterEngine()
    private val summarizer = AiSummarizer()

    @Test
    fun testRelevanceScore_highRelevance() {
        val title = "Google Gemini 2.0 Ultra Releases Direct Coding Execution Agents"
        val description = "Gemini incorporates advanced agentic AI capabilities for sovereign systems."
        val category = "AI"
        val selectedInterests = setOf("AI", "Google", "Gemini")

        val result = filterEngine.calculateRelevance(
            title = title,
            description = description,
            category = category,
            selectedInterests = selectedInterests
        )

        // Title matches "AI" and "Gemini 2.0 Ultra" (priority keyword AI is present)
        // Selected interests has "AI" which is matched in category and title.
        assertTrue("Relevance score should be high", result.first >= 70)
        assertEquals("Highly Relevant", result.second)
    }

    @Test
    fun testRelevanceScore_lowRelevance() {
        val title = "Local Farmers Market Reopens This Weekend"
        val description = "Fresh vegetables and homemade bread will be sold."
        val category = "Lifestyle"
        val selectedInterests = setOf("AI", "Cybersecurity")

        val result = filterEngine.calculateRelevance(
            title = title,
            description = description,
            category = category,
            selectedInterests = selectedInterests
        )

        assertTrue("Relevance score should be low", result.first < 35)
        assertEquals("Low Relevance", result.second)
    }

    @Test
    fun testAiSummarizer_generatesTakeaways() {
        val title = "Quantum Breakthrough"
        val description = "Scientists achieve 1000 physical qubits with error correction."
        val content = "Scientists have achieved a new record in quantum processing. By stabilizing 1000 physical qubits, they reduced error margins by 90 percent. This paves the way for commercial scale quantum computers. The team expects major deployments by late 2027."

        val result = summarizer.generateSummary(title, description, content)

        // Read time estimation check (words / 150)
        assertTrue(result.readTimeMin in 1..4)
        // Key points extractions check
        assertEquals(3, result.keyPoints.size)
        // Check summaries contain the key sentences
        assertTrue(result.summary.contains("Scientists have achieved a new record in quantum processing."))
    }
}
