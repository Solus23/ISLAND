package com.example.dynamicisland.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import com.example.dynamicisland.shizuku.IShizukuShellService
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

enum class ShizukuStatus {
    NOT_INSTALLED,
    STOPPED,
    PERMISSION_REQUIRED,
    READY
}

data class ShizukuSnapshot(
    val status: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val isInstalled: Boolean = false,
    val isBinderAlive: Boolean = false,
    val isAuthorized: Boolean = false,
    val serverUid: Int = -1,
    val serverVersion: Int = -1,
    val isRunningUnlock: Boolean = false,
    val lastResultSummary: String? = null,
    val lastLogLines: List<String> = emptyList()
) {
    val modeLabel: String
        get() = when (serverUid) {
            0 -> "Root (UID 0)"
            2000 -> "ADB Shell (UID 2000)"
            else -> if (isBinderAlive) "Connected" else "Inactive"
        }
}

/**
 * Manages real Shizuku binder detection, permission authorization, and one-tap
 * privileged unlock execution via [ShizukuShellUserService].
 */
class ShizukuManager(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 4201
        private const val BIND_TIMEOUT_MS = 10_000L
    }

    private val _state = MutableStateFlow(ShizukuSnapshot())
    val state: StateFlow<ShizukuSnapshot> = _state.asStateFlow()

    private var listenersRegistered = false
    private var onPermissionChangedCallback: ((Boolean) -> Unit)? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refresh()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        refresh()
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            refresh()
            onPermissionChangedCallback?.invoke(granted)
        }
    }

    fun start(onPermissionChanged: ((Boolean) -> Unit)? = null) {
        onPermissionChangedCallback = onPermissionChanged
        if (!listenersRegistered) {
            listenersRegistered = true
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permissionResultListener)
            }
        }
        refresh()
    }

    fun stop() {
        if (listenersRegistered) {
            listenersRegistered = false
            runCatching {
                Shizuku.removeBinderReceivedListener(binderReceivedListener)
                Shizuku.removeBinderDeadListener(binderDeadListener)
                Shizuku.removeRequestPermissionResultListener(permissionResultListener)
            }
        }
        onPermissionChangedCallback = null
    }

    fun refresh(): ShizukuSnapshot {
        val installed = isShizukuInstalled()
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val authorized = if (binderAlive) {
            runCatching {
                !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }
        val uid = if (binderAlive) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1
        val version = if (binderAlive) runCatching { Shizuku.getVersion() }.getOrDefault(-1) else -1

        val status = when {
            !installed && !binderAlive -> ShizukuStatus.NOT_INSTALLED
            !binderAlive -> ShizukuStatus.STOPPED
            !authorized -> ShizukuStatus.PERMISSION_REQUIRED
            else -> ShizukuStatus.READY
        }

        val current = _state.value
        val updated = current.copy(
            status = status,
            isInstalled = installed || binderAlive,
            isBinderAlive = binderAlive,
            isAuthorized = authorized,
            serverUid = uid,
            serverVersion = version
        )
        _state.value = updated
        return updated
    }

    fun isShizukuInstalled(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun createOpenShizukuIntent(): Intent? {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
    }

    /**
     * Requests Shizuku permission via the official Shizuku popup dialog.
     * Returns true if the request was dispatched (or already granted).
     */
    fun requestPermission(): Boolean {
        val snap = refresh()
        if (!snap.isBinderAlive) return false
        if (snap.isAuthorized) {
            onPermissionChangedCallback?.invoke(true)
            return true
        }
        return runCatching {
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                _state.value = _state.value.copy(
                    lastResultSummary = "Open Shizuku → Authorized apps → enable Dynamic Island."
                )
            }
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            true
        }.getOrDefault(false)
    }

    /**
     * Binds [ShizukuShellUserService] on demand, executes all unlock commands for this app
     * under Shizuku's UID 2000 shell (or root), captures per-command output, and unbinds cleanly.
     */
    suspend fun executeUnlockCommands(commands: List<AdbCommandItem>): Result<List<String>> {
        val snap = refresh()
        if (!snap.isBinderAlive) {
            val msg = "Shizuku is not running. Start Shizuku first, then tap Refresh."
            _state.value = _state.value.copy(lastResultSummary = msg, lastLogLines = emptyList())
            return Result.failure(IllegalStateException(msg))
        }
        if (!snap.isAuthorized) {
            val msg = "Tap 'Authorize Shizuku' first and allow permission in the popup."
            _state.value = _state.value.copy(lastResultSummary = msg, lastLogLines = emptyList())
            return Result.failure(SecurityException(msg))
        }

        _state.value = _state.value.copy(
            isRunningUnlock = true,
            lastResultSummary = "Connecting to Shizuku shell…",
            lastLogLines = emptyList()
        )

        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_unlock")
            .debuggable(false)
            .version(1)

        var activeConnection: ServiceConnection? = null
        return try {
            val bound = withTimeoutOrNull(BIND_TIMEOUT_MS) {
                suspendCancellableCoroutine<Pair<IShizukuShellService, ServiceConnection>> { cont ->
                    val conn = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                            if (service == null || !service.pingBinder()) {
                                cont.resumeWith(Result.failure(IllegalStateException("Shizuku returned an invalid binder.")))
                                return
                            }
                            val iface = IShizukuShellService.Stub.asInterface(service)
                            if (cont.isActive) cont.resume(iface to this)
                        }

                        override fun onServiceDisconnected(name: ComponentName?) {
                            if (cont.isActive) {
                                cont.resumeWith(Result.failure(IllegalStateException("Shizuku service disconnected.")))
                            }
                        }
                    }
                    activeConnection = conn
                    runCatching {
                        Shizuku.bindUserService(args, conn)
                    }.onFailure { err ->
                        if (cont.isActive) cont.resumeWith(Result.failure(err))
                    }
                    cont.invokeOnCancellation {
                        runCatching { Shizuku.unbindUserService(args, conn, true) }
                    }
                }
            } ?: error("Timed out waiting for Shizuku service. Try restarting Shizuku and retry.")

            val (service, conn) = bound
            activeConnection = conn

            var okCount = 0
            val logs = withContext(Dispatchers.IO) {
                commands.map { item ->
                    val raw = runCatching { service.executeCommand(item.shellCommand) }
                        .getOrElse { "EXIT=1\n${it.message ?: "Remote error"}" }
                    val firstLine = raw.lineSequence().firstOrNull().orEmpty()
                    val exitCode = firstLine.removePrefix("EXIT=").toIntOrNull() ?: 1
                    val detail = raw.lineSequence().drop(1).joinToString(" ").trim()
                    if (exitCode == 0) {
                        okCount++
                        "OK: ${item.title}"
                    } else {
                        val suffix = if (detail.isNotBlank()) " — $detail" else " (code $exitCode)"
                        "Note: ${item.title}$suffix"
                    }
                }
            }

            val summary = "$okCount/${commands.size} unlock commands applied via Shizuku."
            _state.value = _state.value.copy(
                isRunningUnlock = false,
                lastResultSummary = summary,
                lastLogLines = logs
            )
            Result.success(logs)
        } catch (t: Throwable) {
            val msg = t.message ?: "Shizuku execution failed."
            _state.value = _state.value.copy(
                isRunningUnlock = false,
                lastResultSummary = msg,
                lastLogLines = listOf("Error: $msg")
            )
            Result.failure(t)
        } finally {
            activeConnection?.let { conn ->
                runCatching { Shizuku.unbindUserService(args, conn, true) }
            }
            refresh()
        }
    }
}
