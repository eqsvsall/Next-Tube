package com.eqsvsall.nexttube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import org.schabi.newpipe.extractor.stream.Description
import org.json.JSONArray
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.VideoStream
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

/** Pengunduh HTTP untuk NewPipeExtractor, memakai OkHttp. */
class DownloaderImpl(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val method = request.httpMethod()
        val url = request.url()
        val data = request.dataToSend()
        val body = if (data != null) data.toRequestBody(null, 0, data.size) else null

        val b = okhttp3.Request.Builder().method(method, body).url(url).addHeader("User-Agent", Yt.UA)
        for ((name, values) in request.headers()) {
            b.removeHeader(name)
            for (v in values) b.addHeader(name, v)
        }
        val res = client.newCall(b.build()).execute()
        if (res.code == 429) {
            res.close()
            throw ReCaptchaException("reCaptcha Challenge requested", url)
        }
        val text = res.body?.string()
        val latest = res.request.url.toString()
        return Response(res.code, res.message, res.headers.toMultimap(), text, latest)
    }
}

/** Sumber video terpilih untuk pemutar. */
class Src(val video: String, val audio: String?, val hls: Boolean, val label: String)

class Cmt(
    val author: String,
    val text: String,
    val likes: Int,
    val date: String,
    val avatar: String?,
    val pinned: Boolean,
    val replyCount: Int = 0,
    val replies: Page? = null,
) {
    val key: String get() = "$author|$date|${text.hashCode()}"
}

class VidPage(val items: List<Vid>, val next: Page?)
class CmtPage(val info: CommentsInfo?, val items: List<Cmt>, val next: Page?, val disabled: Boolean)

