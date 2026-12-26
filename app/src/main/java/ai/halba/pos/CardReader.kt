package ai.halba.pos

import android.content.Context
import org.json.JSONObject

// Lettore di carte del PSP sul terminale. Un'implementazione per flavor (stripe, adyen, mypos): ognuna usa l'SDK del
// suo PSP e va distribuita dal suo store (Stripe Apps on Devices, Adyen Customer Area, myPOS AppMarket).
// I metodi con QR (Alipay, BLIK, TWINT…) non dipendono dal PSP: li gestisce halba, uguali per tutti i flavor.
interface CardReader {
    val label: String //                      nome del PSP mostrato nell'app
    val permissions: List<String> //          permessi Android da chiedere all'avvio
    val connected: Boolean
    fun init(context: Context)
    suspend fun connect(): String //          cosa è collegato, per lo schermo ("Stripe S700 · handoff")
    fun canPayByCard(payment: JSONObject): Boolean
    val cardHint: String //                   riga sotto l'importo mentre si aspetta la carta
    // Carta letta e confermata presso il PSP; eccezione se non va. Se il PSP ha già detto che è incassata restituisce la
    // carta (brand, last4, entry_mode, come la dà halba): l'app mostra subito l'esito e lo conferma a halba in parallelo.
    // null: l'esito lo sa solo halba (Adyen: arriva con la notifica)
    suspend fun collect(payment: JSONObject): JSONObject?
    // Ultimo passo del lettore (collegamento, invio, risposta, errore), mandato a halba per la diagnosi a distanza
    val diagnostics: String? get() = null
    // Stampa sulla stampante del terminale (scontrino dei metodi con QR, che il PSP non conosce): righe di testo,
    // in grassetto e centrate se richiesto. false se il terminale non stampa
    // xhtml: documento con l'immagine dello scontrino (principale); se il terminale non la stampa, le righe di testo
    suspend fun print(lines: List<ReceiptLine>, xhtml: String? = null): Boolean = false
}

// Carta non andata a buon fine, con il motivo già riconosciuto dal lettore del PSP (codici del suo SDK, mai il testo del
// messaggio: cambia con la lingua). code: codice di rifiuto del PSP, se c'è
class CardException(val kind: Kind, val code: String?, message: String?, cause: Throwable? = null) : Exception(message, cause) {
    enum class Kind { DECLINED, CANCELED, TIMEOUT, OTHER }
}

// Schermata dopo un esito negativo del lettore, dallo stato che halba ha verificato con il PSP. Senza risposta di halba
// (rete caduta) si dice "non riuscito" solo se il lettore ne è certo: altrimenti "in verifica", mai "nessun addebito"
fun outcomeKind(status: String?, certain: Boolean): String = when (status) {
    "succeeded" -> "ok"
    "processing" -> "pending"
    null, "" -> if (certain) "fail" else "pending"
    else -> "fail"
}

data class ReceiptLine(val text: String, val bold: Boolean = false, val centred: Boolean = false, val doubleWidth: Boolean = false, val doubleHeight: Boolean = false)
