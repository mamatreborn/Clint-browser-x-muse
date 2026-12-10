# Perbaikan Clint Browser — Muse / DLSTORY Studio tidak bisa dimuat

Versi sumber: **ClintBrowser-1.2.7-r2** (dari `ClintBrowser-1.2.7-r2.zip`).
Tanggal patch: 2026-12-10.

## Hasil bongkar (kenapa ruang Muse gagal, padahal semua setelan sudah benar)

Semua setelan yang bisa diubah sudah terbukti bukan penyebabnya (diuji di HP Mat,
17:39–17:46, 2026-12-10): Quiver Guard mati, Pemblokir Situs mati, Penghemat Data
mati, blokir cookie pihak ketiga mati, HTTPS-only mati, User-Agent umum nyala
maupun mati tetap gagal, WebView 160.0.8195.6 (terbaru), 1 tab normal (bukan
Tab Samaran). Ruang yang sama bisa dimuat di browser lain pada koneksi yang sama,
dan data DLSTORY Studio utuh.

Yang tersisa adalah perilaku Clint yang **selalu aktif dan tidak ada tombolnya**.
Lima di antaranya bisa merusak pemuat ruang Muse:

1. **Suntikan skrip document-start ke SEMUA frame (`setOf("*")`).**
   `MainWebViewDelegate.createWebView` + `MainVideoDelegate` +
   `MainBackgroundPlaybackDelegate` + `MainPrivacyDelegate` menyuntikkan
   belasan skrip ke tiap halaman *dan* tiap iframe, sebelum kode Muse berjalan.
   Skrip-skrip itu mengganti global milik halaman:
   - `web_notification_bridge.js` — mengganti `window.Notification` dengan
     tiruan yang hanya memanggil bridge Clint.
   - `web_clipboard_bridge.js` — mengganti `navigator.clipboard.readText /
     writeText`.
   - `fullscreen_popup_guard.js` — membungkus `window.open`.
   - `blob_url_keeper.js` — menunda `URL.revokeObjectURL` 60 detik.
   - `webrtc_protection.js` — membungkus `RTCPeerConnection` (relay-only).
   - `do_not_track.js` / `global_privacy_control.js` — mendefinisikan ulang
     properti `navigator`.
   - `video_takeover.js` (aktif default) — membungkus
     `HTMLMediaElement.prototype.play/pause` dan menyuntik CSS `!important`.
   - `background_playback.js` (aktif default) — **memalsukan
     `document.hidden` / `visibilityState` menjadi selalu terlihat dan
     menelan event `visibilitychange`**.
   - `media_scanner.js`, `select_picker.js`, `date_time_picker.js`,
     `color_picker.js`, dll. — hook DOM dan event di semua frame.
   Ruang Muse berjalan di dalam iframe; kalau satu saja skrip ini melempar
   error atau mengubah API yang dipakai pemuat Muse, ruang tidak pernah
   memberi sinyal "siap" dan pemuat Muse menampilkan
   "Tidak bisa memuat ruang ini".
2. **Pencegatan tiap permintaan di `shouldInterceptRequest`.**
   `ClintWebViewClient.shouldInterceptRequest` menjalankan MediaCapture,
   DataSaver, Website Blocker, QuiverGuard, dan HTTPS-upgrade untuk *setiap*
   dokumen, modul JS, CSS, dan panggilan API ruang itu. Masing-masing bisa
   mengembalikan respons pengganti (dokumen kosong / 404 / 200 kosong).
   Dengan semua pemblokir mati pun jalurnya tetap dieksekusi.
3. **Penulisan ulang URL di `shouldOverrideUrlLoading`.**
   Penghapusan parameter pelacakan, penulisan ulang QuiverGuard, dan dialog
   "buka di aplikasi" (`tryOpenInApp`) semuanya memuat ulang / meninggalkan
   URL di tengah handshake pemuat ruang.
4. **User-Agent palsu yang tidak konsisten.**
   `GenericUserAgent.mobile()` membuang UA asli dan mengirim:
   `Android 10`, model `K`, `Chrome/<major>.0.0.0` — padahal perangkatnya
   Android 14 dengan WebView 160.0.8195.6. `metadata()` mengirim client hints
   yang sama palsunya (`10.0.0` / `K` / `<major>.0.0.0`). Itu sidik jari yang
   tidak dimiliki browser sungguhan dan mudah dikenali proteksi bot. Inilah
   kenapa UA nyala maupun mati sama-sama gagal — dengan arah yang berlawanan
   (UA asli membawa penanda `wv`, UA palsu membawa perangkat/versi palsu).
