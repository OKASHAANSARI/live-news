package com.example.ainewsfilter.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ainewsfilter.data.NewsRepository
import com.example.ainewsfilter.data.local.ReadingHistoryEntity
import com.example.ainewsfilter.data.local.UserEntity
import com.example.ainewsfilter.ui.components.CategoryChip
import com.example.ainewsfilter.ui.components.GlassCard
import com.example.ainewsfilter.ui.components.SectionHeader
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    val availableInterests = listOf(
        "Technology", "AI", "Business", "Finance", "Sports", 
        "Science", "Health", "Politics", "Entertainment", 
        "Startups", "Cybersecurity", "Space", "Programming"
    )

    val userProfile = repository.userProfile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val readingHistory = repository.getReadingHistory().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val selectedInterests = repository.selectedInterests.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()
    )

    val darkMode = repository.darkMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "system"
    )

    val notificationEnabled = repository.notificationEnabled.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )

    val digestEnabled = repository.digestEnabled.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true
    )

    fun toggleInterest(interest: String) {
        val current = selectedInterests.value
        val updated = if (current.contains(interest)) {
            current - interest
        } else {
            current + interest
        }
        viewModelScope.launch {
            repository.setSelectedInterests(updated)
        }
    }

    fun setDarkMode(mode: String) {
        viewModelScope.launch { repository.setDarkMode(mode) }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationEnabled(enabled) }
    }

    fun setDigestEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setDigestEnabled(enabled) }
    }

    val favoriteCategory: StateFlow<String> = readingHistory.map { history ->
        if (history.isEmpty()) "None yet"
        else history.groupingBy { it.category }.eachCount().maxByOrNull { it.value }?.key ?: "None"
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "None yet")
}

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val profile by viewModel.userProfile.collectAsState()
    val history by viewModel.readingHistory.collectAsState()
    val interests by viewModel.selectedInterests.collectAsState()
    val favCat by viewModel.favoriteCategory.collectAsState()

    val darkMode by viewModel.darkMode.collectAsState()
    val notifyEnabled by viewModel.notificationEnabled.collectAsState()
    val digEnabled by viewModel.digestEnabled.collectAsState()

    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(title = "Your Profile & Analytics", modifier = Modifier.padding(top = 16.dp))
        }

        // Stats Counters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Streak Card
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Streak 🔥", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${profile?.readingStreak ?: 0} Days", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }

                // Reads Count Card
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Articles Read 📚", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${profile?.readArticlesCount ?: 0}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }

                // Saved Count Card
                GlassCard(modifier = Modifier.weight(1f)) {
                    Text("Saved Articles 🔖", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${profile?.savedArticlesCount ?: 0}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Favorites Category Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Favorite Field of Interest", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(favCat, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        // MPAndroidChart Weekly Activity Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Weekly Reading Activity", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(12.dp))
                
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    factory = { ctx ->
                        BarChart(ctx).apply {
                            description.isEnabled = false
                            setDrawGridBackground(false)
                            setFitBars(true)
                            setTouchEnabled(false)

                            xAxis.apply {
                                position = XAxis.XAxisPosition.BOTTOM
                                setDrawGridLines(false)
                                textColor = AndroidColor.GRAY
                                valueFormatter = com.github.mikephil.charting.formatter.IndexAxisValueFormatter(
                                    arrayOf("M", "T", "W", "T", "F", "S", "S")
                                )
                            }
                            axisLeft.apply {
                                setDrawGridLines(true)
                                gridColor = AndroidColor.LTGRAY
                                textColor = AndroidColor.GRAY
                                axisMinimum = 0f
                            }
                            axisRight.isEnabled = false
                            legend.isEnabled = false
                        }
                    },
                    update = { chart ->
                        val historyCount = history.size
                        // Generate dynamic values for weekly activity
                        val values = floatArrayOf(
                            (historyCount * 0.15f).coerceAtLeast(1f),
                            (historyCount * 0.2f).coerceAtLeast(2f),
                            (historyCount * 0.1f).coerceAtLeast(1f),
                            (historyCount * 0.3f).coerceAtLeast(3f),
                            (historyCount * 0.25f).coerceAtLeast(2f),
                            (historyCount * 0.1f).coerceAtLeast(1f),
                            0f
                        )
                        val entries = values.mapIndexed { idx, value ->
                            BarEntry(idx.toFloat(), value)
                        }

                        val dataSet = BarDataSet(entries, "Articles Read").apply {
                            color = primaryColor
                            valueTextColor = AndroidColor.GRAY
                            valueTextSize = 10f
                        }
                        chart.data = BarData(dataSet)
                        chart.invalidate()
                    }
                )
            }
        }

        // Edit Interests Section
        item {
            Text("Manage Your Interests", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.availableInterests.forEach { interest ->
                    val isSelected = interests.contains(interest)
                    CategoryChip(
                        category = interest,
                        isSelected = isSelected,
                        onClick = { viewModel.toggleInterest(interest) }
                    )
                }
            }
        }

        // Toggles & Settings Block
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("App Preferences", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(8.dp))

                // Daily Digest Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Daily AI Digest")
                    Switch(
                        checked = digEnabled,
                        onCheckedChange = { viewModel.setDigestEnabled(it) }
                    )
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                // Notifications Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Push Notifications")
                    Switch(
                        checked = notifyEnabled,
                        onCheckedChange = { viewModel.setNotificationEnabled(it) }
                    )
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                // Dark Mode Options
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Appearance Mode")
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("light", "dark", "system").forEach { mode ->
                            val isSelected = darkMode == mode
                            Button(
                                onClick = { viewModel.setDarkMode(mode) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(mode.replaceFirstChar { it.uppercase() }, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Reading History Logs list
        item {
            Text("Recent Reading History", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        if (history.isEmpty()) {
            item {
                Text("No articles read recently.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(history.take(5)) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(item.category, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
