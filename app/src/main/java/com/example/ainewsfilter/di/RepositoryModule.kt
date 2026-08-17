package com.example.ainewsfilter.di

import com.example.ainewsfilter.data.DefaultNewsRepository
import com.example.ainewsfilter.data.NewsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindNewsRepository(
        defaultNewsRepository: DefaultNewsRepository
    ): NewsRepository
}