5. **Metadata client hints kosong saat UA umum mati.**
   `applyUserAgentMetadata` mengirim `UserAgentMetadata` kosong bersama UA
   Chrome asli — kombinasi yang juga tidak dimiliki browser sungguhan.

## Yang diubah (patch ini)

| # | File | Perubahan |
|---|------|-----------|
| 1 | `app/src/main/java/com/jhaiian/clint/browser/webview/MuseCompat.kt` | **Baru.** `isMuseHost()` / `isMuseUrl()`: `muse.ai` dan semua subdomainnya. |
| 2 | `app/src/main/assets/JavaScript/*.js` (27 file) | Guard di baris pertama tiap skrip document-start: kalau `location.hostname` adalah `muse.ai` / `*.muse.ai`, skrip langsung `return` — halaman Muse berjalan tanpa modifikasi. Daftar: background_playback, blob_url_keeper, block_scripts, block_video, bottom_nav_detector, canvas_touch_detector, color_filter, color_picker, dark_mode, data_saver_media, date_time_picker, desktop_mode, disable_autoplay, do_not_track, force_zoom, fullscreen_popup_guard, global_privacy_control, image_hit_test, link_touch_tracker, media_scanner, save_data, scroll_tracker, select_picker, video_takeover, web_clipboard_bridge, web_notification_bridge, webrtc_protection. |
| 3 | `.../browser/webview/ClintWebViewClient.kt` | `shouldInterceptRequest`: langsung `return super...` untuk muse.ai (tanpa MediaCapture / DataSaver / Blocker / QuiverGuard / HTTPS-upgrade). `shouldOverrideUrlLoading`: lewati penghapusan parameter pelacakan, penulisan ulang QuiverGuard, dan `tryOpenInApp` untuk muse.ai. |
| 4 | `.../browser/webview/GenericUserAgent.kt` | `mobile()`: pakai UA WebView asli apa adanya, hanya hapus penanda WebView (`; wv` dan ` Version/4.0`) — hasilnya identik dengan UA Chrome Mobile sungguhan di perangkat itu. `metadata()`: client hints diambil dari UA asli (versi Chrome penuh, versi Android, model perangkat). |
| 5 | `.../browser/delegates/MainWebViewDelegate.kt` | `applyUserAgentMetadata`: saat UA umum mati, kirim metadata dari UA asli, bukan metadata kosong. |

Sengaja **tidak** diubah: `link_text.js`, `image_alt_text.js`,
`video_dimensions.js`, `find_scan.js` (helper on-demand — hanya jalan saat
pengguna menekan lama / mencari di halaman, tidak saat halaman dimuat),
`quiver_guard_cosmetic.js` (hanya disuntik kalau QuiverGuard aktif — sudah
mati; pencegatan jaringannya dilewati lewat Kotlin), dan semua data/proyek
DLSTORY (tidak disentuh sama sekali).

Skrip `patch_muse_compat.py` di folder ini mengulang patch ini dari sumber
asli — jalankan dari folder `clint-fix/` untuk memverifikasi / menerapkan
ulang. Patch ini idempotent.

## Cara build & pasang

Di komputer ini tidak ada Android SDK / perangkat Android, jadi APK **tidak
bisa** dibangun di sini. Build dari sumber yang sudah di-patch ini dengan
salah satu cara:

**A. Android Studio (paling mudah)**
1. Buka folder `ClintBrowser-1.2.7-r2` di Android Studio.
2. `Build > Build App Bundle(s) / APK(s) > Build APK(s)`.
3. Pasang APK hasil build di HP (izinkan "install dari sumber tidak dikenal"
   untuk Android Studio / file manager). Clint hasil build ini akan
   menggantikan Clint yang terpasang — cadangkan dulu pengaturan Clint
   (`Setelan > Cadangan`) bila ada.

**B. GitHub Actions (tanpa Android Studio)**
1. Push sumber yang sudah di-patch ini ke repo GitHub (lihat
   `push-ke-github.sh` — script Termux untuk push dari HP).
