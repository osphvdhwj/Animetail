package eu.kanade.tachiyomi.extension.anime.installer

import android.app.Service
import android.os.Process
import eu.kanade.tachiyomi.extension.InstallStep
import eu.kanade.tachiyomi.util.system.getUriSize
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.BufferedReader
import java.io.InputStream

class RootInstallerAnime(private val service: Service) : InstallerAnime(service) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override var ready = false

    override fun processEntry(entry: Entry) {
        super.processEntry(entry)
        scope.launch {
            var sessionId: String? = null
            try {
                val size = service.getUriSize(entry.uri) ?: throw IllegalStateException("Unknown APK size")
                service.contentResolver.openInputStream(entry.uri)?.use { apkStream ->
                    val userId = Process.myUserHandle().hashCode()
                    var createResult = execRoot("pm install-create --user $userId -r -t -S $size")
                    sessionId = SESSION_ID_REGEX.find(createResult.out)?.value
                    if (sessionId == null) {
                        createResult = execRoot("pm install-create -r -t -S $size")
                        sessionId = SESSION_ID_REGEX.find(createResult.out)?.value
                    }
                    val sid = sessionId
                        ?: throw RuntimeException("Failed to create root install session: ${createResult.out}")

                    val writeResult = execRoot("pm install-write -S $size $sid base -", apkStream)
                    if (writeResult.resultCode != 0) {
                        throw RuntimeException("Failed to write APK to root session $sid: ${writeResult.out}")
                    }

                    val commitResult = execRoot("pm install-commit $sid")
                    if (commitResult.resultCode != 0) {
                        throw RuntimeException("Failed to commit root install session $sid: ${commitResult.out}")
                    }

                    continueQueue(InstallStep.Installed)
                } ?: throw IllegalStateException("Failed to open APK stream for ${entry.uri}")
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to root-install extension ${entry.downloadId} ${entry.uri}" }
                sessionId?.let { sid ->
                    runCatching { execRoot("pm install-abandon $sid") }
                }
                continueQueue(InstallStep.Error.from(e))
            }
        }
    }

    override fun cancelEntry(entry: Entry): Boolean = getActiveEntry() != entry

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun execRoot(command: String, stdin: InputStream? = null): ShellResult {
        val process = ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start()
        process.outputStream.use { out ->
            if (stdin != null) {
                stdin.copyTo(out)
                out.flush()
            }
        }
        val output = process.inputStream.bufferedReader().use(BufferedReader::readText)
        val resultCode = process.waitFor()
        return ShellResult(resultCode, output)
    }

    private data class ShellResult(val resultCode: Int, val out: String)

    init {
        scope.launch {
            try {
                val testResult = execRoot("id")
                if (testResult.resultCode == 0 && (testResult.out.contains("uid=0") || testResult.out.contains("root"))) {
                    ready = true
                    checkQueue()
                } else {
                    throw RuntimeException("su check failed (${testResult.resultCode}): ${testResult.out}")
                }
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Root is not ready or su permission denied" }
                withContext(Dispatchers.Main) {
                    service.toast("Root access denied or su binary missing")
                    service.stopSelf()
                }
            }
        }
    }
}

private val SESSION_ID_REGEX = Regex("(?<=\\[).+?(?=])")
