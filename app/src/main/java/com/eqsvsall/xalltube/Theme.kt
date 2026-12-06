package com.eqsvsall.xalltube

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF1B1B1B)
val Lilac = Color(0xFFC8B6FF)
val Mint = Color(0xFFB5F2D0)
val Peach = Color(0xFFFFC8A2)
val Yellow = Color(0xFFFFE27A)
val Pink = Color(0xFFFFB8D9)
val Hot = Color(0xFFFF7A45)

val MetalMania = FontFamily(Font(R.font.metal_mania))

fun t(size: Int, color: Color) = TextStyle(
    fontFamily = MetalMania,
    fontSize = size.sp,
    lineHeight = (size * 1.18f).sp,
    color = color,
)

/** Palet aktif: terang (warna latar bisa diganti) atau gelap. */
class Pal(
    val bg: Color,
    val paper: Color,
    val text: Color,
    val dim: Color,
    val line: Color,
    val shadow: Color,
    val dark: Boolean,
)

private val DarkPal = Pal(
    bg = Color(0xFF15121D),
    paper = Color(0xFF211D2C),
    text = Color(0xFFF4F0FA),
    dim = Color(0xFFB5AFC7),
    line = Color(0xFFE9E3F5),
    shadow = Color(0xFF000000),
    dark = true,
)

@Composable
fun pal(): Pal =
    if (Prefs.dark) DarkPal
    else Pal(
        bg = Color(Prefs.bg),
        paper = Color(0xFFFFFEFB),
        text = Ink,
        dim = Color(0xFF5A566B),
        line = Ink,
        shadow = Ink,
        dark = false,
    )

/** Pengaturan yang tersimpan di perangkat. */
object Prefs {
    const val DEFAULT_BG = 0xFFE4DCFF.toInt()
    private var sp: android.content.SharedPreferences? = null

    var dark by mutableStateOf(false)
    var bg by mutableIntStateOf(DEFAULT_BG)
    var sound by mutableStateOf(true)
    var quality by mutableIntStateOf(720)

    fun load(c: Context) {
        val s = c.getSharedPreferences("xalltube", Context.MODE_PRIVATE)
        sp = s
        dark = s.getBoolean("dark", false)
        bg = s.getInt("bg", DEFAULT_BG)
        sound = s.getBoolean("sound", true)
        quality = s.getInt("quality", 720)
    }

    fun save() {
        sp?.edit()
            ?.putBoolean("dark", dark)
            ?.putInt("bg", bg)
            ?.putBoolean("sound", sound)
            ?.putInt("quality", quality)
            ?.apply()
    }
}
