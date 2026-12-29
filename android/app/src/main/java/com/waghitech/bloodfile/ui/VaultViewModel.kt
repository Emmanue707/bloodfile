package com.waghitech.bloodfile.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waghitech.bloodfile.vault.ROOT_ENTRY_ID
import com.waghitech.bloodfile.vault.VaultEntry
import com.waghitech.bloodfile.vault.VaultRepository
import com.waghitech.bloodfile.vault.VaultStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Breadcrumb(val id: Long, val name: String)

class VaultViewModel(app: Application) : AndroidViewModel(app) {
    private val _stats = MutableStateFlow<VaultStats?>(null)
    val stats: StateFlow<VaultStats?> = _stats.asStateFlow()

    private val _entries = MutableStateFlow<List<VaultEntry>>(emptyList())
    val entries: StateFlow<List<VaultEntry>> = _entries.asStateFlow()

    private val _breadcrumbs = MutableStateFlow(listOf(Breadcrumb(ROOT_ENTRY_ID, "Vault")))
    val breadcrumbs: StateFlow<List<Breadcrumb>> = _breadcrumbs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var currentFolderId: Long = ROOT_ENTRY_ID

    init {
        refresh()
    }

    fun refresh() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                VaultRepository.ensureOpen(ctx)
                val q = _searchQuery.value.trim()
                val list = if (q.isEmpty()) {
                    VaultRepository.listChildren(ctx, currentFolderId)
                } else {
                    VaultRepository.search(ctx, ROOT_ENTRY_ID, q)
                }
                val st = VaultRepository.stats(ctx)
                withContext(Dispatchers.Main) {
                    _entries.value = list.sortedWith(compareBy({ !it.isDir }, { it.name.lowercase() }))
                    _stats.value = st
                }
            }
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
        refresh()
    }

    fun openFolder(entry: VaultEntry) {
        if (!entry.isDir) return
        currentFolderId = entry.id
        _breadcrumbs.value = _breadcrumbs.value + Breadcrumb(entry.id, entry.name)
        _searchQuery.value = ""
        refresh()
    }

    fun navigateToBreadcrumb(index: Int) {
        val crumbs = _breadcrumbs.value
        if (index < 0 || index >= crumbs.size) return
        currentFolderId = crumbs[index].id
        _breadcrumbs.value = crumbs.take(index + 1)
        _searchQuery.value = ""
        refresh()
    }

    fun navigateUp(): Boolean {
        if (_breadcrumbs.value.size <= 1) return false
        navigateToBreadcrumb(_breadcrumbs.value.lastIndex - 1)
        return true
    }

    fun currentParentId(): Long = currentFolderId
}