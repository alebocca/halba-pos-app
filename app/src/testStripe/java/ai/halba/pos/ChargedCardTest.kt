package ai.halba.pos

import org.junit.Assert.assertEquals
import org.junit.Test

// La carta letta dall'SDK di Stripe, con gli stessi valori che dà halba (src/terminal/stripe.ts, ENTRY)
class ChargedCardTest {
    private fun mode(read: String?) = chargedCard("visa", "9969", read).optString("entry_mode")

    @Test fun sameValuesAsHalba() {
        val c = chargedCard("visa", "9969", "contactless_emv")
        assertEquals(listOf("visa", "9969", "contactless"), listOf(c.optString("brand"), c.optString("last4"), c.optString("entry_mode")))
        assertEquals("contactless", mode("contactless_magstripe_mode"))
        assertEquals("chip", mode("contact_emv"))
        assertEquals("magstripe", mode("magnetic_stripe_track2"))
        assertEquals("magstripe", mode("magnetic_stripe_fallback"))
    }

    @Test fun missingFactsStayOut() = assertEquals(0, chargedCard(null, "", null).length())
}
