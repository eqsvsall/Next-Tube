package com.eqsvsall.nexttube

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/** Pengaturan yang tersimpan di perangkat. */
object Prefs {
    private var sp: android.content.SharedPreferences? = null

    var theme by mutableStateOf("dark")      // dark | light | system
    var quality by mutableIntStateOf(720)
    var sound by mutableStateOf(true)
    var liquid by mutableStateOf(true)

    fun load(c: Context) {
        val s = c.getSharedPreferences("nexttube", Context.MODE_PRIVATE)
        sp = s
        theme = s.getString("theme", "dark") ?: "dark"
        quality = s.getInt("quality", 720)
        sound = s.getBoolean("sound", true)
        liquid = s.getBoolean("liquid", true)
    }

    fun save() {
        sp?.edit()
            ?.putString("theme", theme)
            ?.putInt("quality", quality)
            ?.putBoolean("sound", sound)
            ?.putBoolean("liquid", liquid)
            ?.apply()
    }
}

/** Suara tombol (SoundPool, latensi rendah). */
object Sfx {
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()

    fun init(c: Context) {
        if (pool != null) return
        val p = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        ids["tap"] = p.load(c, R.raw.bolt_1, 1)
        ids["nav"] = p.load(c, R.raw.flash_step, 1)
        ids["open"] = p.load(c, R.raw.drop_impact, 1)
        ids["err"] = p.load(c, R.raw.parry_clang, 1)
        ids["ok"] = p.load(c, R.raw.drop_verify, 1)
        pool = p
    }

    fun play(name: String, vol: Float = 0.5f) {
        if (!Prefs.sound) return
        val id = ids[name] ?: return
        pool?.play(id, vol, vol, 1, 0, 1f)
    }
}

class WatchState(val url: String, val title: String) {
    var info by mutableStateOf<StreamInfo?>(null)
    var error by mutableStateOf<String?>(null)
}

/** Semua state aplikasi di satu tempat (Activity tidak dibuat ulang saat layar diputar). */
object Store {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false

    var home by mutableStateOf<List<StreamInfoItem>>(emptyList())
    var homeLoading by mutableStateOf(false)
    var homeError by mutableStateOf<String?>(null)
    var homeCat by mutableIntStateOf(0)

    var query by mutableStateOf("")
    var results by mutableStateOf<List<StreamInfoItem>>(emptyList())
    var searching by mutableStateOf(false)
    var searchError by mutableStateOf<String?>(null)
    var searched by mutableStateOf(false)

    var watch by mutableStateOf<WatchState?>(null)

    val categories = listOf(
        "Semua" to null,
        "Musik" to "musik populer",
        "Gaming" to "gaming indonesia",
        "Berita" to "berita hari ini",
        "Teknologi" to "teknologi terbaru",
        "Kuliner" to "kuliner jajanan",
        "Komedi" to "komedi lucu",
    )

    fun start() {
        if (started) return
        started = true
        loadHome()
    }

    fun loadHome() {
        homeLoading = true
        homeError = null
        scope.launch {
            try {
                home = Yt.home(categories[homeCat].second)
                if (home.isEmpty()) homeError = "Tidak ada video yang bisa dimuat."
            } catch (e: Throwable) {
                homeError = Yt.message(e)
                Sfx.play("err")
            }
            homeLoading = false
        }
    }

    fun pickCategory(i: Int) {
        if (i == homeCat && home.isNotEmpty()) return
        homeCat = i
        home = emptyList()
        loadHome()
    }

    fun runSearch() {
        val q = query.trim()
        if (q.isEmpty()) return
        searching = true
        searchError = null
        searched = true
        scope.launch {
            try {
                results = Yt.search(q)
            } catch (e: Throwable) {
                searchError = Yt.message(e)
                results = emptyList()
                Sfx.play("err")
            }
            searching = false
        }
    }

    fun openVideo(url: String, title: String) {
        val w = WatchState(url, title)
        watch = w
        Sfx.play("open")
        scope.launch {
            try {
                w.info = Yt.info(url)
            } catch (e: Throwable) {
                w.error = Yt.message(e)
                Sfx.play("err")
            }
        }
    }

    fun closeVideo() {
        watch = null
    }

    /** Terima tautan dari "buka dengan" atau "bagikan". */
    fun handleIntent(i: Intent?) {
        if (i == null) return
        val raw = when (i.action) {
            Intent.ACTION_VIEW -> i.dataString
            Intent.ACTION_SEND -> i.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        } ?: return
        val m = Regex("https?://[^\\s]+").find(raw) ?: return
        val u = m.value
        if (u.contains("youtube.com") || u.contains("youtu.be")) openVideo(u, "")
    }
}
