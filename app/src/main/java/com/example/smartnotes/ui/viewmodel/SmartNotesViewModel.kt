package com.example.smartnotes.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.smartnotes.SmartNotesApplication
import com.example.smartnotes.data.local.entity.CategoryEntity
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import com.example.smartnotes.data.local.model.NoteWithDetails
import com.example.smartnotes.data.preferences.SortOrder
import com.example.smartnotes.data.preferences.ThemeMode
import com.example.smartnotes.data.preferences.UserSettings
import com.example.smartnotes.util.ExportHelper
import com.example.smartnotes.util.ImageStorageHelper
import com.example.smartnotes.worker.ReminderWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SmartNotesViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartNotesApplication
    private val repository = app.repository
    private val settingsDataStore = app.settingsDataStore

    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allActiveNotes: StateFlow<List<NoteWithDetails>> = repository.observeActiveNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredActiveNotes: StateFlow<List<NoteWithDetails>> = combine(
        repository.observeActiveNotes(),
        _selectedCategoryId,
        settings
    ) { notes, categoryId, userSettings ->
        val filtered = if (categoryId == null) {
            notes
        } else {
            notes.filter { it.note.categoryId == categoryId }
        }
        sortNotes(filtered, userSettings.sortOrder)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedNotes: StateFlow<List<NoteWithDetails>> = repository.observeArchivedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val checklistNotes: StateFlow<List<NoteWithDetails>> = combine(
        repository.observeChecklistNotes(),
        settings
    ) { notes, userSettings ->
        sortNotes(notes, userSettings.sortOrder)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchResults: StateFlow<List<NoteWithDetails>> = _searchQuery
        .flatMapLatest { query ->
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                flowOf(emptyList())
            } else {
                repository.searchActiveNotes(trimmed)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
    }

    fun selectCategory(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    suspend fun getNoteById(noteId: Long): NoteWithDetails? {
        return repository.getNoteById(noteId)
    }

    fun saveNote(
        existingId: Long,
        existingCreatedAt: Long?,
        title: String,
        content: String,
        categoryId: Long?,
        isPinned: Boolean,
        isArchived: Boolean,
        imagePath: String?,
        reminderTime: Long?,
        isChecklist: Boolean,
        checklistItems: List<ChecklistItemEntity>,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cleanedItems = checklistItems.filter { it.text.isNotBlank() }
            val noteEntity = NoteEntity(
                id = existingId,
                title = title.trim().ifBlank { if (isChecklist) "Новый чек-лист" else "Без названия" },
                content = content.trim(),
                categoryId = categoryId,
                createdAt = existingCreatedAt ?: now,
                updatedAt = now,
                isPinned = if (isArchived) false else isPinned,
                isArchived = isArchived,
                imagePath = imagePath,
                reminderTime = reminderTime,
                isChecklist = isChecklist || cleanedItems.isNotEmpty()
            )
            val savedId = repository.saveNote(noteEntity, cleanedItems)

            if (reminderTime != null && reminderTime > System.currentTimeMillis() && !isArchived) {
                ReminderWorker.schedule(
                    context = app,
                    noteId = savedId,
                    title = noteEntity.title,
                    content = noteEntity.content,
                    triggerAtMillis = reminderTime
                )
            } else {
                ReminderWorker.cancel(app, savedId)
            }

            onSaved(savedId)
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            ReminderWorker.cancel(app, note.id)
            ImageStorageHelper.deleteStoredImage(note.imagePath)
            repository.deleteNoteById(note.id)
        }
    }

    fun togglePin(note: NoteEntity) {
        viewModelScope.launch {
            repository.togglePin(note.id, note.isPinned)
        }
    }

    fun setArchived(note: NoteEntity, archived: Boolean) {
        viewModelScope.launch {
            if (archived) {
                ReminderWorker.cancel(app, note.id)
            }
            repository.setArchived(note.id, archived)
        }
    }

    fun toggleChecklistItem(itemId: Long, checked: Boolean) {
        viewModelScope.launch {
            repository.setChecklistItemChecked(itemId, checked)
        }
    }

    fun addCategory(name: String, colorHex: Long) {
        viewModelScope.launch {
            repository.addCategory(name, colorHex)
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (_selectedCategoryId.value == category.id) {
                _selectedCategoryId.value = null
            }
            repository.deleteCategory(category)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode)
        }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch {
            settingsDataStore.setSortOrder(order)
        }
    }

    suspend fun buildAllNotesExportText(): String {
        val all = repository.getAllNotesSnapshot()
        return ExportHelper.formatAllNotes(all)
    }

    companion object {
        fun sortNotes(
            notes: List<NoteWithDetails>,
            sortOrder: SortOrder
        ): List<NoteWithDetails> {
            return when (sortOrder) {
                SortOrder.UPDATED_DESC -> notes.sortedWith(
                    compareByDescending<NoteWithDetails> { it.note.isPinned }
                        .thenByDescending { it.note.updatedAt }
                )
                SortOrder.CREATED_DESC -> notes.sortedWith(
                    compareByDescending<NoteWithDetails> { it.note.isPinned }
                        .thenByDescending { it.note.createdAt }
                )
                SortOrder.TITLE_ASC -> notes.sortedWith(
                    compareByDescending<NoteWithDetails> { it.note.isPinned }
                        .thenBy { it.note.title.lowercase() }
                )
            }
        }

        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SmartNotesViewModel(application) as T
                }
            }
        }
    }
}
