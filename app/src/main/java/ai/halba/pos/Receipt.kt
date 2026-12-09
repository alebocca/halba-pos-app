package ai.halba.pos

import java.util.Calendar

// Scontrino dei metodi con QR (design system: terminal-receipt.md e terminal/receipt/receipt.json). Due versioni con lo
// stesso contenuto: immagine con il logo (principale) e solo testo (riserva, 30 caratteri per riga). Righe senza dato non
// si stampano; il codice tecnico del rifiuto mai, solo un motivo per il cliente.
object Receipt {
    const val WIDTH = 30
    const val MAX_LINES = 25

    enum class Outcome { APPROVED, DECLINED, CANCELLED, INCOMPLETE }

    data class Data(
        val lang: String, //            it, en, de (lingua del terminale)
        val merchant: String?,
        val store: String?,
        val address: String? = null,
        val vat: String? = null,
        val at: Calendar,
        val terminal: String?,
        val method: String,
        val order: String?,
        val halbaRef: String,
        val pspRef: String? = null,
        val payer: String? = null,
        val amountMinor: Long,
        val currency: String,
        val outcome: Outcome,
        val reason: String? = null, //  chiave r_* di receipt.json per i rifiuti
        val merchantCopy: Boolean = false, //  copia per l'esercente (impostazione receipt_copies del terminale)
    )

    // Copie da stampare secondo receipt_copies della configurazione: prima quella dell'esercente, poi quella del cliente
    fun copies(setting: String?): List<Boolean> = when (setting) {
        "merchant" -> listOf(true)
        "both" -> listOf(true, false)
        "none" -> emptyList()
        else -> listOf(false)
    }

    private val STRINGS = mapOf(
        "it" to mapOf(
            "date" to "Data", "terminal" to "Terminale", "method" to "Metodo", "order" to "Ordine", "ref_halba" to "Rif. halba", "ref_psp" to "Rif. PSP", "payer" to "Conto", "vat" to "P. IVA",
            "approved" to "APPROVATO", "declined" to "RIFIUTATO", "cancelled" to "ANNULLATO", "incomplete" to "NON COMPLETATO",
            "copy_customer" to "COPIA CLIENTE", "copy_merchant" to "COPIA ESERCENTE", "keep" to "Conservare questo scontrino", "thanks" to "Grazie", "not_fiscal" to "Non costituisce documento fiscale", "no_charge" to "Nessun addebito.",
            "r_insufficient_funds" to "Fondi insufficienti sul conto.", "r_provider_declined" to "Pagamento rifiutato dal fornitore del metodo.", "r_limit_exceeded" to "Limite di spesa superato.",
            "r_method_unavailable" to "Metodo non disponibile al momento.", "r_generic" to "Pagamento non autorizzato.", "r_cancelled" to "Pagamento annullato prima della conferma.", "r_qr_expired" to "Il codice QR è scaduto.",
        ),
        "en" to mapOf(
            "date" to "Date", "terminal" to "Terminal", "method" to "Method", "order" to "Order", "ref_halba" to "halba ref.", "ref_psp" to "PSP ref.", "payer" to "Account", "vat" to "VAT no.",
            "approved" to "APPROVED", "declined" to "DECLINED", "cancelled" to "CANCELLED", "incomplete" to "NOT COMPLETED",
            "copy_customer" to "CUSTOMER COPY", "copy_merchant" to "MERCHANT COPY", "keep" to "Keep this receipt", "thanks" to "Thank you", "not_fiscal" to "This is not a tax document", "no_charge" to "You were not charged.",
            "r_insufficient_funds" to "Insufficient funds.", "r_provider_declined" to "Payment declined by the payment provider.", "r_limit_exceeded" to "Spending limit exceeded.",
            "r_method_unavailable" to "Payment method unavailable right now.", "r_generic" to "Payment not authorised.", "r_cancelled" to "Payment cancelled before confirmation.", "r_qr_expired" to "The QR code expired.",
        ),
        "de" to mapOf(
            "date" to "Datum", "terminal" to "Terminal", "method" to "Zahlart", "order" to "Bestellung", "ref_halba" to "halba-Ref.", "ref_psp" to "PSP-Ref.", "payer" to "Konto", "vat" to "USt-IdNr.",
            "approved" to "GENEHMIGT", "declined" to "ABGELEHNT", "cancelled" to "ABGEBROCHEN", "incomplete" to "NICHT ABGESCHLOSSEN",
            "copy_customer" to "KUNDENBELEG", "copy_merchant" to "HÄNDLERBELEG", "keep" to "Beleg bitte aufbewahren", "thanks" to "Danke", "not_fiscal" to "Kein steuerlicher Beleg", "no_charge" to "Es wurde nichts abgebucht.",
            "r_insufficient_funds" to "Nicht genügend Guthaben.", "r_provider_declined" to "Zahlung vom Anbieter abgelehnt.", "r_limit_exceeded" to "Ausgabenlimit überschritten.",
            "r_method_unavailable" to "Zahlart derzeit nicht verfügbar.", "r_generic" to "Zahlung nicht autorisiert.", "r_cancelled" to "Zahlung vor Bestätigung abgebrochen.", "r_qr_expired" to "Der QR-Code ist abgelaufen.",
        ),
    )
    private fun t(d: Data, k: String) = (STRINGS[d.lang] ?: STRINGS.getValue("en")).getValue(k)

