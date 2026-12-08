# NEON BOOSTER X — Ultimate Gaming Hub

Aplikasi pendamping gaming untuk Android (Kotlin + Jetpack Compose + Material 3).
Semua angka perangkat dibaca langsung dari API publik Android. Jika Android tidak menyediakannya,
layar menampilkan **"Tidak tersedia"** beserta alasannya, bukan angka tebakan.

> **Status verifikasi (jujur):** kode ini ditulis tanpa bisa dikompilasi di lingkungan pembuatnya
> (tidak ada Android SDK/Gradle di sana). Pemeriksaan statis lolos (semua resource terdefinisi, XML valid,
> kurung seimbang, teks ID/EN seragam), tetapi build pertama di komputer Anda bisa saja memunculkan
> beberapa error kecil. Kirim log error-nya dan akan diperbaiki.

## Cara build APK debug

**A. Android Studio (disarankan)**
1. Instal Android Studio versi terbaru (JDK 17+ sudah termasuk).
2. `File > Open` → pilih folder `NeonBoosterX`. Tunggu Gradle sync selesai (butuh internet pertama kali).
3. `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
4. APK ada di `app/build/outputs/apk/debug/app-debug.apk`. Pindahkan ke ponsel dan instal
   (izinkan "pasang dari sumber tidak dikenal" untuk aplikasi file manager Anda).

**B. Terminal** (butuh Gradle 8.9 terpasang): `gradle wrapper --gradle-version 8.9` lalu `./gradlew assembleDebug`.

**C. Tanpa komputer (GitHub Actions)**
1. Buat repositori GitHub, unggah seluruh isi folder ini (termasuk `.github/workflows`).
2. Buka tab **Actions → Build debug APK → Run workflow**.
3. Setelah selesai, unduh artefak `NeonBoosterX-debug-apk` (berisi `app-debug.apk`).

## Struktur proyek

```
app/src/main/java/com/neonbooster/x/
  core/        Reading (nilai nyata vs tidak tersedia), StatusRules (ambang), Formatters, bahasa
  domain/      Model, aturan library 10 game (cari/filter/urut), XP & badge — Kotlin murni, mudah dites
  data/        PrefsRepository (DataStore), Codecs (JSON), DeviceSource (RAM/penyimpanan/baterai/termal/
               jaringan/layar/DND), InstalledApps, SessionController, SystemIntents, AppContainer
  notify/      Pengingat istirahat (alarm tidak-eksak + notifikasi)
  ui/theme/    Palet 4 tema neon, tipografi
  ui/components/ GlassCard, NeonButton, grafik, radar, logo 3D, partikel, hologram, avatar, FPS UI
  ui/vm/       MainViewModel, DeviceViewModel, GamesViewModel, PerformanceViewModel, ToolsViewModel
  ui/screens/  Splash, Home, Games, Performance, Tools (+ Baterai, Jaringan, Penyimpanan, Panduan grafis,
               Riwayat sesi, Launcher), Profil, Pengaturan, About/Privacy/Help
