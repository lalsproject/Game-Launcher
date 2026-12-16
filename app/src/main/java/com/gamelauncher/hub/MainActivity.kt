package com.gamelauncher.hub

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamelauncher.hub.ui.LauncherScreen
import com.gamelauncher.hub.ui.LauncherViewModel
import com.gamelauncher.hub.ui.theme.GameLauncherTheme

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            GameLauncherTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                LauncherScreen(
                    state = state,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onFilterChange = viewModel::onFilterChange,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onLoadThumbnail = viewModel::ensureThumbnailLoaded,
                    onLaunchGame = { game ->
                        viewModel.onGameLaunched(game)
                        val intent = Intent(this, GameActivity::class.java).apply {
                            putExtra(GameActivity.EXTRA_ID, game.id)
                            putExtra(GameActivity.EXTRA_TITLE, game.title)
                            putExtra(GameActivity.EXTRA_ORIENTATION, game.orientation)
                        }
                        startActivity(intent)
                    },
                    onLaunchWebUrl = { url ->
                        viewModel.onWebUrlLaunched(url)
                        val intent = Intent(this, GameActivity::class.java).apply {
                            putExtra(GameActivity.EXTRA_URL, url)
                            putExtra(GameActivity.EXTRA_TITLE, url)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }
}
