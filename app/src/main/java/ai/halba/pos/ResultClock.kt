package ai.halba.pos

/**
 * Tempo della schermata di esito, contato solo mentre halba è davanti: a pagamento finito l'app del PSP può coprirla
 * ancora per qualche secondo. Dopo maxMs si torna comunque a riposo, così una schermata del PSP rimasta davanti non
 * ferma il terminale. Per un annullo si aspetta meno (CANCELED_MAX_MS): la schermata di Stripe a volte resta davanti
 * anche ad annullo confermato, e la toglie solo il pagamento successivo, che deve poter partire.
 */
class ResultClock(private val startedAt: Long, private val showMs: Long = 4_000, private val maxMs: Long = MAX_MS) {
    private var last = startedAt
    private var seen = 0L

    /** Millisecondi ancora da mostrare; 0 = si torna a riposo. */
    fun left(now: Long, visible: Boolean): Long {
        if (visible) seen += now - last
        last = now
        return if (now - startedAt >= maxMs) 0 else (showMs - seen).coerceAtLeast(0)
    }

    companion object {
        const val MAX_MS = 20_000L
        const val CANCELED_MAX_MS = 5_000L
    }
}
