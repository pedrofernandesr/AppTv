package com.pedro.cinetv.ui.components

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pedro.cinetv.R
import com.pedro.cinetv.ui.theme.LocalReducedMotion
import com.pedro.cinetv.ui.theme.NeoColors
import com.pedro.cinetv.ui.theme.NeoDimens
import com.pedro.cinetv.ui.theme.NeoMotion
import com.pedro.cinetv.ui.theme.NeoType
import java.util.Locale

@Composable
fun NeoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.PosterScale else 1f,
        animationSpec = tween(if (reducedMotion) 0 else NeoMotion.FocusMs),
        label = "neoCardScale"
    )
    val shape = RoundedCornerShape(NeoDimens.RadiusMd)

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(NeoColors.Surface, shape)
            .border(
                width = if (isFocused) NeoDimens.BorderFocus else NeoDimens.BorderRest,
                color = if (isFocused) NeoColors.FocusRing else NeoColors.BorderRest,
                shape = shape
            )
            .semantics(mergeDescendants = true) {}
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick, role = Role.Button),
        content = content
    )
}

@Composable
fun NeoPosterCard(
    posterUrl: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadFailed by remember(posterUrl) { mutableStateOf(false) }
    val imageRequest = remember(posterUrl) {
        ImageRequest.Builder(context)
            .data(posterUrl)
            .size(220, 330)
            .build()
    }
    NeoCard(
        onClick = onClick,
        modifier = modifier
            .width(NeoDimens.PosterW)
            .height(NeoDimens.PosterH)
    ) {
        if (posterUrl.isNotBlank() && !loadFailed) {
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(NeoColors.SurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(NeoColors.Accent)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = title,
                        style = NeoType.CardTitle,
                        color = NeoColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun NeoBackdropCard(
    backdropUrl: String,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(backdropUrl) {
        ImageRequest.Builder(context)
            .data(backdropUrl)
            .size(360, 203)
            .build()
    }
    NeoCard(
        onClick = onClick,
        modifier = modifier
            .width(NeoDimens.BackdropW)
            .height(NeoDimens.BackdropH)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            1.0f to NeoColors.Bg.copy(alpha = 0.92f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = title,
                style = NeoType.CardTitle,
                color = NeoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = NeoType.Badge,
                    color = NeoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Card de episódio para séries na tela de detalhes.
 */
@Composable
fun NeoEpisodeCard(
    episodeNumber: Int,
    name: String,
    stillUrl: String,
    runtimeMinutes: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(stillUrl) {
        ImageRequest.Builder(context)
            .data(stillUrl)
            .size(320, 180)
            .build()
    }
    NeoCard(
        onClick = onClick,
        modifier = modifier
            .width(220.dp)
            .height(124.dp)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.38f to Color.Transparent,
                            1.0f to NeoColors.Bg.copy(alpha = 0.94f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.episode_card_label, episodeNumber, name),
                style = NeoType.CardTitle,
                color = NeoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (runtimeMinutes != null && runtimeMinutes > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pluralStringResource(R.plurals.runtime_minutes, runtimeMinutes, runtimeMinutes),
                    style = NeoType.Badge,
                    color = NeoColors.Accent
                )
            }
        }
    }
}

/**
 * Card da fileira 'Continuar assistindo' com indicador de progresso em pílula na base.
 */
@Composable
fun NeoContinueWatchingCard(
    item: com.pedro.cinetv.data.local.ContinueWatchingItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(item.fullBackdropUrl) {
        ImageRequest.Builder(context)
            .data(item.fullBackdropUrl)
            .size(360, 203)
            .build()
    }
    val sub = if (item.isTv) {
        stringResource(R.string.continue_watching_series_sub, item.season, item.episode)
    } else {
        stringResource(R.string.media_type_movie)
    }
    val percentWatched = (item.progressRatio * 100f).toInt().coerceIn(0, 100)
    val a11yDescription = stringResource(
        R.string.a11y_continue_watching_card,
        item.title,
        sub,
        percentWatched
    )

    NeoCard(
        onClick = onClick,
        modifier = modifier
            .width(NeoDimens.BackdropW)
            .height(NeoDimens.BackdropH)
            .semantics(mergeDescendants = true) {
                contentDescription = a11yDescription
            }
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.22f to Color.Transparent,
                            0.55f to NeoColors.Bg.copy(alpha = 0.72f),
                            1.0f to NeoColors.Bg.copy(alpha = 0.96f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = item.title,
                style = NeoType.CardTitle,
                color = NeoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sub,
                style = NeoType.Badge,
                color = NeoColors.TextSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NeoColors.Slate)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(item.progressRatio.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(50))
                        .background(NeoColors.Accent)
                )
            }
        }
    }
}

enum class NeoButtonVariant { Primary, Secondary, Destructive }

@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: NeoButtonVariant = NeoButtonVariant.Primary,
    isSelected: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.ButtonScale else 1f,
        animationSpec = tween(if (reducedMotion) 0 else NeoMotion.FocusMs),
        label = "buttonScale"
    )
    val shape = RoundedCornerShape(50)

    val bg = when {
        isFocused -> NeoColors.FocusRing
        variant == NeoButtonVariant.Primary -> NeoColors.Accent
        variant == NeoButtonVariant.Destructive -> NeoColors.RedBadge
        isSelected -> NeoColors.AccentSoft
        else -> NeoColors.SurfaceElevated.copy(alpha = 0.92f)
    }
    val textColor = when {
        isFocused -> NeoColors.OnFocus
        variant == NeoButtonVariant.Primary -> NeoColors.OnAccent
        variant == NeoButtonVariant.Destructive -> Color.White
        isSelected -> NeoColors.Accent
        else -> NeoColors.TextPrimary
    }
    val borderColor = when {
        isFocused -> Color.Transparent
        variant == NeoButtonVariant.Primary || variant == NeoButtonVariant.Destructive -> Color.Transparent
        isSelected -> NeoColors.Accent
        else -> NeoColors.BorderInteractive
    }
    val borderWidth = when {
        isFocused || variant == NeoButtonVariant.Primary || variant == NeoButtonVariant.Destructive -> 0.dp
        isSelected -> 1.5.dp
        else -> NeoDimens.BorderRest
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(NeoDimens.ButtonH)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg, shape)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(width = borderWidth, color = borderColor, shape = shape)
                } else Modifier
            )
            .semantics {
                if (isSelected) selected = true
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 22.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isFocused) NeoColors.OnFocus else NeoColors.Accent)
                )
            }
            Text(
                text = text,
                style = if (!isFocused && (variant == NeoButtonVariant.Primary || variant == NeoButtonVariant.Destructive)) {
                    NeoType.Button.copy(fontWeight = FontWeight.Bold)
                } else {
                    NeoType.Button
                },
                color = textColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Botão circular minimalista com ícone vetorial para navegação e controles do player.
 */
@Composable
fun NeoIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = NeoDimens.MinTouchTarget
) {
    val reducedMotion = LocalReducedMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) 1.08f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else NeoMotion.FocusMs),
        label = "iconButtonScale"
    )

    val bg = if (isFocused) NeoColors.FocusRing else NeoColors.SurfaceElevated
    val iconColor = if (isFocused) NeoColors.OnFocus else NeoColors.TextPrimary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg, CircleShape)
            .then(
                if (!isFocused) {
                    Modifier.border(width = NeoDimens.BorderRest, color = NeoColors.BorderInteractive, shape = CircleShape)
                } else Modifier
            )
            .semantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick, role = Role.Button)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(buttonSize * 0.52f)
        )
    }
}

