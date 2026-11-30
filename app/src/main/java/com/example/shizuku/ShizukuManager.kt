package com.example.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import rikka.shizuku.Shizuku

data class ShizukuConnectionState(
    val isShizukuAppInstalled: Boolean = false,
    val isBinderAlive: Boolean = false,
    val isPreV11: Boolean = false,
    val hasPermission: Boolean = false,
    val shouldShowRationale: Boolean = false,
    val isUserServiceBound: Boolean = false,
    val shizukuUid: Int? = null,
    val lastError: String? = null
)

data class ShellCommandResult(
    val command: String,
    val exitCode: Int,
    val output: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

class ShizukuManager(private val appContext: Context) {

    companion object {
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 1001
    }

    private val _state = MutableStateFlow(ShizukuConnectionState())
    val state: StateFlow<ShizukuConnectionState> = _state.asStateFlow()

    private val _userService = MutableStateFlow<IShizukuShellService?>(null)
    private val serviceMutex = Mutex()
    private var isBindRequested = false
    private var listenersRegistered = false

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName(BuildConfig.APPLICATION_ID, ShizukuShellUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("optimiz_shizuku")
        .tag("OptimizShellService")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service != null && service.isBinderAlive) {
                val aidl = IShizukuShellService.Stub.asInterface(service)
                _userService.value = aidl
                val uid = runCatching { aidl.uid }.getOrNull()
                _state.update {
                    it.copy(
                        isUserServiceBound = true,
                        shizukuUid = uid,
                        lastError = null
                    )
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            _userService.value = null
            isBindRequested = false
            _state.update {
                it.copy(
                    isUserServiceBound = false,
                    shizukuUid = null
                )
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _userService.value = null
        isBindRequested = false
        _state.update {
            it.copy(
                isBinderAlive = false,
                hasPermission = false,
                isUserServiceBound = false,
                shizukuUid = null
            )
        }
        refreshStatus()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                _state.update {
                    it.copy(
                        hasPermission = granted,
                        shouldShowRationale = if (!granted) safeShouldShowRationale() else false,
                        lastError = if (!granted) "Разрешение Shizuku отклонено пользователем" else null
                    )
                }
            }
        }

    fun registerListeners() {
        if (listenersRegistered) return
        listenersRegistered = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshStatus()
    }

    fun unregisterListeners() {
        if (!listenersRegistered) return
        listenersRegistered = false
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        }
        unbindService()
    }

    fun refreshStatus() {
        val installed = isPackageInstalled(SHIZUKU_PACKAGE)
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val preV11 = if (binderAlive) runCatching { Shizuku.isPreV11() }.getOrDefault(false) else false
        val granted = if (binderAlive && !preV11) {
            runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }
        val rationale = if (binderAlive && !preV11 && !granted) {
            safeShouldShowRationale()
        } else {
            false
        }

        _state.update {
            it.copy(
                isShizukuAppInstalled = installed,
                isBinderAlive = binderAlive,
                isPreV11 = preV11,
                hasPermission = granted,
                shouldShowRationale = rationale,
                isUserServiceBound = _userService.value?.asBinder()?.isBinderAlive == true
            )
        }
    }

    fun requestPermission(): Boolean {
        refreshStatus()
        val current = _state.value
        if (!current.isBinderAlive) {
            _state.update {
                it.copy(lastError = "Служба Shizuku не запущена. Откройте Shizuku и запустите сервис.")
            }
            return false
        }
        if (current.isPreV11) {
            _state.update {
                it.copy(lastError = "Требуется Shizuku версии v11 или выше.")
            }
            return false
        }
        if (current.hasPermission) return true

        return try {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            _state.update { it.copy(lastError = null) }
            true
        } catch (t: Throwable) {
            _state.update {
                it.copy(lastError = t.message ?: "Не удалось запросить разрешение Shizuku")
            }
            false
        }
    }

    fun openShizukuAppOrStore() {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(launchIntent)
        } else {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$SHIZUKU_PACKAGE")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(marketIntent) }
                .onFailure { runCatching { appContext.startActivity(webIntent) } }
        }
    }

    suspend fun executeCommands(commands: List<String>): Result<List<ShellCommandResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val service = ensureUserService()
                commands.map { cmd ->
                    val raw = service.runCommand(cmd).orEmpty()
                    parseCommandResult(cmd, raw)
                }
            }
        }

    private suspend fun ensureUserService(): IShizukuShellService {
        return serviceMutex.withLock {
            val current = _userService.value
            if (current != null && current.asBinder().isBinderAlive) {
                return@withLock current
            }

            if (!Shizuku.pingBinder()) {
                throw IllegalStateException("Служба Shizuku не активна")
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                throw IllegalStateException("Нет разрешения Shizuku")
            }

            if (!isBindRequested) {
                isBindRequested = true
                Shizuku.bindUserService(userServiceArgs, serviceConnection)
            }

            try {
                withTimeout(6_000L) {
                    _userService.filterNotNull().first()
                }
            } catch (t: Throwable) {
                isBindRequested = false
                throw IllegalStateException("Не удалось подключить сервис Shizuku: ${t.message}", t)
            }
        }
    }

    private fun unbindService() {
        if (isBindRequested || _userService.value != null) {
            runCatching {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            }
            isBindRequested = false
            _userService.value = null
        }
    }

    private fun parseCommandResult(command: String, raw: String): ShellCommandResult {
        val lines = raw.split('\n', limit = 2)
        val firstLine = lines.firstOrNull().orEmpty()
        val exitCode = if (firstLine.startsWith("EXIT:")) {
            firstLine.removePrefix("EXIT:").toIntOrNull() ?: -1
        } else {
            -1
        }
        val body = lines.getOrNull(1).orEmpty().trim()
        return ShellCommandResult(command = command, exitCode = exitCode, output = body)
    }

    private fun safeShouldShowRationale(): Boolean {
        return runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            appContext.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }
}
