package com.pedro.cinetv.data.local

import android.content.ContextWrapper
import android.content.SharedPreferences
import com.pedro.cinetv.data.model.TmdbItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaybackHistoryManagerTest {

    private lateinit var prefs: FakeSharedPreferences
    private lateinit var context: FakeContext

    @Before
    fun setup() {
        prefs = FakeSharedPreferences()
        context = FakeContext(prefs)
    }

    @Test
    fun ignoresProgressBelowFourSeconds() {
        val movie = TmdbItem(id = 101, title = "Filme Curto", mediaType = "movie")

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = movie.id,
            positionMs = 3_999L,
            durationMs = 100_000L,
            item = movie,
            season = 0,
            episode = 0
        )

        assertEquals(0L, PlaybackHistoryManager.getPlaybackPosition(context, movie.id, 0, 0))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackDuration(context, movie.id, 0, 0))
        assertTrue(PlaybackHistoryManager.getContinueWatchingList(context).isEmpty())
    }

    @Test
    fun savesMovieProgressAndClearsCompletelyAbove92Percent() {
        val movie = TmdbItem(id = 202, title = "Filme Teste", mediaType = "movie")

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = movie.id,
            positionMs = 45_000L,
            durationMs = 100_000L,
            item = movie,
            season = 0,
            episode = 0
        )

        assertEquals(45_000L, PlaybackHistoryManager.getPlaybackPosition(context, movie.id, 0, 0))
        assertEquals(100_000L, PlaybackHistoryManager.getPlaybackDuration(context, movie.id, 0, 0))
        assertTrue(PlaybackHistoryManager.isInContinueWatching(context, movie.id))

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = movie.id,
            positionMs = 93_000L,
            durationMs = 100_000L,
            item = movie,
            season = 0,
            episode = 0
        )

        assertEquals(0L, PlaybackHistoryManager.getPlaybackPosition(context, movie.id, 0, 0))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackDuration(context, movie.id, 0, 0))
        assertFalse(PlaybackHistoryManager.isInContinueWatching(context, movie.id))
    }

    @Test
    fun unwatchedEpisodeDoesNotInheritPreviousEpisodeProgress() {
        val series = TmdbItem(id = 303, name = "Série Teste", mediaType = "tv")

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 120_000L,
            durationMs = 3_000_000L,
            item = series,
            season = 1,
            episode = 1
        )

        assertEquals(120_000L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 1, 1))
        assertEquals(3_000_000L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 1, 1))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 1, 2))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 1, 2))
    }

    @Test
    fun completingEpisodeAbove92PercentPreservesLastWatchedAndOtherEpisodes() {
        val series = TmdbItem(id = 404, name = "Outra Série", mediaType = "tv")

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 500_000L,
            durationMs = 2_400_000L,
            item = series,
            season = 1,
            episode = 1
        )

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 900_000L,
            durationMs = 2_400_000L,
            item = series,
            season = 2,
            episode = 3
        )

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 2_300_000L,
            durationMs = 2_400_000L,
            item = series,
            season = 2,
            episode = 3
        )

        assertEquals(0L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 2, 3))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 2, 3))
        assertEquals(Pair(2, 3), PlaybackHistoryManager.getLastWatchedEpisode(context, series.id))
        assertEquals(500_000L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 1, 1))
        assertEquals(2_400_000L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 1, 1))
        assertFalse(PlaybackHistoryManager.isInContinueWatching(context, series.id))
    }

    @Test
    fun explicitClearWipesAllEpisodesAndLastWatchedPointer() {
        val series = TmdbItem(id = 505, name = "Série Limpa", mediaType = "tv")

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 300_000L,
            durationMs = 2_000_000L,
            item = series,
            season = 3,
            episode = 5
        )
        assertEquals(Pair(3, 5), PlaybackHistoryManager.getLastWatchedEpisode(context, series.id))
        assertTrue(PlaybackHistoryManager.isInContinueWatching(context, series.id))

        PlaybackHistoryManager.clearPlaybackPosition(context, series.id)

        assertEquals(0L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 3, 5))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 3, 5))
        assertEquals(Pair(1, 1), PlaybackHistoryManager.getLastWatchedEpisode(context, series.id))
        assertFalse(PlaybackHistoryManager.isInContinueWatching(context, series.id))
    }

    @Test
    fun clearEpisodePositionResetsOnlyTargetEpisodeAndPreservesOtherEpisodes() {
        val series = TmdbItem(id = 606, name = "Série Multi", mediaType = "tv")

        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 400_000L,
            durationMs = 2_400_000L,
            item = series,
            season = 1,
            episode = 1
        )
        PlaybackHistoryManager.savePlaybackPosition(
            context = context,
            itemId = series.id,
            positionMs = 700_000L,
            durationMs = 2_400_000L,
            item = series,
            season = 1,
            episode = 2
        )

        PlaybackHistoryManager.clearEpisodePosition(context, series.id, season = 1, episode = 2)

        assertEquals(0L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 1, 2))
        assertEquals(0L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 1, 2))
        assertEquals(400_000L, PlaybackHistoryManager.getPlaybackPosition(context, series.id, 1, 1))
        assertEquals(2_400_000L, PlaybackHistoryManager.getPlaybackDuration(context, series.id, 1, 1))
        assertEquals(Pair(1, 2), PlaybackHistoryManager.getLastWatchedEpisode(context, series.id))
    }

    @Test
    fun continueWatchingKeepsAtMost20MostRecentItems() {
        for (i in 1..25) {
            val movie = TmdbItem(id = 1000 + i, title = "Filme $i", mediaType = "movie")
            PlaybackHistoryManager.savePlaybackPosition(
                context = context,
                itemId = movie.id,
                positionMs = 30_000L,
                durationMs = 120_000L,
                item = movie,
                season = 0,
                episode = 0
            )
        }

        val list = PlaybackHistoryManager.getContinueWatchingList(context)
        assertEquals(20, list.size)
        assertEquals(1025, list.first().id)
        assertEquals(1006, list.last().id)
    }

    private class FakeContext(private val prefs: SharedPreferences) : ContextWrapper(null) {
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = HashMap(data)

        override fun getString(key: String?, defValue: String?): String? =
            data[key] as? String ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String?, defValue: Int): Int =
            data[key] as? Int ?: defValue

        override fun getLong(key: String?, defValue: Long): Long =
            data[key] as? Long ?: defValue

        override fun getFloat(key: String?, defValue: Float): Float =
            data[key] as? Float ?: defValue

        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            data[key] as? Boolean ?: defValue

        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = FakeEditor(data)

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }

    private class FakeEditor(private val target: MutableMap<String, Any?>) : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removals = mutableSetOf<String>()
        private var clearAll = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
            if (key != null) {
                removals.remove(key)
                pending[key] = value
            }
        }

        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
            if (key != null) {
                removals.remove(key)
                pending[key] = values?.toSet()
            }
        }

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
            if (key != null) {
                removals.remove(key)
                pending[key] = value
            }
        }

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
            if (key != null) {
                removals.remove(key)
                pending[key] = value
            }
        }

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
            if (key != null) {
                removals.remove(key)
                pending[key] = value
            }
        }

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
            if (key != null) {
                removals.remove(key)
                pending[key] = value
            }
        }

        override fun remove(key: String?): SharedPreferences.Editor = apply {
            if (key != null) {
                pending.remove(key)
                removals.add(key)
            }
        }

        override fun clear(): SharedPreferences.Editor = apply {
            clearAll = true
            pending.clear()
            removals.clear()
        }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearAll) target.clear()
            removals.forEach { target.remove(it) }
            target.putAll(pending)
        }
    }
}
