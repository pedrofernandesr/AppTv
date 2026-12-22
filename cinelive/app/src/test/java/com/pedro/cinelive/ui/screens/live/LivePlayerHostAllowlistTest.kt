package com.pedro.cinelive.ui.screens.live

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePlayerHostAllowlistTest {

    @Test
    fun allowsAllConfiguredEmbedAndBaseDomainsAndSubdomains() {
        val allowed = listOf(
            "rdcanais.pro",
            "sub.rdcanais.pro",
            "rdcanais.org",
            "sub.rdcanais.org",
            "reidoscanais.love",
            "embedzaum.st",
            "temperosdatia.site",
            "reidosembeds.lat",
            "rdembed.lat",
            "v1.rdembed.lat",
            "rdembed.online",
            "v1.rdembed.online",
            "localhost.tattoo",
            "penterosa.lat",
            "dadinhodetapioca.fun",
            "mastruzcomleite.site",
            "pescaplay.store"
        )

        allowed.forEach { host ->
            assertTrue("Expected host $host to be allowed", isHostAllowed(host, null))
        }
    }

    @Test
    fun allowsDynamicResolvedStreamHost() {
        assertTrue(isHostAllowed("player.novo-mirror.example", "https://player.novo-mirror.example/live/123"))
        assertTrue(isHostAllowed("cdn.player.novo-mirror.example", "https://player.novo-mirror.example/live/123"))
    }

    @Test
    fun blocksExternalSpoofedAndNullHosts() {
        assertFalse(isHostAllowed("evil-ads.com", "https://v1.rdembed.lat/globosp"))
        assertFalse(isHostAllowed("rdcanais.org.evil.com", "https://rdcanais.org/globoma"))
        assertFalse(isHostAllowed("notrdembed.lat", "https://v1.rdembed.lat/globosp"))
        assertFalse(isHostAllowed(null, "https://v1.rdembed.lat/globosp"))
    }
}
