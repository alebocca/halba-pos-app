package ai.halba.pos

import org.junit.Assert.assertEquals
import org.junit.Test

class ResultClockTest {
    @Test fun `halba gia davanti, quattro secondi`() {
        val c = ResultClock(1_000)
        assertEquals(4_000, c.left(1_000, true))
        assertEquals(1_000, c.left(4_000, true))
        assertEquals(0, c.left(5_050, true))
    }

    @Test fun `coperta dalla schermata del PSP, il tempo parte quando si vede`() {
        val c = ResultClock(0)
        assertEquals(4_000, c.left(3_700, false))
        assertEquals(3_950, c.left(3_750, true))
        assertEquals(0, c.left(7_700, true))
    }

    @Test fun `annullo con la schermata di Stripe rimasta davanti, dopo cinque secondi il terminale e libero`() {
        val c = ResultClock(0, maxMs = ResultClock.CANCELED_MAX_MS)
        assertEquals(4_000, c.left(4_950, false))
        assertEquals(0, c.left(5_000, false))
    }

    @Test fun `mai visibile, dopo venti secondi si torna a riposo`() {
        val c = ResultClock(0)
        assertEquals(4_000, c.left(19_950, false))
        assertEquals(0, c.left(20_000, false))
    }
}
