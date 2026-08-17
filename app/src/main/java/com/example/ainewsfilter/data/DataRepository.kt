package com.example.ainewsfilter.data

import com.example.ainewsfilter.data.local.*
import com.example.ainewsfilter.data.remote.ApiKeyConfig
import com.example.ainewsfilter.data.remote.NewsApiService
import com.example.ainewsfilter.domain.AiFilterEngine
import com.example.ainewsfilter.domain.AiSummarizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

interface NewsRepository {
    val onboardingCompleted: Flow<Boolean>
    val selectedInterests: Flow<Set<String>>
    val darkMode: Flow<String>
    val notificationEnabled: Flow<Boolean>
    val digestEnabled: Flow<Boolean>

    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setSelectedInterests(interests: Set<String>)
    suspend fun setDarkMode(mode: String)
    suspend fun setNotificationEnabled(enabled: Boolean)
    suspend fun setDigestEnabled(enabled: Boolean)

    fun getCachedArticles(): Flow<List<ArticleEntity>>
    fun getCachedArticlesByCategory(category: String): Flow<List<ArticleEntity>>
    suspend fun refreshNews(category: String? = null): Result<Unit>
    suspend fun searchNews(query: String): Flow<List<ArticleEntity>>
    suspend fun getArticleByUrl(url: String): ArticleEntity?
    suspend fun getBookmarkByUrl(url: String): BookmarkEntity?

    fun getBookmarks(): Flow<List<BookmarkEntity>>
    suspend fun addBookmark(articleUrl: String)
    suspend fun removeBookmark(articleUrl: String)
    fun isBookmarked(url: String): Flow<Boolean>

    fun getDigests(): Flow<List<DigestEntity>>
    suspend fun generateDailyDigest(): DigestEntity

    fun getReadingHistory(): Flow<List<ReadingHistoryEntity>>
    suspend fun recordReading(url: String, title: String, category: String)
    val userProfile: Flow<UserEntity?>
    suspend fun getUserProfile(): UserEntity
}

