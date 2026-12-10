package com.grievers7.apkoriginscanner

import com.grievers7.apkoriginscanner.data.SourceClassifier
import com.grievers7.apkoriginscanner.model.CategoryBasis
import com.grievers7.apkoriginscanner.model.SourceCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceClassifierTest {

    private fun classify(
        isSystem: Boolean = false,
        isUpdatedSystem: Boolean = false,
        installing: String? = null,
        initiating: String? = null,
        originating: String? = null,
    ) = SourceClassifier.classify(isSystem, isUpdatedSystem, installing, initiating, originating)

    @Test
    fun playStoreFromInstalling() {
        val r = classify(installing = "com.android.vending")
        assertEquals(SourceCategory.GOOGLE_PLAY, r.category)
        assertEquals(CategoryBasis.INSTALLING, r.basis)
    }

    @Test
    fun appMarkets() {
        assertEquals(
            SourceCategory.APP_MARKET,
            classify(installing = "com.sec.android.app.samsungapps").category,
        )
        assertEquals(
            SourceCategory.APP_MARKET,
            classify(installing = "com.xiaomi.mipicks").category,
        )
        assertEquals(
            SourceCategory.APP_MARKET,
            classify(installing = "com.heytap.market").category,
        )
        assertEquals(
            SourceCategory.APP_MARKET,
            classify(installing = "com.bbk.appstore").category,
        )
        assertEquals(
            SourceCategory.APP_MARKET,
            classify(installing = "com.huawei.appmarket").category,
        )
    }

    @Test
    fun browserViaInitiatingWhenInstallingGeneric() {
        val r = classify(
            installing = "com.google.android.packageinstaller",
            initiating = "com.android.chrome",
        )
        assertEquals(SourceCategory.BROWSER, r.category)
        assertEquals(CategoryBasis.INITIATING, r.basis)
    }

    @Test
    fun fileManagerViaInitiating() {
        val r = classify(
            installing = "com.android.packageinstaller",
            initiating = "ru.zdevs.zarchiver",
        )
        assertEquals(SourceCategory.FILE_MANAGER, r.category)
    }

    @Test
    fun downloadManager() {
        assertEquals(
            SourceCategory.DOWNLOAD_MANAGER,
            classify(installing = "idm.internet.download.manager.plus").category,
        )
        assertEquals(
            SourceCategory.DOWNLOAD_MANAGER,
            classify(
                installing = "com.miui.packageinstaller",
                initiating = "com.dv.adm",
            ).category,
        )
    }

    @Test
    fun unknownWhenNoMetadata() {
        val r = classify()
        assertEquals(SourceCategory.UNKNOWN, r.category)
        assertEquals(CategoryBasis.NONE, r.basis)
    }

    @Test
    fun genericInstallerAloneIsOtherInstaller() {
        val r = classify(installing = "com.google.android.packageinstaller")
        assertEquals(SourceCategory.OTHER_INSTALLER, r.category)
        assertEquals(CategoryBasis.INSTALLING, r.basis)
    }

    @Test
    fun unrecognizedSpecificInstallerIsOther() {
        assertEquals(
            SourceCategory.OTHER_INSTALLER,
            classify(installing = "com.example.someinstaller").category,
        )
        // ADB installs are recorded as the shell; still just "other", not dangerous.
        assertEquals(
            SourceCategory.OTHER_INSTALLER,
            classify(installing = "com.android.shell").category,
        )
    }

    @Test
    fun systemAppCategory() {
        val r = classify(isSystem = true, installing = null)
        assertEquals(SourceCategory.SYSTEM, r.category)
    }

    @Test
    fun updatedSystemAppClassifiedByInstaller() {
        val r = classify(
            isSystem = true,
            isUpdatedSystem = true,
            installing = "com.android.vending",
        )
        assertEquals(SourceCategory.GOOGLE_PLAY, r.category)
    }

    @Test
    fun installingWinsOverInitiating() {
        val r = classify(
            installing = "com.android.vending",
            initiating = "com.android.chrome",
        )
        assertEquals(SourceCategory.GOOGLE_PLAY, r.category)
        assertEquals(CategoryBasis.INSTALLING, r.basis)
    }
}
