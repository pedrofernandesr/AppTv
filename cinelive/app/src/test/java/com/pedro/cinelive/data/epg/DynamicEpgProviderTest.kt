package com.pedro.cinelive.data.epg

import com.pedro.cinelive.data.model.ChannelEpg
import com.pedro.cinelive.data.model.ChannelItem
import com.pedro.cinelive.data.model.EpgProgram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Calendar

class DynamicEpgProviderTest {

    private fun calendarAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }
    }

    @Test
    fun globoNewsUsesGloboNewsGridInsteadOfGlobo() {
        val channel = ChannelItem(id = "globonews", name = "GloboNews", category = "Notícias")
        val now = calendarAt(2026, Calendar.MAY, 12, 14, 0)

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Estúdio i", epg.title)
        assertNotEquals("Jornal Hoje", epg.title)
    }

    @Test
    fun bandNewsFallsBackToNewsLiveLayerInsteadOfGloboOrBand() {
        val channel = ChannelItem(id = "bandnews", name = "BandNews", category = "Notícias")
        val now = calendarAt(2026, Calendar.MAY, 12, 14, 0)

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Transmissão Ao Vivo // NOTÍCIAS", epg.title)
    }

    @Test
    fun globoplayFallsBackToLayer3InsteadOfGlobo() {
        val channel = ChannelItem(id = "globoplay", name = "Globoplay", category = "Entretenimento")
        val now = calendarAt(2026, Calendar.MAY, 12, 14, 0)

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Transmissão Ao Vivo // ENTRETENIMENTO", epg.title)
    }

    @Test
    fun globoCoversMidnightTo0020Gap() {
        val channel = ChannelItem(id = "globosp", name = "Globo SP", category = "Canais Abertos")
        val now = calendarAt(2026, Calendar.MAY, 12, 0, 10)

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Jornal da Globo", epg.title)
        assertEquals("Conversa com Bial", epg.nextTitle)
    }

    @Test
    fun futureApiEpgStartTimeIsRejectedAndFallsBackToLocalGrid() {
        val now = calendarAt(2026, Calendar.MAY, 12, 14, 0)
        val nowSeconds = now.timeInMillis / 1000
        val channel = ChannelItem(
            id = "globosp",
            name = "Globo SP",
            category = "Canais Abertos",
            epg = ChannelEpg(
                current = EpgProgram(
                    title = "Programa Futuro",
                    formattedTime = "Quarta-feira, 4 de Novembro, das 13:52 às 14:16",
                    startTime = nowSeconds + 86_400,
                    endTime = nowSeconds + 90_000
                )
            )
        )

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Jornal Hoje", epg.title)
    }

    @Test
    fun currentApiEpgWithinStartAndEndIsAccepted() {
        val now = calendarAt(2026, Calendar.MAY, 12, 14, 0)
        val nowSeconds = now.timeInMillis / 1000
        val channel = ChannelItem(
            id = "globosp",
            name = "Globo SP",
            category = "Canais Abertos",
            epg = ChannelEpg(
                current = EpgProgram(
                    title = "Edição Oficial Ao Vivo",
                    formattedTime = "Hoje, das 13:30 às 14:30",
                    startTime = nowSeconds - 1800,
                    endTime = nowSeconds + 1800
                ),
                next = EpgProgram(
                    title = "Próximo Oficial",
                    startTime = nowSeconds + 1800,
                    endTime = nowSeconds + 5400
                )
            )
        )

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Edição Oficial Ao Vivo", epg.title)
        assertEquals("Hoje, das 13:30 às 14:30", epg.formattedTime)
        assertEquals("Próximo Oficial", epg.nextTitle)
    }

    @Test
    fun expiredApiEpgFallsBackToLocalGrid() {
        val now = calendarAt(2026, Calendar.MAY, 12, 14, 0)
        val nowSeconds = now.timeInMillis / 1000
        val channel = ChannelItem(
            id = "sbt",
            name = "SBT",
            category = "Canais Abertos",
            epg = ChannelEpg(
                current = EpgProgram(
                    title = "Programa Expirado",
                    startTime = nowSeconds - 7200,
                    endTime = nowSeconds - 10
                )
            )
        )

        val epg = DynamicEpgProvider.getActiveEpg(channel, now)

        assertEquals("Carinha de Anjo", epg.title)
    }
}
