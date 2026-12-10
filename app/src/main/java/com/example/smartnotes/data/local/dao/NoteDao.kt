package com.example.smartnotes.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import com.example.smartnotes.data.local.model.NoteWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isArchived = 0
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeActiveNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isArchived = 1
        ORDER BY updatedAt DESC
        """
    )
    fun observeArchivedNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isArchived = 0 AND isChecklist = 1
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeChecklistNotes(): Flow<List<NoteWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isArchived = 0
          AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun searchActiveNotes(query: String): Flow<List<NoteWithDetails>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId")
    suspend fun getNoteWithDetails(noteId: Long): NoteWithDetails?

    @Transaction
    @Query("SELECT * FROM notes ORDER BY isArchived ASC, isPinned DESC, updatedAt DESC")
    suspend fun getAllNotesSnapshot(): List<NoteWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setPinned(noteId: Long, pinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isArchived = :archived, isPinned = 0, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setArchived(noteId: Long, archived: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET reminderTime = :reminderTime, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setReminderTime(noteId: Long, reminderTime: Long?, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE noteId = :noteId")
    suspend fun deleteChecklistItemsForNote(noteId: Long)

    @Query("UPDATE checklist_items SET isChecked = :checked WHERE id = :itemId")
    suspend fun setChecklistItemChecked(itemId: Long, checked: Boolean)

    @Transaction
    suspend fun saveNoteWithChecklist(
        note: NoteEntity,
        checklistItems: List<ChecklistItemEntity>
    ): Long {
        val noteId = if (note.id == 0L) {
            insertNote(note)
        } else {
            updateNote(note)
            note.id
        }
        deleteChecklistItemsForNote(noteId)
        if (checklistItems.isNotEmpty()) {
            val normalized = checklistItems.mapIndexed { index, item ->
                item.copy(id = 0, noteId = noteId, position = index)
            }
            insertChecklistItems(normalized)
        }
        return noteId
    }
}
