package com.sameerasw.island.sdk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins the wire contract shared with Essentials hosts and existing providers such as TaskerIslandIntegration. */
class IslandContractTest {
    @Test fun providerDiscoveryAndHostContractAreUnchanged() {
        assertEquals(1, IslandSchema.VERSION)
        assertEquals("com.sameerasw.island.PROVIDER", IslandSchema.SERVICE_ACTION)
        assertEquals("com.sameerasw.island.provider.label", IslandSchema.META_LABEL)
        assertEquals("com.sameerasw.island.provider.settings", IslandSchema.META_SETTINGS_ACTIVITY)
        assertEquals("com.sameerasw.essentials", IslandSchema.DEFAULT_HOST_PACKAGE)
        assertTrue("com.sameerasw.essentials" in IslandSchema.ALLOWED_HOSTS)
    }

    @Test fun surfaceKeysRoundTrip() {
        assertEquals("brief.mail", IslandSurfaceKey.brief("mail"))
        assertTrue(IslandSurfaceKey.isBrief("brief.mail"))
        assertEquals("mail", IslandSurfaceKey.briefCard("brief.mail"))
        assertEquals("attach.clock", IslandSurfaceKey.attachment("clock"))
        assertTrue(IslandSurfaceKey.isAttachment("attach.clock"))
        assertEquals("clock", IslandSurfaceKey.attachmentKey("attach.clock"))
        val card = IslandSurfaceKey.card("note", IslandCardShape.WIDE)
        assertEquals("card.wide.note", card)
        assertTrue(IslandSurfaceKey.isCard(card))
        assertEquals(IslandCardShape.WIDE, IslandSurfaceKey.cardShape(card))
        assertEquals("note", IslandSurfaceKey.cardKey(card))
        assertFalse(IslandSurfaceKey.isBrief(card))
    }
}
