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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pedro.cinetv.R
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
    var searchError by remember { mutableStateOf(false) }
    var searchRetryTick by remember { mutableIntStateOf(0) }

    val repository = remember { TmdbRepository() }
    val searchFocusRequester = remember { FocusRequester() }
    val backFocusRequester = remember { FocusRequester() }
    val firstResultFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        runCatching { searchFocusRequester.requestFocus() }
    }

    LaunchedEffect(query, searchRetryTick) {
        if (query.isNotBlank()) {
            delay(350)
            isLoading = true
            searchError = false
            val outcome = repository.searchResult(query)
            outcome.fold(
                onSuccess = { list ->
                    results = list
                    searchError = false
                },
                onFailure = {
                    results = emptyList()
                    searchError = true
                }
            )
            isLoading = false
        } else {
            isLoading = false
            searchError = false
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
                text = stringResource(R.string.action_back),
                onClick = onBackClicked,
                variant = NeoButtonVariant.Secondary,
                modifier = Modifier.focusRequester(backFocusRequester)
            )
            NeoSearchField(
                query = query,
                onQueryChange = { query = it },
                focusRequester = searchFocusRequester,
                onMoveDown = {
                    when {
                        results.isNotEmpty() -> runCatching { firstResultFocusRequester.requestFocus() }
                        searchError -> runCatching { retryFocusRequester.requestFocus() }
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
                    text = stringResource(R.string.search_prompt_empty),
                    style = NeoType.Body,
                    color = NeoColors.TextSecondary
                )
            }
        } else if (searchError) {
            val emptyShape = RoundedCornerShape(NeoDimens.RadiusLg)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(emptyShape)
                    .background(NeoColors.Surface, emptyShape)
                    .border(NeoDimens.BorderRest, NeoColors.BorderRest, emptyShape)
                    .semantics { liveRegion = LiveRegionMode.Assertive }
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.search_network_error),
                        style = NeoType.Body,
                        color = NeoColors.Red
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    NeoButton(
                        text = stringResource(R.string.action_retry),
                        onClick = { searchRetryTick++ },
                        variant = NeoButtonVariant.Primary,
                        modifier = Modifier.focusRequester(retryFocusRequester)
                    )
                }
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
                    text = stringResource(R.string.search_no_results, query),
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
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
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
