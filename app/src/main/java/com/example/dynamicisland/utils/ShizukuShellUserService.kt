package com.example.dynamicisland.utils

import android.content.Context
import androidx.annotation.Keep
import com.example.dynamicisland.shizuku.IShizukuShellService
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Shizuku UserService running in an isolated shell/root process (UID 2000 or UID 0).
 * Launched on-demand via Shizuku.bindUserService() and destroyed immediately after executing commands.
 */
@Keep
class ShizukuShellUserService : IShizukuShellService.Stub {

    @Keep
    constructor() : super()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    override fun executeCommand(command: String?): String {
        if (command.isNullOrBlank()) return "EXIT=1\nEmpty command"
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readText().trim()
            }
            val exitCode = process.waitFor()
            if (output.isEmpty()) "EXIT=$exitCode" else "EXIT=$exitCode\n$output"
        } catch (t: Throwable) {
            "EXIT=1\n${t.message ?: t.javaClass.simpleName}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
