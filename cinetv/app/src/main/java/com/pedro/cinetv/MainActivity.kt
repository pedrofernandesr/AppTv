package com.pedro.cinetv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.pedro.cinetv.data.model.TmdbItem
import com.pedro.cinetv.ui.screens.details.DetailsScreen
import com.pedro.cinetv.ui.screens.home.HomeScreen
import com.pedro.cinetv.ui.screens.player.PlayerScreen
import com.pedro.cinetv.ui.screens.search.SearchScreen
import com.pedro.cinetv.ui.theme.CineTvTheme
import com.pedro.cinetv.ui.theme.NeoColors

sealed class Screen {
    object Home : Screen()
    data class Details(val item: TmdbItem) : Screen()
    data class Player(
        val item: TmdbItem,
        val season: Int = 1,
        val episode: Int = 1,
        val episodeTitle: String? = null,
        val startFromBeginning: Boolean = false,
        val totalEpisodesInSeason: Int? = null
    ) : Screen()
    object Search : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CineTvTheme {
                Surface(
                    color = NeoColors.Bg,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val backStack = remember { mutableStateListOf<Screen>(Screen.Home) }
                    val currentScreen = backStack.lastOrNull() ?: Screen.Home

                    fun navigateTo(screen: Screen) {
                        backStack.add(screen)
                    }

                    fun popBack() {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }

                    // D-Pad Back Handler para telas acima da Home
                    BackHandler(enabled = backStack.size > 1) {
                        popBack()
                    }

                    when (val screen = currentScreen) {
                        is Screen.Home -> {
                            HomeScreen(
                                onItemSelected = { item ->
                                    navigateTo(Screen.Details(item))
                                },
                                onPlayVideo = { item, season, episode ->
                                    val isTvItem = item.isTv || season > 0
                                    val resolvedItem = if (isTvItem && item.mediaType != "tv") {
                                        item.copy(mediaType = "tv")
                                    } else {
                                        item
                                    }
                                    navigateTo(
                                        Screen.Player(
                                            item = resolvedItem,
                                            season = season,
                                            episode = episode
                                        )
                                    )
                                },
                                onSearchClicked = {
                                    navigateTo(Screen.Search)
                                },
                                onExitApp = {
                                    finishAndRemoveTask()
                                }
                            )
                        }
                        is Screen.Details -> {
                            DetailsScreen(
                                item = screen.item,
                                onBackClicked = { popBack() },
                                onPlayVideo = { season, episode, title, startFromBeginning, totalEpisodesInSeason ->
                                    val isTvItem = screen.item.isTv || season > 0
                                    val resolvedItem = if (isTvItem && screen.item.mediaType != "tv") {
                                        screen.item.copy(mediaType = "tv")
                                    } else {
                                        screen.item
                                    }
                                    navigateTo(
                                        Screen.Player(
                                            item = resolvedItem,
                                            season = season,
                                            episode = episode,
                                            episodeTitle = title,
                                            startFromBeginning = startFromBeginning,
                                            totalEpisodesInSeason = totalEpisodesInSeason
                                        )
                                    )
                                }
                            )
                        }
                        is Screen.Player -> {
                            PlayerScreen(
                                item = screen.item,
                                season = screen.season,
                                episode = screen.episode,
                                episodeTitle = screen.episodeTitle,
                                startFromBeginning = screen.startFromBeginning,
                                totalEpisodesInSeason = screen.totalEpisodesInSeason,
                                onPlayNextEpisode = { nextSeason, nextEpisode ->
                                    if (backStack.isNotEmpty()) {
                                        backStack[backStack.lastIndex] = Screen.Player(
                                            item = screen.item,
                                            season = nextSeason,
                                            episode = nextEpisode,
                                            totalEpisodesInSeason = screen.totalEpisodesInSeason
                                        )
                                    }
                                },
                                onBackClicked = { popBack() }
                            )
                        }
                        is Screen.Search -> {
                            SearchScreen(
                                onItemSelected = { item ->
                                    navigateTo(Screen.Details(item))
                                },
                                onBackClicked = { popBack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
