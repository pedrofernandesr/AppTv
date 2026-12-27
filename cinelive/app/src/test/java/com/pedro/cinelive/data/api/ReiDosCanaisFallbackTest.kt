package com.pedro.cinelive.data.api

import com.pedro.cinelive.data.model.CategoriesResponse
import com.pedro.cinelive.data.model.CategoryItem
import com.pedro.cinelive.data.model.ChannelEmbed
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.ChannelsResponse
import com.pedro.cinelive.data.model.ReiDosEmbedsResponse
import com.pedro.cinelive.data.model.SportsResponse
import com.pedro.cinelive.data.model.StreamType
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ReiDosCanaisFallbackTest {

    private val emptyEmbedsApi = object : ReiDosEmbedsApi {
        override suspend fun getChannels(): ReiDosEmbedsResponse =
            ReiDosEmbedsResponse(success = true, data = emptyList())
    }

    @Test
    fun fetchChannelsFallsBackToSecondaryApiWhenPrimaryFails() = runBlocking {
        var fallbackCalled = false
        val primaryApi = object : ReiDosCanaisApi {
            override suspend fun getCategories(): CategoriesResponse = throw IOException("522 timeout")
            override suspend fun getChannels(category: String?): ChannelsResponse = throw IOException("522 timeout")
            override suspend fun getSports(status: String?): SportsResponse = throw IOException("522 timeout")
        }
        val fallbackApi = object : ReiDosCanaisApi {
            override suspend fun getCategories(): CategoriesResponse =
                CategoriesResponse(success = true, data = listOf(CategoryItem(id = 1, name = "Canais Abertos")))

            override suspend fun getChannels(category: String?): ChannelsResponse {
                fallbackCalled = true
                return ChannelsResponse(
                    success = true,
                    data = listOf(ChannelItem(id = "sbt", name = "SBT", category = "Canais Abertos"))
                )
            }

            override suspend fun getSports(status: String?): SportsResponse =
                SportsResponse(success = true, data = emptyList())
        }

        val repo = ReiDosCanaisRepository(primaryApi, emptyEmbedsApi, OkHttpClient(), fallbackApi)
        val result = repo.fetchChannels()

        assertTrue(fallbackCalled)
        assertTrue(result.isSuccess)
        assertEquals(listOf("sbt"), result.getOrThrow().map { it.id })
    }

    @Test
    fun fetchCategoriesFallsBackToSecondaryApiWhenPrimaryFails() = runBlocking {
        var fallbackCalled = false
        val primaryApi = object : ReiDosCanaisApi {
            override suspend fun getCategories(): CategoriesResponse = throw IOException("timeout")
            override suspend fun getChannels(category: String?): ChannelsResponse = throw IOException("timeout")
            override suspend fun getSports(status: String?): SportsResponse = throw IOException("timeout")
        }
        val fallbackApi = object : ReiDosCanaisApi {
            override suspend fun getCategories(): CategoriesResponse {
                fallbackCalled = true
                return CategoriesResponse(
                    success = true,
                    data = listOf(CategoryItem(id = 7, name = "Esportes"))
                )
            }

            override suspend fun getChannels(category: String?): ChannelsResponse =
                ChannelsResponse(success = true, data = emptyList())

            override suspend fun getSports(status: String?): SportsResponse =
                SportsResponse(success = true, data = emptyList())
        }

        val repo = ReiDosCanaisRepository(primaryApi, emptyEmbedsApi, OkHttpClient(), fallbackApi)
        val result = repo.fetchCategories()

        assertTrue(fallbackCalled)
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().any { it.name == "Esportes" })
    }

    @Test
    fun reiDosCanaisEmbedRemainsPrimaryOptionWithFallbacksAppended() = runBlocking {
        val primaryApi = object : ReiDosCanaisApi {
            override suspend fun getCategories(): CategoriesResponse =
                CategoriesResponse(success = true, data = emptyList())

            override suspend fun getChannels(category: String?): ChannelsResponse =
                ChannelsResponse(
                    success = true,
                    data = listOf(
                        ChannelItem(
                            id = "sbt",
                            name = "SBT",
                            category = "Canais Abertos",
                            embeds = listOf(
                                ChannelEmbed(
                                    provider = "Servidor Premium",
                                    quality = "FULL HD",
                                    embedUrl = "https://rdcanais.pro/sbt"
                                )
                            )
                        ),
                        ChannelItem(
                            id = "globo",
                            name = "Globo",
                            category = "Canais Abertos",
                            embeds = listOf(
                                ChannelEmbed(
                                    provider = "Globo São Paulo",
                                    quality = "FULL HD",
                                    embedUrl = "https://rdcanais.pro/globosp"
                                ),
                                ChannelEmbed(
                                    provider = "Globo Maranhão",
                                    quality = "FULL HD",
                                    embedUrl = "https://rdcanais.pro/globoma"
                                )
                            )
                        )
                    )
                )

            override suspend fun getSports(status: String?): SportsResponse =
                SportsResponse(success = true, data = emptyList())
        }

        val repo = ReiDosCanaisRepository(primaryApi, emptyEmbedsApi, OkHttpClient())
        val channels = repo.fetchChannels().getOrThrow()

        val sbt = channels.first { it.id == "sbt" }
        assertEquals("https://rdcanais.pro/sbt", sbt.embeds.first().embedUrl)
        assertTrue(sbt.embeds.size >= 2)
        assertTrue(sbt.embeds[1].embedUrl!!.endsWith(".m3u8"))

        val globoSp = channels.first { it.id == "globosp" }
        assertEquals("https://rdcanais.pro/globosp", globoSp.embeds.first().embedUrl)
        assertEquals("https://v1.rdembed.lat/globosp", globoSp.embeds[1].embedUrl)

        val fallbackStream = repo.resolveStream(sbt, embedIndex = 1)
        assertEquals(StreamType.DIRECT_M3U8, fallbackStream.type)

        val globoFallback = repo.resolveStream(globoSp, embedIndex = 1)
        assertEquals(StreamType.WEB_EMBED, globoFallback.type)
        assertEquals("https://v1.rdembed.lat/globosp", globoFallback.url)
    }
}
