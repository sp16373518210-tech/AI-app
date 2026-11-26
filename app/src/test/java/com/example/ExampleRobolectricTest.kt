package com.example

import com.example.service.TermuxAndTunnelBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun tryCloudflareRegex_extractsSingleCleanLink_andIgnoresSurroundingNoise() {
        val rawCloudflaredLog = """
            2026-11-26T10:00:00Z INF +--------------------------------------------------------------------------------------------+
            2026-11-26T10:00:00Z INF |  Your quick Tunnel has been created! Visit it at (it may take some time to be reachable):  |
            2026-11-26T10:00:00Z INF |  https://cyber-ops-node-8080.trycloudflare.com                                             |
            2026-11-26T10:00:00Z INF +--------------------------------------------------------------------------------------------+
        """.trimIndent()

        val extracted = TermuxAndTunnelBridge.extractTryCloudflareUrl(rawCloudflaredLog)
        assertNotNull(extracted)
        assertEquals("https://cyber-ops-node-8080.trycloudflare.com", extracted)

        val noLinkOutput = "Starting localhost:8080 check... process alive."
        assertNull(TermuxAndTunnelBridge.extractTryCloudflareUrl(noLinkOutput))
    }
}