@Singleton
class DefaultNewsRepository @Inject constructor(
    private val apiService: NewsApiService,
    private val userDao: UserDao,
    private val articleDao: ArticleDao,
    private val bookmarkDao: BookmarkDao,
    private val digestDao: DigestDao,
    private val readingHistoryDao: ReadingHistoryDao,
    private val preferenceDao: PreferenceDao,
    private val dataStoreManager: DataStoreManager,
    private val aiFilterEngine: AiFilterEngine,
    private val aiSummarizer: AiSummarizer
) : NewsRepository {

    override val onboardingCompleted: Flow<Boolean> = dataStoreManager.isOnboardingCompleted
    override val selectedInterests: Flow<Set<String>> = dataStoreManager.selectedInterests
    override val darkMode: Flow<String> = dataStoreManager.darkMode
    override val notificationEnabled: Flow<Boolean> = dataStoreManager.isNotificationEnabled
    override val digestEnabled: Flow<Boolean> = dataStoreManager.isDigestEnabled

    override suspend fun setOnboardingCompleted(completed: Boolean) =
        dataStoreManager.setOnboardingCompleted(completed)

    override suspend fun setSelectedInterests(interests: Set<String>) {
        dataStoreManager.setSelectedInterests(interests)
        // Sync user profile entity
        val profile = getUserProfile()
        userDao.insertUser(profile.copy(interests = interests.toList()))
    }

    override suspend fun setDarkMode(mode: String) = dataStoreManager.setDarkMode(mode)

    override suspend fun setNotificationEnabled(enabled: Boolean) =
        dataStoreManager.setNotificationEnabled(enabled)

    override suspend fun setDigestEnabled(enabled: Boolean) =
        dataStoreManager.setDigestEnabled(enabled)

    override fun getCachedArticles(): Flow<List<ArticleEntity>> = articleDao.getArticles()

    override fun getCachedArticlesByCategory(category: String): Flow<List<ArticleEntity>> =
        articleDao.getArticlesByCategory(category)

    override suspend fun refreshNews(category: String?): Result<Unit> {
        val apiKey = ApiKeyConfig.API_KEY
        val interests = selectedInterests.first()
        val cat = when ((category ?: "technology").lowercase()) {

            "ai" -> "artificial intelligence"

            "space" -> "space"

            "cybersecurity" -> "cybersecurity"

            "programming" -> "programming"

            "politics" -> "politics"

            else -> (category ?: "technology").lowercase()
        }

        return try {
            if (apiKey.isEmpty() || apiKey.contains("PLACEHOLDER")) {
                // Fallback to generating simulated mock data
                val mockArticles = generateMockArticles(cat, interests)
                articleDao.insertArticles(mockArticles)
                Result.success(Unit)
            } else {
                val response = if (
                    cat == "general" ||
                    cat == "business" ||
                    cat == "entertainment" ||
                    cat == "health" ||
                    cat == "science" ||
                    cat == "sports" ||
                    cat == "technology"
                ) {

                    apiService.getTopHeadlines(
                        country = "us",
                        category = cat,
                        apiKey = apiKey
                    )

                } else {

                    apiService.searchNews(
                        query = cat,
                        apiKey = apiKey
                    )

                }

                println("STATUS = ${response.status}")

                println("ARTICLES = ${response.articles.size}")

                if (response.status == "ok") {
                    val bookmarks = bookmarkDao.getBookmarks().first()
                    val history = readingHistoryDao.getReadingHistory().first()
                    val entities = response.articles.map { dto ->
                        val relevance = aiFilterEngine.calculateRelevance(
                            title = dto.title,
                            description = dto.description,
                            category = cat,
                            selectedInterests = interests,
                            readingHistory = history,
                            bookmarks = bookmarks
                        )
                        val summary = aiSummarizer.generateSummary(dto.title, dto.description, dto.content)

                        ArticleEntity(
                            url = dto.url,
                            title = dto.title,
                            description = dto.description,
                            content = dto.content,
                            author = dto.author,
                            sourceName = dto.source?.name ?: "News Source",
                            urlToImage = dto.urlToImage,
                            publishedAt = dto.publishedAt,
                            category = category ?: cat,
                            relevanceScore = relevance.first,
                            relevanceLevel = relevance.second,
                            aiSummary = summary.summary,
                            keyPoints = summary.keyPoints,
                            insights = summary.insights,
                            readTimeMin = summary.readTimeMin
                        )
                    }
                    articleDao.insertArticles(entities)
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("API returned status: ${response.status}"))
                }
            }
        }  catch (e: Exception) {

            Result.failure(e)

        }
    }

    override suspend fun searchNews(query: String): Flow<List<ArticleEntity>> = flow {
        val apiKey = ApiKeyConfig.API_KEY
        val interests = selectedInterests.first()
        val history = readingHistoryDao.getReadingHistory().first()
        val bookmarks = bookmarkDao.getBookmarks().first()

        try {
            if (apiKey.isBlank()) {
                val mockSearchResults = generateMockArticles("Search", interests)
                    .filter { it.title.contains(query, ignoreCase = true) || it.description?.contains(query, ignoreCase = true) == true }
                emit(mockSearchResults)
            } else {
                val response = apiService.searchNews(query = query, apiKey = apiKey)
                if (response.status == "ok") {
                    val entities = response.articles.map { dto ->
                        val relevance = aiFilterEngine.calculateRelevance(
                            title = dto.title,
                            description = dto.description,
                            category = "General",
                            selectedInterests = interests,
                            readingHistory = history,
                            bookmarks = bookmarks
                        )
                        val summary = aiSummarizer.generateSummary(dto.title, dto.description, dto.content)

                        ArticleEntity(
                            url = dto.url,
                            title = dto.title,
                            description = dto.description,
                            content = dto.content,
                            author = dto.author,
                            sourceName = dto.source?.name ?: "News Source",
                            urlToImage = dto.urlToImage,
                            publishedAt = dto.publishedAt,
                            category = "General",
                            relevanceScore = relevance.first,
                            relevanceLevel = relevance.second,
                            aiSummary = summary.summary,
                            keyPoints = summary.keyPoints,
                            insights = summary.insights,
                            readTimeMin = summary.readTimeMin
                        )
                    }
                    emit(entities)
                } else {
                    emit(emptyList())
                }
            }
        } catch (e: Exception) {

            emit(emptyList())

        }
    }

    override suspend fun getArticleByUrl(url: String): ArticleEntity? {
        return articleDao.getArticleByUrl(url)
    }

    override suspend fun getBookmarkByUrl(url: String): BookmarkEntity? {
        return bookmarkDao.getBookmarkByUrl(url)
    }

    override fun getBookmarks(): Flow<List<BookmarkEntity>> = bookmarkDao.getBookmarks()

    override suspend fun addBookmark(articleUrl: String) {
        val article = articleDao.getArticleByUrl(articleUrl) ?: return
        val bookmark = BookmarkEntity(
            url = article.url,
            title = article.title,
            description = article.description,
            content = article.content,
            author = article.author,
            sourceName = article.sourceName,
            urlToImage = article.urlToImage,
            publishedAt = article.publishedAt,
            category = article.category,
            relevanceScore = article.relevanceScore,
            relevanceLevel = article.relevanceLevel,
            aiSummary = article.aiSummary,
            keyPoints = article.keyPoints,
            insights = article.insights,
            readTimeMin = article.readTimeMin
        )
        bookmarkDao.insertBookmark(bookmark)

        // Update profile bookmarks count
        val profile = getUserProfile()
        userDao.insertUser(profile.copy(savedArticlesCount = profile.savedArticlesCount + 1))
    }

    override suspend fun removeBookmark(articleUrl: String) {
        bookmarkDao.deleteBookmarkByUrl(articleUrl)

        // Update profile bookmarks count
        val profile = getUserProfile()
        userDao.insertUser(profile.copy(savedArticlesCount = (profile.savedArticlesCount - 1).coerceAtLeast(0)))
    }

    override fun isBookmarked(url: String): Flow<Boolean> = bookmarkDao.isBookmarked(url)

    override fun getDigests(): Flow<List<DigestEntity>> = digestDao.getDigests()

    override suspend fun generateDailyDigest(): DigestEntity {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val existing = digestDao.getDigestByDate(today)
        if (existing != null) return existing

        val interests = selectedInterests.first()
        val allArticles = articleDao.getArticles().first()
        
        // Take top 5 personalized articles based on relevance score
        val topArticles = allArticles
            .filter { interests.contains(it.category) || it.relevanceScore >= 50 }
            .sortedByDescending { it.relevanceScore }
            .take(5)
            .ifEmpty { allArticles.sortedByDescending { it.relevanceScore }.take(5) }

        val urls = topArticles.map { it.url }
        val trends = topArticles.flatMap { it.keyPoints ?: emptyList() }
            .map { it.split(" ").take(2).joinToString(" ") }
            .filter { it.length > 5 }
            .distinct()
            .take(5)
            .ifEmpty { listOf("AI Revolution", "Global Business", "Emerging Tech Trends", "Market Growth", "Strategic Policies") }

        val summaryStr = "Today's personalized digest focuses on key breakthroughs in ${interests.joinToString(", ")}. We analyzed ${allArticles.size} articles and consolidated the 5 most relevant updates for you, showing high alignments in AI, Science, and Business domains."

        val newDigest = DigestEntity(
            date = today,
            articleUrls = urls,
            trends = trends,
            quickSummary = summaryStr
        )
        digestDao.insertDigest(newDigest)
        return newDigest
    }

    override fun getReadingHistory(): Flow<List<ReadingHistoryEntity>> = readingHistoryDao.getReadingHistory()

    override suspend fun recordReading(url: String, title: String, category: String) {
        readingHistoryDao.insertHistory(
            ReadingHistoryEntity(articleUrl = url, title = title, category = category)
        )

        // Update Streak & Read Counts
        val profile = getUserProfile()
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L
        val isNextDay = (now - profile.lastReadDate) in (oneDayMs.. (2 * oneDayMs))
        val isSameDay = (now - profile.lastReadDate) < oneDayMs && 
                SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(now)) == 
                SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(profile.lastReadDate))

        val newStreak = when {
            isSameDay -> profile.readingStreak
            isNextDay -> profile.readingStreak + 1
            else -> 1 // Reset streak if user missed a day
        }

        userDao.insertUser(
            profile.copy(
                readingStreak = newStreak,
                lastReadDate = now,
                readArticlesCount = profile.readArticlesCount + 1
            )
        )
    }

    override val userProfile: Flow<UserEntity?> = userDao.getUser()

    override suspend fun getUserProfile(): UserEntity {
        val localUser = userDao.getUserOneShot()
        if (localUser != null) return localUser

        val defaultUser = UserEntity(
            name = "Aesthetic Reader",
            interests = selectedInterests.first().toList()
        )
        userDao.insertUser(defaultUser)
        return defaultUser
    }

    private fun generateMockArticles(category: String, interests: Set<String>): List<ArticleEntity> {
        val items = mutableListOf<ArticleEntity>()
        val baseDate = Date()
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())

        val mockTitles = mapOf(
            "AI" to listOf(
                "Anthropic Releases Claude 4 with Reasoning Benchmarks",
                "Google Gemini 2.0 Ultra Integrates Direct Coding Execution Agents",
                "OpenAI Announces GPT-5 Developer Platform Upgrades",
                "The Ethical Dilemmas of Sovereign Artificial General Intelligence",
                "AI-Powered Research Accelerates Vaccine Molecule Simulation by 10x"
            ),
            "Technology" to listOf(
                "NVIDIA Launches Hyper-Dense Blackwell Ultra GPU Clusters",
                "Apple Unveils Glassmorphic Vision Pro OS at WWDC 2026",
                "Quantum Computers Achieve 1000 Physical Qubits with Error Correction",
                "TypeScript 6.0 Features Advanced Static Compile Guarantees",
                "Next-Generation Solid-State Batteries Enter Mass Production Stage"
            ),
            "Startups" to listOf(
                "AI Coding Assistants Startup Raises $150M at $2B Valuation",
                "Space-Based Solar Energy Startup Successfully Launches Orbital Array",
                "Biotech Startup Uses CRISPR to Edit Stress-Tolerance in Wheat Crops",
                "Decentralized Data Marketplace Seed Round Closes at $12M",
                "Y Combinator Summer 2026 Batch Focuses heavily on Agentic Startups"
            ),
            "Cybersecurity" to listOf(
                "Global Ransomware Network Dismantled by Collaborative Cybersecurity Force",
                "Post-Quantum Cryptography Algorithms Standardized for Enterprise Servers",
                "Zero-Day Exploit in Major Mobile Operating System Patched Immediately",
                "Securing LLM Supply Chains: Key Strategies Against Prompt Injection",
                "Biometric Passkey Adoption Reaches 65% in FinTech Applications"
            ),
            "Space" to listOf(
                "Mars Crew Base Construction Commences with Autonomous Printing Robots",
                "James Webb Telescope Captures Atmosphere of Earth-Sized Exoplanet",
                "Lunar Gateway Module Successfully Enters Orbit Around the Moon",
                "Asteroid Mining Probe Returns to Orbit Laden with Rare Earth Ores",
                "Breakthrough Starshot Proposes Micro-Laser Sails to Alpha Centauri"
            ),
            "Business" to listOf(
                "Microchip Manufacturing Shift Triggers Massive Tech Re-Valuations",
                "Clean Energy Giants Form Strategic Consortium for Grid Upgrades",
                "Remote Work Analytics Predict Hybrid Models Increase Output by 18%",
                "Tech Layoffs Recede as Companies Re-Hire for Specialized Engineering",
                "SaaS Subscriptions Squeezed as Companies Consolidate API Vendors"
            )
        )

        val categories = if (category == "Search" || category == "all") mockTitles.keys else listOf(category)

        var index = 1
        for (cat in categories) {
            val titlesList = mockTitles[cat] ?: mockTitles["AI"]!!
            for (title in titlesList) {
                val url = "https://example.com/mock-news/$cat-$index"
                val relevance = aiFilterEngine.calculateRelevance(title, "Description of $title", cat, interests)
                val summary = aiSummarizer.generateSummary(title, "This article outlines a breakthrough development inside the $cat sector. $title is triggering discussion across technical forums.", null)

                items.add(
                    ArticleEntity(
                        url = url,
                        title = title,
                        description = "Key developments and details about $title inside the $cat industry.",
                        content = "Full content for $title. The emergence of new solutions has prompted industry leaders to review standard procedures. Key components are being revised to provide continuous support and integration pathways. Analysts expect steady growth and additional breakthroughs in the coming quarters.",
                        author = "Tech Reporter $index",
                        sourceName = "$cat News Daily",
                        urlToImage = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=500", // Coil fallback image
                        publishedAt = sdf.format(Date(baseDate.time - index * 3 * 3600 * 1000)),
                        category = cat,
                        relevanceScore = relevance.first,
                        relevanceLevel = relevance.second,
                        aiSummary = summary.summary,
                        keyPoints = summary.keyPoints,
                        insights = summary.insights,
                        readTimeMin = summary.readTimeMin
                    )
                )
                index++
            }
        }
        return items
    }
}
