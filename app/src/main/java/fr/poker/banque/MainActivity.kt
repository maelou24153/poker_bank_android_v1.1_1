package fr.poker.banque

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : AppCompatActivity() {

    private val game = Game()
    private var server: PokerServer? = null
    private val port = 8080
    private val ui = Handler(Looper.getMainLooper())

    private lateinit var root: LinearLayout
    private lateinit var linksView: TextView
    private lateinit var potView: TextView
    private lateinit var playersBox: LinearLayout
    private var hostScreen = false
    private var lastVersion = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) // le serveur ne doit pas s'endormir
        showMenu()
    }

    // ---------- Menu ----------
    private fun showMenu() {
        hostScreen = false
        val l = column()
        l.gravity = Gravity.CENTER
        l.addView(title("Poker Banque"))
        l.addView(text("La banque de la soirée poker : plus de jetons à compter."))
        l.addView(button("Je suis l'hôte (ce téléphone = serveur)") { showHost() })
        l.addView(button("Rejoindre une table") { showJoin() })
        setContentView(l)
    }

    // ---------- Rejoindre (dans l'appli) ----------
    @SuppressLint("SetJavaScriptEnabled")
    private fun showJoin() {
        val l = column()
        val address = EditText(this).apply {
            hint = "Adresse du lien, ex. 192.168.1.20:8080"
            setSingleLine()
        }
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
        }
        l.addView(text("Colle le lien donné par l'hôte (http://... ou juste l'adresse)."))
        l.addView(address)
        l.addView(button("Rejoindre") {
            var a = address.text.toString().trim()
            if (a.isNotEmpty()) {
                if (!a.startsWith("http")) a = "http://$a"
                web.loadUrl(a)
            }
        })
        l.addView(button("Retour") { showMenu() })
        l.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(l)
        // un lien http://ip:8080 ouvert depuis un message est aussi pris en charge
        intent?.data?.let { address.setText(it.toString()); web.loadUrl(it.toString()) }
    }

    // ---------- Hôte ----------
    private fun showHost() {
        hostScreen = true
        startServer()
        val scroll = ScrollView(this)
        root = column()
        scroll.addView(root)

        root.addView(title("Table de poker (hôte)"))
        linksView = text("")
        root.addView(linksView)
        root.addView(button("Partager le lien") { shareLink() })

        val chips = EditText(this).apply {
            hint = "Jetons de départ"
            setText(game.startChips.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        root.addView(chips)
        root.addView(button("Appliquer et nouvelle partie") {
            game.startChips = chips.text.toString().toLongOrNull() ?: 1000
            game.reset()
        })

        potView = title("Pot : 0")
        root.addView(potView)
        root.addView(button("Nouveau tour de mises") { game.nextRound() })

        playersBox = column()
        root.addView(playersBox)
        root.addView(button("Retour (arrête le serveur)") { stopServer(); showMenu() })
        setContentView(scroll)
        refreshLoop()
    }

    private fun refreshLoop() {
        if (!hostScreen) return
        if (game.version != lastVersion) { lastVersion = game.version; render() }
        ui.postDelayed({ refreshLoop() }, 500)
    }

    private fun render() {
        val ips = localAddresses()
        linksView.text = if (ips.isEmpty())
            "Aucun réseau détecté. Active le partage de connexion (point d'accès Wi-Fi) de ce téléphone, " +
            "puis reviens ici : les autres s'y connectent, sans internet."
        else "Liens à donner aux joueurs (même réseau Wi-Fi ou point d'accès) :\n" +
            ips.joinToString("\n") { "http://$it:$port" }

        potView.text = "Pot : ${game.pot}"
        playersBox.removeAllViews()
        val players = game.playersSnapshot()
        if (players.isEmpty()) playersBox.addView(text("Personne n'a encore rejoint."))
        players.forEach { p ->
            val row = column()
            row.addView(text("${p.name}${if (p.folded) " (couché)" else ""}  —  ${p.chips} jetons  (mise ${p.bet})"))
            val actions = LinearLayout(this)
            actions.addView(small("Gagnant") { game.award(listOf(p.id)) })
            actions.addView(small("+ jetons") { ask("Ajouter à ${p.name}") { game.adjust(p.id, it) } })
            actions.addView(small("- jetons") { ask("Retirer à ${p.name}") { game.adjust(p.id, -it) } })
            actions.addView(small("Exclure") { game.remove(p.id) })
            row.addView(actions)
            playersBox.addView(row)
        }
        if (players.size > 1) playersBox.addView(button("Égalité : partager entre non couchés") {
            game.award(players.filter { !it.folded }.map { it.id })
        })
    }

    private fun ask(label: String, onValue: (Long) -> Unit) {
        val input = EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        AlertDialog.Builder(this).setTitle(label).setView(input)
            .setPositiveButton("OK") { _, _ -> input.text.toString().toLongOrNull()?.let(onValue) }
            .setNegativeButton("Annuler", null).show()
    }

    private fun shareLink() {
        val ip = localAddresses().firstOrNull() ?: return
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Rejoins la table de poker : http://$ip:$port")
        }, "Partager le lien"))
    }

    private fun startServer() {
        if (server != null) return
        server = PokerServer(this, game, port).also {
            try { it.start() } catch (e: Exception) {
                Toast.makeText(this, "Serveur impossible : ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun stopServer() { server?.stop(); server = null; hostScreen = false }

    override fun onDestroy() { stopServer(); super.onDestroy() }

    /** Toutes les adresses IPv4 locales : Wi-Fi, point d'accès (192.168.43.1...), Ethernet. */
    private fun localAddresses(): List<String> = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .map { it.hostAddress ?: "" }
            .filter { it.isNotEmpty() }
    } catch (e: Exception) { emptyList() }

    // ---------- Petits helpers d'interface ----------
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
    private fun title(s: String) = TextView(this).apply { text = s; textSize = 24f; setPadding(0, 16, 0, 16) }
    private fun text(s: String) = TextView(this).apply { text = s; textSize = 16f; setPadding(0, 8, 0, 8) }
    private fun button(s: String, f: () -> Unit) = Button(this).apply { text = s; setOnClickListener { f() } }
    private fun small(s: String, f: () -> Unit) = Button(this).apply {
        text = s; textSize = 11f; setOnClickListener { f() }
        layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
    }
}
