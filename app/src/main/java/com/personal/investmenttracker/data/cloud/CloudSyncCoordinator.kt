package com.personal.investmenttracker.data.cloud

import com.personal.investmenttracker.data.repository.PortfolioBackupRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CloudSyncCoordinator(
    private val backupRepository: PortfolioBackupRepository,
    private val cloudRepository: CloudPortfolioRepository,
    private val syncPreferences: SyncPreferences,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pushMutex = Mutex()
    private var pushJob: Job? = null
    private var listener: ListenerRegistration? = null

    fun onUserSignedIn() {
        scope.launch {
            pullIfRemoteNewer()
            startListening()
        }
    }

    fun onUserSignedOut() {
        stopListening()
        syncPreferences.clear()
    }

    fun schedulePushAfterLocalChange() {
        if (FirebaseAuth.getInstance().currentUser == null) return
        pushJob?.cancel()
        pushJob = scope.launch {
            delay(PUSH_DEBOUNCE_MS)
            pushToCloud()
        }
    }

    suspend fun pullIfRemoteNewer(): Result<Unit> = runCatching {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@runCatching
        val remote = cloudRepository.fetch(uid) ?: return@runCatching
        if (remote.updatedAtEpochMillis > syncPreferences.lastCloudUpdatedAtEpochMillis) {
            applyRemote(remote)
        }
    }

    private suspend fun pushToCloud() = pushMutex.withLock {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@withLock
        val updatedAt = System.currentTimeMillis()
        val json = backupRepository.exportJson()
        cloudRepository.upload(uid, json, updatedAt)
        syncPreferences.lastLocalPushUpdatedAtEpochMillis = updatedAt
        syncPreferences.lastCloudUpdatedAtEpochMillis = updatedAt
    }

    private fun startListening() {
        stopListening()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        listener = cloudRepository.listen(uid) { remote ->
            if (remote == null) return@listen
            scope.launch {
                val lastPush = syncPreferences.lastLocalPushUpdatedAtEpochMillis
                if (remote.updatedAtEpochMillis <= syncPreferences.lastCloudUpdatedAtEpochMillis) return@launch
                if (kotlin.math.abs(remote.updatedAtEpochMillis - lastPush) < PUSH_ECHO_TOLERANCE_MS) return@launch
                applyRemote(remote)
            }
        }
    }

    private suspend fun applyRemote(remote: CloudPortfolioSnapshot) {
        backupRepository.importJson(remote.payloadJson).getOrThrow()
        syncPreferences.lastCloudUpdatedAtEpochMillis = remote.updatedAtEpochMillis
    }

    private fun stopListening() {
        listener?.remove()
        listener = null
    }

    companion object {
        private const val PUSH_DEBOUNCE_MS = 2_000L
        private const val PUSH_ECHO_TOLERANCE_MS = 1_500L
    }
}