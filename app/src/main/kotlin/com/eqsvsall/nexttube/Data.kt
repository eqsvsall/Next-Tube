package com.eqsvsall.nexttube

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.stream.StreamInfo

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

/** Satu video di daftar. */
class Vid(
    val url: String,
    val title: String,
    val uploader: String,
    val thumb: String?,
    val duration: Long,
    val views: Long,
)

/** Satu kanal yang dilanggan. */
class Chan(val url: String, val name: String, val avatar: String?)

/** Riwayat, Tonton Nanti, Disukai, dan Langganan: disimpan lokal di perangkat. */
object Lib {
    private var sp: android.content.SharedPreferences? = null
    val history = mutableStateListOf<Vid>()
    val later = mutableStateListOf<Vid>()
    val liked = mutableStateListOf<Vid>()
    val subs = mutableStateListOf<Chan>()

    fun load(c: Context) {
        val s = c.getSharedPreferences("nexttube_lib", Context.MODE_PRIVATE)
        sp = s
        history.clear(); history.addAll(readVids(s.getString("history", null)))
        later.clear(); later.addAll(readVids(s.getString("later", null)))
        liked.clear(); liked.addAll(readVids(s.getString("liked", null)))
        subs.clear(); subs.addAll(readChans(s.getString("subs", null)))
    }

