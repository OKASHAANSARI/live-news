package com.example.ainewsfilter.ui.screens
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.data.local.ArticleEntity
import com.example.ainewsfilter.ui.components.CategoryChip
import com.example.ainewsfilter.ui.components.GlassCard
import com.example.ainewsfilter.ui.components.RelevanceBadge
import com.example.ainewsfilter.ui.components.SectionHeader
import com.example.ainewsfilter.ui.components.ShimmerSkeleton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<String>("all")
    val selectedCategory: StateFlow<String> = _selectedCategory

    val userProfile = repository.userProfile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    val articles: StateFlow<List<ArticleEntity>> = combine(
        repository.getCachedArticles(),
        _selectedCategory
    ) { list, category ->
        if (category == "all") list else list.filter { it.category.lowercase() == category.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userInterests = repository.selectedInterests.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()
    )

    init {
        refresh()
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        refresh(category)
    }

    fun refresh(category: String? = null) {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshNews(if (category == "all" || category == "Search") null else category)
            _isRefreshing.value = false
        }
    }
}

@Composable
fun HomeScreen(
    onNavigateToDetails: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val profile by viewModel.userProfile.collectAsState()
    val articles by viewModel.articles.collectAsState()
    val interests by viewModel.userInterests.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()

    val todayDate = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }
    val lastUpdated = remember {

        SimpleDateFormat(

            "HH:mm",

            Locale.getDefault()

        ).format(Date())

    }

    val categories =
        listOf(
            "all",
            "technology",
            "business",
            "sports",
            "health",
            "science",
            "entertainment",
            "politics",
            "ai",
            "space",
            "cybersecurity",
            "programming"
        )


    // Filter sublists
    val trendingArticles = remember(articles) {
        articles.filter { it.relevanceScore >= 60 }.sortedByDescending { it.relevanceScore }
    }
    val recommendedArticles = remember(articles) {
        articles.filter { it.relevanceLevel == "Highly Relevant" || it.relevanceLevel == "Relevant" }
            .sortedByDescending { it.publishedAt }
    }
    val latestArticles = remember(articles) {
        articles.sortedByDescending { it.publishedAt }
    }
    PullToRefreshBox(

        isRefreshing = isRefreshing,

        onRefresh = {

            viewModel.refresh(selectedCategory)

        },

        modifier = Modifier.fillMaxSize()

    ) {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Greeting, Date, and Refresh
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = todayDate,

                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                            Text(

                                text = "Updated: $lastUpdated",

                                style = MaterialTheme.typography.bodySmall,

                                color = MaterialTheme.colorScheme.primary

                            )

                    }

                    IconButton(
                        onClick = { viewModel.refresh(selectedCategory) },
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Feed",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Category Selection Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        CategoryChip(
                            category = cat,
                            isSelected = selectedCategory.lowercase() == cat.lowercase(),
                            onClick = { viewModel.selectCategory(cat) }
                        )
                    }
                }
            }

            if (isRefreshing && articles.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerSkeleton(height = 180.dp)
                        ShimmerSkeleton(height = 100.dp)
                        ShimmerSkeleton(height = 100.dp)
                    }
                }
            } else if (articles.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No articles matching your selection. Try refreshing.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {

                // LIVE NEWS SECTION

                item {

                    SectionHeader(title = "🔥 Live News Categories")

                }

                item {

                    LazyRow(

                        horizontalArrangement = Arrangement.spacedBy(12.dp)

                    ) {

                        items(categories.filter { it != "all" }) { category ->

                            NewsCategoryCard(

                                title = category.replaceFirstChar {

                                    it.uppercase()

                                },

                                onClick = {

                                    viewModel.selectCategory(category)

                                }

                            )

                        }

                    }

                }

                // Trending News (Horizontal Row)



                // Trending News (Horizontal Row)
                if (trendingArticles.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Trending News")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(trendingArticles) { article ->
                                TrendingCard(
                                    article = article,
                                    onClick = { onNavigateToDetails(article.url) }
                                )
                            }
                        }
                    }
                }

                // Recommended News (AI Scored)
                if (recommendedArticles.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Recommended For You")
                    }
                    items(recommendedArticles) { article ->
                        RecommendedRow(
                            article = article,
                            onClick = { onNavigateToDetails(article.url) }
                        )
                    }
                }

                // Latest News
                if (latestArticles.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Latest Updates")
                    }
                    items(latestArticles) { article ->
                        LatestRow(
                            article = article,
                            onClick = { onNavigateToDetails(article.url) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun TrendingCard(article: ArticleEntity, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .width(280.dp)
            .height(220.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = article.urlToImage,
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            RelevanceBadge(relevanceLevel = article.relevanceLevel, score = article.relevanceScore)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = article.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${article.sourceName} • ${article.readTimeMin} min read",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun RecommendedRow(article: ArticleEntity, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                RelevanceBadge(relevanceLevel = article.relevanceLevel, score = article.relevanceScore)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = article.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${article.sourceName} • ${article.readTimeMin} min read",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            AsyncImage(
                model = article.urlToImage,
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}

@Composable
fun LatestRow(article: ArticleEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = article.category.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = article.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${article.sourceName} • Score: ${article.relevanceScore}%",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (article.urlToImage != null) {
                Spacer(modifier = Modifier.width(12.dp))
                AsyncImage(
                    model = article.urlToImage,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }

        }
    }
}
@Composable
fun NewsCategoryCard(

    title: String,

    onClick: () -> Unit

) {

    Card(

        modifier = Modifier

            .width(150.dp)

            .height(90.dp)

            .clickable {

                onClick()

            },

        shape = RoundedCornerShape(16.dp)

    ) {

        Box(

            modifier = Modifier

                .fillMaxSize()

                .padding(16.dp),

            contentAlignment = Alignment.Center

        ) {

            Text(

                text = when (title.lowercase()) {
                    "ai" -> "AI"
                    else -> title.replaceFirstChar { it.uppercase() }
                },

                fontWeight = FontWeight.Bold,

                style = MaterialTheme.typography.titleMedium

            )

        }

    }

}
