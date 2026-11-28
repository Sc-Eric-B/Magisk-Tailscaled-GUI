package top.cenmin.tailcontrol.core.manager
import javax.inject.Inject
import javax.inject.Singleton
/** Routing is exclusively managed by the integrated module. */
@Singleton
class AltRepoRouteManager @Inject constructor() {
    data class SyncResult(val ok: Boolean, val message: String = "", val routes: List<String> = emptyList())
    private fun unsupported() = SyncResult(false, "路由由完整模块管理 / Routing is managed by the integrated module")
    suspend fun syncRoutes(): SyncResult = unsupported()
    suspend fun restoreBackup(): SyncResult = unsupported()
    suspend fun removeRoutes(): SyncResult = unsupported()
    suspend fun hasBackup(): Boolean = false
}