/**
 * Pílula arredondada compacta para filtros, temporadas e fontes de reprodução.
 */
@Composable
fun NeoPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    role: Role = Role.Button
) {
    val reducedMotion = LocalReducedMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.ButtonScale else 1f,
        animationSpec = tween(if (reducedMotion) 0 else NeoMotion.FocusMs),
        label = "pillScale"
    )
    val shape = RoundedCornerShape(50)

    val bg = when {
        isFocused -> NeoColors.FocusRing
        isSelected -> NeoColors.AccentSoft
        else -> NeoColors.Surface.copy(alpha = 0.85f)
    }
    val textColor = when {
        isFocused -> NeoColors.OnFocus
        isSelected -> NeoColors.Accent
        else -> NeoColors.TextSecondary
    }
    val borderColor = when {
        isFocused -> Color.Transparent
        isSelected -> NeoColors.Accent
        else -> NeoColors.BorderInteractive
    }
    val borderWidth = when {
        isFocused -> 0.dp
        isSelected -> 1.5.dp
        else -> NeoDimens.BorderRest
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(NeoDimens.MinTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg, shape)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(width = borderWidth, color = borderColor, shape = shape)
                } else Modifier
            )
            .semantics {
                if (role == Role.Tab || isSelected) {
                    selected = isSelected
                }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick, role = role)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isFocused) NeoColors.OnFocus else NeoColors.Accent)
                )
            }
            Text(
                text = text,
                style = NeoType.Badge,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Barra de progresso / Seekbar interativa para Smart TV.
 * Permite ao usuário arrastar o progresso usando o controle remoto (D-Pad Esquerda/Direita)
 * com indicador circular em destaque e salto direto ao clicar OK/Enter.
 */
@Composable
fun NeoSeekbar(
    currentPositionMs: Long,
    durationMs: Long,
    scrubPositionMs: Long?,
    onScrub: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val displayPos = scrubPositionMs ?: currentPositionMs
    val progress = if (durationMs > 0) (displayPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val trackHeight by animateFloatAsState(
        targetValue = if (isFocused) 7f else 4f,
        animationSpec = tween(if (reducedMotion) 0 else NeoMotion.FocusMs),
        label = "trackHeight"
    )
    val trackShape = RoundedCornerShape(50)
    val timelineLabel = stringResource(R.string.a11y_seekbar_label)
    val stateDesc = stringResource(
        R.string.a11y_seekbar_state,
        formatSeekbarTime(displayPos),
        formatSeekbarTime(durationMs)
    )

    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(NeoDimens.MinTouchTarget)
            .semantics {
                contentDescription = timelineLabel
                stateDescription = stateDesc
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                setProgress { target ->
                    if (durationMs > 0L) {
                        val targetMs = (durationMs * target.coerceIn(0f, 1f)).toLong()
                        onSeekCommit(targetMs)
                        true
                    } else {
                        false
                    }
                }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            val current = scrubPositionMs ?: currentPositionMs
                            val step = (durationMs / 100).coerceIn(15_000L, 60_000L)
                            val newPos = (current - step).coerceAtLeast(0L)
                            onScrub(newPos)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            val current = scrubPositionMs ?: currentPositionMs
                            val step = (durationMs / 100).coerceIn(15_000L, 60_000L)
                            val newPos = (current + step).coerceAtMost(durationMs)
                            onScrub(newPos)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            val target = scrubPositionMs ?: currentPositionMs
                            onSeekCommit(target)
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        val totalWidth = maxWidth

        // Track de fundo em pílula com contraste >= 3:1 (WCAG 1.4.11)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight.dp)
                .clip(trackShape)
                .background(NeoColors.Slate, trackShape)
        )

        // Track preenchido
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(trackHeight.dp)
                .clip(trackShape)
                .background(NeoColors.Accent, trackShape)
        )

        // Thumb circular visível quando focado
        if (isFocused) {
            val thumbSize = 16.dp
            val thumbOffset = ((totalWidth - thumbSize) * progress).coerceAtLeast(0.dp)

            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(NeoColors.FocusRing, CircleShape)
                    .border(2.dp, NeoColors.Accent, CircleShape)
            )
        }
    }
}

