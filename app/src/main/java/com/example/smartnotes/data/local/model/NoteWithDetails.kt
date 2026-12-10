package com.example.smartnotes.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.example.smartnotes.data.local.entity.CategoryEntity
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity

data class NoteWithDetails(
    @Embedded
    val note: NoteEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId"
    )
    val checklistItems: List<ChecklistItemEntity>
) {
    val sortedChecklist: List<ChecklistItemEntity>
        get() = checklistItems.sortedBy { it.position }
}
