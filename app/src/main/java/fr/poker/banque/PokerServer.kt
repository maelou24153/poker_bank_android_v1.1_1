package fr.poker.banque

import android.content.Context
import fi.iki.elonen.NanoHTTPD
import org.json.JSONObject

/**
 * Serveur HTTP embarqué dans le téléphone hôte.
 * Il sert la page joueur (assets/player.html) et une petite API JSON.
 * Il écoute sur toutes les interfaces : Wi-Fi commun, partage de connexion
 * (point d'accès) ou Wi-Fi Direct => aucun internet nécessaire.
 */
class PokerServer(private val context: Context, private val game: Game, port: Int) :
    NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        val p = session.parms
        return try {
            when (session.uri) {
                "/", "/index.html" -> html(readAsset("player.html"))
                "/api/state" -> json(game.toJson())
                "/api/join" -> {
                    val pl = game.join(p["name"] ?: "")
                    json(JSONObject().put("id", pl.id).put("name", pl.name))
                }
                "/api/bet" -> result(game.bet(p["id"] ?: "", (p["amount"] ?: "0").toLongOrNull() ?: 0))
                "/api/call" -> result(game.call(p["id"] ?: ""))
                "/api/fold" -> result(game.fold(p["id"] ?: ""))
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "404")
            }
        } catch (e: Exception) {
            newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, e.message ?: "erreur")
        }
    }

    private fun readAsset(name: String) =
        context.assets.open(name).bufferedReader().use { it.readText() }

    private fun html(s: String) = newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", s)

    private fun json(o: JSONObject) =
        newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", o.toString())
            .also { it.addHeader("Cache-Control", "no-store") }

    private fun result(error: String?) =
        json(JSONObject().put("ok", error == null).put("error", error ?: ""))
}
