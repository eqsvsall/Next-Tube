# NextTube (Kotlin native, tanpa WebView)

Fork/modifikasi dari Next-Tube (SANN404 FORUM GROUP, Apache-2.0), ditulis ulang sebagai aplikasi Android native.

- Animasi pembuka: logo pecah jadi kepingan lalu menyatu pelan, kilau cahaya lewat, memudar ke beranda.
- Tema hitam / putih / ikuti sistem (Pengaturan → Tampilan).
- Header kaca: menu di kiri (sidebar asli Next-Tube), nama di tengah, cari dan pengaturan di kanan.
- Navigasi kaca Vyora: Beranda, Shorts, Langganan, Trending. Bisa digeser, mengecil saat scroll; kalau ada video yang sedang diputar, video mini muncul di kanannya.
- Beranda (kategori + topik), Shorts (gulir vertikal), Langganan, Trending, Cari, Riwayat, Tonton nanti, Video disukai.
- Halaman tonton: ExoPlayer, fullscreen, suka, berlangganan, bagikan, deskripsi, komentar, video terkait.
- Gulir tanpa batas (Beranda, Trending, Cari), komentar berlanjut + balasan komentar.
- SponsorBlock (lewati sponsor/intro/outro otomatis, bisa dimatikan di Pengaturan).
- Putar di latar belakang dengan notifikasi pemutar (butuh izin notifikasi di Android 13+).
- Belum ada: DeArrow, unduh video.

## Rilis
```
bash up.sh nexttube.zip eqsvsall/nexttube
```
Actions membuat Release berisi 1 APK: `NextTube-v1.0.N.apk`.

## Lisensi
- Source Code From SANN404 FORUM GROUP (Apache-2.0). Dikembangkan oleh EQSVSALL.
- NewPipe Extractor: GPL-3.0, sehingga aplikasi ini juga GPL-3.0 bila dibagikan.
- APK ditandatangani dengan kunci debug (langsung bisa dipasang).
