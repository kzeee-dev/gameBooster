package id.gamebooster.app

data class Game(val label: String, val pkg: String)

object Games {
    /** Paket yang dikenal. Urutan di sini = urutan tampil paling atas di daftar. */
    val KNOWN: List<Pair<String, String>> = listOf(
        "com.dts.freefireth" to "Free Fire",
        "com.dts.freefiremax" to "Free Fire MAX",
        "com.mobile.legends" to "Mobile Legends",
        "com.tencent.ig" to "PUBG Mobile",
        // Nama paket PUBG Mobile Flash belum pasti (sumber berbeda menyebut dua nama),
        // jadi keduanya didaftarkan. Cek yang benar dengan: bash gamebooster.sh list pubg
        "com.tencent.igfit" to "PUBG Mobile Flash",
        "com.tencent.pubgmobilelight" to "PUBG Mobile Flash",
        "com.tencent.iglite" to "PUBG Mobile Lite"
    )

    // Cadangan: game yang namanya cocok tetap dinaikkan walau nama paketnya tidak terdaftar.
    private val LABEL_HINTS = listOf("free fire", "mobile legends", "pubg")

    fun priority(g: Game): Int {
        val idx = KNOWN.indexOfFirst { it.first == g.pkg }
        if (idx >= 0) return idx
        val l = g.label.lowercase()
        return if (LABEL_HINTS.any { l.contains(it) }) KNOWN.size else KNOWN.size + 1
    }
}