private fun formatSeekbarTime(ms: Long): String {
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

@Composable
fun NeoBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = NeoColors.TextSecondary
) {
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(NeoColors.SurfaceElevated, shape)
            .border(NeoDimens.BorderRest, NeoColors.BorderRest, shape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = NeoType.Badge,
            color = accentColor,
            maxLines = 1
        )
    }
}

@Composable
fun NeoRatingBar(
    voteAverage: Double,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val formatted = String.format(Locale.getDefault(), "%.1f", voteAverage)
    val ratingDesc = stringResource(R.string.a11y_rating, formatted)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(shape)
            .background(NeoColors.SurfaceElevated, shape)
            .border(NeoDimens.BorderRest, NeoColors.BorderRest, shape)
            .semantics(mergeDescendants = true) {
                contentDescription = ratingDesc
            }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = NeoColors.Accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = formatted,
            style = NeoType.Timecode,
            color = NeoColors.TextPrimary
        )
    }
}

@Composable
fun NeoMetadataStripe(
    modifier: Modifier = Modifier,
    stripeColor: Color = NeoColors.Accent,
    content: @Composable ColumnScope.() -> Unit
) {
    Row(modifier = modifier.height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier
                .width(NeoDimens.StripeAccent)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(stripeColor)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(content = content)
    }
}

