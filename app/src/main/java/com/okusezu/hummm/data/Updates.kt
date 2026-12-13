package com.okusezu.hummm.data

import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Self-update from the public GitHub releases: find the newest release (pre-releases
 * count) that carries an .apk, and download it for Android's installer.
 */
object Updates {
    const val RELEASES = "https://api.github.com/repos/okusezu/hummm-android/releases?per_page=30"

    data class Release(val version: String, val apkUrl: String)

    /** True when [a] is a higher version than [b], part by part as numbers ("0.5.10" > "0.5.9"). */
    fun newer(a: String, b: String): Boolean {
        val x = parts(a); val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d > 0
        }
        return false
    }

    private fun parts(v: String) = v.trim().removePrefix("v").split('.', '-').map { it.toIntOrNull() ?: 0 }

    /** The highest-versioned non-draft release in GitHub's release list that has an APK attached. */
    fun newest(json: String): Release? = Json.parseToJsonElement(json).arr
        .filter { (it["draft"] as? JsonPrimitive)?.content != "true" }
        .mapNotNull { r ->
            val tag = r["tag_name"].str ?: return@mapNotNull null
            val apk = r["assets"].arr.firstOrNull { it["name"].str.orEmpty().endsWith(".apk") }
                ?.get("browser_download_url").str ?: return@mapNotNull null
            Release(tag.removePrefix("v"), apk)
        }
        .reduceOrNull { best, r -> if (newer(r.version, best.version)) r else best }

    /** The newest release if it's newer than [current]; null when up to date or offline. */
    suspend fun check(http: OkHttpClient, current: String): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(RELEASES).header("Accept", "application/vnd.github+json").build()
            http.newCall(req).execute().use { if (it.isSuccessful) newest(it.body!!.string()) else null }
        }.getOrNull()?.takeIf { newer(it.version, current) }
    }

    /** Downloads the APK into [dir] (replacing any earlier download) and returns the file. */
    suspend fun download(http: OkHttpClient, release: Release, dir: File): File = withContext(Dispatchers.IO) {
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "hummm-${release.version}.apk")
        http.newCall(Request.Builder().url(release.apkUrl).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("download failed: HTTP ${resp.code}")
            out.outputStream().use { resp.body!!.byteStream().copyTo(it) }
        }
        out
    }
}
