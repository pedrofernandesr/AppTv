package com.pedro.cinetv.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedro.cinetv.R
import com.pedro.cinetv.data.api.TmdbRepository
import com.pedro.cinetv.data.model.TmdbItem
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

data class HomeUiState(
    val isLoading: Boolean = true,
    val featured: TmdbItem? = null,
    val trending: List<TmdbItem> = emptyList(),
    val popularMovies: List<TmdbItem> = emptyList(),
    val popularSeries: List<TmdbItem> = emptyList(),
    val nowPlaying: List<TmdbItem> = emptyList(),
    @StringRes val errorMessageRes: Int? = null
)

class HomeViewModel(
    private val repository: TmdbRepository = TmdbRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Memória de rolagem, filtro e foco: preserva estado ao retornar de Detalhes, Player ou Busca
    val listState = LazyListState()
    val continueWatchingRowState = LazyListState()
    val trendingRowState = LazyListState()
    val popularMoviesRowState = LazyListState()
    val popularSeriesRowState = LazyListState()
    val nowPlayingRowState = LazyListState()

    var activeFilter by mutableStateOf("INICIO")
    var isBannerFocused by mutableStateOf(true)
    var lastFocusedItemId: Int? = null
    var lastFocusedCardKey: String? = null

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessageRes = null)
            try {
                val (trending, movies, series, nowPlaying) = coroutineScope {
                    val trendingDef = async { repository.getTrending() }
                    val moviesDef = async { repository.getPopularMovies() }
                    val seriesDef = async { repository.getPopularTv() }
                    val nowPlayingDef = async { repository.getNowPlaying() }
                    CatalogResult(
                        trending = trendingDef.await(),
                        movies = moviesDef.await(),
                        series = seriesDef.await(),
                        nowPlaying = nowPlayingDef.await()
                    )
                }

                _uiState.value = HomeUiState(
                    isLoading = false,
                    featured = trending.firstOrNull(),
                    trending = trending,
                    popularMovies = movies,
                    popularSeries = series,
                    nowPlaying = nowPlaying
                )
            } catch (e: Exception) {
                val friendlyError = when (e) {
                    is IOException -> R.string.home_error_network
                    else -> R.string.home_error_generic
                }
                _uiState.value = HomeUiState(
                    isLoading = false,
                    errorMessageRes = friendlyError
                )
            }
        }
    }

    fun updateFeatured(item: TmdbItem) {
        _uiState.value = _uiState.value.copy(featured = item)
    }

    private data class CatalogResult(
        val trending: List<TmdbItem>,
        val movies: List<TmdbItem>,
        val series: List<TmdbItem>,
        val nowPlaying: List<TmdbItem>
    )
}
