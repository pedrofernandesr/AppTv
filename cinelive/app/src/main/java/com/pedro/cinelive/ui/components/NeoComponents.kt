package com.pedro.cinelive.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pedro.cinelive.R
import com.pedro.cinelive.data.epg.DynamicEpgProvider
import com.pedro.cinelive.data.model.CategoryItem
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.SportsEvent
import com.pedro.cinelive.ui.theme.LocalReducedMotion
import com.pedro.cinelive.ui.theme.NeoColors
import com.pedro.cinelive.ui.theme.NeoDimens
import com.pedro.cinelive.ui.theme.NeoMotion
import com.pedro.cinelive.ui.theme.NeoType
import kotlinx.coroutines.delay

private val StudioLogoBg = Color(0xFFCBD5E1)
private val StudioLogoBorder = Color(0xFF94A3B8)

enum class NeoButtonVariant {
    Primary,
    Secondary
}

/**
 * Botão pílula reutilizável alinhado ao Obsidian Studio (WCAG AA + foco D-Pad + movimento reduzido).
 */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: NeoButtonVariant = NeoButtonVariant.Primary,
    isSelected: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.ButtonScale else 1f,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "neoButtonScale"
    )
    val shape = RoundedCornerShape(50)

    val bg = when {
        isFocused -> NeoColors.FocusRing
        variant == NeoButtonVariant.Primary -> NeoColors.Accent
        isSelected -> NeoColors.AccentSoft
        else -> NeoColors.SurfaceElevated.copy(alpha = 0.92f)
    }
    val textColor = when {
        isFocused -> NeoColors.OnFocus
        variant == NeoButtonVariant.Primary -> NeoColors.OnAccent
        isSelected -> NeoColors.Accent
        else -> NeoColors.TextPrimary
    }
    val borderColor = when {
        isFocused -> Color.Transparent
        variant == NeoButtonVariant.Primary -> Color.Transparent
        isSelected -> NeoColors.Accent
        else -> NeoColors.BorderInteractive
    }
    val borderWidth = when {
        isFocused || variant == NeoButtonVariant.Primary -> 0.dp
        isSelected -> 1.5.dp
        else -> NeoDimens.BorderRest
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(NeoDimens.ButtonH)
            .zIndex(if (isFocused) 2f else 0f)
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
            .semantics(mergeDescendants = true) {
                selected = isSelected
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp)
    ) {
        Text(
            text = text,
            style = if (!isFocused && variant == NeoButtonVariant.Primary) {
                NeoType.Button.copy(fontWeight = FontWeight.Bold)
            } else {
                NeoType.Button
            },
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Cartão de estado vazio estilizado no Obsidian Studio.
 */
@Composable
fun NeoEmptyStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(NeoDimens.RadiusMd)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NeoColors.Surface, shape)
            .border(NeoDimens.BorderRest, NeoColors.BorderRest, shape)
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Text(
            text = message,
            style = NeoType.Body,
            color = NeoColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun NeoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val reducedMotion = LocalReducedMotion.current
    val shape = RoundedCornerShape(NeoDimens.RadiusMd)
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.ButtonScale else 1f,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "neoCardScale"
    )

    val bgColor = when {
        isFocused -> NeoColors.SurfaceFocused
        isSelected -> NeoColors.AccentSoft
        else -> NeoColors.Surface
    }
    val borderWidth = when {
        isFocused -> NeoDimens.BorderFocus
        isSelected -> 1.5.dp
        else -> NeoDimens.BorderRest
    }
    val borderColor = when {
        isFocused -> NeoColors.FocusRing
        isSelected -> NeoColors.Accent
        else -> NeoColors.BorderRest
    }

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor, shape)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .semantics(mergeDescendants = true) {
                selected = isSelected
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick),
        content = content
    )
}

/**
 * Card de canal utilizado dentro do menu lateral (Drawer) de TV ao vivo.
 */
