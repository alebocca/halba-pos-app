package ai.halba.pos

import org.junit.Assert.assertEquals
import org.junit.Test

class OutcomeTest {
    @Test
    fun `esito verificato da halba`() {
        assertEquals("ok", outcomeKind("succeeded", certain = false)) // carta addebitata mentre scadeva il tempo
        assertEquals("pending", outcomeKind("processing", certain = true))
        assertEquals("fail", outcomeKind("failed", certain = false))
        assertEquals("fail", outcomeKind("canceled", certain = true))
    }

    @Test
    fun `senza risposta di halba non si dice mai nessun addebito se non e certo`() {
        assertEquals("pending", outcomeKind(null, certain = false))
        assertEquals("fail", outcomeKind(null, certain = true))
    }
}
