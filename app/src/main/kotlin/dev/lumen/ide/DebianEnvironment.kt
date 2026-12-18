package dev.lumen.ide

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Optional Debian 13 userland, taken from the official Docker image and run with PRoot. */
class DebianEnvironment(context: Context) {
    private val native = context.applicationInfo.nativeLibraryDir
    private val root = File(context.filesDir, "debian")
    private val marker = File(context.filesDir, "debian.installed")
    private val tmp = File(context.cacheDir, "proot")
    private val archive = File(context.cacheDir, "debian.tar.gz")

    val isSupported get() = File(native, "libproot.so").exists()
    val isInstalled get() = marker.exists()

    /** Downloads, verifies and unpacks the image. Blocking. */
    fun install(progress: (String) -> Unit) {
        val auth = "https://auth.docker.io/token?service=registry.docker.io&scope=repository:library/debian:pull"
        val token = JSONObject(open(auth).text()).getString("token")
        val base = "https://registry-1.docker.io/v2/library/debian"
        val index = JSONObject(open("$base/manifests/trixie-slim", token).text()).getJSONArray("manifests")
        val arm = (0 until index.length()).map(index::getJSONObject)
            .first { it.getJSONObject("platform").getString("architecture") == "arm64" }
        val manifest = JSONObject(open("$base/manifests/${arm.getString("digest")}", token).text())
        val layer = manifest.getJSONArray("layers").getJSONObject(0)
        val digest = layer.getString("digest")
        val size = layer.getLong("size")

        val hash = MessageDigest.getInstance("SHA-256")
        open("$base/blobs/$digest", token).inputStream.use { input ->
            archive.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                var shown = -1L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    hash.update(buffer, 0, count)
                    done += count
                    val percent = done * 100 / size
                    if (percent != shown) progress("Downloading $percent% of ${size / 1_000_000} MB").also { shown = percent }
                }
            }
        }
        check("sha256:" + hash.digest().joinToString("") { "%02x".format(it) } == digest) { "Checksum mismatch" }

        progress("Unpacking…")
        root.deleteRecursively()
        root.mkdirs()
        exec("--link2symlink", "/system/bin/tar", "-xzf", archive.path, "-C", root.path)
        File(root, "etc/resolv.conf").apply { delete() }.writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        File(root, "etc/apt/apt.conf.d/99lumen").writeText("APT::Sandbox::User \"root\";\n")
        archive.delete()
        marker.writeText(digest)
    }

    val proot get() = "$native/libproot.so"
    val environment get() = mapOf(
        "LD_LIBRARY_PATH" to native,
        "PROOT_LOADER" to "$native/libproot_loader.so",
        "PROOT_TMP_DIR" to tmp.apply { mkdirs() }.path,
    )

    /** PRoot arguments for an interactive login shell, with shared storage at /sdcard. */
    fun shellArguments(folder: File? = null) = arrayOf(
        "--link2symlink", "--kill-on-exit", "-0", "-r", root.path,
        "-b", "/dev", "-b", "/proc", "-b", "/sys", "-b", "/storage/emulated/0:/sdcard", "-w", folder?.path?.replaceFirst("/storage/emulated/0", "/sdcard") ?: "/root",
        "/usr/bin/env", "-i", "HOME=/root", "TERM=xterm-256color", "LANG=C.UTF-8",
        "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin", "/bin/bash", "--login",
    )

    private fun exec(vararg args: String) {
        val process = ProcessBuilder(listOf(proot) + args).redirectErrorStream(true)
            .apply { environment().putAll(environment) }.start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { output.takeLast(600) }
    }

    private fun HttpURLConnection.text() = inputStream.bufferedReader().use { it.readText() }

    /** Follows redirects by hand so the registry token never reaches the CDN. */
    private fun open(url: String, token: String? = null): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 20_000
        connection.readTimeout = 60_000
        token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
        connection.setRequestProperty(
            "Accept",
            "application/vnd.oci.image.index.v1+json, application/vnd.oci.image.manifest.v1+json",
        )
        if (connection.responseCode in 300..399) return open(connection.getHeaderField("Location"))
        check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
        return connection
    }
}
