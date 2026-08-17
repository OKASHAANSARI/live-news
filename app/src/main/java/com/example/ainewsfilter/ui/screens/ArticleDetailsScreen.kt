package com.example.ainewsfilter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.data.local.ArticleEntity
import com.example.ainewsfilter.ui.components.GlassCard
import com.example.ainewsfilter.ui.components.RelevanceBadge
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class ArticleDetailsViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    private val _article = MutableStateFlow<ArticleEntity?>(null)
    val article: StateFlow<ArticleEntity?> = _article

    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked

    private var hasRecordedReading = false

    fun loadArticle(url: String) {
        viewModelScope.launch {
            val fetchedArticle = repository.getArticleByUrl(url) 
                ?: repository.getBookmarkByUrl(url)?.let {
                    // Convert bookmark to article entity
                    ArticleEntity(
                        url = it.url,
                        title = it.title,
                        description = it.description,
                        content = it.content,
                        author = it.author,
                        sourceName = it.sourceName,
                        urlToImage = it.urlToImage,
                        publishedAt = it.publishedAt,
                        category = it.category,
                        relevanceScore = it.relevanceScore,
                        relevanceLevel = it.relevanceLevel,
                        aiSummary = it.aiSummary,
                        keyPoints = it.keyPoints,
                        insights = it.insights,
                        readTimeMin = it.readTimeMin
                    )
                }

            _article.value = fetchedArticle

            if (fetchedArticle != null) {
                // Record reading once
                if (!hasRecordedReading) {
                    repository.recordReading(
                        url = fetchedArticle.url,
                        title = fetchedArticle.title,
                        category = fetchedArticle.category
                    )
                    hasRecordedReading = true
                }

                // Check bookmark status
                repository.isBookmarked(url).collect {
                    _isBookmarked.value = it
                }
            }
        }
    }

    fun toggleBookmark() {
        val currentArticle = _article.value ?: return
        viewModelScope.launch {
            if (_isBookmarked.value) {
                repository.removeBookmark(currentArticle.url)
            } else {
                repository.addBookmark(currentArticle.url)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailsScreen(
    url: String,
    onBack: () -> Unit,
    viewModel: ArticleDetailsViewModel = hiltViewModel()
) {
    // Trigger article load
    LaunchedEffect(url) {
        viewModel.loadArticle(url)
    }

    val article by viewModel.article.collectAsState()
    val isBookmarked by viewModel.isBookmarked.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Article Summary", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleBookmark() }) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Toggle Bookmark",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (article == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val art = article!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Image Header
                if (art.urlToImage != null) {
                    AsyncImage(
                        model = art.urlToImage,
                        contentDescription = art.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Relevance & Metadata
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RelevanceBadge(relevanceLevel = art.relevanceLevel, score = art.relevanceScore)
                        Text(
                            text = "${art.readTimeMin} min read",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Title
                    Text(
                        text = art.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Author & Source
                    Text(
                        text = "By ${art.author ?: "Staff Writer"} • ${art.sourceName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // AI Summary Panel (Glassmorphism card)
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "AI Quick Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = art.aiSummary ?: "Generating summary...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = 22.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Key Points Card
                    if (!art.keyPoints.isNullOrEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Key Takeaways",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            art.keyPoints.forEach { point ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("• ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = point,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Important Insights Card
                    if (!art.insights.isNullOrEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Important Insights",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            art.insights.forEach { insight ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("💡 ", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = insight,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Full Text Section
                    if (art.content != null) {
                        Text(
                            text = "Full Article Content",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = art.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 24.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}
