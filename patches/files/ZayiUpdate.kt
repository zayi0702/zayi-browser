/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Update check for Zayi Browser.
 *
 * The check reads the GitHub releases feed for zayi0702/zayi-browser.
 * It shows the changelog first. Download and Install are two steps.
 * The file is checked with SHA-256 before install. Plain words only.
 */
object ZayiUpdate {

    private const val REPO = "zayi0702/zayi-browser"
    private const val PREFS = "zayi_update"
    private const val KEY_LAST_CHECK = "last_check_ms"
    private const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

    data class Release(val version: String, val notes: String, val sha256: String?)

    fun isNewerVersion(latest: String, current: String): Boolean {
        fun parts(v: String) =
            v.trim().removePrefix("v").substringBefore('-').split('.').map {
                it.filter(Char::isDigit).toIntOrNull() ?: 0
            }
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun parseReleasesAtom(xml: String): Release? {
        val entry =
            Regex("""(?s)<entry>(.*?)</entry>""").find(xml)?.groupValues?.get(1) ?: return null
        val tag =
            Regex("""releases/tag/v?([0-9][0-9A-Za-z.\-]*)""").find(entry)?.groupValues?.get(1)
                ?: return null
        val content =
            Regex("""(?s)<content[^>]*>(.*?)</content>""").find(entry)?.groupValues?.get(1)
                .orEmpty()
        val text =
            content
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(Regex("""(?i)<br\s*/?>"""), "\n")
                .replace(Regex("""(?i)</(p|li|h[1-6])>"""), "\n")
                .replace(Regex("""(?i)<li[^>]*>"""), "- ")
                .replace(Regex("""<[^>]+>"""), "")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replace("&amp;", "&")
        val sha =
            Regex("""(?i)sha-?256[:\s]*([0-9a-f]{64})""").find(text)?.groupValues?.get(1)
                ?.lowercase()
        val notes =
            text.lines()
                .filterNot { Regex("""(?i)sha-?256[:\s]*[0-9a-f]{64}""").containsMatchIn(it) }
                .joinToString("\n")
                .replace(Regex("""\n{3,}"""), "\n\n")
                .trim()
        return Release(tag, notes, sha)
    }

    /** Quiet check at launch. At most one check each day. */
    fun checkAtLaunch(activity: Activity, scope: CoroutineScope) {
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        val now = System.currentTimeMillis()
        if (last > 0 && now - last < CHECK_INTERVAL_MS) return
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        scope.launch(Dispatchers.IO) {
            val release = runCatching { fetchLatest() }.getOrNull() ?: return@launch
            val current = currentVersion(activity)
            if (!isNewerVersion(release.version, current)) return@launch
            withContext(Dispatchers.Main) {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    showUpdateDialog(activity, scope, release)
                }
            }
        }
    }

    private fun currentVersion(context: Context): String =
        runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
            .getOrNull()
            .orEmpty()

    private fun fetchLatest(): Release? {
        val conn =
            URL("https://github.com/$REPO/releases.atom").openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        conn.setRequestProperty("User-Agent", "ZayiBrowser")
        val xml = conn.inputStream.bufferedReader().use { it.readText() }
        return parseReleasesAtom(xml)
    }

    private fun apkUrl(version: String) =
        "https://github.com/$REPO/releases/download/v$version/zayi-browser-$version.apk"

    private fun showUpdateDialog(activity: Activity, scope: CoroutineScope, release: Release) {
        val downloaded = downloadedFile(activity, release.version)
        val message =
            buildString {
                append("Version ")
                append(release.version)
                append(" is ready.\n\n")
                append(release.notes.ifBlank { "No notes for this version." })
            }
        val builder =
            AlertDialog.Builder(activity)
                .setTitle("Update ready")
                .setMessage(message)
                .setNegativeButton("Later", null)
        if (downloaded != null) {
            builder.setPositiveButton("Install update") { _, _ -> install(activity, downloaded) }
        } else {
            builder.setPositiveButton("Download update") { _, _ ->
                download(activity, scope, release)
            }
        }
        builder.show()
    }

    private fun updatesDir(context: Context): File {
        val base = context.externalCacheDir ?: context.cacheDir
        return File(base, "updates").apply { mkdirs() }
    }

    private fun downloadedFile(context: Context, version: String): File? {
        val file = File(updatesDir(context), "zayi-browser-$version.apk")
        return file.takeIf { it.isFile && it.length() > 0 }
    }

    private fun download(activity: Activity, scope: CoroutineScope, release: Release) {
        Toast.makeText(activity, "Downloading update", Toast.LENGTH_LONG).show()
        scope.launch(Dispatchers.IO) {
            val result =
                runCatching {
                    val target = File(updatesDir(activity), "zayi-browser-${release.version}.apk")
                    val part = File(updatesDir(activity), target.name + ".part")
                    val conn =
                        URL(apkUrl(release.version)).openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000
                    conn.readTimeout = 60000
                    conn.setRequestProperty("User-Agent", "ZayiBrowser")
                    conn.inputStream.use { input ->
                        part.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (release.sha256 != null && sha256Hex(part) != release.sha256) {
                        part.delete()
                        error("hash")
                    }
                    if (target.exists()) target.delete()
                    check(part.renameTo(target))
                    target
                }
            withContext(Dispatchers.Main) {
                result
                    .onSuccess { file ->
                        AlertDialog.Builder(activity)
                            .setTitle("Update downloaded")
                            .setMessage("Version ${release.version} is ready to install.")
                            .setNegativeButton("Later", null)
                            .setPositiveButton("Install update") { _, _ -> install(activity, file) }
                            .show()
                    }
                    .onFailure {
                        Toast.makeText(
                                activity,
                                "The update did not download. Try again later.",
                                Toast.LENGTH_LONG,
                            )
                            .show()
                    }
            }
        }
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun install(activity: Activity, apk: File) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !activity.packageManager.canRequestPackageInstalls()
        ) {
            activity.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}"),
                )
            )
            Toast.makeText(
                    activity,
                    "Allow installs for Zayi Browser. Then tap Install update again.",
                    Toast.LENGTH_LONG,
                )
                .show()
            return
        }
        runCatching {
            val uri =
                FileProvider.getUriForFile(activity, "${activity.packageName}.zayi.fileprovider", apk)
            val intent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newUri(activity.contentResolver, apk.name, uri)
                }
            activity.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName?.let {
                installer ->
                activity.grantUriPermission(installer, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(intent)
        }
            .onFailure {
                Toast.makeText(
                        activity,
                        "The update could not be opened for install. The download is kept.",
                        Toast.LENGTH_LONG,
                    )
                    .show()
            }
    }
}
