package com.pedro.cinetv.data.api

import com.pedro.cinetv.data.model.TmdbItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TmdbRepositoryFilterTest {

    @Test
    fun filtersOutPersonAndDeduplicatesByCompositeUniqueKey() {
        val raw = listOf(
            TmdbItem(id = 100, name = "Ator Famoso", mediaType = "person"),
            TmdbItem(id = 100, title = "Filme X", mediaType = "movie"),
            TmdbItem(id = 100, name = "Série X", mediaType = "tv"),
            TmdbItem(id = 100, title = "Filme X Duplicado", mediaType = "movie")
        )

        val normalized = TmdbRepository.normalizeCatalogItems(raw)
        assertEquals(2, normalized.size)
        assertEquals(listOf("movie_100", "tv_100"), normalized.map { it.uniqueKey })
        assertNotEquals(normalized[0].uniqueKey, normalized[1].uniqueKey)
    }

    @Test
    fun tmdbItemUsesFriendlyTitleAndEmptyYearFallback() {
        val emptyItem = TmdbItem(id = 999)
        assertEquals("Sem título", emptyItem.displayTitle)
        assertEquals("", emptyItem.year)
    }
}
