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
import org.schabi.newpipe.extractor.stream.Description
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

class Cmt(val author: String, val text: String, val likes: Int, val date: String, val avatar: String?, val pinned: Boolean)

object Yt {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; rv:128.0) Gecko/20100101 Firefox/128.0"
    private var ready = false

    private fun init() {
        if (ready) return
        val client = OkHttpClient.Builder()
            .readTimeout(30, TimeUnit.SECONDS)
            .connectTimeout(20, TimeUnit.SECONDS)
            .build()
        NewPipe.init(DownloaderImpl(client), Localization("id", "ID"), ContentCountry("ID"))
        ready = true
    }

    private fun plain(d: Description?): String {
        val c = d?.content ?: return ""
        return if (d.type == Description.HTML) {
            android.text.Html.fromHtml(c, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
        } else c.trim()
    }

    /** Beranda: pencarian populer (kategori bisa mengganti kata kunci). */
    suspend fun home(query: String?): List<Vid> = withContext(Dispatchers.IO) {
        init()
        searchBlocking(query ?: "video populer indonesia")
    }

    /** Trending: halaman trending YouTube, kalau kosong pakai pencarian. */
    suspend fun trending(): List<Vid> = withContext(Dispatchers.IO) {
        init()
        val fromKiosk: List<Vid> = try {
            val ex = ServiceList.YouTube.kioskList.defaultKioskExtractor
            ex.fetchPage()
            ex.initialPage.items.filterIsInstance<StreamInfoItem>().map { it.toVid() }
        } catch (e: Exception) {
            emptyList()
        }
        if (fromKiosk.isNotEmpty()) fromKiosk else searchBlocking("trending indonesia hari ini")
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

    suspend fun search(q: String): List<Vid> = withContext(Dispatchers.IO) {
        init()
        searchBlocking(q)
    }

    private fun searchBlocking(q: String): List<Vid> {
        val svc = ServiceList.YouTube
        val qh = svc.searchQHFactory.fromQuery(q, listOf("videos"), "")
        return SearchInfo.getInfo(svc, qh).relatedItems.filterIsInstance<StreamInfoItem>().map { it.toVid() }
    }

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

    suspend fun comments(url: String): Pair<List<Cmt>, Boolean> = withContext(Dispatchers.IO) {
        init()
        val ci = CommentsInfo.getInfo(url)
        if (ci.isCommentsDisabled) return@withContext Pair(emptyList<Cmt>(), true)
        val list = ci.relatedItems.map {
            Cmt(
                author = it.uploaderName.orEmpty(),
                text = plain(it.commentText),
                likes = it.likeCount,
                date = it.textualUploadDate.orEmpty(),
                avatar = it.uploaderAvatars.maxByOrNull { a -> a.height }?.url,
                pinned = it.isPinned,
            )
        }
        Pair(list, false)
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