    private fun readVids(j: String?): List<Vid> = try {
        val a = JSONArray(j ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Vid(
                o.getString("url"), o.optString("title"), o.optString("uploader"),
                o.optString("thumb").ifEmpty { null }, o.optLong("duration"), o.optLong("views", -1),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun readChans(j: String?): List<Chan> = try {
        val a = JSONArray(j ?: "[]")
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Chan(o.getString("url"), o.optString("name"), o.optString("avatar").ifEmpty { null })
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun saveVids(key: String, l: List<Vid>) {
        val a = JSONArray()
        l.forEach {
            a.put(
                JSONObject().put("url", it.url).put("title", it.title).put("uploader", it.uploader)
                    .put("thumb", it.thumb ?: "").put("duration", it.duration).put("views", it.views),
            )
        }
        sp?.edit()?.putString(key, a.toString())?.apply()
    }

    private fun saveSubs() {
        val a = JSONArray()
        subs.forEach { a.put(JSONObject().put("url", it.url).put("name", it.name).put("avatar", it.avatar ?: "")) }
        sp?.edit()?.putString("subs", a.toString())?.apply()
    }

    fun addHistory(v: Vid) {
        history.removeAll { it.url == v.url }
        history.add(0, v)
        while (history.size > 200) history.removeAt(history.size - 1)
        saveVids("history", history)
    }

    fun clearHistory() {
        history.clear()
        saveVids("history", history)
    }

    fun isLiked(url: String) = liked.any { it.url == url }
    fun isLater(url: String) = later.any { it.url == url }
    fun isSub(url: String) = subs.any { it.url == url }

    fun toggleLiked(v: Vid) {
        if (!liked.removeAll { it.url == v.url }) liked.add(0, v)
        saveVids("liked", liked)
    }

    fun toggleLater(v: Vid) {
        if (!later.removeAll { it.url == v.url }) later.add(0, v)
        saveVids("later", later)
    }

    fun toggleSub(c: Chan) {
        if (!subs.removeAll { it.url == c.url }) subs.add(0, c)
        saveSubs()
    }
}

class WatchState(val url: String, val title: String, val thumb: String?) {
    var info by mutableStateOf<StreamInfo?>(null)
    var error by mutableStateOf<String?>(null)
    var src by mutableStateOf<Src?>(null)
    var comments by mutableStateOf<List<Cmt>>(emptyList())
    var commentsLoading by mutableStateOf(false)
    var commentsError by mutableStateOf<String?>(null)
    var commentsDisabled by mutableStateOf(false)
}

/** Semua state aplikasi di satu tempat (Activity tidak dibuat ulang saat layar diputar). */
object Store {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var started = false

    // navigasi: home | shorts | subs | trending | search | settings | history | later | liked
    var route by mutableStateOf("home")
    var sidebar by mutableStateOf(false)

    var home by mutableStateOf<List<Vid>>(emptyList())
    var homeLoading by mutableStateOf(false)
    var homeError by mutableStateOf<String?>(null)
    var homeCat by mutableIntStateOf(0)          // -1 = topik dari sidebar
    var topicLabel by mutableStateOf<String?>(null)
    private var topicQuery: String? = null

    var trending by mutableStateOf<List<Vid>>(emptyList())
    var trendLoading by mutableStateOf(false)
    var trendError by mutableStateOf<String?>(null)

    var shorts by mutableStateOf<List<Vid>>(emptyList())
    var shortsLoading by mutableStateOf(false)
    var shortsError by mutableStateOf<String?>(null)

    var subsFeed by mutableStateOf<List<Vid>>(emptyList())
    var subsLoading by mutableStateOf(false)
    var subsError by mutableStateOf<String?>(null)

    var query by mutableStateOf("")
    var results by mutableStateOf<List<Vid>>(emptyList())
    var searching by mutableStateOf(false)
    var searchError by mutableStateOf<String?>(null)
    var searched by mutableStateOf(false)

    var watch by mutableStateOf<WatchState?>(null)
    var watchOpen by mutableStateOf(false)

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

    fun go(r: String) {
        sidebar = false
        route = r
    }

    // ---------- beranda ----------
    fun loadHome() {
        homeLoading = true
        homeError = null
        val q = if (homeCat >= 0) categories[homeCat].second else topicQuery
        scope.launch {
            try {
                home = Yt.home(q)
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
        topicLabel = null
        home = emptyList()
        loadHome()
    }

    fun openTopic(label: String, q: String) {
        homeCat = -1
        topicLabel = label
        topicQuery = q
        home = emptyList()
        go("home")
        loadHome()
    }

    // ---------- trending ----------
    fun loadTrending() {
        trendLoading = true
        trendError = null
        scope.launch {
            try {
                trending = Yt.trending()
                if (trending.isEmpty()) trendError = "Tidak ada video trending."
            } catch (e: Throwable) {
                trendError = Yt.message(e)
                Sfx.play("err")
            }
            trendLoading = false
        }
    }

    // ---------- shorts ----------
    fun loadShorts() {
        shortsLoading = true
        shortsError = null
        scope.launch {
            try {
                shorts = Yt.shorts()
                if (shorts.isEmpty()) shortsError = "Tidak ada Shorts yang bisa dimuat."
            } catch (e: Throwable) {
                shortsError = Yt.message(e)
                Sfx.play("err")
            }
            shortsLoading = false
        }
    }

    // ---------- langganan ----------
    fun loadSubs() {
        val chans = Lib.subs.toList().take(10)
        if (chans.isEmpty()) {
            subsFeed = emptyList()
            return
        }
        subsLoading = true
        subsError = null
        scope.launch {
            try {
                val lists = chans.map { c ->
                    async { try { Yt.channelVideos(c).take(8) } catch (_: Throwable) { emptyList<Vid>() } }
                }.awaitAll()
                // selang-seling antar kanal supaya campur
                val out = ArrayList<Vid>()
                var i = 0
                while (out.size < 60 && lists.any { i < it.size }) {
                    lists.forEach { if (i < it.size) out.add(it[i]) }
                    i++
                }
                subsFeed = out
                if (out.isEmpty()) subsError = "Belum ada video dari kanal yang kamu langgani."
            } catch (e: Throwable) {
                subsError = Yt.message(e)
            }
            subsLoading = false
        }
    }

    // ---------- cari ----------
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

    // ---------- tonton ----------
    fun openVideo(url: String, title: String, thumb: String? = null) {
        sidebar = false
        val cur = watch
        if (cur != null && cur.url == url && cur.error == null) {
            watchOpen = true
            return
        }
        Hub.stop()
        val w = WatchState(url, title, thumb)
        watch = w
        watchOpen = true
        Sfx.play("open")
        scope.launch {
            try {
                val info = Yt.info(url)
                w.info = info
                val src = Yt.pick(info, Prefs.quality)
                if (src == null) {
                    w.error = "Tidak ada stream yang bisa diputar untuk video ini."
                } else {
                    w.src = src
                    Hub.play(src)
                }
                Lib.addHistory(
                    Vid(url, info.name ?: title, info.uploaderName.orEmpty(), info.thumbnails.bestUrl() ?: thumb, info.duration, info.viewCount),
                )
            } catch (e: Throwable) {
                w.error = Yt.message(e)
                Sfx.play("err")
            }
        }
        loadComments(w)
    }

    fun loadComments(w: WatchState) {
        w.commentsLoading = true
        w.commentsError = null
        scope.launch {
            try {
                val (list, disabled) = Yt.comments(w.url)
                w.comments = list
                w.commentsDisabled = disabled
            } catch (e: Throwable) {
                w.commentsError = Yt.message(e)
            }
            w.commentsLoading = false
        }
    }

    fun retryWatch() {
        val w = watch ?: return
        val u = w.url
        val t = w.title
        val th = w.thumb
        watch = null
        openVideo(u, t, th)
    }

    /** Perkecil: video tetap jalan dan muncul di navigasi. */
    fun minimizeVideo() {
        watchOpen = false
    }

    /** Tutup total: berhenti memutar. */
    fun closeVideo() {
        Hub.stop()
        watch = null
        watchOpen = false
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
