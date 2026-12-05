package com.imryuma.picocontrolcenter.core

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException

/** One persistent shell process; commands are serialized and return combined stdout/stderr. */
private class Session(private val binary: String) {
    private var proc: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    /** Returns null when the shell could not be started or closed right away (e.g. su refused). */
    @Synchronized
    fun run(cmd: String): String? {
        repeat(2) { attempt ->
            val fresh = proc?.isAlive != true
            try {
                ensure() ?: return null
                val marker = "__PT_END_${System.nanoTime()}__"
                writer!!.apply {
                    write(cmd)
                    write("\necho $marker\n")
                    flush()
                }
                val sb = StringBuilder()
                while (true) {
                    val line = reader!!.readLine() ?: throw IOException("shell closed")
                    if (line == marker) break
                    sb.append(line).append('\n')
                }
                return sb.toString()
            } catch (e: Exception) {
                close()
                // A brand-new process that closes immediately means it was refused.
                if (fresh && attempt == 0) return null
            }
        }
        return null
    }

    private fun ensure(): Process? {
        proc?.let { if (it.isAlive) return it }
        return try {
            val p = ProcessBuilder(binary).redirectErrorStream(true).start()
            proc = p
            writer = p.outputStream.bufferedWriter()
            reader = p.inputStream.bufferedReader()
            p
        } catch (e: IOException) {
            null
        }
    }

    @Synchronized
    fun close() {
        try {
            writer?.close()
        } catch (_: Exception) {
        }
        try {
            proc?.destroy()
        } catch (_: Exception) {
        }
        proc = null
        writer = null
        reader = null
    }
}

/**
 * Runs commands as root when superuser access is available (Magisk), otherwise as the app user.
 * Many PICO tools (such as the display MCU client) also work without root.
 */
object Shell {
    private val root = Session("su")
    private val user = Session("sh")

    /** Set once su is missing or refused, so we never spam the superuser prompt. Cleared by [reset]. */
    @Volatile
    private var rootUnavailable = false

    fun run(cmd: String): String {
        if (!rootUnavailable) {
            root.run(cmd)?.let { return it }
            rootUnavailable = true
        }
        return user.run(cmd) ?: ""
    }

    fun hasRoot(): Boolean = !rootUnavailable && run("id").contains("uid=0")

    fun reset() {
        root.close()
        rootUnavailable = false
    }
}
