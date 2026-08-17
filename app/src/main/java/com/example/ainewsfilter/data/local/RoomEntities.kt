package com.example.ainewsfilter.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String = "current_user",
    val name: String,
    val interests: List<String>,
    val readingStreak: Int = 0,
    val lastReadDate: Long = 0L,
    val readArticlesCount: Int = 0,
    val savedArticlesCount: Int = 0
)

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val url: String,
    val title: String,
    val description: String?,
    val content: String?,
    val author: String?,
    val sourceName: String,
    val urlToImage: String?,
    val publishedAt: String,
    val category: String,
    val relevanceScore: Int,
    val relevanceLevel: String, // "Highly Relevant", "Relevant", "Low Relevance"
    val aiSummary: String?,
    val keyPoints: List<String>?,
    val insights: List<String>?,
    val readTimeMin: Int = 2
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val url: String,
    val title: String,
    val description: String?,
    val content: String?,
    val author: String?,
    val sourceName: String,
    val urlToImage: String?,
    val publishedAt: String,
    val category: String,
    val relevanceScore: Int,
    val relevanceLevel: String,
    val aiSummary: String?,
    val keyPoints: List<String>?,
    val insights: List<String>?,
    val readTimeMin: Int = 2,
    val bookmarkedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "digests")
data class DigestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val articleUrls: List<String>,
    val trends: List<String>,
    val quickSummary: String
)

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val articleUrl: String,
    val title: String,
    val category: String,
    val readAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "preferences")
data class PreferenceEntity(
    @PrimaryKey val key: String,
    val value: String
)

class RoomConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return gson.toJson(value ?: emptyList<String>())
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrEmpty()) return emptyList()
        val listType = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, listType) ?: emptyList()
    }
}