    // Motivo per il cliente dal codice del rifiuto: lista corta e fissa, il resto diventa il generico
    fun reasonKey(code: String?): String {
        val c = code.orEmpty().lowercase()
        return when {
            "insufficient" in c || "funds" in c -> "r_insufficient_funds"
            "limit" in c -> "r_limit_exceeded"
            "unavailable" in c || "not_available" in c -> "r_method_unavailable"
            "declin" in c || "refus" in c -> "r_provider_declined"
            else -> "r_generic"
        }
    }

    fun amount(d: Data): String {
        val digits = runCatching { java.util.Currency.getInstance(d.currency).defaultFractionDigits }.getOrDefault(2).coerceAtLeast(0)
        var div = 1L; repeat(digits) { div *= 10 }
        val whole = d.amountMinor / div
        val frac = (d.amountMinor % div).toString().padStart(digits, '0')
        val (dec, thou) = if (d.lang == "en") "." to "," else "," to "."
        val w = whole.toString().reversed().chunked(3).joinToString(thou).reversed()
        val n = if (digits > 0) "$w$dec$frac" else w
        val sym = runCatching { java.util.Currency.getInstance(d.currency).getSymbol(java.util.Locale.ITALY) }.getOrDefault(d.currency)
        val symbol = if (d.currency == "EUR") "€" else sym
        return if (d.lang == "en") "$symbol$n" else "$n $symbol"
    }

    fun date(d: Data): String {
        val c = d.at
        val dd = "%02d".format(c.get(Calendar.DAY_OF_MONTH)); val mm = "%02d".format(c.get(Calendar.MONTH) + 1); val y = c.get(Calendar.YEAR)
        val time = "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
        return if (d.lang == "de") "$dd.$mm.$y $time" else "$dd/$mm/$y $time"
    }

    // Accorciato al centro, tenendo inizio e fine (riferimenti)
    fun middle(v: String, max: Int): String = if (v.length <= max) v else { val keep = max - 3; v.take((keep + 1) / 2) + "..." + v.takeLast(keep / 2) }

    // A capo sugli spazi, al più maxLines righe; l'ultima finisce con "..." se non basta
    fun wrap(text: String, maxLines: Int, width: Int = WIDTH): List<String> {
        val words = text.trim().split(Regex("\\s+")).flatMap { w -> if (w.length > width) w.chunked(width) else listOf(w) }
        val out = mutableListOf<String>()
        var cur = ""
        for (w in words) {
            if (cur.isEmpty()) cur = w
            else if (cur.length + 1 + w.length <= width) cur += " $w"
            else { out += cur; cur = w }
        }
        if (cur.isNotEmpty()) out += cur
        if (out.size <= maxLines) return out
        val kept = out.take(maxLines).toMutableList()
        val last = kept.last()
        kept[kept.size - 1] = (if (last.length > width - 3) last.take(width - 3) else last) + "..."
        return kept
    }

    // Riga etichetta-valore larga esattamente 30; se non sta, etichetta sopra e valore sotto a destra (al più 2 righe)
    fun row(label: String, value: String): List<String> {
        if (label.length + 1 + value.length <= WIDTH) return listOf(label + " ".repeat(WIDTH - label.length - value.length) + value)
        return listOf(label.padEnd(WIDTH)) + wrap(value, 2).map { it.padStart(WIDTH) }
    }

