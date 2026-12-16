package com.gamelauncher.hub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gamelauncher.hub.Game
import com.gamelauncher.hub.R
import com.gamelauncher.hub.ui.theme.ArcadeBg
import com.gamelauncher.hub.ui.theme.ArcadeBorder
import com.gamelauncher.hub.ui.theme.ArcadeCard
import com.gamelauncher.hub.ui.theme.ArcadeCyan
import com.gamelauncher.hub.ui.theme.ArcadeIndigo
import com.gamelauncher.hub.ui.theme.ArcadeTextPrimary
import com.gamelauncher.hub.ui.theme.ArcadeTextSecondary

@Composable
fun LauncherScreen(
    state: LauncherUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (GameFilter) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onLoadThumbnail: (Game) -> Unit,
    onLaunchGame: (Game) -> Unit,
    onLaunchWebUrl: (String) -> Unit
) {
    var showWebDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ArcadeBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF101526),
                            ArcadeBg,
                            Color(0xFF080A10)
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ArcadeCyan)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1100.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LauncherHeader(
                            totalGames = state.allGames.size,
                            isOnline = state.isOnline,
                            onOpenWebDialog = { showWebDialog = true }
                        )
                    }

                    val hero = state.featuredGame
                    if (hero != null && state.searchQuery.isBlank() && state.selectedFilter == GameFilter.ALL) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val isContinue = state.recentGames.isNotEmpty()
                            HeroSpotlightCard(
                                game = hero,
                                isContinue = isContinue,
                                thumbnail = state.thumbnails[hero.id],
                                onPlayClick = { onLaunchGame(hero) }
                            )
                        }
                    }

                    if (state.recentGames.size > 1 && state.searchQuery.isBlank() && state.selectedFilter == GameFilter.ALL) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = stringResource(R.string.recent_games),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ArcadeTextPrimary
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(state.recentGames, key = { "recent_${it.id}" }) { recent ->
                                        RecentGameChip(
                                            game = recent,
                                            thumbnail = state.thumbnails[recent.id],
                                            onLoadThumbnail = { onLoadThumbnail(recent) },
                                            onClick = { onLaunchGame(recent) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.search_games_hint, state.allGames.size),
                                        color = ArcadeTextSecondary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = ArcadeCyan
                                    )
                                },
                                trailingIcon = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchQueryChange("") },
                                            modifier = Modifier.testTag("clear_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                                tint = ArcadeTextSecondary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ArcadeCard,
                                    unfocusedContainerColor = ArcadeCard,
                                    focusedBorderColor = ArcadeCyan,
                                    unfocusedBorderColor = ArcadeBorder,
                                    focusedTextColor = ArcadeTextPrimary,
                                    unfocusedTextColor = ArcadeTextPrimary,
                                    cursorColor = ArcadeCyan
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input")
                            )

                            FilterChipRow(
                                selectedFilter = state.selectedFilter,
                                onFilterChange = onFilterChange
                            )
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.all_games),
                                style = MaterialTheme.typography.titleLarge,
                                color = ArcadeTextPrimary
                            )
                            Text(
                                text = "${state.filteredGames.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcadeCyan
                            )
                        }
                    }

                    if (state.filteredGames.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyGamesState(
                                onReset = {
                                    onSearchQueryChange("")
                                    onFilterChange(GameFilter.ALL)
                                }
                            )
                        }
                    } else {
                        items(state.filteredGames, key = { it.id }) { game ->
                            GameGridCard(
                                game = game,
                                thumbnail = state.thumbnails[game.id],
                                isFavorite = state.favorites.contains(game.id),
                                onLoadThumbnail = { onLoadThumbnail(game) },
                                onToggleFavorite = { onToggleFavorite(game.id) },
                                onClick = { onLaunchGame(game) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWebDialog) {
        OpenWebGameDialog(
            isOnline = state.isOnline,
            recentUrls = state.recentWebUrls,
            onDismiss = { showWebDialog = false },
            onLaunchUrl = { url ->
                showWebDialog = false
                onLaunchWebUrl(url)
            }
        )
    }
}

@Composable
private fun LauncherHeader(
    totalGames: Int,
    isOnline: Boolean,
    onOpenWebDialog: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArcadeIndigo.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, ArcadeIndigo.copy(alpha = 0.45f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = ArcadeCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeTextPrimary
                )
                Text(
                    text = "$totalGames games",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArcadeTextSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NetworkStatusPill(
                isOnline = isOnline,
                onClick = onOpenWebDialog
            )
            IconButton(
                onClick = onOpenWebDialog,
                modifier = Modifier.testTag("open_web_url_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = stringResource(R.string.open_web_game),
                    tint = ArcadeCyan
                )
            }
        }
    }
}

@Composable
private fun FilterChipRow(
    selectedFilter: GameFilter,
    onFilterChange: (GameFilter) -> Unit
) {
    val items = listOf(
        GameFilter.ALL to stringResource(R.string.filter_all),
        GameFilter.FAVORITES to stringResource(R.string.filter_favorites),
        GameFilter.PORTRAIT to stringResource(R.string.filter_portrait),
        GameFilter.LANDSCAPE to stringResource(R.string.filter_landscape),
        GameFilter.MULTIPLAYER to stringResource(R.string.filter_multiplayer)
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.first.name }) { (filter, label) ->
            val selected = filter == selectedFilter
            FilterChip(
                selected = selected,
                onClick = { onFilterChange(filter) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = ArcadeCard,
                    labelColor = ArcadeTextSecondary,
                    selectedContainerColor = ArcadeCyan.copy(alpha = 0.2f),
                    selectedLabelColor = ArcadeCyan
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = ArcadeBorder,
                    selectedBorderColor = ArcadeCyan.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("filter_${filter.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun EmptyGamesState(onReset: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(20.dp),
        color = ArcadeCard,
        border = BorderStroke(1.dp, ArcadeBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = ArcadeTextSecondary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = stringResource(R.string.empty_games_title),
                style = MaterialTheme.typography.titleLarge,
                color = ArcadeTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_games_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ArcadeTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onReset,
                border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.5f)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.filter_all), color = ArcadeCyan)
            }
        }
    }
}
