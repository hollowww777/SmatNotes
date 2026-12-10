package com.example.smartnotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartnotes.ui.navigation.SmartNotesApp
import com.example.smartnotes.ui.theme.SmartNotesTheme
import com.example.smartnotes.ui.viewmodel.SmartNotesViewModel
import com.example.smartnotes.worker.ReminderWorker

class MainActivity : ComponentActivity() {

    private val viewModel: SmartNotesViewModel by viewModels {
        SmartNotesViewModel.factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val openNoteId = intent?.getLongExtra(ReminderWorker.EXTRA_OPEN_NOTE_ID, -1L) ?: -1L

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SmartNotesTheme(themeMode = settings.themeMode) {
                SmartNotesApp(
                    viewModel = viewModel,
                    initialNoteId = openNoteId
                )
            }
        }
    }
}
