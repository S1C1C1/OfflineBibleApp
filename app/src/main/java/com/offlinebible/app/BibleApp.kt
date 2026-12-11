package com.offlinebible.app

import android.app.Application
import com.offlinebible.app.data.BibleRepository
import com.offlinebible.app.data.SettingsStore
import com.offlinebible.app.data.StudyRepository
import com.offlinebible.app.data.TranslationInstaller
import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.esv.EsvClient
import com.offlinebible.app.data.remote.CatalogTranslation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface InstallState {
    data class Running(val progress: Float) : InstallState
    data class Failed(val message: String) : InstallState
}

/** Dependencies shared by the whole app. */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob())
    val db = BibleDatabase.create(app)
    val settings = SettingsStore(app)
    val bible = BibleRepository(db, settings, EsvClient())
    val study = StudyRepository(db)
    private val installer = TranslationInstaller(db)

    private val _installs = MutableStateFlow<Map<String, InstallState>>(emptyMap())
    /** Downloads in progress or failed, by translation id. Survives leaving the screen. */
    val installs: StateFlow<Map<String, InstallState>> = _installs.asStateFlow()
    private val jobs = mutableMapOf<String, Job>()

    init {
        scope.launch { bible.cleanUpInterruptedInstalls() }
    }

    fun install(t: CatalogTranslation) {
        if (jobs[t.id]?.isActive == true) return
        _installs.update { it + (t.id to InstallState.Running(0f)) }
        jobs[t.id] = scope.launch {
            try {
                installer.install(t) { p -> _installs.update { it + (t.id to InstallState.Running(p)) } }
                _installs.update { it - t.id }
                if (settings.current.translationId.isBlank()) settings.update { it.copy(translationId = t.id) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                _installs.update { it - t.id }
                withContext(NonCancellable) { bible.cleanUpInterruptedInstalls() }
                throw e
            } catch (e: Exception) {
                _installs.update { it + (t.id to InstallState.Failed(e.message ?: "Download failed")) }
                bible.cleanUpInterruptedInstalls()
            }
        }
    }

    fun cancelInstall(id: String) { jobs[id]?.cancel() }
    fun dismissInstallError(id: String) = _installs.update { it - id }
}

class BibleApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
