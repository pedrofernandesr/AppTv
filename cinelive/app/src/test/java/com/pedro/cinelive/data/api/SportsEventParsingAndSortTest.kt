package com.pedro.cinelive.data.api

import com.google.gson.Gson
import com.pedro.cinelive.data.model.SportsEvent
import com.pedro.cinelive.data.model.SportsResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SportsEventParsingAndSortTest {

    private val gson = Gson()

    @Test
    fun parsesSportsResponseWithNullDescriptionAndMissingTeams() {
        val json = """
            {
              "success": true,
              "total": 1,
              "data": [
                {
                  "id": "braga-x-academico-de-viseu",
                  "title": "Braga x Académico de Viseu",
                  "description": null,
                  "poster": "https://i.imgur.com/dmbTZDl.jpeg",
                  "category": "Futebol",
                  "competition": "Liga Portugal",
                  "start_time": "2026-12-22 15:45:00",
                  "start_timestamp": 1797965100,
                  "status": "upcoming",
                  "popular": false,
                  "embeds": [
                    { "provider": "ESPN 4", "quality": "HD", "embed_url": "https://embedzaum.st/braga-1" },
                    { "provider": "ESPN 4 (Alt)", "quality": "HD", "embed_url": "https://embedzaum.st/braga-2" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val resp = gson.fromJson(json, SportsResponse::class.java)
        assertTrue(resp.success)
        assertEquals(1, resp.data.size)

        val event = resp.data.first()
        assertEquals("braga-x-academico-de-viseu", event.id)
        assertNull(event.description)
        assertNull(event.teams)
        assertFalse(event.isLive)
        assertFalse(event.isFinished)
        assertEquals("15:45", event.formattedStartHour())
        assertEquals(2, event.embeds.size)

        val channel = event.toChannelItem()
        assertEquals("sport_braga-x-academico-de-viseu", channel.id)
        assertEquals(2, channel.embeds.size)
        assertEquals("https://i.imgur.com/dmbTZDl.jpeg", channel.logoUrl)
    }

    @Test
    fun parsesSportsEventWithTeamsPresent() {
        val json = """
            {
              "id": "inter-x-lazio",
              "title": "Inter x Lazio",
              "status": "live",
              "popular": true,
              "teams": {
                "home": { "name": "Inter", "logo": "https://example.com/inter.png" },
                "away": { "name": "Lazio", "logo": "https://example.com/lazio.png" }
              },
              "embeds": [
                { "provider": "ESPN", "quality": "HD", "embed_url": "https://embedzaum.st/inter-1" }
              ]
            }
        """.trimIndent()

        val event = gson.fromJson(json, SportsEvent::class.java)
        assertNotNull(event.teams)
        assertEquals("Inter", event.teams?.home?.name)
        assertEquals("https://example.com/inter.png", event.toChannelItem().logoUrl)
        assertTrue(event.isLive)
    }

    @Test
    fun sortAndFilterPlacesLiveFirstThenPopularThenTimestampAndDropsFinishedOrEmpty() {
        val embed = com.pedro.cinelive.data.model.ChannelEmbed(
            provider = "ESPN",
            quality = "HD",
            embedUrl = "https://embedzaum.st/x"
        )
        val events = listOf(
            SportsEvent(id = "finished", title = "Encerrado", status = "finished", startTimestamp = 100L, embeds = listOf(embed)),
            SportsEvent(id = "noembed", title = "Sem Sinal", status = "live", startTimestamp = 100L, embeds = emptyList()),
            SportsEvent(id = "up_late", title = "Mais Tarde", status = "upcoming", popular = false, startTimestamp = 3000L, embeds = listOf(embed)),
            SportsEvent(id = "up_early", title = "Mais Cedo", status = "upcoming", popular = false, startTimestamp = 1000L, embeds = listOf(embed)),
            SportsEvent(id = "up_pop", title = "Popular", status = "upcoming", popular = true, startTimestamp = 5000L, embeds = listOf(embed)),
            SportsEvent(id = "live_reg", title = "Ao Vivo Normal", status = "live", popular = false, startTimestamp = 2000L, embeds = listOf(embed)),
            SportsEvent(id = "live_pop", title = "Ao Vivo Popular", status = "live", popular = true, startTimestamp = 4000L, embeds = listOf(embed))
        )

        val sorted = ReiDosCanaisRepository.sortAndFilterSportsEvents(events)
        assertEquals(
            listOf("live_pop", "live_reg", "up_pop", "up_early", "up_late"),
            sorted.map { it.id }
        )
    }
}
