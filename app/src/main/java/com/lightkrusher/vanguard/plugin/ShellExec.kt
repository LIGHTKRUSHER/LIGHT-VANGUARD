package com.lightkrusher.vanguard.plugin

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.atomic.AtomicInteger

data class ShellResult(
    val exitCode: Int,
    val output: String,
    val timedOut: Boolean = false
) {
    val ok: Boolean get() = exitCode == 0 && !timedOut
}

data class ShellCapture(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val timedOut: Boolean = false
) {
    val ok: Boolean get() = exitCode == 0 && !timedOut
}

/**
 * Runs shell commands through Shizuku's hidden newProcess() as the shell user (uid 2000).
 *
 * Output is streamed line by line so the install / customize / action logs can be shown live.
 * ShizukuRemoteProcess does not implement Process.waitFor(timeout, unit) (it throws while the
 * process is alive), so we wait on proc.waitFor() from a helper thread and join with a timeout.
 */
object ShellExec {
    fun isReady(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun shQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    private fun envArray(env: Map<String, String>): Array<String>? =
        if (env.isEmpty()) null else env.map { "${it.key}=${it.value}" }.toTypedArray()

    private fun newProcess(script: String, env: Map<String, String>, dir: String?): Process {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        return method.invoke(null, arrayOf("sh", "-c", script), envArray(env), dir) as Process
    }

    fun run(
        script: String,
        env: Map<String, String> = emptyMap(),
        dir: String? = null,
        timeoutSeconds: Long = 60L,
        maxOutput: Int = 200_000,
        onLine: ((String) -> Unit)? = null
    ): ShellResult {
        if (!isReady()) return ShellResult(127, "Shizuku is not ready")
        return try {
            val proc = newProcess(script, env, dir)
            val buffer = StringBuilder()
            val pumps = ArrayList<Thread>(2)

            fun pump(stream: InputStream) {
                val t = Thread {
                    try {
                        BufferedReader(InputStreamReader(stream)).use { reader ->
                            while (true) {
                                val line = reader.readLine() ?: break
                                synchronized(buffer) {
                                    if (buffer.length < maxOutput) buffer.append(line).append('\n')
                                }
                                onLine?.invoke(line)
                            }
                        }
                    } catch (_: Throwable) {
                    }
                }
                t.isDaemon = true
                t.start()
                pumps.add(t)
            }
            pump(proc.inputStream)
            pump(proc.errorStream)

            val exitCode = AtomicInteger(-1)
            val waiter = Thread {
                try {
                    exitCode.set(proc.waitFor())
                } catch (_: Throwable) {
                }
            }
            waiter.isDaemon = true
            waiter.start()
            waiter.join(timeoutSeconds * 1000L)

            if (waiter.isAlive) {
                runCatching { proc.destroy() }
                pumps.forEach { it.join(300) }
                val partial = synchronized(buffer) { buffer.toString() }.trim()
                return ShellResult(124, partial, timedOut = true)
            }
            pumps.forEach { it.join(500) }
            val text = synchronized(buffer) { buffer.toString() }.trim()
            val code = exitCode.get()
            ShellResult(if (code < 0) 1 else code, text)
        } catch (t: Throwable) {
            var cause: Throwable = t
            while (cause is InvocationTargetException && cause.targetException != null) {
                cause = cause.targetException as Throwable
            }
            ShellResult(1, "${cause.javaClass.simpleName}: ${cause.message ?: "error"}")
        }
    }

    /** Like [run] but keeps stdout and stderr separate (used by the WebUI ksu bridge). */
    fun runCapture(
        script: String,
        env: Map<String, String> = emptyMap(),
        dir: String? = null,
        timeoutSeconds: Long = 60L,
        maxOutput: Int = 512_000,
        onStdout: ((String) -> Unit)? = null,
        onStderr: ((String) -> Unit)? = null
    ): ShellCapture {
        if (!isReady()) return ShellCapture(127, "", "Shizuku is not ready")
        return try {
            val proc = newProcess(script, env, dir)
            val outBuf = StringBuilder()
            val errBuf = StringBuilder()
            val pumps = ArrayList<Thread>(2)

            fun pump(stream: InputStream, sink: StringBuilder, cb: ((String) -> Unit)?) {
                val t = Thread {
                    try {
                        BufferedReader(InputStreamReader(stream)).use { reader ->
                            while (true) {
                                val line = reader.readLine() ?: break
                                synchronized(sink) {
                                    if (sink.length < maxOutput) sink.append(line).append('\n')
                                }
                                cb?.invoke(line)
                            }
                        }
                    } catch (_: Throwable) {
                    }
                }
                t.isDaemon = true
                t.start()
                pumps.add(t)
            }
            pump(proc.inputStream, outBuf, onStdout)
            pump(proc.errorStream, errBuf, onStderr)

            val exitCode = AtomicInteger(-1)
            val waiter = Thread {
                try {
                    exitCode.set(proc.waitFor())
                } catch (_: Throwable) {
                }
            }
            waiter.isDaemon = true
            waiter.start()
            waiter.join(timeoutSeconds * 1000L)

            if (waiter.isAlive) {
                runCatching { proc.destroy() }
                pumps.forEach { it.join(300) }
                return ShellCapture(
                    124,
                    synchronized(outBuf) { outBuf.toString() }.trim(),
                    synchronized(errBuf) { errBuf.toString() }.trim(),
                    timedOut = true
                )
            }
            pumps.forEach { it.join(500) }
            val code = exitCode.get()
            ShellCapture(
                if (code < 0) 1 else code,
                synchronized(outBuf) { outBuf.toString() }.trim(),
                synchronized(errBuf) { errBuf.toString() }.trim()
            )
        } catch (t: Throwable) {
            var cause: Throwable = t
            while (cause is InvocationTargetException && cause.targetException != null) {
                cause = cause.targetException as Throwable
            }
            ShellCapture(1, "", "${cause.javaClass.simpleName}: ${cause.message ?: "error"}")
        }
    }

    /**
     * Starts a command and returns immediately without waiting for it. Used for detached
     * plugin services (setsid + redirects inside the script keep the daemon alive).
     */
    fun spawn(
        script: String,
        env: Map<String, String> = emptyMap(),
        dir: String? = null
    ): Boolean {
        if (!isReady()) return false
        return try {
            newProcess(script, env, dir)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
