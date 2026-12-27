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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pedro.cinelive.data.epg.DynamicEpgProvider
import com.pedro.cinelive.data.model.CategoryItem
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.SportsEvent
import com.pedro.cinelive.ui.theme.NeoColors
import com.pedro.cinelive.ui.theme.NeoDimens
import com.pedro.cinelive.ui.theme.NeoMotion
import com.pedro.cinelive.ui.theme.NeoType

@Composable
fun NeoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(NeoDimens.RadiusMd)
    val scale by animateFloatAsState(
        targetValue = if (isFocused) NeoMotion.ButtonScale else 1f,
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
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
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
            // Logotipo do canal em tile arredondado neutro de alta legibilidade
            Box(
                modifier = Modifier
                    .size(58.dp, 46.dp)
                    .clip(logoShape)
                    .background(Color(0xFFF1F5F9), logoShape)
                    .border(
                        width = 1.dp,
                        color = if (isFocused) NeoColors.FocusRing.copy(alpha = 0.6f) else Color(0xFFCBD5E1),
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
                        contentDescription = channel.name,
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
                                .background(NeoColors.Red, pillShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "NO AR",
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
    val chipShape = RoundedCornerShape(50)
    val scale by animateFloatAsState(
        targetValue = if (isFocused) NeoMotion.ButtonScale else 1f,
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
        else -> NeoColors.BorderRest
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(38.dp)
            .clip(chipShape)
            .background(bg, chipShape)
            .border(width = borderWidth, color = borderColor, shape = chipShape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = text,
            style = NeoType.Badge,
            color = textColor,
            maxLines = 1
        )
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .background(NeoColors.Surface.copy(alpha = 0.94f), bannerShape)
            .border(NeoDimens.BorderRest, NeoColors.BorderRest, bannerShape)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Logotipo em moldura clara neutra para contraste consistente
            if (!channel.logoUrl.isNullOrEmpty()) {
                Box(
                    modifier = Modifier
                        .size(72.dp, 54.dp)
                        .clip(logoShape)
                        .background(Color(0xFFF1F5F9), logoShape)
                        .border(1.dp, Color(0xFFCBD5E1), logoShape)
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
                        contentDescription = channel.name,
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
                    // Pill AO VIVO
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(NeoColors.Red, pillShape)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "AO VIVO",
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
                        text = "A seguir · ${activeEpg.nextTitle}$nextSuffix",
                        style = NeoType.EpgTime,
                        color = NeoColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (channel.embeds.size > 1) {
                    val activeEmbed = channel.embeds.getOrNull(embedIndex)
                    val providerLabel = activeEmbed?.provider?.takeIf { it.isNotBlank() } ?: "Principal"
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sinal ${embedIndex + 1}/${channel.embeds.size} · $providerLabel",
                        style = NeoType.Badge,
                        color = NeoColors.Accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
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
    val cardShape = RoundedCornerShape(NeoDimens.RadiusMd)
    val logoShape = RoundedCornerShape(NeoDimens.RadiusSm)
    val pillShape = RoundedCornerShape(50)

    val scale by animateFloatAsState(
        targetValue = if (isFocused) NeoMotion.CardScale else 1f,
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
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Área superior: Logo e Pills de status
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(logoShape)
                    .background(Color(0xFFF1F5F9), logoShape)
                    .border(1.dp, Color(0xFFCBD5E1), logoShape)
                    .padding(6.dp),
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
                        contentDescription = channel.name,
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

                // Pill Categoria
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(pillShape)
                        .background(NeoColors.Bg.copy(alpha = 0.86f), pillShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = channel.category?.takeIf { it.isNotBlank() } ?: "Canal",
                        style = NeoType.Badge.copy(color = NeoColors.Accent, fontSize = 14.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Pill NO AR
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(pillShape)
                            .background(NeoColors.Red, pillShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "NO AR",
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
                        contentDescription = event.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "ESP",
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
                                color = if (event.isLive) NeoColors.Red else NeoColors.AccentSoft,
                                shape = pillShape
                            )
                            .border(
                                width = 1.dp,
                                color = if (event.isLive) NeoColors.Red else NeoColors.Accent,
                                shape = pillShape
                            )
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (event.isLive) "AO VIVO" else event.formattedStartHour(),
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
                            text = "${event.embeds.size} sinais",
                            style = NeoType.EpgTime,
                            color = if (isFocused) NeoColors.Accent else NeoColors.TextMuted,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.title ?: "Evento Esportivo",
                    style = NeoType.CardTitle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                    color = NeoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.competition ?: event.category ?: "Esportes",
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
    val cardShape = RoundedCornerShape(NeoDimens.RadiusMd)
    val thumbShape = RoundedCornerShape(NeoDimens.RadiusSm)
    val pillShape = RoundedCornerShape(50)

    val scale by animateFloatAsState(
        targetValue = if (isFocused) NeoMotion.CardScale else 1f,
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
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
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
                        contentDescription = event.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = event.category ?: "Esporte",
                        style = NeoType.Badge,
                        color = NeoColors.Accent
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(pillShape)
                        .background(
                            color = if (event.isLive) NeoColors.Red else NeoColors.Bg.copy(alpha = 0.86f),
                            shape = pillShape
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (event.isLive) "AO VIVO" else event.formattedStartHour(),
                        style = NeoType.Badge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (event.isLive) Color.White else NeoColors.Accent,
                        maxLines = 1
                    )
                }

                if (event.embeds.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(pillShape)
                            .background(NeoColors.Bg.copy(alpha = 0.86f), pillShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${event.embeds.size} sinais",
                            style = NeoType.Badge.copy(fontSize = 14.sp),
                            color = NeoColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = event.title ?: "Evento Esportivo",
                style = NeoType.CardTitle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                color = if (isFocused) NeoColors.Accent else NeoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = event.competition ?: event.category ?: "Esportes",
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
    var isCloseFocused by remember { mutableStateOf(false) }
    val closeShape = RoundedCornerShape(50)
    val closeScale by animateFloatAsState(
        targetValue = if (isCloseFocused) NeoMotion.ButtonScale else 1f,
        animationSpec = tween(NeoMotion.FocusMs),
        label = "catalogCloseScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Bg.copy(alpha = 0.96f))
            .padding(horizontal = 32.dp, vertical = 22.dp)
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
                    "Esportes · ${sportsEvents.size} eventos"
                } else {
                    "CineLive · ${channels.size} canais"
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
                    text = "D-Pad navegar  ·  OK assistir",
                    style = NeoType.EpgTime,
                    color = NeoColors.TextMuted
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .zIndex(if (isCloseFocused) 2f else 0f)
                        .graphicsLayer {
                            scaleX = closeScale
                            scaleY = closeScale
                        }
                        .clip(closeShape)
                        .background(
                            color = if (isCloseFocused) NeoColors.FocusRing else NeoColors.SurfaceElevated,
                            shape = closeShape
                        )
                        .border(
                            width = if (isCloseFocused) 1.5.dp else NeoDimens.BorderRest,
                            color = if (isCloseFocused) NeoColors.FocusRing else NeoColors.BorderRest,
                            shape = closeShape
                        )
                        .focusProperties {
                            if (firstFocusRequester != null) {
                                down = firstFocusRequester
                            }
                        }
                        .onFocusChanged { isCloseFocused = it.isFocused }
                        .clickable(onClick = onClose)
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Voltar",
                        style = NeoType.Button,
                        color = if (isCloseFocused) NeoColors.OnFocus else NeoColors.TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Filtro de Categorias em Linha com margem de rolagem
        val hasItems = if (isSportsSelected) sportsEvents.isNotEmpty() else channels.isNotEmpty()
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 36.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(categories, key = { _, cat -> cat.id }) { index, cat ->
                NeoCategoryChip(
                    text = cat.name,
                    isSelected = cat.id == selectedCategory?.id,
                    onClick = { onCategorySelect(cat) },
                    modifier = Modifier
                        .then(if (index == 0 && firstFocusRequester != null) Modifier.focusRequester(firstFocusRequester) else Modifier)
                        .focusProperties {
                            if (hasItems) {
                                down = gridFirstCardFocusRequester
                            }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grade de Canais ou Eventos Esportivos (4 colunas para TV)
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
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
