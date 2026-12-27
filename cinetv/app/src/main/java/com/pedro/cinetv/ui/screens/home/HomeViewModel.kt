package com.pedro.cinetv.ui.screens.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedro.cinetv.data.api.TmdbRepository
import com.pedro.cinetv.data.model.TmdbItem
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val featured: TmdbItem? = null,
    val trending: List<TmdbItem> = emptyList(),
    val popularMovies: List<TmdbItem> = emptyList(),
    val popularSeries: List<TmdbItem> = emptyList(),
    val nowPlaying: List<TmdbItem> = emptyList(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repository: TmdbRepository = TmdbRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Memória de rolagem e posição: mantém a posição exata das fileiras quando o usuário entra e volta de um filme
    val listState = LazyListState()
    val trendingRowState = LazyListState()
    val popularMoviesRowState = LazyListState()
    val popularSeriesRowState = LazyListState()
    val nowPlayingRowState = LazyListState()

    var lastFocusedItemId: Int? = null

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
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
                _uiState.value = HomeUiState(
                    isLoading = false,
                    errorMessage = e.localizedMessage ?: "Não foi possível carregar o catálogo"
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
