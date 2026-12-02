package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ConversationEntity
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = VaultRepository.getInstance(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _archiveSearchQuery = MutableStateFlow("")
    val archiveSearchQuery: StateFlow<String> = _archiveSearchQuery.asStateFlow()

    val activeConversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { q -> repository.observeConversations(archived = false, query = q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedConversations: StateFlow<List<ConversationEntity>> = _archiveSearchQuery
        .flatMapLatest { q -> repository.observeConversations(archived = true, query = q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedCount: StateFlow<Int> = repository.observeArchivedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onArchiveSearchQueryChange(query: String) {
        _archiveSearchQuery.value = query
    }

    fun createConversation(title: String, accentColorArgb: Long, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.createConversation(title, accentColorArgb)
            onCreated(id)
        }
    }

    fun renameConversation(id: String, newTitle: String) {
        viewModelScope.launch { repository.renameConversation(id, newTitle) }
    }

    fun togglePin(conversation: ConversationEntity) {
        viewModelScope.launch { repository.setPinned(conversation.id, !conversation.isPinned) }
    }

    fun setArchived(id: String, archived: Boolean) {
        viewModelScope.launch { repository.setArchived(id, archived) }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch { repository.deleteConversation(id) }
    }
}
