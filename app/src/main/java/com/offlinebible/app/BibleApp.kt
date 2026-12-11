package com.offlinebible.app

import android.app.Application
import com.offlinebible.app.data.BibleRepository
import com.offlinebible.app.data.SettingsStore
import com.offlinebible.app.data.StudyRepository
import com.offlinebible.app.data.TranslationInstaller
import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.db.StudyDataMover
import com.offlinebible.app.data.db.StudyDatabase
import kotlinx.coroutines.CoroutineExceptionHandler
import com.offlinebible.app.data.esv.EsvClient
import com.offlinebible.app.data.remote.CatalogTranslation
import com.offlinebible.app.data.remote.Http
import kotlinx.coroutines.sync.withPermit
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
class AppContainer(private val app: Application) {
    /**
     * App-wide work (downloads, deletes, start-up clean-up). The handler keeps a failure in one
     * of these from crashing the app; each job reports its own errors where the user can see them.
     */
    val scope = CoroutineScope(SupervisorJob() + CoroutineExceptionHandler { _, e ->
        android.util.Log.e("OfflineBible", "Background task failed", e)
    })
    val db = BibleDatabase.create(app)
    val studyDb = StudyDatabase.create(app)
    val settings = SettingsStore(app)
    val bible = BibleRepository(db, settings, EsvClient())
    val study = StudyRepository(studyDb)
    private val installer = TranslationInstaller(db, app.getDatabasePath(BibleDatabase.DB_NAME))

    /** Download sizes of catalog translations, looked up once each and kept while the app runs. */
    private val downloadSizes = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val sizeLookups = kotlinx.coroutines.sync.Semaphore(4)

    suspend fun downloadSize(t: CatalogTranslation): Long? {
        downloadSizes[t.id]?.let { return it }
        return sizeLookups.withPermit {
            withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { Http.contentLength(t.completeUrl) }.getOrNull() }
        }?.also { downloadSizes[t.id] = it }
    }

    /** Free space where the database lives. */
    fun freeBytes(): Long = app.getDatabasePath(BibleDatabase.DB_NAME).parentFile?.usableSpace ?: app.filesDir.usableSpace

    private val _deleting = MutableStateFlow<Set<String>>(emptySet())
    val deleting: StateFlow<Set<String>> = _deleting.asStateFlow()

    /** Deletes in the app scope so the clean-up finishes even if the screen is closed. */
    fun deleteTranslation(id: String) {
        _deleting.update { it + id }
        scope.launch {
            try { bible.deleteTranslation(id) } finally { _deleting.update { it - id } }
        }
    }

    private val _installs = MutableStateFlow<Map<String, InstallState>>(emptyMap())
    /** Downloads in progress or failed, by translation id. Survives leaving the screen. */
    val installs: StateFlow<Map<String, InstallState>> = _installs.asStateFlow()
    private val jobs = mutableMapOf<String, Job>()

    init {
        scope.launch {
            runCatching { StudyDataMover(db, studyDb).run() }
                .onFailure { android.util.Log.e("OfflineBible", "Moving study data failed", it) }
            bible.cleanUpInterruptedInstalls()
            // v0.1.0 deleted translations without compacting, so their space was never freed. Do it once.
            val prefs = app.getSharedPreferences("maintenance", android.content.Context.MODE_PRIVATE)
            if (!prefs.getBoolean("compacted_v2", false)) {
                runCatching { bible.compact() }
                prefs.edit().putBoolean("compacted_v2", true).apply()
            }
        }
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
