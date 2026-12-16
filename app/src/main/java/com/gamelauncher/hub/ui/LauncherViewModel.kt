package com.gamelauncher.hub.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gamelauncher.hub.Game
import com.gamelauncher.hub.data.LauncherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class GameFilter {
    ALL,
    FAVORITES,
    PORTRAIT,
    LANDSCAPE,
    MULTIPLAYER
}

data class LauncherUiState(
    val isLoading: Boolean = true,
    val allGames: List<Game> = emptyList(),
    val filteredGames: List<Game> = emptyList(),
    val recentGames: List<Game> = emptyList(),
    val featuredGame: Game? = null,
    val favorites: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedFilter: GameFilter = GameFilter.ALL,
    val isOnline: Boolean = true,
    val recentWebUrls: List<String> = emptyList(),
    val thumbnails: Map<String, ImageBitmap> = emptyMap()
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            favorites = repository.getFavorites(),
            recentWebUrls = repository.getRecentWebUrls()
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val requestedThumbs = mutableSetOf<String>()

    init {
        loadGames()
        observeNetwork()
    }

    private fun observeNetwork() {
        viewModelScope.launch {
            repository.observeNetworkStatus().collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    private fun loadGames() {
        viewModelScope.launch {
            val games = repository.loadCatalog()
            val recentIds = repository.getRecentGameIds()
            val byId = games.associateBy { it.id }
            val recent = recentIds.mapNotNull { byId[it] }
            val featured = recent.firstOrNull()
                ?: byId["uno"]
                ?: byId["twenty48"]
                ?: games.firstOrNull()

            _uiState.update { current ->
                val next = current.copy(
                    isLoading = false,
                    allGames = games,
                    recentGames = recent,
                    featuredGame = featured
                )
                next.copy(filteredGames = applyFilter(next))
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { current ->
            val next = current.copy(searchQuery = query)
            next.copy(filteredGames = applyFilter(next))
        }
    }

    fun onFilterChange(filter: GameFilter) {
        _uiState.update { current ->
            val next = current.copy(selectedFilter = filter)
            next.copy(filteredGames = applyFilter(next))
        }
    }

    fun toggleFavorite(gameId: String) {
        val updated = repository.toggleFavorite(gameId)
        _uiState.update { current ->
            val next = current.copy(favorites = updated)
            next.copy(filteredGames = applyFilter(next))
        }
    }

    fun onGameLaunched(game: Game) {
        val recentIds = repository.recordPlayedGame(game.id)
        _uiState.update { current ->
            val byId = current.allGames.associateBy { it.id }
            val recent = recentIds.mapNotNull { byId[it] }
            current.copy(
                recentGames = recent,
                featuredGame = recent.firstOrNull() ?: current.featuredGame
            )
        }
    }

    fun onWebUrlLaunched(url: String) {
        val urls = repository.recordWebUrl(url)
        _uiState.update { it.copy(recentWebUrls = urls) }
    }

    fun ensureThumbnailLoaded(game: Game) {
        if (game.thumb == null) return
        if (!requestedThumbs.add(game.id)) return
        viewModelScope.launch {
            val bmp = repository.loadThumbnail(game)
            if (bmp != null) {
                _uiState.update { current ->
                    current.copy(thumbnails = current.thumbnails + (game.id to bmp))
                }
            }
        }
    }

    private fun applyFilter(state: LauncherUiState): List<Game> {
        val needle = state.searchQuery.trim().lowercase(Locale.ROOT)
        return state.allGames.filter { game ->
            val matchesQuery = needle.isEmpty() ||
                game.title.lowercase(Locale.ROOT).contains(needle) ||
                game.id.lowercase(Locale.ROOT).contains(needle)

            val matchesFilter = when (state.selectedFilter) {
                GameFilter.ALL -> true
                GameFilter.FAVORITES -> state.favorites.contains(game.id)
                GameFilter.PORTRAIT -> game.orientation == "portrait"
                GameFilter.LANDSCAPE -> game.orientation == "landscape"
                GameFilter.MULTIPLAYER -> isMultiplayerCandidate(game)
            }
            matchesQuery && matchesFilter
        }
    }

    private fun isMultiplayerCandidate(game: Game): Boolean {
        val hay = "${game.id} ${game.title}".lowercase(Locale.ROOT)
        return hay.contains("multiplayer") ||
            hay.contains("chess") ||
            hay.contains("checkers") ||
            hay.contains("tic_tac_toe") ||
            hay.contains("tic tac toe") ||
            hay.contains("uno") ||
            hay.contains("ludo") ||
            hay.contains("pool") ||
            hay.contains("among")
    }
}
