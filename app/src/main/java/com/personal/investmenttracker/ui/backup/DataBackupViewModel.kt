package com.personal.investmenttracker.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.investmenttracker.data.cloud.CloudSyncCoordinator
import com.personal.investmenttracker.data.repository.PortfolioBackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DataBackupUiState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null,
)

class DataBackupViewModel(
    private val backupRepository: PortfolioBackupRepository,
    private val cloudSyncCoordinator: CloudSyncCoordinator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataBackupUiState())
    val uiState: StateFlow<DataBackupUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(message = null, errorMessage = null) }
    }

    fun syncToCloudNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                cloudSyncCoordinator.schedulePushAfterLocalChange()
                kotlinx.coroutines.delay(2_500)
                _uiState.update {
                    it.copy(isBusy = false, message = "Cloud sync queued. Other signed-in devices update automatically.")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = e.message ?: "Cloud sync failed.")
                }
            }
        }
    }

    fun pullFromCloudNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                cloudSyncCoordinator.pullIfRemoteNewer().getOrThrow()
                _uiState.update {
                    it.copy(isBusy = false, message = "Checked cloud. Latest data is on this device.")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = e.message ?: "Could not pull from cloud.")
                }
            }
        }
    }

    fun exportTo(uriString: String, writeContent: suspend (String, String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                val json = backupRepository.exportJson()
                writeContent(uriString, json)
                _uiState.update {
                    it.copy(isBusy = false, message = "Export saved. Keep this file safe for restoring on a new phone.")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = e.message ?: "Export failed.")
                }
            }
        }
    }

    fun importFrom(uriString: String, readContent: suspend (String) -> String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null, errorMessage = null) }
            try {
                val json = readContent(uriString)
                backupRepository.importJson(json).getOrThrow()
                cloudSyncCoordinator.schedulePushAfterLocalChange()
                _uiState.update {
                    it.copy(isBusy = false, message = "Import complete. Your portfolio data is restored on this device.")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = e.message ?: "Import failed.")
                }
            }
        }
    }
}