package com.example.ainewsfilter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.SkipQueryVerification

@Database(
    entities = [
        UserEntity::class,
        ArticleEntity::class,
        BookmarkEntity::class,
        DigestEntity::class,
        ReadingHistoryEntity::class,
        PreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
@SkipQueryVerification
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun articleDao(): ArticleDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun digestDao(): DigestDao
    abstract fun readingHistoryDao(): ReadingHistoryDao
    abstract fun preferenceDao(): PreferenceDao
}
