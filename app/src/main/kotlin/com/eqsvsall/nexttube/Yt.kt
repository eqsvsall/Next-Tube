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
import org.schabi.newpipe.extractor.stream.StreamInfoItem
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

    /** Beranda: coba halaman trending, kalau kosong pakai pencarian populer. */
    suspend fun home(query: String?): List<StreamInfoItem> = withContext(Dispatchers.IO) {
        init()
        if (query != null) return@withContext searchBlocking(query)
        val fromKiosk: List<StreamInfoItem> = try {
            val ex = ServiceList.YouTube.kioskList.defaultKioskExtractor
            ex.fetchPage()
            ex.initialPage.items.filterIsInstance<StreamInfoItem>()
        } catch (e: Exception) {
            emptyList()
        }
        if (fromKiosk.isNotEmpty()) fromKiosk else searchBlocking("video populer indonesia")
    }

    suspend fun search(q: String): List<StreamInfoItem> = withContext(Dispatchers.IO) {
        init()
        searchBlocking(q)
    }

    private fun searchBlocking(q: String): List<StreamInfoItem> {
        val svc = ServiceList.YouTube
        val qh = svc.searchQHFactory.fromQuery(q, listOf("videos"), "")
        return SearchInfo.getInfo(svc, qh).relatedItems.filterIsInstance<StreamInfoItem>()
    }

    suspend fun info(url: String): StreamInfo = withContext(Dispatchers.IO) {
        init()
        StreamInfo.getInfo(url)
    }

    /** Pilih stream: video-only + audio (kualitas tinggi), lalu video gabungan, lalu HLS. */
    fun pick(info: StreamInfo, maxH: Int): Src? {
        val audio = info.audioStreams
            .filter { it.isUrl }
            .maxByOrNull { (if (it.format == MediaFormat.M4A) 1_000_000 else 0) + it.averageBitrate }
        val vo = info.videoOnlyStreams
            .filter { it.isUrl && it.format == MediaFormat.MPEG_4 && it.height <= maxH }
            .maxByOrNull { it.height }
        if (vo != null && audio != null) return Src(vo.content, audio.content, false, "${vo.height}p")
        val muxed = info.videoStreams.filter { it.isUrl }.maxByOrNull { it.height }
        if (muxed != null) return Src(muxed.content, null, false, "${muxed.height}p")
        val hls = info.hlsUrl
        if (!hls.isNullOrBlank()) return Src(hls, null, true, "Live")
        return null
    }

    fun message(e: Throwable): String {
        val m = e.message
        return if (m.isNullOrBlank()) e.javaClass.simpleName else m.take(160)
    }
}

fun StreamInfoItem.thumb(): String? = thumbnails.maxByOrNull { it.height }?.url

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
