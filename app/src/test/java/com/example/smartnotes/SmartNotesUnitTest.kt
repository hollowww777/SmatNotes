package com.example.smartnotes

import com.example.smartnotes.data.local.entity.CategoryEntity
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import com.example.smartnotes.data.local.model.NoteWithDetails
import com.example.smartnotes.data.preferences.SortOrder
import com.example.smartnotes.ui.viewmodel.SmartNotesViewModel
import com.example.smartnotes.util.ExportHelper
import com.example.smartnotes.util.SmartAssistant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartNotesUnitTest {

    private val sampleCategories = listOf(
        CategoryEntity(id = 1, name = "Личное"),
        CategoryEntity(id = 2, name = "Учёба"),
        CategoryEntity(id = 3, name = "Работа"),
        CategoryEntity(id = 4, name = "Идеи")
    )

    @Test
    fun suggestCategory_detectsStudyCategory() {
        val result = SmartAssistant.suggestCategory(
            title = "Подготовка к экзамену",
            content = "Повторить конспект лекций по Kotlin и лабораторные работы",
            availableCategories = sampleCategories
        )
        assertEquals("Учёба", result?.name)
    }

    @Test
    fun suggestCategory_detectsWorkCategory() {
        val result = SmartAssistant.suggestCategory(
            title = "Отчёт по проекту",
            content = "Созвон с клиентом и дедлайн релиза",
            availableCategories = sampleCategories
        )
        assertEquals("Работа", result?.name)
    }

    @Test
    fun convertTextToChecklistLines_stripsBulletsAndNumbers() {
        val raw = """
            - Купить молоко
            2. Подготовить презентацию
            • Отправить отчёт
        """.trimIndent()
        val lines = SmartAssistant.convertTextToChecklistLines(raw)
        assertEquals(
            listOf("Купить молоко", "Подготовить презентацию", "Отправить отчёт"),
            lines
        )
    }

    @Test
    fun sortNotes_alwaysKeepsPinnedFirst() {
        val olderPinned = NoteWithDetails(
            note = NoteEntity(id = 1, title = "Я-закреплённая", content = "", updatedAt = 100L, isPinned = true),
            category = null,
            checklistItems = emptyList()
        )
        val newerRegular = NoteWithDetails(
            note = NoteEntity(id = 2, title = "А-обычная", content = "", updatedAt = 500L, isPinned = false),
            category = null,
            checklistItems = emptyList()
        )

        val sortedByDate = SmartNotesViewModel.sortNotes(listOf(newerRegular, olderPinned), SortOrder.UPDATED_DESC)
        assertEquals(1L, sortedByDate.first().note.id)

        val sortedByTitle = SmartNotesViewModel.sortNotes(listOf(newerRegular, olderPinned), SortOrder.TITLE_ASC)
        assertEquals(1L, sortedByTitle.first().note.id)
    }

    @Test
    fun exportSingleNote_containsTitleCategoryAndChecklist() {
        val details = NoteWithDetails(
            note = NoteEntity(id = 10, title = "План", content = "Описание", isPinned = true),
            category = CategoryEntity(id = 2, name = "Учёба"),
            checklistItems = listOf(
                ChecklistItemEntity(id = 1, noteId = 10, text = "Задача 1", isChecked = true, position = 0),
                ChecklistItemEntity(id = 2, noteId = 10, text = "Задача 2", isChecked = false, position = 1)
            )
        )

        val exported = ExportHelper.formatSingleNote(details)
        assertTrue(exported.contains("Заголовок: План"))
        assertTrue(exported.contains("Категория: Учёба"))
        assertTrue(exported.contains("[x] Задача 1"))
        assertTrue(exported.contains("[ ] Задача 2"))
    }
}
