package com.alja.vpncanada

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.util.Base64
import android.widget.*
import com.tim.openvpn.configuration.OpenVPNConfig
import com.tim.openvpn.connection.OpenVPNVpnConnection
import kotlinx.coroutines.*
import java.net.URL

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var btn: Button
    private var config: OpenVPNConfig? = null
    private var connected = false
    private val scope = CoroutineScope(Dispatchers.Main)
    private val conn by lazy { OpenVPNVpnConnection(this) { st ->
        runOnUiThread { status.text = "État: $st" } } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48,48,48,48) }
        lay.addView(TextView(this).apply { text = "🇨🇦 ALJA VPN Canada"; textSize = 26f })
        status = TextView(this).apply { text = "Mitady serveur Canada (VPN Gate)…" }
        btn = Button(this).apply { text = "Connecter"; isEnabled = false; setOnClickListener { toggle() } }
        lay.addView(status); lay.addView(btn)
        lay.addView(TextView(this).apply { text = "⚠️ Serveur public bénévole: tsy ho an'ny banque/mot de passe sensible." })
        setContentView(lay)
        scope.launch { loadCanada() }
    }

    private suspend fun loadCanada() = withContext(Dispatchers.IO) {
        try {
            val csv = URL("https://www.vpngate.net/api/iphone/").readText()
            // Colonnes: HostName,IP,Score,Ping,Speed,CountryLong,CountryShort,...,OpenVPN_ConfigData_Base64 (dernière)
            val rows = csv.lines().filter { it.contains(",CA,") || it.contains(",Canada,") }
                .mapNotNull { line -> val p = line.split(","); if (p.size < 15) null else p }
                .sortedByDescending { it[2].toLongOrNull() ?: 0 }
            val best = rows.firstOrNull() ?: throw Exception("Tsy misy serveur Canada izao")
            val ovpn = String(Base64.decode(best.last().trim(), Base64.DEFAULT))
            config = parse(best[0], ovpn)
            withContext(Dispatchers.Main) {
                status.text = "Serveur Canada: ${best[0]} (${best[1]}) score ${best[2]}"
                btn.isEnabled = true
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { status.text = "Erreur: ${e.message}" }
        }
    }

    private fun parse(name: String, ovpn: String): OpenVPNConfig {
        fun block(tag: String) = Regex("(?s)<$tag>(.*?)</$tag>").find(ovpn)?.groupValues?.get(1)?.trim()
        fun dir(key: String) = Regex("(?m)^$key\\s+(\\S+)").find(ovpn)?.groupValues?.get(1)
        val remote = Regex("(?m)^remote\\s+(\\S+)\\s+(\\d+)").find(ovpn)
        return OpenVPNConfig(
            name = name,
            host = remote?.groupValues?.get(1),
            port = remote?.groupValues?.get(2)?.toIntOrNull(),
            type = dir("proto") ?: "udp",
            cipher = dir("cipher"),
            auth = dir("auth"),
            ca = block("ca"),
            key = block("key"),
            cert = block("cert"),
            tlsCrypt = block("tls-crypt") ?: block("tls-auth"),
            configuration = null
        )
    }

    private fun toggle() {
        if (connected) { conn.stop(); connected = false; btn.text = "Connecter"; return }
        val prep = VpnService.prepare(this)
        if (prep != null) startActivityForResult(prep, 1) else startVpn()
    }
    override fun onActivityResult(r: Int, res: Int, d: Intent?) {
        if (r == 1 && res == RESULT_OK) startVpn()
    }
    private fun startVpn() {
        config?.let { conn.start(it, emptySet(), MainActivity::class.java.name)
            connected = true; btn.text = "Déconnecter" }
    }
}
