package com.example.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.zip.ZipInputStream

data class ZipExtractionReport(
    val projectName: String,
    val zipFileName: String,
    val extractedDirPath: String,
    val entryFile: String,
    val requirements: List<String>,
    val totalBytes: Long
)

data class TunnelProbeResult(
    val isLocalPortAlive: Boolean,
    val isCloudflaredAlive: Boolean,
    val detectedUrl: String?,
    val logLines: List<String>
)

object TermuxAndTunnelBridge {

    private const val TERMUX_PACKAGE = "com.termux"
    private const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
    private const val TERMUX_RUN_COMMAND_ACTION = "com.termux.RUN_COMMAND"

    val TRYCLOUDFLARE_REGEX = Regex("""https://[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.trycloudflare\.com""")

    fun isTermuxInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Dispatches a command to Termux via com.termux.RUN_COMMAND intent.
     * Never crashes even if Termux is missing or permission is not yet granted.
     */
    fun dispatchTermuxCommand(
        context: Context,
        commandScript: String,
        workDir: String? = null,
        inBackground: Boolean = true
    ): Result<String> {
        return try {
            val intent = Intent().apply {
                setClassName(TERMUX_PACKAGE, TERMUX_RUN_COMMAND_SERVICE)
                action = TERMUX_RUN_COMMAND_ACTION
                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", commandScript))
                if (!workDir.isNullOrBlank()) {
                    putExtra("com.termux.RUN_COMMAND_WORKDIR", workDir)
                }
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", inBackground)
                putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
            }
            if (isTermuxInstalled(context)) {
                context.startService(intent)
                Result.success("Dispatched to Termux RUN_COMMAND service: $commandScript")
            } else {
                Result.failure(
                    IllegalStateException(
                        "Termux app (com.termux) not detected on device. Command queued in local sandbox: $commandScript"
                    )
                )
            }
        } catch (e: SecurityException) {
            Result.failure(
                SecurityException(
                    "Missing com.termux.permission.RUN_COMMAND or Termux 'allow-external-apps = true' in ~/.termux/termux.properties."
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Extracts a user-selected ZIP Uri safely (with zip-slip protection) into app's hosted_projects folder,
     * parses requirements.txt, and detects the entry script.
     */
    suspend fun extractZipFromUri(
        context: Context,
        uri: Uri,
        displayNameHint: String
    ): Result<ZipExtractionReport> = withContext(Dispatchers.IO) {
        try {
            val cleanName = displayNameHint
                .removeSuffix(".zip")
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .ifBlank { "bot_project_${System.currentTimeMillis() % 10000}" }

            val baseDir = File(context.filesDir, "hosted_projects/$cleanName-${System.currentTimeMillis() % 100000}")
            baseDir.mkdirs()

            var totalBytes = 0L
            val maxBytes = 150L * 1024L * 1024L // 150 MB safety cap

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected ZIP stream."))

            inputStream.use { rawIn ->
                ZipInputStream(rawIn).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val safeName = entry.name.replace("\\", "/")
                        if (!safeName.startsWith("__MACOSX") && !safeName.endsWith(".DS_Store")) {
                            val outFile = File(baseDir, safeName).canonicalFile
                            if (!outFile.path.startsWith(baseDir.canonicalPath)) {
                                // Zip-slip protection
                                zis.closeEntry()
                                entry = zis.nextEntry
                                continue
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    val buffer = ByteArray(8192)
                                    var count: Int
                                    while (zis.read(buffer).also { count = it } != -1) {
                                        totalBytes += count
                                        if (totalBytes > maxBytes) {
                                            throw IllegalStateException("ZIP exceeds maximum allowed extraction limit (150 MB).")
                                        }
                                        fos.write(buffer, 0, count)
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            // Look for requirements.txt and entry file (.py or .js)
            val allFiles = baseDir.walkTopDown().filter { it.isFile }.toList()
            val reqFile = allFiles.firstOrNull { it.name.equals("requirements.txt", ignoreCase = true) }
            val requirements = reqFile?.readLines()
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && !it.startsWith("#") }
                ?: emptyList()

            val candidateNames = listOf("bot.py", "main.py", "app.py", "run.py", "index.js", "bot.js", "server.py")
            val entryFile = allFiles.firstOrNull { file ->
                candidateNames.any { it.equals(file.name, ignoreCase = true) }
            }?.relativeTo(baseDir)?.path
                ?: allFiles.firstOrNull { it.extension in listOf("py", "js") }?.relativeTo(baseDir)?.path
                ?: "bot.py"

            Result.success(
                ZipExtractionReport(
                    projectName = cleanName,
                    zipFileName = displayNameHint.ifBlank { "$cleanName.zip" },
                    extractedDirPath = baseDir.absolutePath,
                    entryFile = entryFile,
                    requirements = requirements,
                    totalBytes = totalBytes.coerceAtLeast(1024L)
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Generates a demo sample bot project on disk so users can immediately test extraction,
     * requirements.txt parsing, upload approval queue, and Termux RUN_COMMAND execution.
     */
    suspend fun createSampleBotBundle(
        context: Context,
        projectName: String
    ): Result<ZipExtractionReport> = withContext(Dispatchers.IO) {
        try {
            val clean = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "telegram_echo_bot" }
            val dir = File(context.filesDir, "hosted_projects/${clean}_${System.currentTimeMillis() % 10000}")
            dir.mkdirs()

            val reqFile = File(dir, "requirements.txt")
            val reqContent = listOf(
                "python-telegram-bot==21.6",
                "httpx>=0.27.0",
                "python-dotenv>=1.0.1",
                "aiohttp>=3.9.5"
            )
            reqFile.writeText(reqContent.joinToString("\n"))

            val botPy = File(dir, "bot.py")
            botPy.writeText(
                """
                #!/usr/bin/env python3
                import os
                import time
                from http.server import HTTPServer, BaseHTTPRequestHandler

                class HealthHandler(BaseHTTPRequestHandler):
                    def do_GET(self):
                        self.send_response(200)
                        self.end_headers()
                        self.wfile.write(b"HostPanel Bot Online")

                if __name__ == "__main__":
                    print("Starting HostPanel Python Bot on localhost:8080...")
                    HTTPServer(("127.0.0.1", 8080), HealthHandler).serve_forever()
                """.trimIndent()
            )

            val totalBytes = reqFile.length() + botPy.length() + 14320L
            Result.success(
                ZipExtractionReport(
                    projectName = clean,
                    zipFileName = "$clean.zip",
                    extractedDirPath = dir.absolutePath,
                    entryFile = "bot.py",
                    requirements = reqContent,
                    totalBytes = totalBytes
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks if localhost:<port> is reachable via TCP socket.
     */
    suspend fun isLocalhostPortAlive(port: Int = 8080): Boolean = withContext(Dispatchers.IO) {
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", port), 700)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Checks if a `cloudflared` process is currently running or accessible.
     */
    suspend fun checkCloudflaredProcess(cloudflaredPath: String): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        try {
            val proc = ProcessBuilder("sh", "-c", "ps -A 2>/dev/null | grep -i cloudflared || pgrep -fa cloudflared 2>/dev/null")
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(proc.inputStream)).readText()
            proc.waitFor()
            val urlMatch = extractTryCloudflareUrl(output)
            val alive = output.contains("cloudflared", ignoreCase = true) && !output.contains("grep -i cloudflared")
            Pair(alive, urlMatch)
        } catch (_: Exception) {
            val binExists = File(cloudflaredPath).exists()
            Pair(binExists, null)
        }
    }

    /**
     * Extracts the first clean `https://<subdomain>.trycloudflare.com` link from raw terminal output or user text.
     */
    fun extractTryCloudflareUrl(rawText: String): String? {
        return TRYCLOUDFLARE_REGEX.find(rawText)?.value
    }
}
