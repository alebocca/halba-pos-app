package ai.halba.pos

import com.stripe.stripeterminal.external.models.TerminalErrorCode
import com.stripe.stripeterminal.external.models.TerminalException
import org.junit.Assert.assertEquals
import org.junit.Test

// Il motivo viene dal codice dell'SDK, non dal testo: sul DevKit in italiano un rifiuto appariva "Carta non leggibile"
class CardExceptionTest {
    private fun kind(code: TerminalErrorCode, message: String) = cardException(TerminalException(code, message)).kind

    @Test fun declinedInAnyLanguage() {
        assertEquals(CardException.Kind.DECLINED, kind(TerminalErrorCode.DECLINED_BY_STRIPE_API, "La carta è stata rifiutata."))
        assertEquals(CardException.Kind.DECLINED, kind(TerminalErrorCode.DECLINED_BY_READER, "Karte abgelehnt"))
    }

    @Test fun canceledOnTheReader() {
        assertEquals(CardException.Kind.CANCELED, kind(TerminalErrorCode.CANCELED_BY_READER, "Operazione annullata"))
        assertEquals(CardException.Kind.CANCELED, kind(TerminalErrorCode.CANCELED, "x"))
    }

    @Test fun timeoutAndTheRest() {
        assertEquals(CardException.Kind.TIMEOUT, kind(TerminalErrorCode.CARD_READ_TIMED_OUT, "Tempo scaduto"))
        assertEquals(CardException.Kind.OTHER, kind(TerminalErrorCode.CARD_REMOVED, "declined"))
        assertEquals("La carta è stata rifiutata.", cardException(TerminalException(TerminalErrorCode.DECLINED_BY_STRIPE_API, "La carta è stata rifiutata.")).message)
    }
}