    private const val SEP = "------------------------------"
    // Sull'S1F2 l'app di pagamento di Adyen non stampa la doppia larghezza (prova del 29/11): il blocco dell'esito si
    // distingue con un separatore pieno e l'esito a lettere spaziate e doppia altezza
    private const val SEP_RESULT = "=============================="
    fun spaced(s: String): String = if (s.length * 2 - 1 <= WIDTH) s.toCharArray().joinToString(" ") else s

    // Versione solo testo (riserva): righe con stile, al più 25
    fun text(d: Data): List<ReceiptLine> {
        val out = mutableListOf<ReceiptLine>()
        fun c(s: String, bold: Boolean = false, w2: Boolean = false, h2: Boolean = false) { out += ReceiptLine(s, bold = bold, centred = true, doubleWidth = w2, doubleHeight = h2) }
        // Righe del pagamento in ordine di sacrificio se si superano le 25 righe (conto, ordine, terminale, P. IVA)
        val header = mutableListOf<Pair<String, Boolean>>()
        d.merchant?.let { wrap(it, 2).forEach { l -> header += l to true } }
        d.store?.let { header += wrap(it, 1).first() to false }
        d.address?.let { wrap(it, 2).forEach { l -> header += l to false } }
        val vatLine = d.vat?.let { "${t(d, "vat")} $it" }
        val rows = mutableListOf<Pair<String, List<String>>>()
        rows += "date" to row(t(d, "date"), date(d))
        d.terminal?.let { rows += "terminal" to row(t(d, "terminal"), it) }
        rows += "method" to row(t(d, "method"), d.method)
        d.order?.let { rows += "order" to row(t(d, "order"), middle(it, WIDTH - t(d, "order").length - 1)) }
        rows += "ref" to row(t(d, "ref_halba"), middle(d.halbaRef, 16))
        d.pspRef?.let { rows += "psp" to row(t(d, "ref_psp"), middle(it, WIDTH - t(d, "ref_psp").length - 1)) }
        d.payer?.let { rows += "payer" to row(t(d, "payer"), middle(it.replace("•", "*"), WIDTH - t(d, "payer").length - 1)) }
        val result = mutableListOf<ReceiptLine>()
        val amt = amount(d)
        // Sull'S1F2 la doppia altezza si stampa, la doppia larghezza no e, insieme all'altezza, annulla anche quella (29/11):
        // l'importo è a sola doppia altezza
        result += ReceiptLine(amt, bold = true, centred = true, doubleHeight = true)
        val outcomeKey = when (d.outcome) { Outcome.APPROVED -> "approved"; Outcome.DECLINED -> "declined"; Outcome.CANCELLED -> "cancelled"; Outcome.INCOMPLETE -> "incomplete" }
        result += ReceiptLine(spaced(t(d, outcomeKey)), bold = true, centred = true, doubleHeight = true)
        val reasonKey = when (d.outcome) { Outcome.DECLINED -> d.reason ?: "r_generic"; Outcome.CANCELLED -> "r_cancelled"; Outcome.INCOMPLETE -> "r_qr_expired"; else -> null }
        reasonKey?.let { k -> wrap(t(d, k), 2).forEach { result += ReceiptLine(it, centred = true) } }
        if (d.outcome != Outcome.APPROVED) result += ReceiptLine(t(d, "no_charge"), bold = true, centred = true)
        val closing = mutableListOf(ReceiptLine(t(d, if (d.merchantCopy) "copy_merchant" else "copy_customer"), bold = true, centred = true))
        if (d.outcome == Outcome.APPROVED && !d.merchantCopy) { closing += ReceiptLine(t(d, "keep"), centred = true); closing += ReceiptLine(t(d, "thanks"), centred = true) }
        if (d.lang == "it") wrap(t(d, "not_fiscal"), 2).forEach { closing += ReceiptLine(it, centred = true) }

        var dropVat = false
        val drop = mutableSetOf<String>()
        fun count() = header.size + (if (vatLine != null && !dropVat) 1 else 0) + 1 + rows.filter { it.first !in drop }.sumOf { it.second.size } + 1 + result.size + 1 + closing.size
        for (k in listOf("payer", "order", "terminal")) { if (count() <= MAX_LINES) break; drop += k }
        if (count() > MAX_LINES) dropVat = true

        header.forEach { (l, b) -> c(l, bold = b) }
        if (vatLine != null && !dropVat) c(vatLine)
        c(SEP)
        rows.filter { it.first !in drop }.forEach { (_, ls) -> ls.forEach { c(it) } }
        c(SEP_RESULT)
        out += result
        c(SEP_RESULT)
        out += closing
        return out
    }

