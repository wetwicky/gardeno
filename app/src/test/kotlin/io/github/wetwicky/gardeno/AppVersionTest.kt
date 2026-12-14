package io.github.wetwicky.gardeno

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** US-APP-31, ADR 0012: version.txt, written only by release-please, gives the app its versionName and versionCode. */
@RunWith(AndroidJUnit4::class)
class AppVersionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val installed = context.packageManager.getPackageInfo(context.packageName, 0)
    private val version = File("../version.txt").readText().trim()

    @Test
    fun versionNameIsTheContentOfVersionTxt() {
        assertEquals(version, installed.versionName)
    }

    @Test
    fun versionCodeIsMajorTimes10000PlusMinorTimes100PlusPatch() {
        val (major, minor, patch) = version.split(".").map(String::toInt)
        assertEquals((major * 10_000 + minor * 100 + patch).toLong(), installed.longVersionCode)
    }

    @Test
    fun versionCodeIsAboveThePilotBuildsCode2() {
        assertTrue("versionCode ${installed.longVersionCode} must be above 2, the code of the installed pilot", installed.longVersionCode > 2)
    }
}
