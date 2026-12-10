# APK Origin Scanner

Aplikasi Android (Kotlin + Jetpack Compose) yang memindai seluruh aplikasi
yang terpasang di perangkat secara otomatis dan mengidentifikasi sumber
instalasi masing-masing aplikasi dari metadata yang dicatat Android.

## Fitur

- Scan otomatis saat aplikasi dibuka, tombol **Scan Sekarang / Scan Ulang**,
  dan indikator progres nyata (x dari total aplikasi).
- Ringkasan: total aplikasi, jumlah dari Google Play Store, jumlah dari
  sumber lain, dan jumlah Unknown.
- Daftar hasil pemindaian: nama aplikasi, ikon asli, versi, package name,
  dan kategori sumber instalasi.
- Pencarian berdasarkan nama aplikasi atau package name.
- Filter berdasarkan kategori sumber (chips).
- Detail aplikasi saat item dipilih: nama, ikon, versi + versionCode,
  package name, installer, initiating installer, originating installer,
  tanggal instalasi, status sumber diketahui/tidak diketahui, jenis
  sistem/pengguna, dan kategori beserta dasar penentuannya.
- Halaman Info Perangkat: merek (manufacturer), brand, model, device,
  versi Android, dan level API.
- Antarmuka responsif untuk berbagai ukuran layar.

## Kategori sumber instalasi

- **Google Play Store** — installer `com.android.vending`.
- **App Market** — toko aplikasi resmi/alternatif yang dikenal, mis.
  Samsung Galaxy Store, Xiaomi/Redmi/POCO GetApps, OPPO/realme App Market,
  vivo App Store, Huawei AppGallery, Amazon Appstore, Palm Store
  (Infinix/Tecno), APKPure, Aptoide, F-Droid.
- **Browser** — installer/pemicu browser yang dikenal, mis. Chrome, Firefox,
  Edge, Opera, Samsung Internet, Brave, browser bawaan merek.
- **File Manager** — mis. ZArchiver, Files by Google, Samsung My Files,
  file manager bawaan Xiaomi/OPPO/vivo/dll.
- **Download Manager** — mis. 1DM / 1DM+, ADM, Download Manager bawaan Android.
- **Installer lainnya** — installer spesifik lain yang tercatat, termasuk
  package installer generik dan instalasi via ADB.
- **Unknown** — metadata sumber instalasi tidak tersedia.
- **System Apps** — aplikasi sistem yang belum pernah diperbarui.

Installer selain Google Play **tidak** dianggap berbahaya. Kategori hanya
mendeskripsikan jalur instalasi yang tercatat, bukan penilaian keamanan.

### Cara klasifikasi (urutan prioritas)

Klasifikasi hanya memakai package installer yang dicatat Android, tidak
pernah menebak dari nama/package aplikasi yang dipindai:

1. Aplikasi sistem yang belum diperbarui → System Apps (metadata installer
   tetap ditampilkan di detail). Aplikasi sistem yang sudah diperbarui
   diklasifikasikan dari installer pembaruannya.
2. `installingPackageName` yang spesifik → kategori installer tersebut.
3. Bila installing installer adalah package installer generik bawaan sistem
   (mis. `com.google.android.packageinstaller`) atau tidak tersedia,
   kategori diambil dari `initiatingPackageName`, lalu
   `originatingPackageName`. Ini pola umum instalasi APK manual: browser /
   file manager / download manager memulai proses, package installer sistem
   yang memasang. Dasar kategori ini dilabeli secara eksplisit di detail,
   karena initiating/originating adalah pemicu proses, bukan kepastian
   sumber unduhan.
4. Package installer generik tanpa pemicu yang dikenal → Installer lainnya.
5. Tidak ada metadata sama sekali → **Unknown**. Tidak ditebak.

## Teknis & privasi

- Kotlin + Jetpack Compose, `minSdk 30` (Android 11+), target SDK 35.
- Memakai `PackageManager.getInstallSourceInfo()` (API 30+) untuk membaca
  `installingPackageName`, `initiatingPackageName`, dan
  `originatingPackageName`.
- Permission `QUERY_ALL_PACKAGES` agar dapat memindai seluruh aplikasi
  terpasang. Catatan: Google Play membatasi visibilitas package yang luas;
  publikasi ke Play Store memerlukan justifikasi kebijakan yang valid dan
  proses review.
- **Tidak ada permission INTERNET.** Daftar aplikasi pengguna tidak dikirim
  ke server mana pun; semua pemindaian dilakukan lokal di perangkat.
- Data yang ditampilkan adalah data nyata dari perangkat, bukan data contoh.
- Aplikasi hanya membaca informasi; tidak menghapus, menonaktifkan, atau
  mengubah aplikasi pengguna.
- Ikon aplikasi dimuat per item yang terlihat dengan cache bitmap terbatas
  (~8 MB) agar tidak boros memori pada ratusan aplikasi.
- Kompatibel lintas merek — OPPO, Samsung, Xiaomi, Redmi, POCO, Vivo,
  Realme, Infinix, Tecno, Motorola, Google Pixel, dan merek Android lain —
  karena hanya memakai PackageManager API standar, tanpa fitur khusus merek.
  Jika perangkat membatasi informasi tertentu, aplikasi menampilkan
  UNKNOWN / TIDAK TERSEDIA, bukan tebakan.

## Batasan akurasi

Metadata installer Android bukan catatan pasti situs unduhan asal. Metadata
dapat menunjuk installer perantara, dapat kosong, dan dapat berubah
tergantung jalur instalasi (mis. restore, clone app, transfer antarperangkat,
atau pembaruan oleh toko lain). `Unknown` tidak membuktikan aplikasi tidak
aman, dan installer yang dikenal tidak membuktikan APK aman. Aplikasi ini
bukan pemindai keamanan/antivirus.

## Build

Prasyarat: JDK 17 dan Android SDK (platform 35, build-tools 35). Gradle
wrapper (Gradle 8.9, kompatibel dengan AGP 8.7.3 / Kotlin 2.0.21) sudah
termasuk di repo.

```bash
./gradlew assembleDebug        # APK debug di app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit test classifier
```

Atau buka proyek ini di Android Studio, tunggu Gradle sync, lalu Run.

## Struktur kode

- `model/InstalledAppInfo.kt` — model data & kategori.
- `data/SourceClassifier.kt` — klasifikasi sumber dari package installer.
- `data/AppScanner.kt` — pemindaian PackageManager + info perangkat.
- `ui/ScannerScreen.kt` — layar utama, detail, info perangkat.
- `ui/AppIcon.kt` — pemuatan ikon dengan cache terbatas.
- `app/src/test/.../SourceClassifierTest.kt` — unit test classifier.
