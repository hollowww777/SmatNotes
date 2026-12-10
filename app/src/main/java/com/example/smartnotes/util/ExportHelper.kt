package com.example.smartnotes.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.smartnotes.data.local.model.NoteWithDetails

object ExportHelper {

    fun formatSingleNote(details: NoteWithDetails): String = buildString {
        val note = details.note
        appendLine("Заголовок: ${note.title.ifBlank { "(Без названия)" }}")
        details.category?.let { appendLine("Категория: ${it.name}") }
        appendLine("Создано: ${DateTimeFormatterUtil.formatDateTime(note.createdAt)}")
        appendLine("Изменено: ${DateTimeFormatterUtil.formatDateTime(note.updatedAt)}")
        if (note.isPinned) appendLine("Статус: Закреплено")
        if (note.isArchived) appendLine("Статус: В архиве")
        note.reminderTime?.let {
            appendLine("Напоминание: ${DateTimeFormatterUtil.formatDateTime(it)}")
        }
        appendLine()
        if (note.content.isNotBlank()) {
            appendLine(note.content)
            appendLine()
        }
        val items = details.sortedChecklist
        if (items.isNotEmpty()) {
            appendLine("Чек-лист:")
            items.forEach { item ->
                val mark = if (item.isChecked) "[x]" else "[ ]"
                appendLine("  $mark ${item.text}")
            }
        }
    }.trim()

    fun formatAllNotes(notes: List<NoteWithDetails>): String = buildString {
        appendLine("========================================")
        appendLine("SMART NOTES — ЭКСПОРТ ЗАМЕТОК")
        appendLine("Дата экспорта: ${DateTimeFormatterUtil.formatDateTime(System.currentTimeMillis())}")
        appendLine("Всего заметок: ${notes.size}")
        appendLine("========================================")
        appendLine()
        notes.forEachIndexed { index, noteWithDetails ->
            appendLine("--- Заметка #${index + 1} ---")
            appendLine(formatSingleNote(noteWithDetails))
            appendLine()
        }
    }.trim()

    fun writeTextToUri(context: Context, uri: Uri, text: String): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(text.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun shareNoteText(context: Context, title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Заметка Smart Notes" })
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Поделиться заметкой")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
