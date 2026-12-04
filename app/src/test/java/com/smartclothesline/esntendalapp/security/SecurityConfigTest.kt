package com.smartclothesline.esntendalapp.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Regression tests for the security-relevant Android configuration files.
 * They read the real files from src/main, so a future edit that re-enables
 * cleartext traffic, backs up the auth token or re-introduces body logging
 * fails the build.
 */
class SecurityConfigTest {

    private val androidNs = "http://schemas.android.com/apk/res/android"

    /** Gradle runs unit tests from the module dir (app/); also allow the repo root. */
    private val mainDir: File = listOf(File("src/main"), File("app/src/main"))
        .firstOrNull { File(it, "AndroidManifest.xml").exists() }
        ?: error("Cannot locate app/src/main from ${File(".").absolutePath}")

    private fun xml(path: String): Element {
        val f = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        return f.newDocumentBuilder().parse(File(mainDir, path)).documentElement
    }

    private fun Element.children(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private val tokenPrefsFile: String by lazy {
        val src = File(mainDir, "java/com/smartclothesline/esntendalapp/api/TokenManager.kt").readText()
        val name = Regex("PREFS_NAME\\s*=\\s*\"([^\"]+)\"").find(src)?.groupValues?.get(1)
        assertNotNull("PREFS_NAME not found in TokenManager.kt", name)
        "$name.xml"
    }

    // --- Cleartext traffic -------------------------------------------------

    @Test
    fun manifestDisallowsCleartextAndUsesNetworkSecurityConfig() {
        val app = xml("AndroidManifest.xml").children("application").single()
        assertEquals("false", app.getAttributeNS(androidNs, "usesCleartextTraffic"))
        assertEquals("@xml/network_security_config", app.getAttributeNS(androidNs, "networkSecurityConfig"))
    }

    @Test
    fun networkSecurityConfigBlocksCleartextEverywhere() {
        val root = xml("res/xml/network_security_config.xml")
        val base = root.children("base-config").single()
        assertEquals("false", base.getAttribute("cleartextTrafficPermitted"))
        root.children("domain-config").forEach {
            assertTrue("a domain-config re-enables cleartext", it.getAttribute("cleartextTrafficPermitted") != "true")
        }
        assertTrue("user CAs must not be trusted",
            root.children("certificates").none { it.getAttribute("src") == "user" })
    }

    @Test
    fun sourceHasNoPlainHttpEndpoints() {
        val offenders = File(mainDir, "java").walk().filter { it.extension == "kt" }
            .flatMap { f -> f.readLines().mapIndexed { i, l -> Triple(f.name, i + 1, l) } }
            .filter { (_, _, l) -> Regex("\"http://(?!schemas\\.android\\.com)").containsMatchIn(l) }
            .toList()
        assertTrue("plain http:// URLs found: $offenders", offenders.isEmpty())
    }

    // --- Backups -----------------------------------------------------------

    @Test
    fun manifestReferencesBothBackupRuleFiles() {
        val app = xml("AndroidManifest.xml").children("application").single()
        assertEquals("@xml/backup_rules", app.getAttributeNS(androidNs, "fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", app.getAttributeNS(androidNs, "dataExtractionRules"))
    }

    private fun Element.excludesTokenPrefs(): Boolean = children("exclude").any {
        it.getAttribute("domain") == "sharedpref" && it.getAttribute("path") == tokenPrefsFile
    }

    @Test
    fun legacyAutoBackupExcludesTokenPrefs() =
        assertTrue(xml("res/xml/backup_rules.xml").excludesTokenPrefs())

    @Test
    fun cloudBackupExcludesTokenPrefs() {
        val root = xml("res/xml/data_extraction_rules.xml")
        assertTrue(root.children("cloud-backup").single().excludesTokenPrefs())
    }

    @Test
    fun deviceTransferExcludesTokenPrefs() {
        val root = xml("res/xml/data_extraction_rules.xml")
        assertTrue(root.children("device-transfer").single().excludesTokenPrefs())
    }

    // --- Permissions & build hardening --------------------------------------

    @Test
    fun locationAndLegacyBluetoothPermissionsAreLimitedToAndroid11() {
        val limited = setOf(
            "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.BLUETOOTH", "android.permission.BLUETOOTH_ADMIN",
        )
        val perms = xml("AndroidManifest.xml").children("uses-permission")
            .associateBy { it.getAttributeNS(androidNs, "name") }
        limited.forEach { name ->
            val p = perms[name] ?: error("$name not declared")
            assertEquals("$name must have maxSdkVersion=30", "30", p.getAttributeNS(androidNs, "maxSdkVersion"))
        }
        val scan = perms.getValue("android.permission.BLUETOOTH_SCAN")
        assertEquals("neverForLocation", scan.getAttributeNS(androidNs, "usesPermissionFlags"))
    }

    @Test
    fun releaseBuildIsMinified() {
        val gradle = File(mainDir, "../../build.gradle.kts").readText()
        val release = gradle.substringAfter("release {").substringBefore("}")
        assertTrue("release build must enable R8", Regex("isMinifyEnabled\\s*=\\s*true").containsMatchIn(release))
        val rules = File(mainDir, "../../proguard-rules.pro").readText()
        assertTrue("API models must be kept for Gson", "-keep class com.smartclothesline.esntendalapp.api.**" in rules)
    }

    // --- Logging -----------------------------------------------------------

    @Test
    fun noBodyLoggingAndNoRawLogcatCalls() {
        val allowedRawLog = setOf("AppLog.kt", "RetrofitClient.kt") // both sanitize + debug-only
        val problems = File(mainDir, "java").walk().filter { it.extension == "kt" }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line ->
                when {
                    "Level.BODY" in line -> "${f.name}:${i + 1} uses BODY logging"
                    f.name !in allowedRawLog && Regex("\\b(android\\.util\\.)?Log\\.[vdiwe]\\(").containsMatchIn(line) &&
                        !line.contains("AppLog.") -> "${f.name}:${i + 1} calls Log directly"
                    Regex("println\\(").containsMatchIn(line) -> "${f.name}:${i + 1} uses println"
                    else -> null
                }
            }
        }.toList()
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
