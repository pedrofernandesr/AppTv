package com.pedro.cinetv.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.pedro.cinetv.data.api.TmdbRepository
import com.pedro.cinetv.data.model.TmdbItem
import com.pedro.cinetv.ui.components.NeoButton
import com.pedro.cinetv.ui.components.NeoButtonVariant
import com.pedro.cinetv.ui.components.NeoPosterCard
import com.pedro.cinetv.ui.components.NeoSearchField
import com.pedro.cinetv.ui.theme.NeoColors
import com.pedro.cinetv.ui.theme.NeoDimens
import com.pedro.cinetv.ui.theme.NeoType
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    onItemSelected: (TmdbItem) -> Unit,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<TmdbItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val repository = remember { TmdbRepository() }
    val searchFocusRequester = remember { FocusRequester() }
    val backFocusRequester = remember { FocusRequester() }
    val firstResultFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        runCatching { searchFocusRequester.requestFocus() }
    }

    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            delay(350)
            isLoading = true
            results = repository.search(query)
            isLoading = false
        } else {
            isLoading = false
            results = emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoColors.Bg)
            .padding(horizontal = NeoDimens.SafeH, vertical = NeoDimens.SafeV)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            NeoButton(
                text = "Voltar",
                onClick = onBackClicked,
                variant = NeoButtonVariant.Secondary,
                modifier = Modifier.focusRequester(backFocusRequester)
            )
            NeoSearchField(
                query = query,
                onQueryChange = { query = it },
                focusRequester = searchFocusRequester,
                onMoveDown = {
                    if (results.isNotEmpty()) {
                        runCatching { firstResultFocusRequester.requestFocus() }
                    }
                },
                onMoveLeftFromStart = {
                    runCatching { backFocusRequester.requestFocus() }
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        if (isLoading) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                CircularProgressIndicator(color = NeoColors.Accent)
            }
        } else if (query.isBlank()) {
            val emptyShape = RoundedCornerShape(NeoDimens.RadiusLg)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(emptyShape)
                    .background(NeoColors.Surface, emptyShape)
                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, emptyShape)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Digite o nome de um filme ou série para buscar",
                    style = NeoType.Body,
                    color = NeoColors.TextSecondary
                )
            }
        } else if (results.isEmpty()) {
            val emptyShape = RoundedCornerShape(NeoDimens.RadiusLg)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(emptyShape)
                    .background(NeoColors.Surface, emptyShape)
                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, emptyShape)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Nenhum resultado encontrado para \"$query\"",
                    style = NeoType.Body,
                    color = NeoColors.TextSecondary
                )
            }
        } else {
            val distinctResults = remember(results) { results.distinctBy { it.uniqueKey } }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = NeoDimens.PosterW),
                horizontalArrangement = Arrangement.spacedBy(NeoDimens.Gap),
                verticalArrangement = Arrangement.spacedBy(NeoDimens.Gap),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(distinctResults, key = { _, it -> it.uniqueKey }) { index, item ->
                    NeoPosterCard(
                        posterUrl = item.fullPosterUrl,
                        title = item.displayTitle,
                        onClick = { onItemSelected(item) },
                        modifier = if (index == 0) Modifier.focusRequester(firstResultFocusRequester) else Modifier
                    )
                }
            }
        }
    }
}
