package com.example.smartnotes

import android.app.Application
import com.example.smartnotes.data.local.AppDatabase
import com.example.smartnotes.data.preferences.SettingsDataStore
import com.example.smartnotes.data.repository.NoteRepository
import com.example.smartnotes.worker.ReminderNotificationHelper

class SmartNotesApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: NoteRepository by lazy {
        NoteRepository(database.noteDao(), database.categoryDao())
    }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.createChannel(this)
    }
}
