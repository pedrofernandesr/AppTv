package com.pedro.cinelive.data.model

import androidx.compose.runtime.Immutable
import com.google.gson.annotations.SerializedName

data class CategoriesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<CategoryItem> = emptyList(),
    @SerializedName("total") val total: Int = 0
)

@Immutable
data class CategoryItem(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String
)

data class ChannelsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<ChannelItem> = emptyList(),
    @SerializedName("total") val total: Int = 0
)

@Immutable
data class ChannelItem(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("embeds") val embeds: List<ChannelEmbed> = emptyList(),
    @SerializedName("epg") val epg: ChannelEpg? = null
)

@Immutable
data class ChannelEmbed(
    @SerializedName("provider") val provider: String? = null,
    @SerializedName("quality") val quality: String? = null,
    @SerializedName("embed_url") val embedUrl: String? = null
)

@Immutable
data class ChannelEpg(
    @SerializedName("current") val current: EpgProgram? = null,
    @SerializedName("next") val next: EpgProgram? = null
)

@Immutable
data class EpgProgram(
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("formatted_time") val formattedTime: String? = null,
    @SerializedName("start_time") val startTime: Long? = null,
    @SerializedName("end_time") val endTime: Long? = null,
    @SerializedName("image") val image: String? = null
)

data class SportsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<SportsEvent> = emptyList(),
    @SerializedName("total") val total: Int = 0
)

data class ReiDosEmbedsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<ReiDosEmbedsChannelItem> = emptyList(),
    @SerializedName("total") val total: Int = 0
)

data class ReiDosEmbedsChannelItem(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    @SerializedName("preview_url") val previewUrl: String? = null,
    @SerializedName("embed_url") val embedUrl: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("now_playing_title") val nowPlayingTitle: String? = null,
    @SerializedName("now_playing_progress") val nowPlayingProgress: Int? = null,
    @SerializedName("now_playing_has_guide") val nowPlayingHasGuide: Boolean = false,
    @SerializedName("now_playing_next_programmes") val nextProgrammes: List<ReiDosEmbedsProgramItem>? = null
)

data class ReiDosEmbedsProgramItem(
    @SerializedName("title") val title: String? = null,
    @SerializedName("start") val start: String? = null,
    @SerializedName("end") val end: String? = null,
    @SerializedName("start_timestamp") val startTimestamp: Long? = null,
    @SerializedName("end_timestamp") val endTimestamp: Long? = null
)

@Immutable
data class SportsTeam(
    @SerializedName("name") val name: String? = null,
    @SerializedName("logo") val logo: String? = null
)

@Immutable
data class SportsTeams(
    @SerializedName("home") val home: SportsTeam? = null,
    @SerializedName("away") val away: SportsTeam? = null
)

@Immutable
data class SportsEvent(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("competition") val competition: String? = null,
    @SerializedName("start_time") val startTime: String? = null,
    @SerializedName("start_timestamp") val startTimestamp: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("popular") val popular: Boolean = false,
    @SerializedName("poster") val poster: String? = null,
    @SerializedName("teams") val teams: SportsTeams? = null,
    @SerializedName("embeds") val embeds: List<ChannelEmbed> = emptyList()
) {
    val isLive: Boolean
        get() = status.equals("live", ignoreCase = true)

    val isFinished: Boolean
        get() = status.equals("finished", ignoreCase = true)

    fun formattedStartHour(): String {
        val raw = startTime?.trim().orEmpty()
        if (raw.length >= 16 && raw[10] == ' ') {
            return raw.substring(11, 16)
        }
        val ts = startTimestamp
        if (ts != null && ts > 0L) {
            val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale("pt", "BR"))
            return fmt.format(java.util.Date(ts * 1000L))
        }
        return "--:--"
    }

    fun toChannelItem(): ChannelItem {
        val eventId = id?.takeIf { it.isNotBlank() } ?: "sport_${title.hashCode()}"
        val displayTitle = title?.takeIf { it.isNotBlank() } ?: "Evento Esportivo"
        val badgePrefix = if (isLive) "AO VIVO" else formattedStartHour()
        val comp = competition?.takeIf { it.isNotBlank() } ?: category ?: "Esportes"
        return ChannelItem(
            id = "sport_$eventId",
            name = displayTitle,
            description = description ?: "$badgePrefix · $comp",
            logoUrl = poster ?: teams?.home?.logo,
            category = comp,
            embeds = embeds,
            epg = ChannelEpg(
                current = EpgProgram(
                    title = "$badgePrefix · $comp",
                    formattedTime = if (isLive) "Transmissão ao vivo" else "Início às ${formattedStartHour()}"
                )
            )
        )
    }
}

enum class StreamType {
    DIRECT_M3U8,
    WEB_EMBED
}

data class ResolvedStream(
    val type: StreamType,
    val url: String,
    val headers: Map<String, String> = emptyMap()
)