app/src/test/        Unit test (aturan game, XP, status, kodek JSON, formatter)
app/src/androidTest/ Tes instrumentasi dasar
```
Arsitektur dipisah per lapisan/paket (core → domain → data → ui). Untuk memecah jadi modul Gradle terpisah
nanti, `domain` dan `core` sudah bebas dari UI.

## Fitur dan batasannya

| Fitur | Sumber data / perilaku nyata |
|---|---|
| RAM | `ActivityManager.MemoryInfo` (angka "terpakai" menurut sistem; cache dihitung terpakai) |
| Penyimpanan | `StatFs` partisi data |
| Baterai, suhu, siklus | Broadcast `ACTION_BATTERY_CHANGED` (siklus: Android 14+, jika perangkat mendukung) |
| Status termal | `PowerManager.currentThermalStatus` (Android 10+) |
| Jaringan | `ConnectivityManager` (jenis, terverifikasi, berkuota, estimasi bandwidth — bukan speed test) |
| FPS | **Hanya FPS UI aplikasi ini** (selisih frame, diberi label jelas). FPS game lain: *Tidak tersedia* |
| Peringkat Play Store | **Tidak ada** (tidak ada API publik resmi). "Populer" = paling sering dibuka lewat aplikasi ini |
| Sesi gaming | Dicatat dari tombol Mulai/Berhenti atau saat membuka game yang profilnya punya pengingat |
| Pengingat istirahat | `AlarmManager.setAndAllowWhileIdle` (tidak-eksak, tanpa izin khusus; bisa tertunda saat Doze) |
| Jangan Ganggu | Hanya membaca status + membuka layar pengaturan resmi |
| Pembersih | Hanya cache aplikasi sendiri |
| XP/badge | Dari aktivitas di aplikasi, batas 150 XP/hari, disimpan lokal |

Yang **sengaja tidak ada**: peningkat FPS, pembersih RAM aplikasi lain, root, Accessibility, VPN, internet, lokasi.
Izin: `ACCESS_NETWORK_STATE` dan `POST_NOTIFICATIONS` (diminta hanya saat pengingat dinyalakan).
Daftar aplikasi dibaca lewat `<queries>` (hanya yang punya ikon launcher), bukan `QUERY_ALL_PACKAGES`.

## Pengujian

Otomatis: `./gradlew testDebugUnitTest` (unit test) dan `./gradlew connectedDebugAndroidTest` (perangkat/emulator).

Manual sebelum rilis (checklist):
- [ ] Jalankan di minimal: ponsel Android 8, Android 13 (izin notifikasi), Android 14/15, layar kecil & tablet.
- [ ] Splash tampil, tema/bahasa tidak berkedip saat dibuka.
- [ ] Home: Scan Device berjalan; nilai yang tidak didukung tampil "Tidak tersedia", bukan 0.
- [ ] Games: tambah dari aplikasi terpasang & manual, batas 10, duplikat ditolak, hapus, cari/filter/urut, Open Game (terpasang & tidak).
- [ ] Profil game: pengingat istirahat 30 mnt dengan alarm; saran DND muncul saat DND mati.
- [ ] Notifikasi: tolak izin → pesan jelas; izinkan → pengingat datang; aksi "Sudah istirahat" menambah catatan.
- [ ] Performance: grafik terisi, jeda/lanjut, riwayat tersimpan setelah aplikasi ditutup-buka.
- [ ] Tools: sesi mulai/berhenti, riwayat sesi, pembersih cache, buka pengaturan DND/layar/hemat baterai.
- [ ] Pengaturan: ganti 4 tema (animasi warna), ID/EN, kurangi animasi, mode hemat baterai (partikel & FPS meter mati), hapus semua data.
- [ ] Putar layar, mode gelap/terang sistem, font besar, TalkBack dasar.
- [ ] Baterai: pantau 30 menit dengan layar Performance terbuka — pastikan tidak ada pemakaian aneh.

## Sebelum publikasi ke Google Play

1. **Target API**: proyek memakai `compileSdk/targetSdk = 35`. Play mewajibkan target API terbaru dan syaratnya naik
   tiap tahun — cek halaman persyaratan target API di Play Console/developer.android.com, lalu naikkan
   `compileSdk/targetSdk` (mungkin perlu memperbarui AGP, Gradle, Kotlin, dan Compose BOM).
2. Ganti `applicationId` (`com.neonbooster.x`) dengan milik Anda yang unik; ganti `versionCode/versionName`.
3. Buat keystore dan tanda tangani **AAB** (`Build > Generate Signed Bundle`). Simpan keystore dengan aman, jangan di-commit.
4. Siapkan ikon 512×512, grafik fitur, tangkapan layar, deskripsi dua bahasa.
5. **Kebijakan privasi**: teks di aplikasi adalah templat. Taruh di URL publik dan tinjau sesuai situasi hukum Anda.
6. **Data safety** di Play Console: aplikasi tidak punya izin internet dan tidak mengumpulkan data; deklarasikan sesuai kenyataan.
7. Visibilitas paket: jelaskan bahwa daftar aplikasi launcher hanya dipakai agar pengguna memilih game (tanpa `QUERY_ALL_PACKAGES`).
8. Aktifkan `lint { abortOnError = true }` di `app/build.gradle.kts`, perbaiki temuan, lalu uji build **release** (R8 aktif).
9. Gunakan internal/closed testing dulu dan periksa Pre-launch report.

## Kustomisasi cepat
- Font bergaya gaming: taruh `.ttf` (mis. Orbitron) di `res/font`, ubah `NeonTypography` di `ui/theme/Theme.kt`.
- Ambang peringatan: `core/Core.kt` → `StatusRules`.
- Tema baru: tambah entri di `ThemeId`, `paletteFor`, dan `R.array.theme_names`.
- Bahasa lain: salin `values-in/strings.xml` ke `values-<kode>` dan terjemahkan (jumlah item array harus sama).
