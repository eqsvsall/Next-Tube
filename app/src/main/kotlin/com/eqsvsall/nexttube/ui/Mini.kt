package com.eqsvsall.nexttube.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import coil.compose.AsyncImage
import com.eqsvsall.nexttube.Hub
import com.eqsvsall.nexttube.Store
import com.eqsvsall.nexttube.bestUrl
import com.eqsvsall.nexttube.ui.glass.floatingtabbar.FloatingTabBarInlineHeight
import com.eqsvsall.nexttube.ui.glass.floatingtabbar.LocalFloatingTabBarCollapseProgress

/**
 * Video mini di dalam navigasi (seperti mini player lagu di Clysxall): berupa pil penuh di atas tab saat halaman di atas,
 * dan saat discroll tab melipat ke bulat di kiri lalu video ini masuk ke sisi kanan di baris yang sama.
 */
@Composable
fun MiniVideo(isInline: Boolean, contentColor: Color, modifier: Modifier = Modifier) {
    val w = Store.watch ?: return
    val t = LocalFloatingTabBarCollapseProgress.current?.invoke() ?: if (isInline) 1f else 0f
    val compact = t >= 0.5f
    val rowH = lerp(60.dp, FloatingTabBarInlineHeight, t)
    val artSize = lerp(44.dp, 36.dp, t)
    val inset = (rowH - artSize) / 2
    val extras = (1f - t * 2f).coerceIn(0f, 1f)
    val title = w.info?.name?.takeIf { it.isNotBlank() } ?: w.title.ifBlank { "Memuat video" }
    val art = w.thumb ?: w.info?.thumbnails?.bestUrl()
    val sub = w.info?.uploaderName.orEmpty()

    Row(
        modifier.height(rowH).clickable { Store.watchOpen = true }.padding(start = inset, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(artSize).clip(RoundedCornerShape(lerp(12.dp, 10.dp, t))),
        )
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(
                title, color = contentColor, style = tx(13, contentColor, FontWeight.SemiBold),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (!compact && sub.isNotEmpty()) {
                Text(
                    sub, style = tx(11, contentColor.copy(alpha = 0.65f)),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alpha(extras),
                )
            }
        }
        Icon(
            if (Hub.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            if (Hub.isPlaying) "Jeda" else "Putar", tint = contentColor,
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable { Hub.toggle() }.padding(8.dp),
        )
        if (!compact) {
            Icon(
                Icons.Rounded.Close, "Tutup", tint = contentColor,
                modifier = Modifier.alpha(extras).size(40.dp).clip(CircleShape).clickable { Store.closeVideo() }.padding(8.dp),
            )
        }
    }
}