@Composable
fun NeoChannelCard(
    channel: ChannelItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val logoShape = RoundedCornerShape(NeoDimens.RadiusSm)
    val pillShape = RoundedCornerShape(50)

    NeoCard(
        onClick = onClick,
        isSelected = isCurrent,
        modifier = modifier
            .fillMaxWidth()
            .height(NeoDimens.ChannelCardH)
            .onFocusChanged { isFocused = it.isFocused }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Logotipo do canal em tile cinza-estúdio equilibrado (menor ofuscamento em sala escura)
            Box(
                modifier = Modifier
                    .size(58.dp, 46.dp)
                    .clip(logoShape)
                    .background(StudioLogoBg, logoShape)
                    .border(
                        width = 1.dp,
                        color = if (isFocused) NeoColors.FocusRing.copy(alpha = 0.7f) else StudioLogoBorder,
                        shape = logoShape
                    )
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!channel.logoUrl.isNullOrEmpty()) {
                    val context = LocalContext.current
                    val logoRequest = remember(channel.logoUrl) {
                        ImageRequest.Builder(context)
                            .data(channel.logoUrl)
                            .size(160, 120)
                            .build()
                    }
                    AsyncImage(
                        model = logoRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = channel.name.take(3).uppercase(),
                        style = NeoType.Badge,
                        color = Color(0xFF0F172A)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Nome e programa atual
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = channel.name,
                        style = NeoType.CardTitle,
                        color = NeoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isCurrent) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(NeoColors.RedBadge, pillShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.badge_on_air),
                                style = NeoType.Badge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                val activeEpg = remember(channel) { DynamicEpgProvider.getActiveEpg(channel) }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = activeEpg.title,
                    style = NeoType.EpgTime,
                    color = if (isFocused) NeoColors.Accent else NeoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Pílula / Chip de Categoria para filtragem rápida no menu lateral e catálogo.
 */
@Composable
fun NeoCategoryChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val reducedMotion = LocalReducedMotion.current
    val chipShape = RoundedCornerShape(50)
    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.ButtonScale else 1f,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "neoChipScale"
    )

    val bg = when {
        isFocused -> NeoColors.FocusRing
        isSelected -> NeoColors.AccentSoft
        else -> NeoColors.Surface
    }
    val textColor = when {
        isFocused -> NeoColors.OnFocus
        isSelected -> NeoColors.Accent
        else -> NeoColors.TextSecondary
    }
    val borderWidth = when {
        isFocused -> 1.5.dp
        isSelected -> 1.5.dp
        else -> NeoDimens.BorderRest
    }
    val borderColor = when {
        isFocused -> NeoColors.FocusRing
        isSelected -> NeoColors.Accent
        else -> NeoColors.BorderInteractive
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(NeoDimens.MinTouchTarget)
            .clip(chipShape)
            .background(bg, chipShape)
            .border(width = borderWidth, color = borderColor, shape = chipShape)
            .semantics(mergeDescendants = true) {
                selected = isSelected
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            color = if (isFocused) NeoColors.OnFocus else NeoColors.Accent,
                            shape = CircleShape
                        )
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
 * Banner EPG flutuante estilo Cinema OSD que sobrepõe a transmissão ao vivo.
 */
@Composable
fun NeoEpgBanner(
    channel: ChannelItem,
    embedIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    val bannerShape = RoundedCornerShape(NeoDimens.RadiusLg)
    val logoShape = RoundedCornerShape(12.dp)
    val pillShape = RoundedCornerShape(50)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clip(bannerShape)
            .background(NeoColors.Surface.copy(alpha = 0.94f), bannerShape)
            .border(NeoDimens.BorderRest, NeoColors.BorderRest, bannerShape)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Logotipo em moldura equilibrada para contraste consistente
            if (!channel.logoUrl.isNullOrEmpty()) {
                Box(
                    modifier = Modifier
                        .size(72.dp, 54.dp)
                        .clip(logoShape)
                        .background(StudioLogoBg, logoShape)
                        .border(1.dp, StudioLogoBorder, logoShape)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val context = LocalContext.current
                    val logoRequest = remember(channel.logoUrl) {
                        ImageRequest.Builder(context)
                            .data(channel.logoUrl)
                            .size(160, 120)
                            .build()
                    }
                    AsyncImage(
                        model = logoRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(18.dp))
            }

            // Metadados do Canal e Programa
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pill AO VIVO (WCAG AA 5.52:1)
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(NeoColors.RedBadge, pillShape)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.badge_live),
                            style = NeoType.Badge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }

                    Text(
                        text = channel.name,
                        style = NeoType.Section,
                        color = NeoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    channel.category?.takeIf { it.isNotBlank() }?.let { cat ->
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(NeoColors.SurfaceElevated, pillShape)
                                .border(1.dp, NeoColors.BorderRest, pillShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = cat,
                                style = NeoType.Badge,
                                color = NeoColors.Accent,
                                maxLines = 1
                            )
                        }
                    }
                }

                val activeEpg = remember(channel) { DynamicEpgProvider.getActiveEpg(channel) }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = activeEpg.title,
                        style = NeoType.CardTitle,
                        color = NeoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (activeEpg.formattedTime.isNotBlank()) {
                        Text(
                            text = activeEpg.formattedTime,
                            style = NeoType.EpgTime,
                            color = NeoColors.TextSecondary,
                            maxLines = 1
                        )
                    }
                }

                if (!activeEpg.nextTitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val nextSuffix = if (!activeEpg.nextFormattedTime.isNullOrBlank()) {
                        " (${activeEpg.nextFormattedTime})"
                    } else ""
                    Text(
                        text = stringResource(R.string.epg_up_next, "${activeEpg.nextTitle}$nextSuffix"),
                        style = NeoType.EpgTime,
                        color = NeoColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (channel.embeds.size > 1) {
                    val activeEmbed = channel.embeds.getOrNull(embedIndex)
                    val rawProvider = activeEmbed?.provider?.trim().orEmpty()
                    val providerLabel = when {
                        rawProvider.isBlank() -> stringResource(R.string.epg_provider_primary)
                        rawProvider.equals("Rei dos Embeds", ignoreCase = true) ->
                            stringResource(R.string.epg_provider_alternative)
                        else -> rawProvider
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.epg_signal_info,
                            embedIndex + 1,
                            channel.embeds.size,
                            providerLabel
                        ),
                        style = NeoType.Badge,
                        color = NeoColors.Accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Dicas descobríveis de atalhos do controle remoto
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(NeoColors.BorderRest)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.hint_epg_controls),
            style = NeoType.EpgTime,
            color = NeoColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NeoBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = NeoColors.TextSecondary
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(pillShape)
            .background(NeoColors.SurfaceElevated, pillShape)
            .border(NeoDimens.BorderRest, NeoColors.BorderRest, pillShape)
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

/**
 * Card de canal em formato de grade/catálogo (4 colunas para TV).
 */
@Composable
fun NeoCatalogCard(
    channel: ChannelItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val reducedMotion = LocalReducedMotion.current
    val cardShape = RoundedCornerShape(NeoDimens.RadiusMd)
    val logoShape = RoundedCornerShape(NeoDimens.RadiusSm)
    val pillShape = RoundedCornerShape(50)

    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.CardScale else 1f,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "neoCatalogCardScale"
    )

    val bgColor = when {
        isFocused -> NeoColors.SurfaceFocused
        isCurrent -> NeoColors.AccentSoft
        else -> NeoColors.Surface
    }
    val borderWidth = when {
        isFocused -> NeoDimens.BorderFocus
        isCurrent -> 1.5.dp
        else -> NeoDimens.BorderRest
    }
    val borderColor = when {
        isFocused -> NeoColors.FocusRing
        isCurrent -> NeoColors.Accent
        else -> NeoColors.BorderRest
    }

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(bgColor, cardShape)
            .border(width = borderWidth, color = borderColor, shape = cardShape)
            .semantics(mergeDescendants = true) {
                selected = isCurrent
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Área superior: Logo e Pills de status sem colisão
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(logoShape)
                    .background(StudioLogoBg, logoShape)
                    .border(1.dp, StudioLogoBorder, logoShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 8.dp, top = 26.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!channel.logoUrl.isNullOrEmpty()) {
                        val context = LocalContext.current
                        val logoRequest = remember(channel.logoUrl) {
                            ImageRequest.Builder(context)
                                .data(channel.logoUrl)
                                .size(220, 120)
                                .build()
                        }
                        AsyncImage(
                            model = logoRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = channel.name.take(4).uppercase(),
                            style = NeoType.Section.copy(fontSize = 18.sp),
                            color = Color(0xFF0F172A)
                        )
                    }
                }

                // Linha de badges no topo com espaço garantido e truncamento seguro (sem colisão)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(pillShape)
                            .background(NeoColors.Bg.copy(alpha = 0.88f), pillShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = channel.category?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.fallback_category_channel),
                            style = NeoType.Badge.copy(color = NeoColors.Accent, fontSize = 14.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isCurrent) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(NeoColors.RedBadge, pillShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.badge_on_air),
                                style = NeoType.Badge.copy(
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Nome do Canal
            Text(
                text = channel.name,
                style = NeoType.CardTitle,
                color = if (isFocused) NeoColors.Accent else NeoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Programa Atual
            val activeEpg = remember(channel) { DynamicEpgProvider.getActiveEpg(channel) }
            Text(
                text = activeEpg.title,
                style = NeoType.EpgTime,
                color = if (isFocused) NeoColors.TextPrimary else NeoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NeoSportsDrawerCard(
    event: SportsEvent,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val thumbShape = RoundedCornerShape(NeoDimens.RadiusSm)
    val pillShape = RoundedCornerShape(50)

    NeoCard(
        onClick = onClick,
        isSelected = isCurrent,
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp)
            .onFocusChanged { isFocused = it.isFocused }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp, 50.dp)
                    .clip(thumbShape)
                    .background(NeoColors.SurfaceElevated, thumbShape)
                    .border(
                        width = 1.dp,
                        color = if (isFocused) NeoColors.FocusRing.copy(alpha = 0.6f) else NeoColors.BorderRest,
                        shape = thumbShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                val imgUrl = event.poster ?: event.teams?.home?.logo
                if (!imgUrl.isNullOrBlank()) {
                    val context = LocalContext.current
                    val req = remember(imgUrl) {
                        ImageRequest.Builder(context)
                            .data(imgUrl)
                            .size(160, 120)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = stringResource(R.string.fallback_sports_short),
                        style = NeoType.Badge,
                        color = NeoColors.Accent
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(
                                color = if (event.isLive) NeoColors.RedBadge else NeoColors.AccentSoft,
                                shape = pillShape
                            )
                            .border(
                                width = 1.dp,
                                color = if (event.isLive) NeoColors.RedBadge else NeoColors.Accent,
                                shape = pillShape
                            )
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (event.isLive) stringResource(R.string.badge_live) else event.formattedStartHour(),
                            style = NeoType.Badge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (event.isLive) Color.White else NeoColors.Accent,
                            maxLines = 1
                        )
                    }
                    if (event.embeds.size > 1) {
                        Text(
                            text = pluralStringResource(R.plurals.signals_count, event.embeds.size, event.embeds.size),
                            style = NeoType.EpgTime,
                            color = if (isFocused) NeoColors.Accent else NeoColors.TextMuted,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.title ?: stringResource(R.string.fallback_sports_event),
                    style = NeoType.CardTitle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                    color = NeoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.competition ?: event.category ?: stringResource(R.string.fallback_sports_category),
                    style = NeoType.EpgTime,
                    color = if (isFocused) NeoColors.Accent else NeoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NeoSportsCatalogCard(
    event: SportsEvent,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val reducedMotion = LocalReducedMotion.current
    val cardShape = RoundedCornerShape(NeoDimens.RadiusMd)
    val thumbShape = RoundedCornerShape(NeoDimens.RadiusSm)
    val pillShape = RoundedCornerShape(50)

    val scale by animateFloatAsState(
        targetValue = if (isFocused && !reducedMotion) NeoMotion.CardScale else 1f,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "neoSportsCatalogCardScale"
    )

    val bgColor = when {
        isFocused -> NeoColors.SurfaceFocused
        isCurrent -> NeoColors.AccentSoft
        else -> NeoColors.Surface
    }
    val borderWidth = when {
        isFocused -> NeoDimens.BorderFocus
        isCurrent -> 1.5.dp
        else -> NeoDimens.BorderRest
    }
    val borderColor = when {
        isFocused -> NeoColors.FocusRing
        isCurrent -> NeoColors.Accent
        else -> NeoColors.BorderRest
    }

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(bgColor, cardShape)
            .border(width = borderWidth, color = borderColor, shape = cardShape)
            .semantics(mergeDescendants = true) {
                selected = isCurrent
            }
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(thumbShape)
                    .background(NeoColors.SurfaceElevated, thumbShape)
                    .border(1.dp, NeoColors.BorderRest, thumbShape),
                contentAlignment = Alignment.Center
            ) {
                val imgUrl = event.poster ?: event.teams?.home?.logo
                if (!imgUrl.isNullOrBlank()) {
                    val context = LocalContext.current
                    val req = remember(imgUrl) {
                        ImageRequest.Builder(context)
                            .data(imgUrl)
                            .size(280, 158)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = event.category ?: stringResource(R.string.fallback_sports_category),
                        style = NeoType.Badge,
                        color = NeoColors.Accent
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(
                                color = if (event.isLive) NeoColors.RedBadge else NeoColors.Bg.copy(alpha = 0.88f),
                                shape = pillShape
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (event.isLive) stringResource(R.string.badge_live) else event.formattedStartHour(),
                            style = NeoType.Badge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (event.isLive) Color.White else NeoColors.Accent,
                            maxLines = 1
                        )
                    }

                    if (event.embeds.size > 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(NeoColors.Bg.copy(alpha = 0.88f), pillShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = pluralStringResource(R.plurals.signals_count, event.embeds.size, event.embeds.size),
                                style = NeoType.Badge.copy(fontSize = 14.sp),
                                color = NeoColors.TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = event.title ?: stringResource(R.string.fallback_sports_event),
                style = NeoType.CardTitle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                color = if (isFocused) NeoColors.Accent else NeoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = event.competition ?: event.category ?: stringResource(R.string.fallback_sports_category),
                style = NeoType.EpgTime,
                color = if (isFocused) NeoColors.TextPrimary else NeoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Visualização completa em Grade/Catálogo (4 colunas para TV).
 */
@Composable
fun NeoCatalogGridOverlay(
    channels: List<ChannelItem>,
    categories: List<CategoryItem>,
    selectedCategory: CategoryItem?,
    currentChannel: ChannelItem?,
    onCategorySelect: (CategoryItem) -> Unit,
    onChannelSelect: (ChannelItem) -> Unit,
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
    firstFocusRequester: FocusRequester? = null,
    sportsEvents: List<SportsEvent> = emptyList(),
    onSportsEventSelect: (SportsEvent) -> Unit = {},
    isSportsSelected: Boolean = false
) {
    val gridFirstCardFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }
    val selectedCategoryIndex = remember(categories, selectedCategory) {
        categories.indexOfFirst { it.id == selectedCategory?.id }.coerceAtLeast(0)
    }

    LaunchedEffect(Unit) {
        val target = firstFocusRequester ?: closeFocusRequester
        for (attempt in 1..4) {
            if (attempt > 1) delay(30L * attempt)
            if (runCatching { target.requestFocus() }.isSuccess) break
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Bg.copy(alpha = 0.96f))
            .padding(horizontal = NeoDimens.SafeH, vertical = NeoDimens.SafeV)
    ) {
        // Cabeçalho da Grade em linha única
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(NeoColors.Accent, CircleShape)
                )
                val headerLabel = if (isSportsSelected) {
                    stringResource(
                        R.string.catalog_title_sports,
                        pluralStringResource(R.plurals.events_count, sportsEvents.size, sportsEvents.size)
                    )
                } else {
                    stringResource(
                        R.string.catalog_title_channels,
                        pluralStringResource(R.plurals.channels_count, channels.size, channels.size)
                    )
                }
                Text(
                    text = headerLabel,
                    style = NeoType.Section,
                    color = NeoColors.TextPrimary,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.hint_catalog_controls),
                    style = NeoType.EpgTime,
                    color = NeoColors.TextMuted
                )
                NeoButton(
                    text = stringResource(R.string.action_back),
                    onClick = onClose,
                    variant = NeoButtonVariant.Secondary,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .focusProperties {
                            if (firstFocusRequester != null) {
                                down = firstFocusRequester
                            }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Filtro de Categorias em Linha com padding contra clipping de foco
        val hasItems = if (isSportsSelected) sportsEvents.isNotEmpty() else channels.isNotEmpty()
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(categories, key = { _, cat -> cat.id }) { index, cat ->
                NeoCategoryChip(
                    text = cat.name,
                    isSelected = cat.id == selectedCategory?.id,
                    onClick = { onCategorySelect(cat) },
                    modifier = Modifier
                        .then(
                            if (index == selectedCategoryIndex && firstFocusRequester != null) {
                                Modifier.focusRequester(firstFocusRequester)
                            } else Modifier
                        )
                        .focusProperties {
                            up = closeFocusRequester
                            if (hasItems) {
                                down = gridFirstCardFocusRequester
                            }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Grade de Canais / Eventos ou Estado Vazio
        if (!hasItems) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                NeoEmptyStateCard(
                    message = if (isSportsSelected) {
                        stringResource(R.string.empty_sports_events)
                    } else {
                        stringResource(R.string.empty_channels_category)
                    },
                    modifier = Modifier.widthIn(max = 520.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isSportsSelected) {
                    itemsIndexed(sportsEvents, key = { idx, ev -> ev.id ?: "ev_$idx" }) { index, ev ->
                        NeoSportsCatalogCard(
                            event = ev,
                            isCurrent = currentChannel?.id == "sport_${ev.id}",
                            onClick = { onSportsEventSelect(ev) },
                            modifier = Modifier
                                .height(184.dp)
                                .then(if (index == 0) Modifier.focusRequester(gridFirstCardFocusRequester) else Modifier)
                                .then(
                                    if (index < 4 && firstFocusRequester != null) {
                                        Modifier.focusProperties { up = firstFocusRequester }
                                    } else Modifier
                                )
                        )
                    }
                } else {
                    itemsIndexed(channels, key = { _, it -> it.id }) { index, ch ->
                        NeoCatalogCard(
                            channel = ch,
                            isCurrent = ch.id == currentChannel?.id,
                            onClick = { onChannelSelect(ch) },
                            modifier = Modifier
                                .height(180.dp)
                                .then(if (index == 0) Modifier.focusRequester(gridFirstCardFocusRequester) else Modifier)
                                .then(
                                    if (index < 4 && firstFocusRequester != null) {
                                        Modifier.focusProperties { up = firstFocusRequester }
                                    } else Modifier
                                )
                        )
                    }
                }
            }
        }
    }
}
