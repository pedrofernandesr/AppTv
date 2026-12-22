package com.pedro.cinelive.data.api

import com.pedro.cinelive.data.model.CategoriesResponse
import com.pedro.cinelive.data.model.CategoryItem
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.ChannelsResponse
import com.pedro.cinelive.data.model.ReiDosEmbedsResponse
import com.pedro.cinelive.data.model.SportsResponse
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
}
