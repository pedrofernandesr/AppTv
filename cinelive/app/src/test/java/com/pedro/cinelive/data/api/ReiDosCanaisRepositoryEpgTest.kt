package com.pedro.cinelive.data.api

import com.pedro.cinelive.data.epg.DynamicEpgProvider
import com.pedro.cinelive.data.model.CategoriesResponse
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.ChannelsResponse
import com.pedro.cinelive.data.model.ReiDosEmbedsChannelItem
import com.pedro.cinelive.data.model.ReiDosEmbedsResponse
import com.pedro.cinelive.data.model.SportsResponse
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReiDosCanaisRepositoryEpgTest {

    @Test
    fun exclusiveChannelWithoutGuideReturnsNullEpgAndFallsBackToLayer3() {
        val raw = ReiDosEmbedsChannelItem(
            id = "afazenda",
            name = "A Fazenda",
            category = "Realitys",
            isActive = true,
            nowPlayingTitle = "Sem Guia para Esse Canal",
            nowPlayingHasGuide = false
        )

        val epg = ReiDosCanaisRepository.buildExclusiveChannelEpg(raw, nowSeconds = 1_700_000_000L)
        assertNull(epg)

        val channel = ChannelItem(
            id = raw.id,
            name = raw.name,
            category = raw.category,
            epg = epg
        )
        val activeEpg = DynamicEpgProvider.getActiveEpg(channel)
        assertTrue(activeEpg.title.startsWith("Transmissão Ao Vivo //"))
    }

    @Test
    fun exclusiveChannelWithSemGuiaTitleReturnsNullEvenWhenHasGuideTrue() {
        val raw = ReiDosEmbedsChannelItem(
            id = "canalx",
            name = "Canal X",
            category = "Variedades",
            isActive = true,
            nowPlayingTitle = "Sem Guia para Esse Canal",
            nowPlayingHasGuide = true
        )

        assertNull(ReiDosCanaisRepository.buildExclusiveChannelEpg(raw, nowSeconds = 1_700_000_000L))
    }

    @Test
    fun exclusiveChannelWithValidGuideReturnsEpgAndUsesLayer1() {
        val raw = ReiDosEmbedsChannelItem(
            id = "canalz",
            name = "Canal Z",
            category = "Entretenimento",
            isActive = true,
            nowPlayingTitle = "Jornal Especial",
            nowPlayingHasGuide = true
        )

        val nowSeconds = System.currentTimeMillis() / 1000
        val epg = ReiDosCanaisRepository.buildExclusiveChannelEpg(raw, nowSeconds = nowSeconds)
        assertNotNull(epg)

        val channel = ChannelItem(
            id = raw.id,
            name = raw.name,
            category = raw.category,
            epg = epg
        )
        assertEquals("Jornal Especial", DynamicEpgProvider.getActiveEpg(channel).title)
    }

    @Test
    fun fetchChannelsOmitsPlaceholderEpgForExclusiveChannels() = runBlocking {
        val primaryApi = object : ReiDosCanaisApi {
            override suspend fun getCategories(): CategoriesResponse =
                CategoriesResponse(success = true, data = emptyList())

            override suspend fun getChannels(category: String?): ChannelsResponse =
                ChannelsResponse(
                    success = true,
                    data = listOf(ChannelItem(id = "sbt", name = "SBT", category = "Canais Abertos"))
                )

            override suspend fun getSports(status: String?): SportsResponse =
                SportsResponse(success = true, data = emptyList())
        }
        val embedsApi = object : ReiDosEmbedsApi {
            override suspend fun getChannels(): ReiDosEmbedsResponse =
                ReiDosEmbedsResponse(
                    success = true,
                    data = listOf(
                        ReiDosEmbedsChannelItem(
                            id = "afazenda",
                            name = "A Fazenda",
                            category = "Realitys",
                            isActive = true,
                            nowPlayingTitle = "Sem Guia para Esse Canal",
                            nowPlayingHasGuide = false
                        ),
                        ReiDosEmbedsChannelItem(
                            id = "canalz",
                            name = "Canal Z",
                            category = "Entretenimento",
                            isActive = true,
                            nowPlayingTitle = "Jornal Especial",
                            nowPlayingHasGuide = true
                        )
                    )
                )
        }

        val repo = ReiDosCanaisRepository(primaryApi, embedsApi, OkHttpClient())
        val channels = repo.fetchChannels().getOrThrow()

        val noGuide = channels.first { it.id == "afazenda" }
        assertNull(noGuide.epg)
        assertTrue(DynamicEpgProvider.getActiveEpg(noGuide).title.startsWith("Transmissão Ao Vivo //"))

        val withGuide = channels.first { it.id == "canalz" }
        assertNotNull(withGuide.epg)
        assertEquals("Jornal Especial", DynamicEpgProvider.getActiveEpg(withGuide).title)
    }
}