    // Versione immagine (principale). Sull'S1F2 l'app di pagamento di Adyen stampa dell'XHTML solo un'immagine in Base64
    // (supporto Adyen, 08/12): lo scontrino intero, logo compreso, si disegna come un'unica immagine larga 384 punti
    // (la carta dell'S1F2) e si manda dentro OutputXHTML. Qui la disposizione, uguale ai modelli XHTML del design system
    // (terminal/receipt/xhtml); il disegno lo fa ReceiptImage.
    const val PAPER_PX = 384

    sealed class Block {
        data class Line(val text: String, val size: Int, val bold: Boolean = false) : Block() //  centrata
        data class Row(val label: String, val value: String) : Block() //                        etichetta a sinistra, valore a destra
        data class Boxed(val text: String, val size: Int) : Block() //                           esito in un riquadro
        data class Rule(val thickness: Int = 2) : Block()
        data class Gap(val px: Int) : Block()
        object Logo : Block()
    }

    fun blocks(d: Data, withLogo: Boolean): List<Block> {
        val out = mutableListOf<Block>()
        val outcomeKey = when (d.outcome) { Outcome.APPROVED -> "approved"; Outcome.DECLINED -> "declined"; Outcome.CANCELLED -> "cancelled"; Outcome.INCOMPLETE -> "incomplete" }
        val reasonKey = when (d.outcome) { Outcome.DECLINED -> d.reason ?: "r_generic"; Outcome.CANCELLED -> "r_cancelled"; Outcome.INCOMPLETE -> "r_qr_expired"; else -> null }
        fun rule() { out += Block.Gap(8); out += Block.Rule(); out += Block.Gap(8) }
        if (withLogo) { out += Block.Logo; out += Block.Gap(6) }
        d.merchant?.let { out += Block.Line(it, 24, bold = true) }
        d.store?.let { out += Block.Line(it, 20) }
        d.address?.let { out += Block.Line(it, 20) }
        d.vat?.let { out += Block.Line("${t(d, "vat")} $it", 20) }
        rule()
        out += Block.Row(t(d, "date"), date(d))
        d.terminal?.let { out += Block.Row(t(d, "terminal"), it) }
        out += Block.Row(t(d, "method"), d.method)
        d.order?.let { out += Block.Row(t(d, "order"), middle(it, 20)) }
        out += Block.Row(t(d, "ref_halba"), middle(d.halbaRef, 16).replace("...", "…"))
        d.pspRef?.let { out += Block.Row(t(d, "ref_psp"), middle(it, 20)) }
        d.payer?.let { out += Block.Row(t(d, "payer"), it) }
        rule()
        out += Block.Line(amount(d), 48, bold = true)
        out += Block.Gap(6)
        out += Block.Boxed(t(d, outcomeKey), 30)
        out += Block.Gap(8)
        reasonKey?.let { out += Block.Line(t(d, it), 20) }
        if (d.outcome != Outcome.APPROVED) out += Block.Line(t(d, "no_charge"), 20, bold = true)
        rule()
        out += Block.Line(t(d, if (d.merchantCopy) "copy_merchant" else "copy_customer"), 20, bold = true)
        if (d.outcome == Outcome.APPROVED && !d.merchantCopy) { out += Block.Line(t(d, "keep"), 20); out += Block.Line(t(d, "thanks"), 20) }
        if (d.lang == "it") out += Block.Line(t(d, "not_fiscal"), 18)
        out += Block.Gap(16)
        return out
    }

    // Contenuto di OutputXHTML: soltanto l'elemento <img> con il PNG in Base64 (prologo XML facoltativo), senza html, head
    // e body. Con un documento XHTML completo l'S1F2 risponde Success e non stampa nulla (prova del 08/12); così fanno
    // anche le integrazioni che stampano immagini sull'S1F2 (con DocumentQualifier "Document")
    fun imageXhtml(pngBase64: String): String =
        """<?xml version="1.0" encoding="UTF-8"?><img src="data:image/png;base64, $pngBase64"/>"""
}