object Yt {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; rv:128.0) Gecko/20100101 Firefox/128.0"
    private var ready = false

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .readTimeout(30, TimeUnit.SECONDS)
            .connectTimeout(20, TimeUnit.SECONDS)
            .build()
    }
    private var kiosk: org.schabi.newpipe.extractor.kiosk.KioskExtractor<*>? = null
    private const val TREND_Q = "trending indonesia hari ini"

    private fun init() {
        if (ready) return
        NewPipe.init(DownloaderImpl(client), Localization("id", "ID"), ContentCountry("ID"))
        ready = true
    }

    private fun plain(d: Description?): String {
        val c = d?.content ?: return ""
        return if (d.type.name == "HTML") {
            android.text.Html.fromHtml(c, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
        } else c.trim()
    }

    /** Beranda: pencarian (kategori / topik mengganti kata kunci), bisa lanjut halaman berikutnya. */
    suspend fun home(query: String?, page: Page? = null): VidPage = searchPaged(query ?: "video populer indonesia", page)

    /** Trending: halaman trending YouTube; bila kosong pakai pencarian. */
    suspend fun trending(page: Page? = null): VidPage = withContext(Dispatchers.IO) {
        init()
        if (page == null) {
            kiosk = null
            try {
                val ex = ServiceList.YouTube.kioskList.defaultKioskExtractor
                ex.fetchPage()
                val first = ex.initialPage
                val items = first.items.filterIsInstance<StreamInfoItem>().map { it.toVid() }
                if (items.isNotEmpty()) {
                    kiosk = ex
                    return@withContext VidPage(items, first.nextPage)
                }
            } catch (_: Exception) {
            }
            return@withContext searchPagedBlocking(TREND_Q, null)
        }
        val ex = kiosk
        if (ex != null) {
            val pg = ex.getPage(page)
            VidPage(pg.items.filterIsInstance<StreamInfoItem>().map { it.toVid() }, pg.nextPage)
        } else {
            searchPagedBlocking(TREND_Q, page)
        }
    }

    /** Shorts: video pendek (<= 70 detik) dari beberapa pencarian. */
    suspend fun shorts(): List<Vid> = withContext(Dispatchers.IO) {
        init()
        val out = LinkedHashMap<String, Vid>()
        for (q in listOf("shorts indonesia", "shorts lucu", "shorts viral")) {
            try {
                for (v in searchBlocking(q)) if (v.duration in 1..70) out.putIfAbsent(v.url, v)
            } catch (_: Exception) {
            }
            if (out.size >= 12) break
        }
        out.values.toList()
    }

    suspend fun search(q: String, page: Page? = null): VidPage = searchPaged(q, page)

    /** Saran pencarian saat mengetik (dari YouTube lewat extractor). */
    suspend fun suggest(q: String): List<String> = withContext(Dispatchers.IO) {
        try {
            ServiceList.YouTube.suggestionExtractor.suggestionList(q).filter { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchPaged(q: String, page: Page?): VidPage = withContext(Dispatchers.IO) {
        init()
        searchPagedBlocking(q, page)
    }

    private fun searchPagedBlocking(q: String, page: Page?): VidPage {
        val svc = ServiceList.YouTube
        val qh = svc.searchQHFactory.fromQuery(q, listOf("videos"), "")
        return if (page == null) {
            val info = SearchInfo.getInfo(svc, qh)
            VidPage(info.relatedItems.filterIsInstance<StreamInfoItem>().map { it.toVid() }, info.nextPage)
        } else {
            val pg = SearchInfo.getMoreItems(svc, qh, page)
            VidPage(pg.items.filterIsInstance<StreamInfoItem>().map { it.toVid() }, pg.nextPage)
        }
    }

    private fun searchBlocking(q: String): List<Vid> = searchPagedBlocking(q, null).items

    /** Video terbaru dari sebuah kanal. */
    suspend fun channelVideos(c: Chan): List<Vid> = withContext(Dispatchers.IO) {
        init()
        val info = ChannelInfo.getInfo(c.url)
        val tab = info.tabs.firstOrNull { it.contentFilters.contains(ChannelTabs.VIDEOS) }
            ?: info.tabs.firstOrNull()
            ?: return@withContext emptyList()
        ChannelTabInfo.getInfo(ServiceList.YouTube, tab).relatedItems
            .filterIsInstance<StreamInfoItem>()
            .map { it.toVid(c.name) }
    }

    /** Info video; mencoba ulang bila YouTube menjawab "page needs to be reloaded" atau jaringan putus. */
    suspend fun info(url: String): StreamInfo = withContext(Dispatchers.IO) {
        init()
        var attempt = 0
        while (true) {
            try {
                return@withContext StreamInfo.getInfo(url)
            } catch (e: Throwable) {
                attempt++
                val m = e.message.orEmpty()
                val again = m.contains("reload", ignoreCase = true) || e is java.io.IOException
                if (!again || attempt >= 4) throw e
                delay(600L * attempt)
            }
        }
        throw IllegalStateException()
    }

    private fun toCmt(it: CommentsInfoItem) = Cmt(
        author = it.uploaderName.orEmpty(),
        text = plain(it.commentText),
        likes = it.likeCount,
        date = it.textualUploadDate.orEmpty(),
        avatar = it.uploaderAvatars.maxByOrNull { a -> a.height }?.url,
        pinned = it.isPinned,
        replyCount = it.replyCount,
        replies = it.replies,
    )

    suspend fun comments(url: String): CmtPage = withContext(Dispatchers.IO) {
        init()
        val ci = CommentsInfo.getInfo(url)
        if (ci.isCommentsDisabled) return@withContext CmtPage(null, emptyList(), null, true)
        CmtPage(ci, ci.relatedItems.map { toCmt(it) }, ci.nextPage, false)
    }

    /** Komentar berikutnya, atau balasan sebuah komentar (page = cmt.replies). */
    suspend fun moreComments(ci: CommentsInfo, page: Page): Pair<List<Cmt>, Page?> = withContext(Dispatchers.IO) {
        init()
        val pg = CommentsInfo.getMoreItems(ServiceList.YouTube, ci, page)
        Pair(pg.items.map { toCmt(it) }, pg.nextPage)
    }

    /** SponsorBlock: segmen [mulai, akhir] dalam milidetik yang boleh dilewati. */
    suspend fun sponsorSegments(videoId: String): List<LongArray> = withContext(Dispatchers.IO) {
        try {
            val cats = java.net.URLEncoder.encode(
                "[\"sponsor\",\"selfpromo\",\"interaction\",\"intro\",\"outro\",\"preview\"]", "UTF-8",
            )
            val req = okhttp3.Request.Builder()
                .url("https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=$cats")
                .header("User-Agent", "NextTube")
                .build()
            client.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@use emptyList<LongArray>()
                val arr = JSONArray(r.body?.string().orEmpty())
                val out = ArrayList<LongArray>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optString("actionType", "skip") != "skip") continue
                    val seg = o.getJSONArray("segment")
                    out.add(longArrayOf((seg.getDouble(0) * 1000).toLong(), (seg.getDouble(1) * 1000).toLong()))
                }
                out
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun description(info: StreamInfo): String = plain(info.description)

    /** Pilih stream: video-only + audio dulu (kualitas tinggi), lalu video gabungan, lalu HLS. */
    fun pick(info: StreamInfo, maxH: Int): Src? {
        val vs = info.videoOnlyStreams.filter { it.isUrl }
        val aus = info.audioStreams.filter { it.isUrl }
        fun best(list: List<VideoStream>): VideoStream? =
            list.filter { it.height <= maxH }.maxByOrNull { it.height } ?: list.minByOrNull { it.height }

        val v1 = best(vs.filter { it.format?.suffix == "mp4" })
        val a1 = aus.filter { it.format?.suffix == "m4a" }.maxByOrNull { it.averageBitrate }
        if (v1 != null && a1 != null) return Src(v1.content, a1.content, false, "${v1.height}p")

        val v2 = best(vs.filter { it.format?.suffix == "webm" })
        val a2 = aus.filter { it.format?.suffix == "webm" }.maxByOrNull { it.averageBitrate }
        if (v2 != null && a2 != null) return Src(v2.content, a2.content, false, "${v2.height}p")

        val muxed = info.videoStreams.filter { it.isUrl }
        val m = best(muxed)
        if (m != null) return Src(m.content, null, false, "${m.height}p")

        val hls = info.hlsUrl
        if (!hls.isNullOrBlank()) return Src(hls, null, true, "Live")
        return null
    }

    fun message(e: Throwable): String {
        val m = e.message
        return if (m.isNullOrBlank()) e.javaClass.simpleName else m.take(160)
    }
}

fun List<org.schabi.newpipe.extractor.Image>.bestUrl(): String? = maxByOrNull { it.height }?.url

fun StreamInfoItem.toVid(fallbackUploader: String? = null) = Vid(
    url = url,
    title = name ?: "",
    uploader = uploaderName ?: fallbackUploader ?: "",
    thumb = thumbnails.bestUrl(),
    duration = duration,
    views = viewCount,
)

fun fmtViews(n: Long): String = when {
    n < 0 -> ""
    n >= 1_000_000_000 -> String.format("%.1f M", n / 1e9)
    n >= 1_000_000 -> String.format("%.1f jt", n / 1e6)
    n >= 1_000 -> String.format("%.1f rb", n / 1e3)
    else -> n.toString()
}

fun fmtDur(s: Long): String {
    if (s <= 0) return "LIVE"
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, sec) else String.format("%d:%02d", m, sec)
}
