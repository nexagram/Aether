package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AetherCloudRepository
import com.example.data.model.BrowserSettings
import com.example.data.model.HandoffTabDoc
import com.example.data.model.LocalVaultEntry
import com.example.data.model.SpaceId
import com.example.data.model.SyncedBookmarkDoc
import com.example.data.model.SyncedScriptDoc
import com.example.data.model.VaultEntryDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SyncState<out T> {
    data object Loading : SyncState<Nothing>
    data class Ready<T>(val items: T) : SyncState<T>
    data class Error(val message: String) : SyncState<Nothing>
}

/**
 * Auth-scoped cloud sync ViewModel instantiated ONLY when signed in via key(uid).
 * Implements two-tier CancellationException unwrapping for every Firestore snapshot stream.
 */
class AetherCloudViewModel(
    private val userId: String,
    private val repository: AetherCloudRepository,
) : ViewModel() {

    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.toSyncState(): StateFlow<SyncState<List<T>>> =
        map<List<T>, SyncState<List<T>>> { SyncState.Ready(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(SyncState.Error(root.message ?: "Ошибка синхронизации"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = SyncState.Loading,
            )

    val cloudVault: StateFlow<SyncState<List<VaultEntryDoc>>> = repository.observeVault().toSyncState()
    val handoffTabs: StateFlow<SyncState<List<HandoffTabDoc>>> = repository.observeHandoff().toSyncState()
    val cloudBookmarks: StateFlow<SyncState<List<SyncedBookmarkDoc>>> = repository.observeBookmarks().toSyncState()
    val cloudScripts: StateFlow<SyncState<List<SyncedScriptDoc>>> = repository.observeScripts().toSyncState()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun syncProfile(settings: BrowserSettings, displayName: String?) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            val res = repository.syncProfile(settings, displayName)
            _syncMessage.value = if (res.isSuccess) "Настройки синхронизированы" else res.exceptionOrNull()?.message
        }
    }

    fun uploadVaultEntry(entry: LocalVaultEntry) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            val res = repository.upsertVaultEntry(entry)
            if (res.isFailure) {
                _syncMessage.value = res.exceptionOrNull()?.message ?: "Не удалось синхронизировать запись сейфа"
            }
        }
    }

    fun deleteVaultEntry(entryId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.deleteVaultEntry(entryId)
        }
    }

    fun pushHandoff(title: String, url: String, spaceId: SpaceId, tvMode: Boolean) {
        if (userId.isBlank() || url.isBlank()) return
        viewModelScope.launch {
            val res = repository.pushHandoffTab(title, url, spaceId, tvMode)
            _syncMessage.value = if (res.isSuccess) "Вкладка отправлена в Handoff" else res.exceptionOrNull()?.message
        }
    }

    fun deleteHandoff(tabId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.deleteHandoffTab(tabId)
        }
    }

    fun uploadBookmark(id: String, title: String, url: String, spaceId: SpaceId) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.saveBookmark(id, title, url, spaceId)
        }
    }

    fun uploadScript(id: String, name: String, matchHost: String, code: String, enabled: Boolean) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repository.saveScript(id, name, matchHost, code, enabled)
        }
    }
}
