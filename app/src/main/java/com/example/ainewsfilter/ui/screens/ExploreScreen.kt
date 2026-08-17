package com.example.ainewsfilter.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.data.local.ArticleEntity
import com.example.ainewsfilter.ui.components.CategoryChip
import com.example.ainewsfilter.ui.components.SectionHeader
import com.example.ainewsfilter.ui.components.ShimmerSkeleton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _selectedTopic = MutableStateFlow("")
    val selectedTopic: StateFlow<String> = _selectedTopic

    private val _searchResults = MutableStateFlow<List<ArticleEntity>>(emptyList())
    val searchResults: StateFlow<List<ArticleEntity>> = _searchResults

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    val quickTopics = listOf("Generative AI", "Cybersecurity", "Autonomous Vehicles", "Quantum Computing", "Venture Capital", "Moon Missions")

    init {
        // Initial search to fill explore screen
        performSearch("technology")
    }

    fun onQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectTopic(topic: String) {
        _selectedTopic.value = topic
        _searchQuery.value = topic
        performSearch(topic)
    }

    fun performSearch(query: String? = null) {
        val q = query ?: _searchQuery.value
        if (q.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            repository.searchNews(q)
                .collect { results ->
                    _searchResults.value = results.sortedByDescending { it.relevanceScore }
                    _isLoading.value = false
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onNavigateToDetails: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedTopic by viewModel.selectedTopic.collectAsState()
    
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        SectionHeader(title = "Explore News", modifier = Modifier.padding(top = 16.dp))

        // Search Bar Text Field
        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.onQueryChange(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search keywords, authors, topics...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    viewModel.performSearch()
                    keyboardController?.hide()
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Search Topics
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(viewModel.quickTopics) { topic ->
                CategoryChip(
                    category = topic,
                    isSelected = selectedTopic == topic,
                    onClick = { viewModel.selectTopic(topic) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Results List
        if (isLoading) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerSkeleton(height = 100.dp)
                ShimmerSkeleton(height = 100.dp)
                ShimmerSkeleton(height = 100.dp)
            }
        } else if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No results found. Search for a different keyword.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results) { article ->
                    RecommendedRow(
                        article = article,
                        onClick = { onNavigateToDetails(article.url) }
                    )
                }
            }
        }
    }
}
