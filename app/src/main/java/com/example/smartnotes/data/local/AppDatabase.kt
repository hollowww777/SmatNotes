package com.example.smartnotes.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.smartnotes.data.local.dao.CategoryDao
import com.example.smartnotes.data.local.dao.NoteDao
import com.example.smartnotes.data.local.entity.CategoryEntity
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        NoteEntity::class,
        ChecklistItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        const val DATABASE_NAME = "smart_notes.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            lateinit var database: AppDatabase
            database = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            seedInitialData(database)
                        }
                    }
                })
                .build()
            return database
        }

        private suspend fun seedInitialData(db: AppDatabase) {
            val categoryDao = db.categoryDao()
            val noteDao = db.noteDao()

            val personalId = categoryDao.insertCategory(
                CategoryEntity(name = "Личное", colorHex = 0xFF3F88C5)
            )
            val studyId = categoryDao.insertCategory(
                CategoryEntity(name = "Учёба", colorHex = 0xFF2E7D32)
            )
            val workId = categoryDao.insertCategory(
                CategoryEntity(name = "Работа", colorHex = 0xFFE67E22)
            )
            categoryDao.insertCategory(
                CategoryEntity(name = "Идеи", colorHex = 0xFF8E44AD)
            )

            val now = System.currentTimeMillis()
            noteDao.insertNote(
                NoteEntity(
                    title = "Добро пожаловать в Smart Notes!",
                    content = "Здесь удобно хранить учебные, рабочие и личные записи. " +
                        "Вы можете закреплять важные заметки, добавлять фотографии, ставить напоминания, " +
                        "создавать чек-листы и экспортировать записи в файл.",
                    categoryId = personalId.takeIf { it > 0 },
                    createdAt = now,
                    updatedAt = now,
                    isPinned = true
                )
            )

            val checklistNoteId = noteDao.insertNote(
                NoteEntity(
                    title = "План подготовки к защите курсовой",
                    content = "Основные этапы проверки проекта Smart Notes",
                    categoryId = studyId.takeIf { it > 0 },
                    createdAt = now - 60_000,
                    updatedAt = now - 60_000,
                    isChecklist = true
                )
            )
            noteDao.insertChecklistItems(
                listOf(
                    ChecklistItemEntity(noteId = checklistNoteId, text = "Проверить сохранение заметок в SQLite (Room)", isChecked = true, position = 0),
                    ChecklistItemEntity(noteId = checklistNoteId, text = "Протестировать поиск, категории и закрепление", isChecked = false, position = 1),
                    ChecklistItemEntity(noteId = checklistNoteId, text = "Проверить напоминания, фото и экспорт", isChecked = false, position = 2),
                    ChecklistItemEntity(noteId = checklistNoteId, text = "Сделать скриншоты экранов для пояснительной записки", isChecked = false, position = 3)
                )
            )

            noteDao.insertNote(
                NoteEntity(
                    title = "Задачи на неделю",
                    content = "Подготовить отчёт по проекту, согласовать макет интерфейса и проверить сроки сдачи.",
                    categoryId = workId.takeIf { it > 0 },
                    createdAt = now - 120_000,
                    updatedAt = now - 120_000
                )
            )
        }
    }
}