@Composable
fun NeoSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = NeoType.Section,
        color = NeoColors.TextPrimary,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun NeoSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onMoveDown: (() -> Unit)? = null,
    onMoveLeftFromStart: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
    }

    LaunchedEffect(query) {
        if (query != textFieldValue.text) {
            textFieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
        }
    }

    val moveDownAction: () -> Unit = {
        keyboardController?.hide()
        if (onMoveDown != null) {
            onMoveDown()
        } else {
            focusManager.moveFocus(FocusDirection.Down)
        }
    }

    val capsuleShape = RoundedCornerShape(18.dp)
    val clearSearchDesc = stringResource(R.string.a11y_clear_search)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(capsuleShape)
            .background(if (isFocused) NeoColors.SurfaceFocused else NeoColors.SurfaceElevated, capsuleShape)
            .border(
                width = if (isFocused) NeoDimens.BorderFocus else NeoDimens.BorderRest,
                color = if (isFocused) NeoColors.FocusRing else NeoColors.BorderInteractive,
                shape = capsuleShape
            )
            .onFocusChanged { isFocused = it.hasFocus }
            .padding(horizontal = 18.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = if (isFocused) NeoColors.Accent else NeoColors.TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = NeoType.Body,
                    color = NeoColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = textFieldValue,
                onValueChange = { newValue ->
                    textFieldValue = newValue
                    if (newValue.text != query) {
                        onQueryChange(newValue.text)
                    }
                },
                textStyle = NeoType.Body.copy(color = NeoColors.TextPrimary),
                cursorBrush = SolidColor(NeoColors.Accent),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { moveDownAction() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                            Key.DirectionDown -> {
                                moveDownAction()
                                true
                            }
                            Key.DirectionLeft -> {
                                val atStart = textFieldValue.text.isEmpty() ||
                                    (textFieldValue.selection.start == 0 && textFieldValue.selection.end == 0)
                                if (atStart) {
                                    keyboardController?.hide()
                                    if (onMoveLeftFromStart != null) {
                                        onMoveLeftFromStart()
                                    } else {
                                        focusManager.moveFocus(FocusDirection.Left)
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                            Key.DirectionRight -> {
                                val atEnd = textFieldValue.text.isNotEmpty() &&
                                    textFieldValue.selection.start == textFieldValue.text.length &&
                                    textFieldValue.selection.end == textFieldValue.text.length
                                if (atEnd) {
                                    focusManager.moveFocus(FocusDirection.Right)
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    }
            )
        }
        if (query.isNotEmpty()) {
            Spacer(modifier = Modifier.width(10.dp))
            var isClearFocused by remember { mutableStateOf(false) }
            val clearShape = RoundedCornerShape(50)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = NeoDimens.MinTouchTarget,
                        minHeight = NeoDimens.MinTouchTarget
                    )
                    .height(NeoDimens.MinTouchTarget)
                    .clip(clearShape)
                    .background(
                        if (isClearFocused) NeoColors.FocusRing else NeoColors.Surface,
                        clearShape
                    )
                    .then(
                        if (!isClearFocused) {
                            Modifier.border(NeoDimens.BorderRest, NeoColors.BorderInteractive, clearShape)
                        } else Modifier
                    )
                    .semantics {
                        contentDescription = clearSearchDesc
                    }
                    .onFocusChanged { isClearFocused = it.isFocused }
                    .clickable(role = Role.Button) {
                        onQueryChange("")
                        runCatching { focusRequester?.requestFocus() }
                    }
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_clear),
                    style = NeoType.Badge,
                    color = if (isClearFocused) NeoColors.OnFocus else NeoColors.TextSecondary
                )
            }
        }
    }
}
