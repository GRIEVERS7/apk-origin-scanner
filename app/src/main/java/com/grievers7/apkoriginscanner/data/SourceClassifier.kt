package com.grievers7.apkoriginscanner.data

import com.grievers7.apkoriginscanner.model.CategoryBasis
import com.grievers7.apkoriginscanner.model.SourceCategory

/**
 * Klasifikasi sumber instalasi HANYA dari package installer yang dicatat Android
 * (installing / initiating / originating), tidak pernah dari nama atau package
 * aplikasi yang dipindai.
 *
 * Urutan prioritas:
 * 1. Aplikasi sistem yang belum pernah diperbarui -> System Apps
 *    (metadata installer tetap ditampilkan di detail bila ada).
 *    Aplikasi sistem yang sudah diperbarui diklasifikasikan dari installer-nya,
 *    karena pembaruannya memang dipasang oleh installer tersebut.
 * 2. installingPackageName yang spesifik (Play Store, app market, browser,
 *    file manager, download manager, atau installer lain) -> kategori itu.
 * 3. Bila installingPackageName adalah package installer generik bawaan sistem
 *    (mis. com.google.android.packageinstaller) atau tidak tersedia, kategori
 *    diambil dari initiatingPackageName, lalu originatingPackageName, dan
 *    basisnya dicatat secara eksplisit agar UI bisa melabelinya dengan jujur.
 *    Ini pola umum instalasi APK manual: browser/file manager memulai proses,
 *    package installer sistem yang benar-benar memasang.
 * 4. Bila installingPackageName generik dan initiating/originating tidak
 *    dikenal -> Installer lainnya.
 * 5. Bila tidak ada metadata sama sekali -> Unknown. Tidak ditebak.
 *
 * Installer selain Google Play TIDAK dianggap berbahaya; kategori hanya
 * mendeskripsikan jalur instalasi yang tercatat.
 */
object SourceClassifier {

    data class Result(val category: SourceCategory, val basis: CategoryBasis)

    fun classify(
        isSystem: Boolean,
        isUpdatedSystem: Boolean,
        installingPackage: String?,
        initiatingPackage: String?,
        originatingPackage: String?,
    ): Result {
        if (isSystem && !isUpdatedSystem) {
            return Result(SourceCategory.SYSTEM, CategoryBasis.SYSTEM_FLAG)
        }

        val installing = installingPackage?.takeIf { it.isNotBlank() }
        if (installing != null && !isGenericPackageInstaller(installing)) {
            return Result(categoryForInstaller(installing), CategoryBasis.INSTALLING)
        }

        // Installing generik / tidak tersedia: lihat siapa yang memulai proses.
        val initiating = initiatingPackage?.takeIf { it.isNotBlank() }
        if (initiating != null && !isGenericPackageInstaller(initiating)) {
            val category = categoryForInstaller(initiating)
            if (category != SourceCategory.OTHER_INSTALLER || installing == null) {
                return Result(category, CategoryBasis.INITIATING)
            }
        }
        val originating = originatingPackage?.takeIf { it.isNotBlank() }
        if (originating != null && !isGenericPackageInstaller(originating)) {
            val category = categoryForInstaller(originating)
            if (category != SourceCategory.OTHER_INSTALLER || installing == null) {
                return Result(category, CategoryBasis.ORIGINATING)
            }
        }

        if (installing != null) {
            // Package installer generik tanpa pemicu yang dikenal.
            return Result(SourceCategory.OTHER_INSTALLER, CategoryBasis.INSTALLING)
        }
        if (initiating != null) return Result(SourceCategory.OTHER_INSTALLER, CategoryBasis.INITIATING)
        if (originating != null) return Result(SourceCategory.OTHER_INSTALLER, CategoryBasis.ORIGINATING)
        return Result(SourceCategory.UNKNOWN, CategoryBasis.NONE)
    }

    /** Kategori untuk satu package installer yang dikenal/tidak dikenal. */
    fun categoryForInstaller(packageName: String): SourceCategory {
        val pkg = packageName.trim().lowercase()
        return when {
            pkg in GOOGLE_PLAY -> SourceCategory.GOOGLE_PLAY
            pkg in APP_MARKETS -> SourceCategory.APP_MARKET
            pkg in BROWSERS -> SourceCategory.BROWSER
            pkg in FILE_MANAGERS -> SourceCategory.FILE_MANAGER
            pkg in DOWNLOAD_MANAGERS -> SourceCategory.DOWNLOAD_MANAGER
            // Aturan token konservatif pada package INSTALLER (bukan aplikasi
            // yang dipindai), untuk varian merek yang belum terdaftar persis.
            isGenericPackageInstaller(pkg) -> SourceCategory.OTHER_INSTALLER
            pkg.contains("appmarket") || pkg.contains("appstore") ||
                pkg.contains("app.store") || pkg.endsWith(".market") ||
                pkg.contains(".market.") -> SourceCategory.APP_MARKET
            pkg.contains("filemanager") || pkg.contains("file.manager") ||
                pkg.contains("fileexplorer") || pkg.contains("file.explorer") ->
                SourceCategory.FILE_MANAGER
            pkg.contains("downloadmanager") || pkg.contains("download.manager") ->
                SourceCategory.DOWNLOAD_MANAGER
            pkg.contains(".browser") || pkg.endsWith("browser") -> SourceCategory.BROWSER
            else -> SourceCategory.OTHER_INSTALLER
        }
    }

