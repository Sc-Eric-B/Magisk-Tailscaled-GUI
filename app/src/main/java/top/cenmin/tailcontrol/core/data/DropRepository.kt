package top.cenmin.tailcontrol.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import top.cenmin.tailcontrol.core.model.ConflictBehavior
import top.cenmin.tailcontrol.core.shell.RootShell
import top.cenmin.tailcontrol.core.shell.IntegratedModule
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DropRepository @Inject constructor(
    private val shell: RootShell,
    private val prefs: PreferencesRepository,
) {
    private val _output = MutableStateFlow("")
    val output: StateFlow<String> = _output.asStateFlow()

    fun appendLog(line: String) {
        val cur = _output.value
        _output.value = if (cur.isBlank()) line else "$cur\n$line"
    }

    fun resetLog() {
        _output.value = ""
    }

    suspend fun isProcessAlive(pid: Int): Boolean {
        return shell.exec("kill -0 $pid").ok
    }

    suspend fun startFileGet(path: String, behavior: ConflictBehavior): Int? {
        if (!shell.exec("${IntegratedModule.CLI} file --help").ok) {
            appendLog("This module CLI does not support TailDrop.")
            return null
        }
        stopFileGet()
        val cmd = "nohup ${IntegratedModule.CLI} file get --conflict=${behavior.cliValue} --loop ${IntegratedModule.quote(path)} </dev/null >/dev/null 2>&1 & echo \$!"
        val pid = shell.execText(cmd).trim().toIntOrNull() ?: return null
        prefs.rememberDropRuntime(path, behavior, pid)
        return pid
    }

    suspend fun stopFileGet() {
        val (_, _, pid) = prefs.loadDropRuntime()
        if (pid != null && pid > 0) {
            shell.exec("[ \"\$(readlink /proc/$pid/exe)\" = ${IntegratedModule.DIR}/bin/tailscale ] && tr '\\000' ' ' </proc/$pid/cmdline | grep -q ' file get ' && kill $pid")
        }
        prefs.clearDropPid()
    }
}
