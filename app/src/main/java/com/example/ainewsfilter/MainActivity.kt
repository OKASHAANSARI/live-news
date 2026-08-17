package com.example.ainewsfilter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.theme.AINewsFilterTheme
import com.example.ainewsfilter.worker.DigestWorker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var newsRepository: NewsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge content display
        enableEdgeToEdge()

        // Schedule the WorkManager Worker for daily digest generation
        DigestWorker.schedule(applicationContext)

        setContent {
            val darkModeState by newsRepository.darkMode.collectAsState(initial = "system")
            val isDark = when (darkModeState) {
                "dark" -> true
                "light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            AINewsFilterTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavigation(newsRepository)
                }
            }
        }
    }
}
