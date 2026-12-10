package com.grievers7.apkoriginscanner.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.grievers7.apkoriginscanner.model.DeviceInfo
import com.grievers7.apkoriginscanner.model.InstalledAppInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Pemindaian lokal memakai PackageManager API standar Android, sehingga
 * bekerja lintas merek (OPPO, Samsung, Xiaomi/Redmi/POCO, Vivo, Realme,
 * Infinix, Tecno, Motorola, Pixel, dll) tanpa fitur khusus merek.
 * Tidak ada data yang dikirim ke mana pun; aplikasi ini tidak meminta
 * permission INTERNET. Aplikasi pengguna hanya dibaca, tidak pernah
 * dihapus/dinonaktifkan/diubah.
 */
class AppScanner(context: Context) {

    private val packageManager: PackageManager = context.applicationContext.packageManager

    /**
     * Memindai seluruh aplikasi terpasang. [onProgress] dipanggil dengan
     * (sudahDiproses, total) agar UI menampilkan progres yang nyata.
     */
    suspend fun scan(onProgress: (processed: Int, total: Int) -> Unit): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val installed = try {
                packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            } catch (_: Exception) {
                emptyList()
            }
            val total = installed.size
            onProgress(0, total)

            // Cache label installer agar package yang sama tidak di-resolve berulang.
            val labelCache = HashMap<String, String?>()
            fun labelFor(pkg: String?): String? {
                if (pkg.isNullOrBlank()) return null
                return labelCache.getOrPut(pkg) {
                    try {
                        val info = packageManager.getApplicationInfo(pkg, 0)
                        packageManager.getApplicationLabel(info).toString()
                    } catch (_: Exception) {
                        null // installer sudah tidak terpasang / tidak terlihat
                    }
                }
            }

            val result = ArrayList<InstalledAppInfo>(total)
            installed.forEachIndexed { index, info ->
                coroutineContext.ensureActive()
                try {
                    result += readApp(info, ::labelFor)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Satu package yang gagal dibaca tidak menggagalkan seluruh scan.
                }
                val processed = index + 1
                if (processed == total || processed % 10 == 0) {
                    onProgress(processed, total)
                }
            }
            result.sortedBy { it.label.lowercase() }
        }

    private fun readApp(
        info: ApplicationInfo,
        labelFor: (String?) -> String?,
    ): InstalledAppInfo {
        val pkg = info.packageName
        val packageInfo = packageManager.getPackageInfo(pkg, 0)

        var installing: String? = null
        var initiating: String? = null
        var originating: String? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) { // Android 11+
            try {
                val source = packageManager.getInstallSourceInfo(pkg)
                installing = source.installingPackageName
                initiating = source.initiatingPackageName
                originating = source.originatingPackageName
            } catch (_: Exception) {
                // Metadata tidak tersedia di perangkat ini -> tetap null -> UNKNOWN.
            }
        } else {
            @Suppress("DEPRECATION")
            installing = try {
                packageManager.getInstallerPackageName(pkg)
            } catch (_: Exception) {
                null
            }
        }

        val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        val classification = SourceClassifier.classify(
            isSystem = isSystem,
            isUpdatedSystem = isUpdatedSystem,
            installingPackage = installing,
            initiatingPackage = initiating,
            originatingPackage = originating,
        )

        return InstalledAppInfo(
            label = packageManager.getApplicationLabel(info).toString(),
            packageName = pkg,
            versionName = packageInfo.versionName,
            versionCode = packageInfo.longVersionCode,
            isSystem = isSystem,
            isUpdatedSystem = isUpdatedSystem,
            firstInstallTime = packageInfo.firstInstallTime,
            lastUpdateTime = packageInfo.lastUpdateTime,
            installingPackage = installing,
            installingLabel = labelFor(installing),
            initiatingPackage = initiating,
            initiatingLabel = labelFor(initiating),
            originatingPackage = originating,
            originatingLabel = labelFor(originating),
            category = classification.category,
            categoryBasis = classification.basis,
        )
    }

    fun deviceInfo(): DeviceInfo = DeviceInfo(
        manufacturer = Build.MANUFACTURER.orEmpty(),
        brand = Build.BRAND.orEmpty(),
        model = Build.MODEL.orEmpty(),
        device = Build.DEVICE.orEmpty(),
        androidRelease = Build.VERSION.RELEASE.orEmpty(),
        sdkInt = Build.VERSION.SDK_INT,
    )
}
