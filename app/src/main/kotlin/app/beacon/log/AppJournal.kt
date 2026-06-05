package app.beacon.log

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

object AppJournal {
    private const val MAX_CHARS = 500_000
    private lateinit var appContext: Context
    private val mutableLogs = MutableStateFlow("")
    private val lastSnapshot = AtomicReference("")
    private val enabled = AtomicBoolean(true)
    val logs: StateFlow<String> = mutableLogs

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        logDir().mkdirs()
        refreshFromDisk()
        info("app", "journal initialized")
    }

    fun info(tag: String, message: String) = append("INFO", tag, message)
    fun warn(tag: String, message: String) = append("WARN", tag, message)
    fun error(tag: String, message: String) = append("ERROR", tag, message)
    fun isEnabled(): Boolean = enabled.get()

    @Synchronized
    fun setEnabled(value: Boolean) {
        if (!::appContext.isInitialized) {
            enabled.set(value)
            return
        }
        val previous = enabled.getAndSet(value)
        if (previous == value) return
        if (value) {
            appendForced("INFO", "journal", "logging enabled")
        } else {
            appendForced("WARN", "journal", "logging disabled")
            mutableLogs.value = snapshotText()
        }
    }
    fun logThrowable(tag: String, message: String, throwable: Throwable) {
        val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
        append("ERROR", tag, "$message\n$stack")
    }

    @Synchronized
    fun exportToUri(contentResolver: ContentResolver, uri: Uri): Result<Unit> = runCatching {
        contentResolver.openOutputStream(uri, "w")?.bufferedWriter()?.use { writer ->
            writer.write(snapshotText())
        } ?: error("не удалось открыть файл для записи")
        info("journal", "exported log snapshot to uri=$uri")
    }

    @Synchronized
    fun refreshFromDisk() {
        if (!::appContext.isInitialized) return
        val snapshot = snapshotText()
        if (lastSnapshot.getAndSet(snapshot) != snapshot) {
            mutableLogs.value = snapshot
        }
    }

    @Synchronized
    fun snapshotText(): String {
        if (!::appContext.isInitialized) return ""
        val stderr = appContext.cacheDir.resolve("sing-box-stderr.log")
        val config = appContext.cacheDir.resolve("sing-box.last.json")
        return shrink(buildString {
            appendLine("# Beacon journal")
            appendLine("updated_at=${timestamp()}")
            appendLine("enabled=${enabled.get()}")
            appendLine()
            appendLine("## environment")
            appendLine("filesDir=${appContext.filesDir.absolutePath}")
            appendLine("cacheDir=${appContext.cacheDir.absolutePath}")
            appendLine("externalFilesDir=${appContext.getExternalFilesDir(null)?.absolutePath ?: "<none>"}")
            appendLine()
            appendLine("## runtime.log")
            appendLine(readCurrentLog())
            appendLine()
            appendLine("## cacheDir listing")
            appendLine(listFiles(appContext.cacheDir))
            appendLine()
            appendLine("## filesDir/logs listing")
            appendLine(listFiles(logDir()))
            appendLine()
            appendLine("## sing-box-stderr.log")
            appendLine(if (stderr.exists()) stderr.readText() else "<missing>")
            appendLine()
            appendLine("## sing-box.last.json")
            appendLine(if (config.exists()) config.readText() else "<missing>")
        })
    }

    @Synchronized
    private fun append(level: String, tag: String, message: String) {
        if (!enabled.get()) return
        appendForced(level, tag, message)
    }

    @Synchronized
    private fun appendForced(level: String, tag: String, message: String) {
        if (!::appContext.isInitialized) return
        val line = "${timestamp()} [$level] [$tag] ${message.trim()}"
        val file = logFile()
        file.parentFile?.mkdirs()
        file.appendText(line + "\n")
        refreshFromDisk()
    }

    private fun logDir(): File = appContext.filesDir.resolve("logs")
    private fun logFile(): File = logDir().resolve("runtime.log")

    private fun readCurrentLog(): String {
        val file = logFile()
        if (!file.exists()) return ""
        return file.readText()
    }

    private fun listFiles(dir: File): String {
        if (!dir.exists()) return "<missing>"
        return dir.listFiles()
            ?.sortedBy { it.name }
            ?.joinToString("\n") { file ->
                val size = runCatching { file.length() }.getOrDefault(-1)
                val modified = runCatching { Date(file.lastModified()) }.getOrNull()
                "${file.name}\ttype=${if (file.isDirectory) "dir" else "file"}\tsize=${size}\tmodified=${modified ?: "?"}"
            }
            .orEmpty()
            .ifBlank { "<empty>" }
    }

    private fun shrink(text: String): String = if (text.length <= MAX_CHARS) text else text.takeLast(MAX_CHARS)
    private fun timestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
}
