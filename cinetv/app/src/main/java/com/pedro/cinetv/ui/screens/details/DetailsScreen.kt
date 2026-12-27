package com.pedro.cinetv.ui.screens.details

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pedro.cinetv.R
import com.pedro.cinetv.data.api.TmdbRepository
import com.pedro.cinetv.data.local.PlaybackHistoryManager
import com.pedro.cinetv.data.model.TmdbItem
import com.pedro.cinetv.data.model.TvDetailsResponse
import com.pedro.cinetv.data.model.TvEpisode
import com.pedro.cinetv.data.model.TvSeasonInfo
import com.pedro.cinetv.ui.components.*
import com.pedro.cinetv.ui.theme.NeoColors
import com.pedro.cinetv.ui.theme.NeoDimens
import com.pedro.cinetv.ui.theme.NeoType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun DetailsScreen(
    item: TmdbItem,
    onBackClicked: () -> Unit,
    onPlayVideo: (
        season: Int,
        episode: Int,
        episodeTitle: String?,
        startFromBeginning: Boolean,
        totalEpisodesInSeason: Int?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repository = remember { TmdbRepository() }
    val playButtonFocusRequester = remember { FocusRequester() }
    val removeHistoryFocusRequester = remember { FocusRequester() }
    val cancelDialogFocusRequester = remember { FocusRequester() }
    val detailsListState = rememberLazyListState()
    val episodesRowState = rememberLazyListState()
    val seasonsRowState = rememberLazyListState()
    val seasonsBringIntoView = remember { BringIntoViewRequester() }
    val episodesBringIntoView = remember { BringIntoViewRequester() }

    var isTv by remember(item.id) { mutableStateOf(item.isTv) }
    val lastWatched = remember(item.id, isTv) {
        if (isTv) PlaybackHistoryManager.getLastWatchedEpisode(context, item.id) else Pair(1, 1)
    }
    var tvDetails by remember { mutableStateOf<TvDetailsResponse?>(null) }
    var currentSeason by remember { mutableStateOf(if (isTv) lastWatched.first else 1) }
    var episodes by remember { mutableStateOf<List<TvEpisode>>(emptyList()) }
    var isLoadingEpisodes by remember { mutableStateOf(false) }
    var episodesReloadTick by remember { mutableIntStateOf(0) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }

    val targetEpisode = if (isTv) {
        if (currentSeason == lastWatched.first) lastWatched.second else 1
    } else {
        0
    }
    val targetSeason = if (isTv) currentSeason else 0

    var savedPos by remember(item.id, targetSeason, targetEpisode) {
        mutableLongStateOf(PlaybackHistoryManager.getPlaybackPosition(context, item.id, targetSeason, targetEpisode))
    }
    var savedDur by remember(item.id, targetSeason, targetEpisode) {
        mutableLongStateOf(PlaybackHistoryManager.getPlaybackDuration(context, item.id, targetSeason, targetEpisode))
    }
    var inContinueWatching by remember(item.id) {
        mutableStateOf(PlaybackHistoryManager.isInContinueWatching(context, item.id))
    }

    val totalEpisodesInSeason: Int? = remember(episodes, tvDetails, currentSeason, isTv) {
        if (!isTv) null
        else episodes.size.takeIf { it > 0 }
            ?: tvDetails?.seasons?.firstOrNull { it.seasonNumber == currentSeason }?.episodeCount?.takeIf { it > 0 }
    }

    LaunchedEffect(item.id) {
        if (isTv) {
            val details = repository.getTvDetails(item.id)
            if (details != null) {
                tvDetails = details
                val availableSeasons = details.seasons.filter { it.seasonNumber > 0 }
                currentSeason = if (availableSeasons.any { it.seasonNumber == lastWatched.first }) {
                    lastWatched.first
                } else {
                    availableSeasons.firstOrNull()?.seasonNumber ?: 1
                }
            }
        } else if (item.mediaType.isNullOrBlank() && item.releaseDate.isNullOrBlank()) {
            // Fallback de detecção apenas para itens ambíguos: exige compatibilidade de título para evitar colisão de IDs na TMDB
            val details = repository.getTvDetails(item.id)
            if (details != null &&
                details.numberOfSeasons > 0 &&
                details.seasons.isNotEmpty() &&
                details.name.equals(item.displayTitle, ignoreCase = true)
            ) {
                isTv = true
                tvDetails = details
                val availableSeasons = details.seasons.filter { it.seasonNumber > 0 }
                currentSeason = if (availableSeasons.any { it.seasonNumber == lastWatched.first }) {
                    lastWatched.first
                } else {
                    availableSeasons.firstOrNull()?.seasonNumber ?: 1
                }
            }
        }
        runCatching { playButtonFocusRequester.requestFocus() }
    }

    // Sempre que trocar a temporada ou solicitar retry, busca os episódios
    LaunchedEffect(item.id, currentSeason, isTv, episodesReloadTick) {
        if (isTv) {
            isLoadingEpisodes = true
            episodes = repository.getTvSeason(item.id, currentSeason)
            isLoadingEpisodes = false
            episodesRowState.scrollToItem(0, 0)
        }
    }

    // Foco automático em "Cancelar" quando o modal de confirmação abre
    LaunchedEffect(showRemoveConfirmDialog) {
        if (showRemoveConfirmDialog) {
            delay(50)
            runCatching { cancelDialogFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = showRemoveConfirmDialog) {
        showRemoveConfirmDialog = false
        coroutineScope.launch {
            delay(40)
            val restored = runCatching {
                removeHistoryFocusRequester.requestFocus()
                true
            }.getOrDefault(false)
            if (!restored) {
                runCatching { playButtonFocusRequester.requestFocus() }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Bg)
    ) {
        // Fundo com Imagem Escurecida (puramente decorativo)
        val backdropRequest = remember(item.fullBackdropUrl) {
            ImageRequest.Builder(context)
                .data(item.fullBackdropUrl)
                .size(960, 540)
                .build()
        }
        AsyncImage(
            model = backdropRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.36f }
        )

        // Gradiente vertical cinematográfico
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to NeoColors.Bg.copy(alpha = 0.65f),
                            0.45f to NeoColors.Bg.copy(alpha = 0.88f),
                            1.0f to NeoColors.Bg
                        )
                    )
                )
        )

        // Gradiente lateral sutil para destacar o conteúdo à esquerda
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to NeoColors.Bg.copy(alpha = 0.84f),
                            0.55f to NeoColors.Bg.copy(alpha = 0.42f),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )

        val defaultSeasonName = stringResource(R.string.details_season_default_name, 1)

        LazyColumn(
            state = detailsListState,
            contentPadding = PaddingValues(
                start = NeoDimens.SafeH,
                end = NeoDimens.SafeH,
                top = NeoDimens.SafeV,
                bottom = 72.dp
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            // CABEÇALHO COM BOTÃO VOLTAR
            item(key = "header_back") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 22.dp)
                ) {
                    NeoButton(
                        text = stringResource(R.string.action_back),
                        onClick = onBackClicked,
                        variant = NeoButtonVariant.Secondary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = item.displayTitle,
                        style = NeoType.Badge,
                        color = NeoColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // INFORMAÇÕES PRINCIPAIS DO TÍTULO
            item(key = "main_info") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.year.isNotBlank()) {
                        NeoBadge(text = item.year)
                    }
                    NeoBadge(
                        text = stringResource(
                            if (isTv) R.string.media_type_series else R.string.media_type_movie
                        )
                    )
                    if (item.voteAverage > 0) {
                        NeoRatingBar(voteAverage = item.voteAverage)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = item.displayTitle,
                    style = NeoType.Hero,
                    color = NeoColors.TextPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                NeoMetadataStripe {
                    Text(
                        text = stringResource(R.string.details_synopsis_label),
                        style = NeoType.Badge,
                        color = NeoColors.Accent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.overview.ifBlank { stringResource(R.string.details_no_synopsis) },
                        style = NeoType.Body,
                        color = NeoColors.TextSecondary,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                val hasProgress = savedPos > 5000L

                if (hasProgress) {
                    val progressRatio = if (savedDur > 0) (savedPos.toFloat() / savedDur.toFloat()).coerceIn(0f, 1f) else 0f
                    val resumeText = if (isTv) {
                        stringResource(
                            R.string.details_resume_series,
                            currentSeason,
                            targetEpisode,
                            formatTime(savedPos),
                            formatTime(savedDur)
                        )
                    } else {
                        stringResource(
                            R.string.details_resume_movie,
                            formatTime(savedPos),
                            formatTime(savedDur)
                        )
                    }
                    Column(modifier = Modifier.padding(bottom = 18.dp)) {
                        Text(
                            text = resumeText,
                            style = NeoType.Timecode,
                            color = NeoColors.Accent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .width(320.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(NeoColors.Slate)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressRatio)
                                    .clip(RoundedCornerShape(50))
                                    .background(NeoColors.Accent)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoButton(
                        text = when {
                            hasProgress -> stringResource(R.string.details_continue_at, formatTime(savedPos))
                            isTv -> stringResource(R.string.home_watch_series)
                            else -> stringResource(R.string.home_watch_now)
                        },
                        onClick = {
                            onPlayVideo(targetSeason, targetEpisode, null, false, totalEpisodesInSeason)
                        },
                        variant = NeoButtonVariant.Primary,
                        modifier = Modifier.focusRequester(playButtonFocusRequester)
                    )

                    if (hasProgress) {
                        NeoButton(
                            text = stringResource(R.string.details_from_beginning),
                            onClick = {
                                if (isTv) {
                                    PlaybackHistoryManager.clearEpisodePosition(
                                        context,
                                        item.id,
                                        targetSeason,
                                        targetEpisode
                                    )
                                } else {
                                    PlaybackHistoryManager.clearPlaybackPosition(context, item.id)
                                }
                                savedPos = 0L
                                savedDur = 0L
                                inContinueWatching = PlaybackHistoryManager.isInContinueWatching(context, item.id)
                                onPlayVideo(targetSeason, targetEpisode, null, true, totalEpisodesInSeason)
                            },
                            variant = NeoButtonVariant.Secondary
                        )
                    }

                    if (inContinueWatching || hasProgress) {
                        NeoButton(
                            text = stringResource(R.string.details_remove_history),
                            onClick = {
                                showRemoveConfirmDialog = true
                            },
                            variant = NeoButtonVariant.Secondary,
                            modifier = Modifier.focusRequester(removeHistoryFocusRequester)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }

            // SELETOR DE TEMPORADAS E EPISÓDIOS (PARA SÉRIES)
            if (isTv) {
                val seasons = tvDetails?.seasons?.filter { it.seasonNumber > 0 }
                    ?: listOf(TvSeasonInfo(seasonNumber = 1, name = defaultSeasonName))

                item(key = "seasons_selector") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(seasonsBringIntoView)
                            .padding(bottom = 24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.details_seasons_title),
                            style = NeoType.Section,
                            color = NeoColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            state = seasonsRowState,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(start = 6.dp, end = 52.dp, top = 6.dp, bottom = 8.dp)
                        ) {
                            itemsIndexed(seasons) { index, s ->
                                val isSelected = (s.seasonNumber == currentSeason)
                                NeoPillButton(
                                    text = stringResource(R.string.details_season_pill, s.seasonNumber),
                                    isSelected = isSelected,
                                    role = Role.Tab,
                                    onClick = {
                                        if (currentSeason != s.seasonNumber) {
                                            currentSeason = s.seasonNumber
                                            coroutineScope.launch {
                                                episodesRowState.scrollToItem(0, 0)
                                            }
                                        }
                                    },
                                    modifier = Modifier.onFocusChanged {
                                        if (it.isFocused) {
                                            coroutineScope.launch {
                                                val targetIndex = (index - 2).coerceAtLeast(0)
                                                seasonsRowState.animateScrollToItem(targetIndex)
                                                seasonsBringIntoView.bringIntoView()
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "episodes_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(episodesBringIntoView)
                            .padding(bottom = 36.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.details_episodes_title, currentSeason),
                            style = NeoType.Section,
                            color = NeoColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (isLoadingEpisodes) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            ) {
                                CircularProgressIndicator(color = NeoColors.Accent)
                            }
                        } else if (episodes.isEmpty()) {
                            val emptyShape = RoundedCornerShape(NeoDimens.RadiusMd)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(emptyShape)
                                    .background(NeoColors.Surface, emptyShape)
                                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, emptyShape)
                                    .padding(horizontal = 20.dp, vertical = 18.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.details_episodes_error),
                                    style = NeoType.Body,
                                    color = NeoColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                NeoButton(
                                    text = stringResource(R.string.action_retry),
                                    onClick = { episodesReloadTick++ },
                                    variant = NeoButtonVariant.Secondary
                                )
                            }
                        } else {
                            LazyRow(
                                state = episodesRowState,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(start = 8.dp, end = 64.dp, top = 12.dp, bottom = 20.dp)
                            ) {
                                itemsIndexed(episodes, key = { _, ep -> ep.id }) { index, ep ->
                                    val epName = ep.name.ifBlank {
                                        stringResource(R.string.details_episode_default_name, ep.episodeNumber)
                                    }
                                    NeoEpisodeCard(
                                        episodeNumber = ep.episodeNumber,
                                        name = epName,
                                        stillUrl = if (ep.fullStillUrl.isNotBlank()) ep.fullStillUrl else item.fullBackdropUrl,
                                        runtimeMinutes = ep.runtime,
                                        onClick = {
                                            onPlayVideo(
                                                currentSeason,
                                                ep.episodeNumber,
                                                ep.name,
                                                false,
                                                totalEpisodesInSeason
                                            )
                                        },
                                        modifier = Modifier.onFocusChanged {
                                            if (it.isFocused) {
                                                coroutineScope.launch {
                                                    val targetIndex = (index - 2).coerceAtLeast(0)
                                                    episodesRowState.animateScrollToItem(targetIndex)
                                                    episodesBringIntoView.bringIntoView()
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "details_footer_breathing_space") {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }

        // Modal de confirmação Obsidian Studio para "Remover do histórico"
        if (showRemoveConfirmDialog) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeoColors.Bg.copy(alpha = 0.82f))
            ) {
                val modalShape = RoundedCornerShape(NeoDimens.RadiusLg)
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .widthIn(min = 380.dp, max = 500.dp)
                        .clip(modalShape)
                        .background(NeoColors.Surface, modalShape)
                        .border(NeoDimens.BorderRest, NeoColors.BorderInteractive, modalShape)
                        .semantics { liveRegion = LiveRegionMode.Assertive }
                        .padding(horizontal = 28.dp, vertical = 26.dp)
                ) {
                    Text(
                        text = stringResource(R.string.details_remove_dialog_title),
                        style = NeoType.Section,
                        color = NeoColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.details_remove_dialog_message),
                        style = NeoType.Body,
                        color = NeoColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NeoButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = {
                                showRemoveConfirmDialog = false
                                coroutineScope.launch {
                                    delay(40)
                                    val restored = runCatching {
                                        removeHistoryFocusRequester.requestFocus()
                                        true
                                    }.getOrDefault(false)
                                    if (!restored) {
                                        runCatching { playButtonFocusRequester.requestFocus() }
                                    }
                                }
                            },
                            variant = NeoButtonVariant.Secondary,
                            modifier = Modifier.focusRequester(cancelDialogFocusRequester)
                        )
                        NeoButton(
                            text = stringResource(R.string.action_remove),
                            onClick = {
                                PlaybackHistoryManager.clearPlaybackPosition(context, item.id)
                                savedPos = 0L
                                savedDur = 0L
                                inContinueWatching = false
                                showRemoveConfirmDialog = false
                                coroutineScope.launch {
                                    delay(40)
                                    runCatching { playButtonFocusRequester.requestFocus() }
                                }
                            },
                            variant = NeoButtonVariant.Destructive
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
