package com.pedro.cinetv.ui.screens.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pedro.cinetv.data.local.PlaybackHistoryManager
import com.pedro.cinetv.data.model.TmdbItem
import com.pedro.cinetv.ui.components.*
import com.pedro.cinetv.ui.theme.NeoColors
import com.pedro.cinetv.ui.theme.NeoDimens
import com.pedro.cinetv.ui.theme.NeoMotion
import com.pedro.cinetv.ui.theme.NeoType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onItemSelected: (TmdbItem) -> Unit,
    onPlayVideo: (TmdbItem, season: Int, episode: Int) -> Unit,
    onSearchClicked: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()
    val playButtonFocusRequester = remember { FocusRequester() }
    val continueWatchingRowState = rememberLazyListState()

    var isBannerFocused by remember { mutableStateOf(true) }
    var activeFilter by remember { mutableStateOf("INICIO") }

    // Lista reativa de Continuar assistindo: recarrega sempre que a tela é apresentada
    var continueWatching by remember {
        mutableStateOf(PlaybackHistoryManager.getContinueWatchingList(context))
    }

    LaunchedEffect(Unit) {
        continueWatching = PlaybackHistoryManager.getContinueWatchingList(context)
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            continueWatching = PlaybackHistoryManager.getContinueWatchingList(context)
        }
    }

    val currentFeatured = remember(state.featured, activeFilter, state.popularMovies, state.popularSeries) {
        when (activeFilter) {
            "FILMES" -> state.popularMovies.firstOrNull() ?: state.featured
            "SERIES" -> state.popularSeries.firstOrNull() ?: state.featured
            else -> state.featured
        }
    }

    // Foco padrão automático no botão principal apenas na abertura inicial da tela
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading && !hasRequestedInitialFocus && currentFeatured != null) {
            hasRequestedInitialFocus = true
            delay(200)
            try {
                playButtonFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    // Garante que ao recolher ou expandir o banner, a posição da lista permaneça
    // perfeitamente sincronizada em (0, 0), mantendo o título da primeira seção totalmente visível
    LaunchedEffect(isBannerFocused) {
        delay(40)
        viewModel.listState.scrollToItem(0, 0)
        delay(140)
        viewModel.listState.scrollToItem(0, 0)
    }

    val bannerHeight by animateDpAsState(
        targetValue = if (isBannerFocused) 390.dp else 80.dp,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "bannerHeight"
    )

    if (state.isLoading) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(NeoColors.Bg)
        ) {
            val cardShape = RoundedCornerShape(NeoDimens.RadiusLg)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(cardShape)
                    .background(NeoColors.Surface, cardShape)
                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, cardShape)
                    .padding(horizontal = 36.dp, vertical = 28.dp)
            ) {
                CircularProgressIndicator(color = NeoColors.Accent)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Carregando catálogo...",
                    style = NeoType.Body,
                    color = NeoColors.TextSecondary
                )
            }
        }
        return
    }

    if (state.errorMessage != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(NeoColors.Bg)
        ) {
            val cardShape = RoundedCornerShape(NeoDimens.RadiusLg)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(cardShape)
                    .background(NeoColors.Surface, cardShape)
                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, cardShape)
                    .padding(horizontal = 36.dp, vertical = 28.dp)
            ) {
                Text(
                    text = state.errorMessage!!,
                    style = NeoType.Section,
                    color = NeoColors.Red
                )
                Spacer(modifier = Modifier.height(18.dp))
                NeoButton(
                    text = "Tentar novamente",
                    onClick = { viewModel.loadCatalog() },
                    variant = NeoButtonVariant.Primary
                )
            }
        }
        return
    }

    val filteredWatching = when (activeFilter) {
        "FILMES" -> continueWatching.filter { !it.isTv }
        "SERIES" -> continueWatching.filter { it.isTv }
        else -> continueWatching
    }
    val hasContinueWatching = filteredWatching.isNotEmpty()
    val isFirstCatalogRow = !hasContinueWatching

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Bg)
    ) {
        // 1 & 2. HEADER DINÂMICO FIXO NO TOPO: HERO BANNER QUE RECOLHE/EXPANDE COM O FOCO
        // Fica fora da LazyColumn para garantir que a tela e o banner nunca fiquem cortados ou desincronizados
        if (currentFeatured != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bannerHeight)
            ) {
                // Imagem de Backdrop do Banner
                val heroRequest = remember(currentFeatured.fullBackdropUrl) {
                    ImageRequest.Builder(context)
                        .data(currentFeatured.fullBackdropUrl)
                        .size(960, 540)
                        .build()
                }
                AsyncImage(
                    model = heroRequest,
                    contentDescription = currentFeatured.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = if (isBannerFocused) 1f else 0.2f
                        }
                )

                // Scrim vertical cinematográfico
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = if (isBannerFocused) {
                                    arrayOf(
                                        0.0f to NeoColors.Bg.copy(alpha = 0.78f),
                                        0.20f to NeoColors.Bg.copy(alpha = 0.28f),
                                        0.45f to Color.Transparent,
                                        0.72f to NeoColors.Bg.copy(alpha = 0.68f),
                                        1.0f to NeoColors.Bg
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to NeoColors.Bg.copy(alpha = 0.90f),
                                        1.0f to NeoColors.Bg
                                    )
                                }
                            )
                        )
                )

                // Scrim horizontal sutil à esquerda para legibilidade máxima do texto hero
                if (isBannerFocused) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to NeoColors.Bg.copy(alpha = 0.86f),
                                        0.42f to NeoColors.Bg.copy(alpha = 0.45f),
                                        0.75f to Color.Transparent,
                                        1.0f to Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // BARRA SUPERIOR DE NAVEGAÇÃO
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = NeoDimens.SafeH, vertical = 14.dp)
                        .onFocusChanged {
                            if (it.hasFocus) {
                                isBannerFocused = true
                                coroutineScope.launch {
                                    viewModel.listState.animateScrollToItem(0)
                                }
                            }
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        CineTvBrandMark()

                        // Quando recolhido, exibe o título em destaque sutilmente ao lado
                        if (!isBannerFocused) {
                            Text(
                                text = "Em destaque · ${currentFeatured.displayTitle}",
                                style = NeoType.Badge,
                                color = NeoColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 360.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoPillButton(
                            text = "Início",
                            isSelected = (activeFilter == "INICIO"),
                            onClick = { activeFilter = "INICIO" },
                            modifier = Modifier.focusProperties { down = playButtonFocusRequester }
                        )
                        NeoPillButton(
                            text = "Filmes",
                            isSelected = (activeFilter == "FILMES"),
                            onClick = { activeFilter = "FILMES" },
                            modifier = Modifier.focusProperties { down = playButtonFocusRequester }
                        )
                        NeoPillButton(
                            text = "Séries",
                            isSelected = (activeFilter == "SERIES"),
                            onClick = { activeFilter = "SERIES" },
                            modifier = Modifier.focusProperties { down = playButtonFocusRequester }
                        )
                        NeoIconButton(
                            icon = Icons.Filled.Search,
                            contentDescription = "Buscar",
                            onClick = onSearchClicked,
                            buttonSize = 40.dp,
                            modifier = Modifier.focusProperties { down = playButtonFocusRequester }
                        )
                    }
                }

                // CONTEÚDO DO HERO (TÍTULO, METADADOS E AÇÕES)
                // Totalmente visível quando expandido; mantém botões focáveis para o D-pad quando recolhido
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = NeoDimens.SafeH, vertical = if (isBannerFocused) 18.dp else 4.dp)
                        .widthIn(max = 660.dp)
                        .graphicsLayer {
                            alpha = if (isBannerFocused) 1f else 0.001f
                        }
                ) {
                    if (isBannerFocused) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (currentFeatured.year.isNotBlank()) {
                                NeoBadge(text = currentFeatured.year)
                            }
                            NeoBadge(text = if (currentFeatured.isTv) "Série" else "Filme")
                            if (currentFeatured.voteAverage > 0) {
                                NeoRatingBar(voteAverage = currentFeatured.voteAverage)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = currentFeatured.displayTitle,
                            style = NeoType.Hero,
                            color = NeoColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = currentFeatured.overview,
                            style = NeoType.Body,
                            color = NeoColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    // Ações Diretas: Assistir Agora e Detalhes
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.onFocusChanged {
                            if (it.hasFocus) {
                                isBannerFocused = true
                                coroutineScope.launch {
                                    viewModel.listState.animateScrollToItem(0)
                                }
                            }
                        }
                    ) {
                        NeoButton(
                            text = if (currentFeatured.isTv) "Assistir série" else "Assistir agora",
                            onClick = {
                                val lastWatched = if (currentFeatured.isTv) PlaybackHistoryManager.getLastWatchedEpisode(context, currentFeatured.id) else Pair(0, 0)
                                onPlayVideo(currentFeatured, lastWatched.first, lastWatched.second)
                            },
                            variant = NeoButtonVariant.Primary,
                            modifier = Modifier.focusRequester(playButtonFocusRequester)
                        )
                        NeoButton(
                            text = "Detalhes",
                            onClick = { onItemSelected(currentFeatured) },
                            variant = NeoButtonVariant.Secondary
                        )
                    }
                }
            }
        } else {
            // Fallback caso não haja item em destaque
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeoDimens.SafeH, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CineTvBrandMark()

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoPillButton(
                        text = "Início",
                        isSelected = (activeFilter == "INICIO"),
                        onClick = { activeFilter = "INICIO" }
                    )
                    NeoPillButton(
                        text = "Filmes",
                        isSelected = (activeFilter == "FILMES"),
                        onClick = { activeFilter = "FILMES" }
                    )
                    NeoPillButton(
                        text = "Séries",
                        isSelected = (activeFilter == "SERIES"),
                        onClick = { activeFilter = "SERIES" }
                    )
                    NeoIconButton(
                        icon = Icons.Filled.Search,
                        contentDescription = "Buscar",
                        onClick = onSearchClicked,
                        buttonSize = 40.dp
                    )
                }
            }
        }

        // 3. FILEIRAS DO CATÁLOGO ROLÁVEL (LAZYCOLUMN)
        // Posicionada logo abaixo do header/banner para manter o título da primeira seção 100% visível
        LazyColumn(
            state = viewModel.listState,
            contentPadding = PaddingValues(top = 10.dp, bottom = 80.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // FILEIRA: CONTINUAR ASSISTINDO
            if (hasContinueWatching) {
                item(key = "row_continue_watching") {
                    Column(modifier = Modifier.padding(bottom = 14.dp)) {
                        Text(
                            text = "Continuar assistindo",
                            style = NeoType.Section,
                            color = NeoColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = NeoDimens.SafeH, vertical = 6.dp)
                        )
                        LazyRow(
                            state = continueWatchingRowState,
                            contentPadding = PaddingValues(start = NeoDimens.SafeH, end = NeoDimens.SafeH + 36.dp, top = 6.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(NeoDimens.Gap)
                        ) {
                            itemsIndexed(filteredWatching, key = { _, cw -> "cw_${cw.mediaType}_${cw.id}" }) { index, cw ->
                                NeoContinueWatchingCard(
                                    item = cw,
                                    onClick = {
                                        onPlayVideo(cw.toTmdbItem(), if (cw.isTv) cw.season else 0, if (cw.isTv) cw.episode else 0)
                                    },
                                    modifier = Modifier
                                        .focusProperties { up = playButtonFocusRequester }
                                        .onFocusChanged {
                                            if (it.isFocused) {
                                                isBannerFocused = false
                                                coroutineScope.launch {
                                                    val targetIndex = (index - 2).coerceAtLeast(0)
                                                    continueWatchingRowState.animateScrollToItem(targetIndex)
                                                    viewModel.listState.scrollToItem(0, 0)
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // FILEIRAS GERAIS DO CATÁLOGO DE ACORDO COM O FILTRO
            if (activeFilter == "INICIO" || activeFilter == "FILMES") {
                item(key = "row_trending") {
                    CatalogRow(
                        title = "Em alta na semana",
                        items = if (activeFilter == "FILMES") state.trending.filter { !it.isTv } else state.trending,
                        state = viewModel.trendingRowState,
                        upFocusRequester = if (isFirstCatalogRow) playButtonFocusRequester else null,
                        isFirstRow = isFirstCatalogRow,
                        listState = viewModel.listState,
                        coroutineScope = coroutineScope,
                        onItemFocused = { item ->
                            isBannerFocused = false
                            viewModel.updateFeatured(item)
                        },
                        onItemClicked = { item ->
                            viewModel.lastFocusedItemId = item.id
                            onItemSelected(item)
                        }
                    )
                }

                item(key = "row_popular_movies") {
                    CatalogRow(
                        title = "Filmes populares",
                        items = state.popularMovies,
                        state = viewModel.popularMoviesRowState,
                        coroutineScope = coroutineScope,
                        onItemFocused = { item ->
                            isBannerFocused = false
                            viewModel.updateFeatured(item)
                        },
                        onItemClicked = { item ->
                            viewModel.lastFocusedItemId = item.id
                            onItemSelected(item)
                        }
                    )
                }
            }

            if (activeFilter == "INICIO" || activeFilter == "SERIES") {
                item(key = "row_popular_series") {
                    CatalogRow(
                        title = "Séries populares",
                        items = state.popularSeries,
                        state = viewModel.popularSeriesRowState,
                        upFocusRequester = if (isFirstCatalogRow && activeFilter == "SERIES") playButtonFocusRequester else null,
                        isFirstRow = isFirstCatalogRow && activeFilter == "SERIES",
                        listState = viewModel.listState,
                        coroutineScope = coroutineScope,
                        onItemFocused = { item ->
                            isBannerFocused = false
                            viewModel.updateFeatured(item)
                        },
                        onItemClicked = { item ->
                            viewModel.lastFocusedItemId = item.id
                            onItemSelected(item)
                        }
                    )
                }
            }

            if (activeFilter == "INICIO" || activeFilter == "FILMES") {
                item(key = "row_now_playing") {
                    CatalogRow(
                        title = "Em cartaz",
                        items = state.nowPlaying,
                        state = viewModel.nowPlayingRowState,
                        coroutineScope = coroutineScope,
                        onItemFocused = { item ->
                            isBannerFocused = false
                            viewModel.updateFeatured(item)
                        },
                        onItemClicked = { item ->
                            viewModel.lastFocusedItemId = item.id
                            onItemSelected(item)
                        }
                    )
                }
            }

            // Espaçamento inferior equilibrado para garantir que a última fileira não encoste na borda inferior da TV
            item(key = "footer_breathing_space") {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }
}

@Composable
private fun CineTvBrandMark(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(NeoColors.Accent)
        )
        Text(
            text = "CineTV",
            style = NeoType.Section.copy(
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = NeoColors.TextPrimary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CatalogRow(
    title: String,
    items: List<TmdbItem>,
    state: LazyListState,
    onItemFocused: (TmdbItem) -> Unit,
    onItemClicked: (TmdbItem) -> Unit,
    modifier: Modifier = Modifier,
    upFocusRequester: FocusRequester? = null,
    isFirstRow: Boolean = false,
    listState: LazyListState? = null,
    coroutineScope: kotlinx.coroutines.CoroutineScope? = null
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(bottom = NeoDimens.Gap)
    ) {
        Text(
            text = title,
            style = NeoType.Section,
            color = NeoColors.TextPrimary,
            modifier = Modifier.padding(horizontal = NeoDimens.SafeH, vertical = 6.dp)
        )

        LazyRow(
            state = state,
            contentPadding = PaddingValues(start = NeoDimens.SafeH, end = NeoDimens.SafeH + 36.dp, top = 6.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(NeoDimens.Gap)
        ) {
            val distinctItems = items.distinctBy { it.uniqueKey }
            itemsIndexed(distinctItems, key = { _, item -> item.uniqueKey }) { index, item ->
                NeoPosterCard(
                    posterUrl = item.fullPosterUrl,
                    title = item.displayTitle,
                    onClick = { onItemClicked(item) },
                    modifier = Modifier
                        .then(
                            if (upFocusRequester != null) {
                                Modifier.focusProperties { up = upFocusRequester }
                            } else Modifier
                        )
                        .onFocusChanged {
                            if (it.isFocused) {
                                onItemFocused(item)
                                coroutineScope?.launch {
                                    val targetIndex = (index - 2).coerceAtLeast(0)
                                    state.animateScrollToItem(targetIndex)
                                    if (isFirstRow && listState != null) {
                                        listState.scrollToItem(0, 0)
                                    } else {
                                        bringIntoViewRequester.bringIntoView()
                                    }
                                }
                            }
                        }
                )
            }
        }
    }
}
