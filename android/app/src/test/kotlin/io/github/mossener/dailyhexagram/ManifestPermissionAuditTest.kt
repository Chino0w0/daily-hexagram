package io.github.mossener.dailyhexagram

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestPermissionAuditTest {

    @Test
    fun mergedDebugAndReleaseManifestsContainZeroInternetOrUnexpectedPermissions() {
        val buildDirPath = System.getProperty("dailyHexagram.appBuildDir")
            ?: File("build").absolutePath
        val buildDir = File(buildDirPath)

        val manifests = listOf(
            "debug" to File(buildDir, "intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml"),
            "release" to File(buildDir, "intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml"),
        )

        val allowedPermissions = setOf(
            "io.github.mossener.dailyhexagram.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.WAKE_LOCK",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.FOREGROUND_SERVICE",
        )

        val requiredPermissions = setOf(
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.RECEIVE_BOOT_COMPLETED",
        )

        for ((variant, manifestFile) in manifests) {
            assertTrue(
                "Expected merged $variant manifest at ${manifestFile.absolutePath}",
                manifestFile.isFile,
            )

            val doc = DocumentBuilderFactory.newInstance()
                .apply { isNamespaceAware = true }
                .newDocumentBuilder()
                .parse(manifestFile)

            val permissionNodes = doc.getElementsByTagName("uses-permission")
            val foundPermissions = mutableSetOf<String>()
            for (i in 0 until permissionNodes.length) {
                val elem = permissionNodes.item(i) as Element
                val name = elem.getAttributeNS("http://schemas.android.com/apk/res/android", "name")
                    .ifBlank { elem.getAttribute("android:name") }
                foundPermissions.add(name)
            }

            assertFalse(
                "$variant manifest must NOT declare android.permission.INTERNET, found: $foundPermissions",
                "android.permission.INTERNET" in foundPermissions,
            )

            val unexpected = foundPermissions - allowedPermissions
            assertTrue(
                "$variant manifest has unexpected permissions: $unexpected (all=$foundPermissions)",
                unexpected.isEmpty(),
            )
            assertTrue(
                "$variant manifest missing required permissions: ${requiredPermissions - foundPermissions}",
                foundPermissions.containsAll(requiredPermissions),
            )

            val appNodes = doc.getElementsByTagName("application")
            assertEquals("Expected single <application> in $variant manifest", 1, appNodes.length)
            val appElem = appNodes.item(0) as Element
            val allowBackup = appElem.getAttributeNS("http://schemas.android.com/apk/res/android", "allowBackup")
                .ifBlank { appElem.getAttribute("android:allowBackup") }
            assertEquals("$variant manifest must keep android:allowBackup=false", "false", allowBackup)
        }
    }
}
