package com.example.ainewsfilter.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

enum class NewsTab { Home, Explore, Saved, Digest, Profile }

@Composable
fun TabContainerScreen(
    onNavigateToDetails: (String) -> Unit
) {
    var currentTab by remember { mutableStateOf(NewsTab.Home) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    selected = currentTab == NewsTab.Home,
                    onClick = { currentTab = NewsTab.Home }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Search, contentDescription = "Explore") },
                    label = { Text("Explore") },
                    selected = currentTab == NewsTab.Explore,
                    onClick = { currentTab = NewsTab.Explore }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Saved") },
                    label = { Text("Saved") },
                    selected = currentTab == NewsTab.Saved,
                    onClick = { currentTab = NewsTab.Saved }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Star, contentDescription = "Digest") },
                    label = { Text("Digest") },
                    selected = currentTab == NewsTab.Digest,
                    onClick = { currentTab = NewsTab.Digest }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") },
                    selected = currentTab == NewsTab.Profile,
                    onClick = { currentTab = NewsTab.Profile }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                NewsTab.Home -> HomeScreen(onNavigateToDetails = onNavigateToDetails)
                NewsTab.Explore -> ExploreScreen(onNavigateToDetails = onNavigateToDetails)
                NewsTab.Saved -> SavedScreen(onNavigateToDetails = onNavigateToDetails)
                NewsTab.Digest -> DigestScreen(onNavigateToDetails = onNavigateToDetails)
                NewsTab.Profile -> ProfileScreen()
            }
        }
    }
}
