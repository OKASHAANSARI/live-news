package com.example.ainewsfilter

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.ui.screens.ArticleDetailsScreen
import com.example.ainewsfilter.ui.screens.OnboardingScreen
import com.example.ainewsfilter.ui.screens.TabContainerScreen

@Composable
fun MainNavigation(newsRepository: NewsRepository) {
    val onboardingCompleted by newsRepository.onboardingCompleted.collectAsState(initial = null)

    if (onboardingCompleted == null) {
        // Splash Loading State
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val startKey = if (onboardingCompleted == true) Main else Onboarding
    val backStack = rememberNavBackStack(startKey)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Onboarding> {
                OnboardingScreen(
                    onComplete = {
                        backStack.add(Main)
                        backStack.remove(Onboarding)
                    }
                )
            }
            entry<Main> {
                TabContainerScreen(
                    onNavigateToDetails = { url ->
                        backStack.add(ArticleDetails(url))
                    }
                )
            }
            entry<ArticleDetails> { key ->
                ArticleDetailsScreen(
                    url = key.url,
                    onBack = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}
