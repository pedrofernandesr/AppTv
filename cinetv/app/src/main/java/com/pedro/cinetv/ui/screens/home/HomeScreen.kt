package com.pedro.cinetv.ui.screens.home

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pedro.cinetv.R
import com.pedro.cinetv.data.local.PlaybackHistoryManager
import com.pedro.cinetv.data.model.TmdbItem
import com.pedro.cinetv.ui.components.*
import com.pedro.cinetv.ui.theme.LocalReducedMotion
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
    onExitApp: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val state by viewModel.uiState.collectAsState()

    val playButtonFocusRequester = remember { FocusRequester() }
    val topBarFocusRequester = remember { FocusRequester() }
    val restoreFocusRequester = remember { FocusRequester() }
    val errorRetryFocusRequester = remember { FocusRequester() }

    val activeFilter = viewModel.activeFilter
    val isBannerFocused = viewModel.isBannerFocused

    var heroFocusRequestTick by remember { mutableIntStateOf(0) }
    var showExitHint by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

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

    LaunchedEffect(showExitHint) {
        if (showExitHint) {
            delay(2000)
            showExitHint = false
        }
    }

    val currentFeatured = remember(state.featured, activeFilter, state.popularMovies, state.popularSeries) {
        when (activeFilter) {
            "FILMES" -> state.popularMovies.firstOrNull() ?: state.featured
            "SERIES" -> state.popularSeries.firstOrNull() ?: state.featured
            else -> state.featured
        }
    }

    // Foco inicial ou restauração de foco no último card focado ao voltar para a Home
    var hasAppliedEntryFocus by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading, state.errorMessageRes) {
        if (!state.isLoading && state.errorMessageRes != null) {
            delay(80)
            runCatching { errorRetryFocusRequester.requestFocus() }
            return@LaunchedEffect
        }
        if (!state.isLoading && !hasAppliedEntryFocus && currentFeatured != null) {
            hasAppliedEntryFocus = true
            delay(120)
            if (!viewModel.isBannerFocused && viewModel.lastFocusedCardKey != null) {
                val restored = runCatching {
                    restoreFocusRequester.requestFocus()
                    true
                }.getOrDefault(false)
                if (!restored) {
                    viewModel.isBannerFocused = true
                    delay(60)
                    runCatching { playButtonFocusRequester.requestFocus() }
                }
            } else {
                runCatching { playButtonFocusRequester.requestFocus() }
            }
        }
    }

    // Quando o usuário retorna ao hero (via DPAD_UP da primeira fileira ou Back), aguarda composição e foca o CTA principal
    LaunchedEffect(heroFocusRequestTick) {
        if (heroFocusRequestTick > 0) {
            delay(50)
            viewModel.listState.scrollToItem(0, 0)
            runCatching { playButtonFocusRequester.requestFocus() }
        }
    }

    // Back na Home: (1) limpa filtro ativo -> (2) volta ao Hero -> (3) exige duplo Back com pílula de confirmação
    BackHandler {
        when {
            viewModel.activeFilter != "INICIO" -> {
                viewModel.activeFilter = "INICIO"
                viewModel.isBannerFocused = true
                heroFocusRequestTick++
            }
            !viewModel.isBannerFocused -> {
                viewModel.isBannerFocused = true
                heroFocusRequestTick++
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs <= 2000L) {
                    onExitApp()
                } else {
                    lastBackPressMs = now
                    showExitHint = true
                }
            }
        }
    }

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
                    text = stringResource(R.string.home_loading_catalog),
                    style = NeoType.Body,
                    color = NeoColors.TextSecondary
                )
            }
        }
        return
    }

    if (state.errorMessageRes != null) {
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
                    .widthIn(max = 560.dp)
                    .clip(cardShape)
                    .background(NeoColors.Surface, cardShape)
                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, cardShape)
                    .semantics { liveRegion = LiveRegionMode.Assertive }
                    .padding(horizontal = 36.dp, vertical = 28.dp)
            ) {
                Text(
                    text = stringResource(state.errorMessageRes!!),
                    style = NeoType.Section,
                    color = NeoColors.Red
                )
                Spacer(modifier = Modifier.height(18.dp))
                NeoButton(
                    text = stringResource(R.string.action_retry),
                    onClick = { viewModel.loadCatalog() },
                    variant = NeoButtonVariant.Primary,
                    modifier = Modifier.focusRequester(errorRetryFocusRequester)
                )
            }
        }
        return
    }

    val filteredWatching = remember(continueWatching, activeFilter) {
        when (activeFilter) {
            "FILMES" -> continueWatching.filter { !it.isTv }
            "SERIES" -> continueWatching.filter { it.isTv }
            else -> continueWatching
        }
    }
    val trendingItems = remember(state.trending, activeFilter) {
        if (activeFilter == "FILMES") state.trending.filter { !it.isTv } else state.trending
    }

    val firstVisibleRowKey = remember(
        activeFilter,
        filteredWatching,
        trendingItems,
        state.popularMovies,
        state.popularSeries,
        state.nowPlaying
    ) {
        when {
            filteredWatching.isNotEmpty() -> "cw"
            (activeFilter == "INICIO" || activeFilter == "FILMES") && trendingItems.isNotEmpty() -> "trending"
            (activeFilter == "INICIO" || activeFilter == "FILMES") && state.popularMovies.isNotEmpty() -> "movies"
            (activeFilter == "INICIO" || activeFilter == "SERIES") && state.popularSeries.isNotEmpty() -> "series"
            (activeFilter == "INICIO" || activeFilter == "FILMES") && state.nowPlaying.isNotEmpty() -> "now_playing"
            else -> null
        }
    }

    val expandHeroFromRow: () -> Unit = {
        viewModel.isBannerFocused = true
        heroFocusRequestTick++
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Bg)
    ) {
        val expandedHeroHeight = (maxHeight * 0.58f).coerceIn(280.dp, 330.dp)
        val collapsedHeroHeight = NeoDimens.SafeV + NeoDimens.MinTouchTarget + 14.dp
        val bannerHeight by animateDpAsState(
            targetValue = if (isBannerFocused) expandedHeroHeight else collapsedHeroHeight,
            animationSpec = tween(if (reducedMotion) 0 else NeoMotion.FocusMs),
            label = "bannerHeight"
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // 1 & 2. HEADER DINÂMICO FIXO NO TOPO: HERO BANNER PROPORCIONAL QUE RECOLHE/EXPANDE COM O FOCO
            if (currentFeatured != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bannerHeight)
                ) {
                    val heroRequest = remember(currentFeatured.fullBackdropUrl) {
                        ImageRequest.Builder(context)
                            .data(currentFeatured.fullBackdropUrl)
                            .size(960, 540)
                            .build()
                    }
                    AsyncImage(
                        model = heroRequest,
                        contentDescription = null,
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

                    // BARRA SUPERIOR DE NAVEGAÇÃO (respeitando overscan SafeH/SafeV)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(
                                start = NeoDimens.SafeH,
                                end = NeoDimens.SafeH,
                                top = NeoDimens.SafeV,
                                bottom = 10.dp
                            )
                            .onFocusChanged {
                                if (it.hasFocus) {
                                    viewModel.isBannerFocused = true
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

                            if (!isBannerFocused) {
                                Text(
                                    text = stringResource(R.string.home_featured_prefix, currentFeatured.displayTitle),
                                    style = NeoType.Badge,
                                    color = NeoColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 340.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val downToHeroModifier = if (isBannerFocused) {
                                Modifier.focusProperties { down = playButtonFocusRequester }
                            } else {
                                Modifier
                            }
                            NeoPillButton(
                                text = stringResource(R.string.home_filter_home),
                                isSelected = (activeFilter == "INICIO"),
                                role = Role.Tab,
                                onClick = { viewModel.activeFilter = "INICIO" },
                                modifier = Modifier
                                    .focusRequester(topBarFocusRequester)
                                    .then(downToHeroModifier)
                            )
                            NeoPillButton(
                                text = stringResource(R.string.home_filter_movies),
                                isSelected = (activeFilter == "FILMES"),
                                role = Role.Tab,
                                onClick = { viewModel.activeFilter = "FILMES" },
                                modifier = downToHeroModifier
                            )
                            NeoPillButton(
                                text = stringResource(R.string.home_filter_series),
                                isSelected = (activeFilter == "SERIES"),
                                role = Role.Tab,
                                onClick = { viewModel.activeFilter = "SERIES" },
                                modifier = downToHeroModifier
                            )
                            NeoIconButton(
                                icon = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.action_search),
                                onClick = onSearchClicked,
                                modifier = downToHeroModifier
                            )
                        }
                    }

                    // CONTEÚDO DO HERO: composto somente quando expandido, eliminando sobreposição invisível sobre a TopBar
                    if (isBannerFocused) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = NeoDimens.SafeH, vertical = 14.dp)
                                .widthIn(max = 660.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (currentFeatured.year.isNotBlank()) {
                                    NeoBadge(text = currentFeatured.year)
                                }
                                NeoBadge(
                                    text = stringResource(
                                        if (currentFeatured.isTv) R.string.media_type_series else R.string.media_type_movie
                                    )
                                )
                                if (currentFeatured.voteAverage > 0) {
                                    NeoRatingBar(voteAverage = currentFeatured.voteAverage)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = currentFeatured.displayTitle,
                                style = NeoType.Hero,
                                color = NeoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (currentFeatured.overview.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = currentFeatured.overview,
                                    style = NeoType.Body,
                                    color = NeoColors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.onFocusChanged {
                                    if (it.hasFocus) {
                                        viewModel.isBannerFocused = true
                                        coroutineScope.launch {
                                            viewModel.listState.animateScrollToItem(0)
                                        }
                                    }
                                }
                            ) {
                                NeoButton(
                                    text = stringResource(
                                        if (currentFeatured.isTv) R.string.home_watch_series else R.string.home_watch_now
                                    ),
                                    onClick = {
                                        val lastWatched = if (currentFeatured.isTv) {
                                            PlaybackHistoryManager.getLastWatchedEpisode(context, currentFeatured.id)
                                        } else {
                                            Pair(0, 0)
                                        }
                                        onPlayVideo(currentFeatured, lastWatched.first, lastWatched.second)
                                    },
                                    variant = NeoButtonVariant.Primary,
                                    modifier = Modifier
                                        .focusRequester(playButtonFocusRequester)
                                        .focusProperties { up = topBarFocusRequester }
                                )
                                NeoButton(
                                    text = stringResource(R.string.action_details),
                                    onClick = { onItemSelected(currentFeatured) },
                                    variant = NeoButtonVariant.Secondary,
                                    modifier = Modifier.focusProperties { up = topBarFocusRequester }
                                )
                            }
                        }
                    }
                }
            } else {
                // Fallback caso não haja item em destaque
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = NeoDimens.SafeH,
                            end = NeoDimens.SafeH,
                            top = NeoDimens.SafeV,
                            bottom = 10.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CineTvBrandMark()

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoPillButton(
                            text = stringResource(R.string.home_filter_home),
                            isSelected = (activeFilter == "INICIO"),
                            role = Role.Tab,
                            onClick = { viewModel.activeFilter = "INICIO" }
                        )
                        NeoPillButton(
                            text = stringResource(R.string.home_filter_movies),
                            isSelected = (activeFilter == "FILMES"),
                            role = Role.Tab,
                            onClick = { viewModel.activeFilter = "FILMES" }
                        )
                        NeoPillButton(
                            text = stringResource(R.string.home_filter_series),
                            isSelected = (activeFilter == "SERIES"),
                            role = Role.Tab,
                            onClick = { viewModel.activeFilter = "SERIES" }
                        )
                        NeoIconButton(
                            icon = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.action_search),
                            onClick = onSearchClicked
                        )
                    }
                }
            }

            // 3. FILEIRAS DO CATÁLOGO ROLÁVEL (LAZYCOLUMN)
            LazyColumn(
                state = viewModel.listState,
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // FILEIRA: CONTINUAR ASSISTINDO
                if (filteredWatching.isNotEmpty()) {
                    item(key = "row_continue_watching") {
                        Column(modifier = Modifier.padding(bottom = 14.dp)) {
                            Text(
                                text = stringResource(R.string.home_row_continue_watching),
                                style = NeoType.Section,
                                color = NeoColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = NeoDimens.SafeH, vertical = 6.dp)
                            )
                            LazyRow(
                                state = viewModel.continueWatchingRowState,
                                contentPadding = PaddingValues(
                                    start = NeoDimens.SafeH,
                                    end = NeoDimens.SafeH + 36.dp,
                                    top = 12.dp,
                                    bottom = 14.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(NeoDimens.Gap)
                            ) {
                                itemsIndexed(
                                    filteredWatching,
                                    key = { _, cw -> "cw_${cw.mediaType}_${cw.id}" }
                                ) { index, cw ->
                                    val cardKey = "cw_${cw.mediaType}_${cw.id}"
                                    NeoContinueWatchingCard(
                                        item = cw,
                                        onClick = {
                                            viewModel.lastFocusedItemId = cw.id
                                            viewModel.lastFocusedCardKey = cardKey
                                            onPlayVideo(
                                                cw.toTmdbItem(),
                                                if (cw.isTv) cw.season else 0,
                                                if (cw.isTv) cw.episode else 0
                                            )
                                        },
                                        modifier = Modifier
                                            .then(
                                                if (viewModel.lastFocusedCardKey == cardKey) {
                                                    Modifier.focusRequester(restoreFocusRequester)
                                                } else Modifier
                                            )
                                            .focusProperties { up = topBarFocusRequester }
                                            .onPreviewKeyEvent { keyEvent ->
                                                if (keyEvent.type == KeyEventType.KeyDown &&
                                                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                                ) {
                                                    expandHeroFromRow()
                                                    true
                                                } else false
                                            }
                                            .onFocusChanged {
                                                if (it.isFocused) {
                                                    viewModel.isBannerFocused = false
                                                    viewModel.lastFocusedItemId = cw.id
                                                    viewModel.lastFocusedCardKey = cardKey
                                                    coroutineScope.launch {
                                                        val targetIndex = (index - 2).coerceAtLeast(0)
                                                        viewModel.continueWatchingRowState.animateScrollToItem(targetIndex)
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
                    if (trendingItems.isNotEmpty()) {
                        item(key = "row_trending") {
                            val isFirst = (firstVisibleRowKey == "trending")
                            CatalogRow(
                                rowKey = "trending",
                                title = stringResource(R.string.home_row_trending),
                                items = trendingItems,
                                state = viewModel.trendingRowState,
                                upFocusRequester = if (isFirst) topBarFocusRequester else null,
                                onMoveUpToHero = if (isFirst) expandHeroFromRow else null,
                                isFirstRow = isFirst,
                                listState = viewModel.listState,
                                coroutineScope = coroutineScope,
                                restoreFocusCardKey = viewModel.lastFocusedCardKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onItemFocused = { item, cardKey ->
                                    viewModel.isBannerFocused = false
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    viewModel.updateFeatured(item)
                                },
                                onItemClicked = { item, cardKey ->
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    onItemSelected(item)
                                }
                            )
                        }
                    }

                    if (state.popularMovies.isNotEmpty()) {
                        item(key = "row_popular_movies") {
                            val isFirst = (firstVisibleRowKey == "movies")
                            CatalogRow(
                                rowKey = "movies",
                                title = stringResource(R.string.home_row_popular_movies),
                                items = state.popularMovies,
                                state = viewModel.popularMoviesRowState,
                                upFocusRequester = if (isFirst) topBarFocusRequester else null,
                                onMoveUpToHero = if (isFirst) expandHeroFromRow else null,
                                isFirstRow = isFirst,
                                listState = viewModel.listState,
                                coroutineScope = coroutineScope,
                                restoreFocusCardKey = viewModel.lastFocusedCardKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onItemFocused = { item, cardKey ->
                                    viewModel.isBannerFocused = false
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    viewModel.updateFeatured(item)
                                },
                                onItemClicked = { item, cardKey ->
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    onItemSelected(item)
                                }
                            )
                        }
                    }
                }

                if (activeFilter == "INICIO" || activeFilter == "SERIES") {
                    if (state.popularSeries.isNotEmpty()) {
                        item(key = "row_popular_series") {
                            val isFirst = (firstVisibleRowKey == "series")
                            CatalogRow(
                                rowKey = "series",
                                title = stringResource(R.string.home_row_popular_series),
                                items = state.popularSeries,
                                state = viewModel.popularSeriesRowState,
                                upFocusRequester = if (isFirst) topBarFocusRequester else null,
                                onMoveUpToHero = if (isFirst) expandHeroFromRow else null,
                                isFirstRow = isFirst,
                                listState = viewModel.listState,
                                coroutineScope = coroutineScope,
                                restoreFocusCardKey = viewModel.lastFocusedCardKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onItemFocused = { item, cardKey ->
                                    viewModel.isBannerFocused = false
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    viewModel.updateFeatured(item)
                                },
                                onItemClicked = { item, cardKey ->
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    onItemSelected(item)
                                }
                            )
                        }
                    }
                }

                if (activeFilter == "INICIO" || activeFilter == "FILMES") {
                    if (state.nowPlaying.isNotEmpty()) {
                        item(key = "row_now_playing") {
                            val isFirst = (firstVisibleRowKey == "now_playing")
                            CatalogRow(
                                rowKey = "now_playing",
                                title = stringResource(R.string.home_row_now_playing),
                                items = state.nowPlaying,
                                state = viewModel.nowPlayingRowState,
                                upFocusRequester = if (isFirst) topBarFocusRequester else null,
                                onMoveUpToHero = if (isFirst) expandHeroFromRow else null,
                                isFirstRow = isFirst,
                                listState = viewModel.listState,
                                coroutineScope = coroutineScope,
                                restoreFocusCardKey = viewModel.lastFocusedCardKey,
                                restoreFocusRequester = restoreFocusRequester,
                                onItemFocused = { item, cardKey ->
                                    viewModel.isBannerFocused = false
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    viewModel.updateFeatured(item)
                                },
                                onItemClicked = { item, cardKey ->
                                    viewModel.lastFocusedItemId = item.id
                                    viewModel.lastFocusedCardKey = cardKey
                                    onItemSelected(item)
                                }
                            )
                        }
                    }
                }

                item(key = "footer_breathing_space") {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }

        // Pílula Obsidian Studio de confirmação de saída por duplo Back
        if (showExitHint) {
            val pillShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = NeoDimens.SafeV + 10.dp)
                    .clip(pillShape)
                    .background(NeoColors.SurfaceElevated.copy(alpha = 0.96f), pillShape)
                    .border(1.dp, NeoColors.Accent, pillShape)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_exit_confirm_hint),
                    style = NeoType.Button,
                    color = NeoColors.TextPrimary
                )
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
            text = stringResource(R.string.app_name),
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
    rowKey: String,
    title: String,
    items: List<TmdbItem>,
    state: LazyListState,
    onItemFocused: (TmdbItem, String) -> Unit,
    onItemClicked: (TmdbItem, String) -> Unit,
    modifier: Modifier = Modifier,
    upFocusRequester: FocusRequester? = null,
    onMoveUpToHero: (() -> Unit)? = null,
    isFirstRow: Boolean = false,
    listState: LazyListState? = null,
    coroutineScope: kotlinx.coroutines.CoroutineScope? = null,
    restoreFocusCardKey: String? = null,
    restoreFocusRequester: FocusRequester? = null
) {
    val distinctItems = remember(items) { items.distinctBy { it.uniqueKey } }
    if (distinctItems.isEmpty()) return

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
            contentPadding = PaddingValues(
                start = NeoDimens.SafeH,
                end = NeoDimens.SafeH + 36.dp,
                top = 12.dp,
                bottom = 14.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(NeoDimens.Gap)
        ) {
            itemsIndexed(distinctItems, key = { _, item -> item.uniqueKey }) { index, item ->
                val cardKey = "${rowKey}_${item.uniqueKey}"
                NeoPosterCard(
                    posterUrl = item.fullPosterUrl,
                    title = item.displayTitle,
                    onClick = { onItemClicked(item, cardKey) },
                    modifier = Modifier
                        .then(
                            if (restoreFocusCardKey == cardKey && restoreFocusRequester != null) {
                                Modifier.focusRequester(restoreFocusRequester)
                            } else Modifier
                        )
                        .then(
                            if (upFocusRequester != null) {
                                Modifier.focusProperties { up = upFocusRequester }
                            } else Modifier
                        )
                        .then(
                            if (onMoveUpToHero != null) {
                                Modifier.onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                                    ) {
                                        onMoveUpToHero()
                                        true
                                    } else false
                                }
                            } else Modifier
                        )
                        .onFocusChanged {
                            if (it.isFocused) {
                                onItemFocused(item, cardKey)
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