    fun isGenericPackageInstaller(packageName: String): Boolean {
        val pkg = packageName.trim().lowercase()
        return pkg in GENERIC_PACKAGE_INSTALLERS || pkg.endsWith(".packageinstaller")
    }

    private val GOOGLE_PLAY = setOf(
        "com.android.vending",
    )

    private val APP_MARKETS = setOf(
        // Samsung Galaxy Store
        "com.sec.android.app.samsungapps",
        // Xiaomi / Redmi / POCO GetApps
        "com.xiaomi.mipicks",
        "com.xiaomi.market",
        // OPPO / realme App Market (HeyTap)
        "com.heytap.market",
        "com.oppo.market",
        "com.coloros.appstore",
        // vivo App Store
        "com.bbk.appstore",
        "com.vivo.appstore",
        // Huawei AppGallery
        "com.huawei.appmarket",
        // Amazon Appstore
        "com.amazon.venezia",
        // Transsion (Infinix / Tecno / itel) Palm Store
        "com.transsion.appstore",
        "com.afmobi.palmstore",
        // ASUS, LG, Sony
        "com.asus.appmarket",
        "com.lge.appstore",
        "com.sonymobile.playanywhere",
        // Toko aplikasi alternatif yang dikenal
        "com.apkpure.aegon",
        "com.aptoide.pt",
        "org.fdroid.fdroid",
        "com.aurora.store",
        "ru.vk.store",
        "com.tencent.android.qqdownloader", // Tencent MyApp
        "com.baidu.appsearch",
        "com.qihoo.appstore",
        "com.wandoujia.phoenix2",
        "com.sogou.androidtool",
        "com.coolapk.market",
    )

    private val BROWSERS = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "org.chromium.chrome",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "org.mozilla.fenix",
        "com.microsoft.emmx", // Edge
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.touch",
        "com.opera.gx",
        "com.sec.android.app.sbrowser", // Samsung Internet
        "com.sec.android.app.sbrowser.beta",
        "com.brave.browser",
        "com.duckduckgo.mobile.android",
        "com.vivaldi.browser",
        "org.torproject.torbrowser",
        "com.kiwibrowser.browser",
        "com.yandex.browser",
        "com.ucmobile.intl",
        "com.mi.globalbrowser", // Xiaomi / Redmi / POCO
        "com.miui.browser",
        "com.heytap.browser", // OPPO / realme
        "com.coloros.browser",
        "com.vivo.browser",
        "com.huawei.browser",
        "com.transsion.phoenix", // Infinix / Tecno Phoenix Browser
        "com.android.browser", // AOSP
        "com.ecosia.android",
        "com.qwant.liberty",
        "com.naver.whale",
        "com.aloha.browser",
        "com.puffin.browser",
        "mobi.mgeek.tunnybrowser", // Dolphin
    )

    private val FILE_MANAGERS = setOf(
        "ru.zdevs.zarchiver", // ZArchiver
        "com.google.android.apps.nbu.files", // Files by Google
        "com.android.documentsui",
        "com.google.android.documentsui",
        "com.sec.android.app.myfiles", // Samsung My Files
        "com.mi.android.globalfileexplorer", // Xiaomi / Redmi / POCO
        "com.android.fileexplorer",
        "com.coloros.filemanager", // OPPO / realme
        "com.heytap.filemanager",
        "com.oppo.filemanager",
        "com.vivo.filemanager",
        "com.bbk.filemanager",
        "com.transsion.filemanager", // Infinix / Tecno
        "com.infinix.filemanager",
        "com.asus.filemanager",
        "com.motorola.filemanager",
        "com.lge.filemanager",
        "com.huawei.hidisk",
        "com.estrongs.android.pop", // ES File Explorer
        "com.alphainventor.filemanager",
        "com.speedsoftware.explorer", // Solid Explorer (lama)
        "pl.solidexplorer2", // Solid Explorer
        "com.ghisler.android.totalcommander",
        "com.lonelycatgames.xplore",
        "org.openintents.filemanager",
        "com.jrummyapps.rootbrowser",
        "com.mobisystems.fileman",
        "com.rhmsoft.fm",
        "com.filemanager.android",
    )

    private val DOWNLOAD_MANAGERS = setOf(
        "idm.internet.download.manager", // 1DM
        "idm.internet.download.manager.plus", // 1DM+
        "com.dv.adm", // ADM
        "com.dv.adm.pay",
        "com.android.providers.downloads", // Download Manager bawaan Android
        "com.google.android.providers.downloads",
        "com.md.download.manager",
        "com.internet.download.manager",
        "com.download.manager",
        "com.advanced.download.manager",
        "com.filestore.downloadmanager",
    )

    private val GENERIC_PACKAGE_INSTALLERS = setOf(
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.coloros.packageinstaller",
    )
}
