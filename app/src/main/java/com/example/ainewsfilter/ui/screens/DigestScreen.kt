package com.example.ainewsfilter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.data.local.ArticleEntity
import com.example.ainewsfilter.data.local.DigestEntity
import com.example.ainewsfilter.ui.components.GlassCard
import com.example.ainewsfilter.ui.components.SectionHeader
import com.example.ainewsfilter.ui.components.ShimmerSkeleton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DigestViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    private val _digest = MutableStateFlow<DigestEntity?>(null)
    val digest: StateFlow<DigestEntity?> = _digest

    private val _digestArticles = MutableStateFlow<List<ArticleEntity>>(emptyList())
    val digestArticles: StateFlow<List<ArticleEntity>> = _digestArticles

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadDailyDigest()
    }

    fun loadDailyDigest() {
        viewModelScope.launch {
            _isLoading.value = true
            val generated = repository.generateDailyDigest()
            _digest.value = generated
            
            val articlesList = mutableListOf<ArticleEntity>()
            for (url in generated.articleUrls) {
                repository.getArticleByUrl(url)?.let { articlesList.add(it) }
            }
            _digestArticles.value = articlesList
            _isLoading.value = false
        }
    }
}

@Composable
fun DigestScreen(
    onNavigateToDetails: (String) -> Unit,
    viewModel: DigestViewModel = hiltViewModel()
) {
    val digest by viewModel.digest.collectAsState()
    val articles by viewModel.digestArticles.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        SectionHeader(title = "AI Daily Digest", modifier = Modifier.padding(top = 16.dp))

        if (isLoading) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerSkeleton(height = 150.dp)
                ShimmerSkeleton(height = 100.dp)
                ShimmerSkeleton(height = 100.dp)
            }
        } else if (digest == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Generating your daily news digest...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Executive Summary Card
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Executive Summary",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Executive AI Briefing",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = digest!!.quickSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Digest Trends (Chips row)
                item {
                    Column {
                        Text(
                            text = "Top Personalized Trends",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(digest!!.trends) { trend ->
                                Box(
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "# $trend",
                                        color = MaterialTheme.colorScheme.tertiary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // List of 5 articles
                item {
                    Text(
                        text = "Top 5 Tailored Articles",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(articles) { article ->
                    RecommendedRow(
                        article = article,
                        onClick = { onNavigateToDetails(article.url) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
