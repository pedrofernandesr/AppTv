package com.pedro.cinetv.ui.screens.player

import android.annotation.SuppressLint
import android.app.Activity
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pedro.cinetv.R
import com.pedro.cinetv.data.api.MegaEmbedRepository
import com.pedro.cinetv.data.local.PlaybackHistoryManager
import com.pedro.cinetv.data.model.StreamSource
import com.pedro.cinetv.data.model.TmdbItem
import com.pedro.cinetv.ui.components.NeoButton
import com.pedro.cinetv.ui.components.NeoButtonVariant
import com.pedro.cinetv.ui.components.NeoIconButton
import com.pedro.cinetv.ui.components.NeoPillButton
import com.pedro.cinetv.ui.components.NeoSeekbar
import com.pedro.cinetv.ui.theme.LocalReducedMotion
import com.pedro.cinetv.ui.theme.NeoColors
import com.pedro.cinetv.ui.theme.NeoDimens
import com.pedro.cinetv.ui.theme.NeoType
import com.pedro.cinetv.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    item: TmdbItem,
    onBackClicked: () -> Unit,
    season: Int = 1,
    episode: Int = 1,
    episodeTitle: String? = null,
    startFromBeginning: Boolean = false,
    totalEpisodesInSeason: Int? = null,
    onPlayNextEpisode: ((Int, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val repository = remember { MegaEmbedRepository() }
    val gson = remember { Gson() }

    var sources by remember { mutableStateOf<List<StreamSource>>(emptyList()) }
    var currentSourceIndex by remember { mutableStateOf(0) }
    var isLoadingSources by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var triedAutoDetectForIndex by remember { mutableStateOf(-1) }
    var triedFallbackDomains by remember { mutableStateOf(emptySet<String>()) }
    var triedWebViewFallback by remember { mutableStateOf(false) }
    var fallbackTrigger by remember { mutableIntStateOf(0) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var pendingSavedPosMs by remember { mutableLongStateOf(0L) }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var seekNotice by remember { mutableStateOf<String?>(null) }
    var resumeNotice by remember { mutableStateOf<String?>(null) }
    var scrubPositionMs by remember { mutableStateOf<Long?>(null) }

    // Requesters de foco TV
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val errorFocusRequester = remember { FocusRequester() }

    // Cria e configura o ExoPlayer
    val exoPlayer = remember {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .setDefaultRequestProperties(mapOf("Referer" to "https://mgeb.lat/"))

        val mediaSourceFactory = DefaultMediaSourceFactory(httpDataSourceFactory)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                        if (!playing) {
                            showControls = true
                            val pos = currentPosition.coerceAtLeast(0L)
                            val dur = duration.coerceAtLeast(0L)
                            val normalizedItem = if ((item.isTv || season > 0) && item.mediaType != "tv") item.copy(mediaType = "tv") else item
                            val appCtx = context.applicationContext
                            CoroutineScope(Dispatchers.IO).launch {
                                PlaybackHistoryManager.savePlaybackPosition(
                                    context = appCtx,
                                    itemId = item.id,
                                    positionMs = pos,
                                    durationMs = dur,
                                    item = normalizedItem,
                                    season = season,
                                    episode = episode,
                                    episodeTitle = episodeTitle
                                )
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isBuffering = (playbackState == Player.STATE_BUFFERING && playWhenReady)
                        if (playbackState == Player.STATE_READY) {
                            durationMs = duration.coerceAtLeast(0L)
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        isBuffering = false
                        AppLog.e("CineTV_Player", "Erro ExoPlayer: ${error.errorCodeName} - ${error.message}")
                        // 1. Se manifest malformado (ex: HTML/MP4 forçado como M3U8), tenta auto-detect 1x nesta fonte
                        if (error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED &&
                            triedAutoDetectForIndex != currentSourceIndex &&
                            currentSourceIndex in sources.indices
                        ) {
                            triedAutoDetectForIndex = currentSourceIndex
                            AppLog.d("CineTV_Player", "Tentando auto-detect de MIME após manifest malformado na fonte ${currentSourceIndex + 1}")
                            playSource(this@apply, sources[currentSourceIndex], currentPositionMs, forceAutoDetect = true)
                            return
                        }
                        // 2. Próxima fonte da lista atual
                        if (sources.size > 1 && currentSourceIndex < sources.size - 1) {
                            currentSourceIndex++
                            triedAutoDetectForIndex = -1
                            playSource(this@apply, sources[currentSourceIndex], currentPositionMs)
                            return
                        }
                        // 3. Tenta fallback para próximo domínio (ex: mgeb.space) ou WebView sob demanda antes de exibir erro
                        if (!triedWebViewFallback) {
                            isLoadingSources = true
                            fallbackTrigger++
                            return
                        }
                        errorMessage = context.getString(R.string.player_error_playback)
                    }
                })
            }
    }

    // Referência da WebView criada sob demanda (apenas se OkHttp falhar)
    var activeExtractorWebView by remember { mutableStateOf<WebView?>(null) }

    // Mantém a tela da TV ligada e aplica modo imersivo fullscreen durante a reprodução
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        insetsController?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Pausa/retoma reprodução corretamente no ciclo de vida Android
    val lifecycleOwner = LocalLifecycleOwner.current
    var wasPlayingBeforeStop by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wasPlayingBeforeStop = exoPlayer.isPlaying || exoPlayer.playWhenReady
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_START -> {
                    if (wasPlayingBeforeStop) {
                        exoPlayer.play()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Carrega fontes de vídeo e restaura posição salva do filme ou episódio
    LaunchedEffect(item.id, season, episode, startFromBeginning, fallbackTrigger) {
        val isFallbackPass = fallbackTrigger > 0
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        if (!isFallbackPass) {
            sources = emptyList()
            currentSourceIndex = 0
            currentPositionMs = 0L
            durationMs = 0L
            scrubPositionMs = null
            seekNotice = null
            resumeNotice = null
            triedAutoDetectForIndex = -1
            triedFallbackDomains = emptySet()
            triedWebViewFallback = false
            pendingSavedPosMs = 0L
        }
        isLoadingSources = true
        errorMessage = null
        val isTv = item.isTv || season > 0

        if (!isFallbackPass && !startFromBeginning) {
            val savedPos = withContext(Dispatchers.IO) {
                PlaybackHistoryManager.getPlaybackPosition(
                    context,
                    item.id,
                    if (isTv) season else 0,
                    if (isTv) episode else 0
                )
            }
            pendingSavedPosMs = savedPos
            if (savedPos > 3000L) {
                resumeNotice = context.getString(R.string.player_resume_notice, formatTime(savedPos))
            }
        }

        // 1. Tenta extração direta rápida via OkHttp (excluindo domínios já testados no fallback)
        val (usedDomain, directSources) = repository.getStreamSourcesWithDomain(
            tmdbId = item.id,
            isTv = isTv,
            season = season,
            episode = episode,
            excludedDomains = triedFallbackDomains
        )
        if (usedDomain != null) {
            triedFallbackDomains = triedFallbackDomains + usedDomain
        }
        if (directSources.isNotEmpty()) {
            sources = directSources
            currentSourceIndex = 0
            triedAutoDetectForIndex = -1
            isLoadingSources = false
            playSource(exoPlayer, directSources[0], pendingSavedPosMs)
            return@LaunchedEffect
        }

        // 2. Fallback sob demanda: cria Headless WebView apenas se OkHttp falhar e descarta imediatamente
        if (!triedWebViewFallback) {
            triedWebViewFallback = true
            AppLog.d("CineTV_Player", "Iniciando extração sob demanda via Headless WebView...")
            val targetUrl = if (isTv) "https://mgeb.lat/embed/${item.id}/$season/$episode" else "https://mgeb.lat/embed/${item.id}"
            val webViewSources = extractSourcesViaOnDemandWebView(
                context = context,
                targetUrl = targetUrl,
                gson = gson,
                onCreated = { activeExtractorWebView = it },
                onDestroyed = { if (activeExtractorWebView === it) activeExtractorWebView = null }
            )
            if (webViewSources.isNotEmpty()) {
                sources = webViewSources
                currentSourceIndex = 0
                triedAutoDetectForIndex = -1
                isLoadingSources = false
                playSource(exoPlayer, webViewSources[0], pendingSavedPosMs)
                return@LaunchedEffect
            }
        }

        isLoadingSources = false
        errorMessage = context.getString(R.string.player_error_no_sources)
    }

    // Atualiza posição em memória a cada 1s e persiste no Storage em IO a cada 10s
    LaunchedEffect(exoPlayer, item.id, season, episode) {
        var lastSavedAtMs = 0L
        var completionCleared = false
        val normalizedItem = if ((item.isTv || season > 0) && item.mediaType != "tv") item.copy(mediaType = "tv") else item
        while (isActive) {
            if (exoPlayer.isPlaying) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                currentPositionMs = pos
                durationMs = dur

                val now = System.currentTimeMillis()
                val isCompleted = dur > 0L && pos > (dur * 0.92f)
                val shouldSave = (isCompleted && !completionCleared) || (!isCompleted && now - lastSavedAtMs >= 10_000L)
                if (shouldSave) {
                    lastSavedAtMs = now
                    if (isCompleted) completionCleared = true
                    withContext(Dispatchers.IO) {
                        PlaybackHistoryManager.savePlaybackPosition(
                            context = context,
                            itemId = item.id,
                            positionMs = pos,
                            durationMs = dur,
                            item = normalizedItem,
                            season = season,
                            episode = episode,
                            episodeTitle = episodeTitle
                        )
                    }
                }
            }
            delay(1000)
        }
    }

    // Auto-oculta controles após 7 segundos de inatividade durante reprodução (nunca durante scrub)
    LaunchedEffect(showControls, isPlaying, hudInteractionTick, scrubPositionMs) {
        if (showControls && isPlaying && scrubPositionMs == null && errorMessage == null) {
            delay(7000)
            showControls = false
        }
    }

    // Auto-limpa aviso de retomada após 5 segundos
    LaunchedEffect(resumeNotice) {
        if (resumeNotice != null) {
            delay(5000)
            resumeNotice = null
        }
    }

    // Auto-limpa aviso de seek rápido após 2 segundos
    LaunchedEffect(seekNotice) {
        if (seekNotice != null) {
            delay(2000)
            seekNotice = null
        }
    }

    // Transfere o foco para o botão de Play/Pause ou para o botão principal do erro
    LaunchedEffect(showControls, errorMessage, isLoadingSources) {
        if (errorMessage != null && !isLoadingSources) {
            delay(50)
            runCatching { errorFocusRequester.requestFocus() }
        } else if (showControls && !isLoadingSources) {
            delay(50)
            runCatching { playPauseFocusRequester.requestFocus() }
        } else {
            scrubPositionMs = null
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Libera recursos nativos apenas ao sair definitivamente da PlayerScreen
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.stop()
            exoPlayer.release()
            activeExtractorWebView?.let { disposeWebView(it) }
            activeExtractorWebView = null
        }
    }

    // Salva progresso em IO ao sair da tela ou ao trocar de episódio
    DisposableEffect(item.id, season, episode) {
        onDispose {
            val finalPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val finalDur = exoPlayer.duration.coerceAtLeast(0L)
            val normalizedItem = if ((item.isTv || season > 0) && item.mediaType != "tv") item.copy(mediaType = "tv") else item
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                PlaybackHistoryManager.savePlaybackPosition(
                    context = appCtx,
                    itemId = item.id,
                    positionMs = finalPos,
                    durationMs = finalDur,
                    item = normalizedItem,
                    season = season,
                    episode = episode,
                    episodeTitle = episodeTitle
                )
            }
        }
    }

    BackHandler {
        if (errorMessage != null) {
            onBackClicked()
        } else if (scrubPositionMs != null) {
            scrubPositionMs = null
        } else if (showControls) {
            showControls = false
        } else {
            onBackClicked()
        }
    }

    val canShowNextEpisode = (item.isTv || season > 0) &&
        onPlayNextEpisode != null &&
        (totalEpisodesInSeason == null || episode < totalEpisodesInSeason)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val keyCode = keyEvent.nativeKeyEvent.keyCode

                    if (errorMessage != null && !isLoadingSources) {
                        return@onKeyEvent false
                    }

                    if (showControls) {
                        hudInteractionTick++
                        when (keyCode) {
                            KeyEvent.KEYCODE_BACK -> {
                                if (scrubPositionMs != null) {
                                    scrubPositionMs = null
                                } else {
                                    showControls = false
                                }
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                exoPlayer.play()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                exoPlayer.pause()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                                val newPos = computeSafeSeekPosition(exoPlayer.currentPosition, exoPlayer.duration, -10_000L)
                                exoPlayer.seekTo(newPos)
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                                val newPos = computeSafeSeekPosition(exoPlayer.currentPosition, exoPlayer.duration, 10_000L)
                                exoPlayer.seekTo(newPos)
                                true
                            }
                            else -> false
                        }
                    } else {
                        // TELA CHEIA (CONTROLES OCULTOS): aceita DPAD_CENTER e ENTER
                        when (keyCode) {
                            KeyEvent.KEYCODE_BACK -> {
                                onBackClicked()
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_DPAD_UP,
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                showControls = true
                                hudInteractionTick++
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    showControls = true
                                } else {
                                    exoPlayer.play()
                                }
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                exoPlayer.play()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                exoPlayer.pause()
                                showControls = true
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_LEFT,
                            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                                val newPos = computeSafeSeekPosition(exoPlayer.currentPosition, exoPlayer.duration, -10_000L)
                                exoPlayer.seekTo(newPos)
                                seekNotice = context.getString(R.string.player_rewind_notice, formatTime(newPos))
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT,
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                                val newPos = computeSafeSeekPosition(exoPlayer.currentPosition, exoPlayer.duration, 10_000L)
                                exoPlayer.seekTo(newPos)
                                seekNotice = context.getString(R.string.player_forward_notice, formatTime(newPos))
                                true
                            }
                            else -> false
                        }
                    }
                } else false
            }
    ) {
        // Player de Vídeo Hardware Media3
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    keepScreenOn = true
                    useController = false
                    player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Banner Flutuante: Retomada de Posição
        if (resumeNotice != null && !showControls) {
            val pillShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = NeoDimens.SafeV)
                    .clip(pillShape)
                    .background(NeoColors.SurfaceElevated.copy(alpha = 0.94f), pillShape)
                    .border(1.dp, NeoColors.Accent, pillShape)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                Text(
                    text = resumeNotice!!,
                    style = NeoType.Timecode,
                    color = NeoColors.TextPrimary
                )
            }
        }

        // Pill Flutuante: Feedback Imediato de Seek
        if (seekNotice != null && !showControls) {
            val pillShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = NeoDimens.SafeV + 12.dp)
                    .clip(pillShape)
                    .background(NeoColors.SurfaceElevated.copy(alpha = 0.94f), pillShape)
                    .border(1.dp, NeoColors.Accent, pillShape)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = seekNotice!!,
                    style = NeoType.Timecode,
                    color = NeoColors.TextPrimary
                )
            }
        }

        // Overlay de Carregamento Inicial
        if (isLoadingSources || isBuffering) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isLoadingSources) NeoColors.Bg else Color.Transparent)
            ) {
                val loadingShape = RoundedCornerShape(NeoDimens.RadiusLg)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = if (isLoadingSources) {
                        Modifier
                            .clip(loadingShape)
                            .background(NeoColors.Surface, loadingShape)
                            .border(NeoDimens.BorderRest, NeoColors.BorderRest, loadingShape)
                            .padding(horizontal = 36.dp, vertical = 28.dp)
                    } else {
                        Modifier
                            .clip(loadingShape)
                            .background(NeoColors.Surface.copy(alpha = 0.85f), loadingShape)
                            .border(NeoDimens.BorderRest, NeoColors.BorderRest, loadingShape)
                            .padding(horizontal = 28.dp, vertical = 20.dp)
                    }
                ) {
                    CircularProgressIndicator(color = NeoColors.Accent)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(
                            if (isLoadingSources) R.string.player_loading_sources else R.string.player_buffering
                        ),
                        style = NeoType.Body,
                        color = NeoColors.TextSecondary
                    )
                }
            }
        }

        // Overlay de Erro
        if (errorMessage != null && !isLoadingSources) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeoColors.Bg.copy(alpha = 0.94f))
            ) {
                val errorShape = RoundedCornerShape(NeoDimens.RadiusLg)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .clip(errorShape)
                        .background(NeoColors.Surface, errorShape)
                        .border(NeoDimens.BorderRest, NeoColors.BorderRest, errorShape)
                        .semantics { liveRegion = LiveRegionMode.Assertive }
                        .padding(horizontal = 36.dp, vertical = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.player_error_title),
                        style = NeoType.Section,
                        color = NeoColors.Red
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage!!,
                        style = NeoType.Body,
                        color = NeoColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val hasAltSources = sources.size > 1
                        if (hasAltSources) {
                            NeoButton(
                                text = stringResource(R.string.player_try_another_source),
                                onClick = {
                                    val nextIndex = (currentSourceIndex + 1) % sources.size
                                    currentSourceIndex = nextIndex
                                    triedAutoDetectForIndex = -1
                                    errorMessage = null
                                    playSource(exoPlayer, sources[nextIndex], currentPositionMs)
                                },
                                variant = NeoButtonVariant.Primary,
                                modifier = Modifier.focusRequester(errorFocusRequester)
                            )
                        }
                        NeoButton(
                            text = stringResource(R.string.action_back),
                            onClick = onBackClicked,
                            variant = if (hasAltSources) NeoButtonVariant.Secondary else NeoButtonVariant.Primary,
                            modifier = if (!hasAltSources) Modifier.focusRequester(errorFocusRequester) else Modifier
                        )
                    }
                }
            }
        }

        // INTERFACE HUD COMPACTA E MINIMALISTA (oculta quando houver erro para não capturar o D-Pad)
        AnimatedVisibility(
            visible = showControls && !isLoadingSources && errorMessage == null,
            enter = fadeIn(tween(if (reducedMotion) 0 else 150)),
            exit = fadeOut(tween(if (reducedMotion) 0 else 150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                // Dock inferior cinematográfico com gradiente suave na base e margens SafeH/SafeV
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.35f to NeoColors.Bg.copy(alpha = 0.78f),
                                    1.0f to NeoColors.Bg.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(horizontal = NeoDimens.SafeH, vertical = NeoDimens.SafeV)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Linha 1: Título padronizado e Timestamps tabulares limpos
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val headerTitle = if (item.isTv || season > 0) {
                                if (!episodeTitle.isNullOrBlank()) {
                                    stringResource(
                                        R.string.player_series_header_with_title,
                                        item.displayTitle,
                                        season,
                                        episode,
                                        episodeTitle
                                    )
                                } else {
                                    stringResource(
                                        R.string.player_series_header,
                                        item.displayTitle,
                                        season,
                                        episode
                                    )
                                }
                            } else {
                                item.displayTitle
                            }

                            Text(
                                text = headerTitle,
                                style = NeoType.CardTitle,
                                color = NeoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            val displayPos = scrubPositionMs ?: currentPositionMs
                            val timeInfo = if (scrubPositionMs != null) {
                                stringResource(
                                    R.string.player_scrub_hint,
                                    formatTime(displayPos),
                                    formatTime(durationMs)
                                )
                            } else {
                                stringResource(
                                    R.string.player_time_display,
                                    formatTime(displayPos),
                                    formatTime(durationMs)
                                )
                            }

                            Text(
                                text = timeInfo,
                                style = NeoType.Timecode,
                                color = if (scrubPositionMs != null) NeoColors.Accent else NeoColors.TextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Linha 2: Barra de Progresso Interativa (Scrubber / Arraste D-Pad)
                        NeoSeekbar(
                            currentPositionMs = currentPositionMs,
                            durationMs = durationMs,
                            scrubPositionMs = scrubPositionMs,
                            onScrub = { newPos ->
                                scrubPositionMs = newPos
                                hudInteractionTick++
                            },
                            onSeekCommit = { commitPos ->
                                exoPlayer.seekTo(commitPos)
                                currentPositionMs = commitPos
                                scrubPositionMs = null
                                hudInteractionTick++
                            }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Linha 3: Controles roláveis (LazyRow evita overflow com 4+ fontes)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                                    ) {
                                        showControls = false
                                        true
                                    } else false
                                }
                        ) {
                            item(key = "ctrl_back") {
                                NeoIconButton(
                                    icon = Icons.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    onClick = onBackClicked
                                )
                            }

                            item(key = "ctrl_rewind") {
                                NeoPillButton(
                                    text = stringResource(R.string.player_rewind_10s),
                                    onClick = {
                                        val newPos = computeSafeSeekPosition(exoPlayer.currentPosition, exoPlayer.duration, -10_000L)
                                        exoPlayer.seekTo(newPos)
                                        hudInteractionTick++
                                    }
                                )
                            }

                            item(key = "ctrl_play_pause") {
                                NeoIconButton(
                                    icon = if (isPlaying) PauseIcon else Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.player_pause else R.string.player_play
                                    ),
                                    onClick = {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                        hudInteractionTick++
                                    },
                                    modifier = Modifier.focusRequester(playPauseFocusRequester)
                                )
                            }

                            item(key = "ctrl_forward") {
                                NeoPillButton(
                                    text = stringResource(R.string.player_forward_10s),
                                    onClick = {
                                        val newPos = computeSafeSeekPosition(exoPlayer.currentPosition, exoPlayer.duration, 10_000L)
                                        exoPlayer.seekTo(newPos)
                                        hudInteractionTick++
                                    }
                                )
                            }

                            if (sources.size > 1) {
                                item(key = "ctrl_sources_spacer") {
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                itemsIndexed(sources, key = { idx, _ -> "ctrl_src_$idx" }) { idx, src ->
                                    val isSelected = (idx == currentSourceIndex)
                                    NeoPillButton(
                                        text = stringResource(R.string.player_source_label, idx + 1),
                                        isSelected = isSelected,
                                        role = Role.Tab,
                                        onClick = {
                                            if (currentSourceIndex != idx) {
                                                currentSourceIndex = idx
                                                errorMessage = null
                                                playSource(exoPlayer, src, exoPlayer.currentPosition)
                                            }
                                        }
                                    )
                                }
                            }

                            if (canShowNextEpisode) {
                                item(key = "ctrl_next_ep_spacer") {
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                item(key = "ctrl_next_ep") {
                                    NeoPillButton(
                                        text = stringResource(R.string.player_next_episode),
                                        onClick = { onPlayNextEpisode?.invoke(season, episode + 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        rootFocusRequester.requestFocus()
    }
}

private val PauseIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Pause",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(6f, 5f)
            lineTo(10f, 5f)
            lineTo(10f, 19f)
            lineTo(6f, 19f)
            close()
            moveTo(14f, 5f)
            lineTo(18f, 5f)
            lineTo(18f, 19f)
            lineTo(14f, 19f)
            close()
        }
    }.build()
}

internal fun computeSafeSeekPosition(currentPosMs: Long, durationMs: Long, deltaMs: Long): Long {
    val target = (currentPosMs.coerceAtLeast(0L) + deltaMs).coerceAtLeast(0L)
    return if (durationMs > 0L && durationMs != C.TIME_UNSET) {
        target.coerceAtMost(durationMs)
    } else {
        target
    }
}

internal fun inferMimeType(source: StreamSource): String? {
    val url = source.file
    return when {
        url.contains(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
        url.contains(".mp4", ignoreCase = true) -> MimeTypes.APPLICATION_MP4
        source.type.equals("hls", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
        else -> null
    }
}

private fun playSource(
    player: ExoPlayer,
    source: StreamSource,
    startPositionMs: Long = 0L,
    forceAutoDetect: Boolean = false
) {
    try {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .setDefaultRequestProperties(mapOf("Referer" to "https://mgeb.lat/"))

        val mediaSourceFactory = DefaultMediaSourceFactory(httpDataSourceFactory)

        val mediaItem = MediaItem.Builder()
            .setUri(source.file)
            .apply {
                if (!forceAutoDetect) {
                    inferMimeType(source)?.let { setMimeType(it) }
                }
            }
            .build()

        val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
        player.setMediaSource(mediaSource)
        player.prepare()
        if (startPositionMs > 3000L) {
            player.seekTo(startPositionMs)
        }
        player.playWhenReady = true
    } catch (e: Exception) {
        AppLog.e("CineTV_Player", "Erro ao iniciar reprodução da fonte", e)
    }
}

@SuppressLint("SetJavaScriptEnabled")
private suspend fun extractSourcesViaOnDemandWebView(
    context: android.content.Context,
    targetUrl: String,
    gson: Gson,
    onCreated: (WebView) -> Unit,
    onDestroyed: (WebView) -> Unit
): List<StreamSource> {
    val wv = withContext(Dispatchers.Main) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(1, 1)
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = false
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val url = request?.url?.toString() ?: return null
                    if (url.contains("disable-devtool")) {
                        return WebResourceResponse(
                            "application/javascript",
                            "UTF-8",
                            ByteArrayInputStream("window.DisableDevtool = function(){};".toByteArray())
                        )
                    }
                    if (url.contains("acscdn.com") || url.contains("histats.com")) {
                        return WebResourceResponse("application/javascript", "UTF-8", ByteArrayInputStream("".toByteArray()))
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript("window.DisableDevtool = function(){};", null)
                }
            }
            onCreated(this)
            loadUrl(targetUrl)
        }
    }

    var extracted: List<StreamSource> = emptyList()
    try {
        var attempts = 0
        while (attempts < 20 && extracted.isEmpty()) {
            delay(500)
            attempts++
            val resultJson = kotlinx.coroutines.suspendCancellableCoroutine<String?> { cont ->
                wv.post {
                    wv.evaluateJavascript(
                        "(function() { return (typeof sources !== 'undefined' && sources && sources.length > 0) ? JSON.stringify(sources) : ''; })()"
                    ) { res ->
                        if (cont.isActive) cont.resumeWith(Result.success(res))
                    }
                }
            }
            val cleaned = resultJson?.trim('\"')?.replace("\\\"", "\"")?.replace("\\\\", "\\") ?: ""
            if (cleaned.isNotBlank() && cleaned.startsWith("[") && cleaned.endsWith("]")) {
                try {
                    val listType = object : TypeToken<List<StreamSource>>() {}.type
                    val parsed: List<StreamSource> = gson.fromJson(cleaned, listType)
                    val valid = parsed.filter { it.file.isNotBlank() }
                    if (valid.isNotEmpty()) {
                        AppLog.d("CineTV_Player", "Headless WebView sob demanda extraiu ${valid.size} fontes com sucesso!")
                        extracted = valid
                    }
                } catch (e: Exception) {
                    AppLog.e("CineTV_Player", "Erro ao deserializar fontes do WebView: ${e.message}")
                }
            }
        }
    } finally {
        withContext(Dispatchers.Main) {
            disposeWebView(wv)
            onDestroyed(wv)
        }
    }
    return extracted
}

private fun disposeWebView(wv: WebView) {
    runCatching {
        wv.stopLoading()
        wv.loadUrl("about:blank")
        wv.clearHistory()
        wv.removeAllViews()
        wv.destroy()
        AppLog.d("CineTV_Player", "Headless WebView descartada imediatamente.")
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
