# XallTube (Kotlin native, tanpa WebView)

Aplikasi Android native: Jetpack Compose + NewPipe Extractor + media3 ExoPlayer.
Header & navigasi bawah memakai kaca blur (Haze) di Android 12+; di bawahnya tampil tint transparan.

## Rilis ke GitHub
```
bash up.sh xalltube-android.zip eqsvsall/xalltube-android
```
Workflow `.github/workflows/build-apk.yml` otomatis build dan membuat Release berisi 1 APK
`XallTube-v1.0.N.apk` (tag `v1.0.N`).

## Isi fase 1
Beranda (kategori), Cari, Putar video (ExoPlayer, fullscreen), Pengaturan (terang/gelap, warna latar, kualitas, suara), splash.
Belum ada: Shorts, langganan, SponsorBlock/DeArrow, putar di latar belakang, pagination.

## Lisensi & kredit
- Source Code From SANN404 FORUM GROUP (Next-Tube, Apache-2.0) — desain/ide.
- Dikembangkan oleh EQSVSALL.
- NewPipe Extractor berlisensi GPL-3.0, jadi aplikasi ini juga harus GPL-3.0 bila dibagikan.
- `app/xalltube.jks` adalah keystore untuk tanda tangan stabil (agar update bisa menimpa). Ganti bila repo dipublikasikan.