2. **Untuk uji dulu, pakai workflow baru `build-debug.yml`:**
   repo > tab **Actions** > **Build Clint Debug APK** > **Run workflow**.
   Workflow ini tidak butuh secret apa pun (debug APK ditandatangani
   otomatis), dan APK debug memakai `applicationIdSuffix ".debug"` sehingga
   terpasang **berdampingan** dengan Clint asli — tidak perlu uninstall
   Clint lama, tidak ada konflik tanda tangan. Unduh artefak `Clint-Debug`
   dari halaman run, pasang, lalu buka DLSTORY Studio di situ.
3. **Untuk build release (`build.yml`, `assembleGithubRelease`)** perlu dua
   secret di repo (Settings > Secrets and variables > Actions):
   `BASE_64_SIGNING_KEY` (keystore release dalam base64) dan
   `LOCAL_PROPERTIES` (isinya 4 baris `signingConfig.storeFile`,
   `signingConfig.storePassword`, `signingConfig.keyAlias`,
   `signingConfig.keyPassword`). Keystore asli milik penulis Clint tidak
   bisa dipakai — buat keystore sendiri dengan `keytool`. Catatan: APK
   release bertanda tangan beda dengan Clint asli, jadi pemasangannya
   mengharuskan uninstall Clint lama dulu (cadangkan pengaturannya).
> Perhatian: workflow bawaan `build.yml` butuh secrets `BASE_64_SIGNING_KEY`
> dan `LOCAL_PROPERTIES` (keystore signing release). Kalau secrets itu tidak
> disiapkan, build release gagal. Pakai cara C di bawah kalau tidak mau
> mengurus keystore.

**C. GitHub Actions — APK debug, tanpa keystore (paling mudah, baru di v2)**
1. Push folder ini ke repo GitHub (baru atau fork).
2. Di GitHub, buka tab **Actions > Build Clint MuseCompat (APK Debug) >
   Run workflow**.
3. Tunggu selesai (sekitar 10–20 menit), lalu unduh artefak
   **Clint-MuseCompat-Debug** — di dalamnya ada APK debug.
4. Pasang APK itu di HP (izinkan "install dari sumber tidak dikenal" untuk
   browser/file manager). APK debug ini terpasang **berdampingan** dengan
   Clint lamamu, jadi Clint lama tetap ada — yang hasil patch muncul sebagai
   aplikasi terpisah. Buka DLSTORY Studio dari Clint hasil patch itu.

## Cara uji

1. Buka Clint hasil patch, buka `muse.ai`, masuk ke DLSTORY Studio.
   Harusnya ruang langsung memuat (bukan "Tidak bisa memuat ruang ini").
2. Coba juga Adegan 3 (gambar) dan tombol salin prompt — itu memakai
   `navigator.clipboard` asli sekarang, bukan bridge Clint.
3. Pastikan situs lain tetap normal (video, pemutar latar, dsb.) — patch
   hanya mengubah perilaku untuk `muse.ai`; situs lain persis seperti
   sebelumnya.

## Kalau masih gagal

Itu berarti pemicunya ada di luar lima mekanisme di atas (misalnya pemuat
Muse mendeteksi WebView dari hal lain, mis. tidak adanya API Chrome tertentu).
Langkah berikutnya adalah bukti, bukan tebakan: sambungkan HP ke PC, jalankan
`chrome://inspect` di Chrome desktop untuk melihat console ruang Muse di
Clint, atau `adb logcat | grep -i -E "webview|chromium|console"`, lalu kirim
baris error pertamanya — dari situ terlihat persis permintaan / skrip mana
yang gagal.

## Verifikasi yang sudah dilakukan di sini

- Semua 27 file JS hasil patch lolos `node --check` (sintaks valid).
- Diff dibatasi pada 27 file JS + 3 file Kotlin + 1 file baru; tidak ada
  file lain yang berubah (`diff -rq` terhadap sumber asli).
- Logika UA baru disimulasikan: UA WebView
  `... (Linux; Android 14; Pixel 8; wv) ... Version/4.0 Chrome/160.0.8195.6 ...`
  menjadi `... (Linux; Android 14; Pixel 8) ... Chrome/160.0.8195.6 ...`
  dengan metadata `platformVersion 14.0.0`, model `Pixel 8`,
  full version `160.0.8195.6`.
- **Belum** diverifikasi: build Gradle / APK dan uji di perangkat (butuh
  Android SDK + HP; tidak tersedia di sini). Jangan anggap patch ini
  terbukti berhasil sebelum uji langkah di atas.
