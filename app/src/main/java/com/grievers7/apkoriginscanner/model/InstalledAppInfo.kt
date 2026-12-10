package com.grievers7.apkoriginscanner.model

/** Kategori sumber instalasi. Label dipertahankan seperti istilah pada spesifikasi. */
enum class SourceCategory(val label: String) {
    GOOGLE_PLAY("Google Play Store"),
    APP_MARKET("App Market"),
    BROWSER("Browser"),
    FILE_MANAGER("File Manager"),
    DOWNLOAD_MANAGER("Download Manager"),
    OTHER_INSTALLER("Installer lainnya"),
    UNKNOWN("Unknown"),
    SYSTEM("System Apps"),
}

/**
 * Metadata mana yang dipakai untuk menentukan kategori.
 * Kategori TIDAK PERNAH ditebak dari nama/package aplikasi yang dipindai;
 * hanya dari package installer yang dicatat Android.
 */
enum class CategoryBasis(val label: String) {
    INSTALLING("installingPackageName"),
    INITIATING("initiatingPackageName"),
    ORIGINATING("originatingPackageName"),
    SYSTEM_FLAG("flag aplikasi sistem"),
    NONE("tidak ada metadata installer"),
}

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val isSystem: Boolean,
    val isUpdatedSystem: Boolean,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val installingPackage: String?,
    val installingLabel: String?,
    val initiatingPackage: String?,
    val initiatingLabel: String?,
    val originatingPackage: String?,
    val originatingLabel: String?,
    val category: SourceCategory,
    val categoryBasis: CategoryBasis,
) {
    /** Sumber dianggap diketahui bila ada metadata installer apa pun yang tercatat. */
    val sourceKnown: Boolean
        get() = installingPackage != null || initiatingPackage != null || originatingPackage != null

    val appTypeLabel: String
        get() = when {
            isUpdatedSystem -> "Aplikasi sistem (sudah diperbarui)"
            isSystem -> "Aplikasi sistem"
            else -> "Aplikasi pengguna"
        }
}

data class DeviceInfo(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val androidRelease: String,
    val sdkInt: Int,
)
