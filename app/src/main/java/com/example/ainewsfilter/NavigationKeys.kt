package com.example.ainewsfilter

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Onboarding : NavKey
@Serializable data object Main : NavKey
@Serializable data class ArticleDetails(val url: String) : NavKey

