package com.example.smartnotes.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.smartnotes.data.local.entity.ChecklistItemEntity
import com.example.smartnotes.data.local.entity.NoteEntity
import com.example.smartnotes.data.local.model.NoteWithDetails
import com.example.smartnotes.ui.viewmodel.SmartNotesViewModel
import com.example.smartnotes.util.DateTimeFormatterUtil
import com.example.smartnotes.util.ExportHelper
import com.example.smartnotes.util.ImageStorageHelper
import com.example.smartnotes.util.SmartAssistant
import java.io.File
import java.util.Calendar

private data class EditableChecklistRow(
    val text: String,
    val isChecked: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: Long,
    initialChecklistMode: Boolean,
    viewModel: SmartNotesViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var loadedExistingId by remember { mutableStateOf(0L) }
    var existingCreatedAt by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var isPinned by remember { mutableStateOf(false) }
    var isArchived by remember { mutableStateOf(false) }
    var imagePath by remember { mutableStateOf<String?>(null) }
    var reminderTime by remember { mutableStateOf<Long?>(null) }
    var isChecklist by remember { mutableStateOf(initialChecklistMode) }
    val checklistRows = remember { mutableStateListOf<EditableChecklistRow>() }
    var newChecklistItemText by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId > 0L) {
            val existing = viewModel.getNoteById(noteId)
            if (existing != null) {
                loadedExistingId = existing.note.id
                existingCreatedAt = existing.note.createdAt
                title = existing.note.title
                content = existing.note.content
                selectedCategoryId = existing.note.categoryId
                isPinned = existing.note.isPinned
                isArchived = existing.note.isArchived
                imagePath = existing.note.imagePath
                reminderTime = existing.note.reminderTime
                isChecklist = existing.note.isChecklist || existing.checklistItems.isNotEmpty()
                checklistRows.clear()
                existing.sortedChecklist.forEach { item ->
                    checklistRows.add(EditableChecklistRow(item.text, item.isChecked))
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageStorageHelper.copyImageToAppStorage(context, uri)
            if (savedPath != null) {
                imagePath?.let { ImageStorageHelper.deleteStoredImage(it) }
                imagePath = savedPath
                Toast.makeText(context, "Изображение добавлено", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val previewDetails = NoteWithDetails(
                note = NoteEntity(
                    id = loadedExistingId,
                    title = title,
                    content = content,
                    categoryId = selectedCategoryId,
                    createdAt = existingCreatedAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    isPinned = isPinned,
                    isArchived = isArchived,
                    imagePath = imagePath,
                    reminderTime = reminderTime,
                    isChecklist = isChecklist
                ),
                category = categories.firstOrNull { it.id == selectedCategoryId },
                checklistItems = checklistRows.mapIndexed { idx, row ->
                    ChecklistItemEntity(noteId = loadedExistingId, text = row.text, isChecked = row.isChecked, position = idx)
                }
            )
            val ok = ExportHelper.writeTextToUri(context, uri, ExportHelper.formatSingleNote(previewDetails))
            Toast.makeText(
                context,
                if (ok) "Заметка экспортирована в файл" else "Ошибка экспорта файла",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val openDateTimePicker: () -> Unit = {
        val cal = Calendar.getInstance().apply {
            if (reminderTime != null && reminderTime!! > System.currentTimeMillis()) {
                timeInMillis = reminderTime!!
            } else {
                add(Calendar.MINUTE, 10)
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, dayOfMonth, hourOfDay, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        if (picked.timeInMillis <= System.currentTimeMillis()) {
                            Toast.makeText(
                                context,
                                "Выберите время в будущем",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            reminderTime = picked.timeInMillis
                            Toast.makeText(
                                context,
                                "Напоминание установлено на ${DateTimeFormatterUtil.formatDateTime(picked.timeInMillis)}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openDateTimePicker()
        } else {
            Toast.makeText(
                context,
                "Разрешение на уведомления отклонено — напоминание может не отобразиться",
                Toast.LENGTH_LONG
            ).show()
            openDateTimePicker()
        }
    }

    val requestReminderPicker: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                openDateTimePicker()
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            openDateTimePicker()
        }
    }

    val keywords = remember(title, content) {
        SmartAssistant.extractKeywords(title, content)
    }

    fun performSave() {
        val items = checklistRows.mapIndexed { index, row ->
            ChecklistItemEntity(
                noteId = loadedExistingId,
                text = row.text,
                isChecked = row.isChecked,
                position = index
            )
        }
        viewModel.saveNote(
            existingId = loadedExistingId,
            existingCreatedAt = existingCreatedAt,
            title = title,
            content = content,
            categoryId = selectedCategoryId,
            isPinned = isPinned,
            isArchived = isArchived,
            imagePath = imagePath,
            reminderTime = reminderTime,
            isChecklist = isChecklist,
            checklistItems = items,
            onSaved = {
                Toast.makeText(context, "Заметка сохранена", Toast.LENGTH_SHORT).show()
                onNavigateBack()
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (loadedExistingId == 0L) "Новая заметка" else "Редактирование")
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Закрепить",
                            tint = if (isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = { isArchived = !isArchived }) {
                        Icon(
                            imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                            contentDescription = if (isArchived) "Из архива" else "В архив"
                        )
                    }
                    if (loadedExistingId > 0L) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Удалить",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = { performSave() }) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Сохранить",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Название заметки") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Выбор категории + автоопределение
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Категория",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                AssistChip(
                    onClick = {
                        val suggested = SmartAssistant.suggestCategory(title, content, categories)
                        if (suggested != null) {
                            selectedCategoryId = suggested.id
                            Toast.makeText(
                                context,
                                "Подобрана категория: ${suggested.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Добавьте больше текста для автоподбора",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    label = { Text("Умный подбор") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("Без категории") }
                    )
                }
                items(categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = selectedCategoryId == category.id,
                        onClick = { selectedCategoryId = category.id },
                        label = { Text(category.name) }
                    )
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Текст заметки") },
                minLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            // Ключевые слова (п. 7)
            if (keywords.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Ключевые слова:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        keywords.forEach { word ->
                            SuggestionChip(
                                onClick = {},
                                label = { Text("#$word", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Чек-лист
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Checklist, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Режим чек-листа",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    checked = isChecklist,
                    onCheckedChange = { isChecklist = it }
                )
            }

            if (isChecklist) {
                if (content.isNotBlank() && checklistRows.isEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val lines = SmartAssistant.convertTextToChecklistLines(content)
                            lines.forEach { line -> checklistRows.add(EditableChecklistRow(line)) }
                            if (lines.isNotEmpty()) {
                                Toast.makeText(
                                    context,
                                    "Создано пунктов: ${lines.size}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Преобразовать текст заметки в пункты")
                    }
                }

                checklistRows.forEachIndexed { index, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = row.isChecked,
                            onCheckedChange = { checked ->
                                checklistRows[index] = row.copy(isChecked = checked)
                            }
                        )
                        OutlinedTextField(
                            value = row.text,
                            onValueChange = { updated ->
                                checklistRows[index] = row.copy(text = updated)
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (row.isChecked) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { checklistRows.removeAt(index) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Удалить пункт")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newChecklistItemText,
                        onValueChange = { newChecklistItemText = it },
                        placeholder = { Text("Добавить пункт задачи...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val trimmed = newChecklistItemText.trim()
                            if (trimmed.isNotEmpty()) {
                                checklistRows.add(EditableChecklistRow(trimmed))
                                newChecklistItemText = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Добавить пункт",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            HorizontalDivider()

            // Напоминание
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Напоминание",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = reminderTime?.let {
                                    DateTimeFormatterUtil.formatDateTime(it)
                                } ?: "Не установлено",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (reminderTime != null) {
                        IconButton(onClick = { reminderTime = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Отменить напоминание")
                        }
                    }
                    TextButton(onClick = requestReminderPicker) {
                        Text(if (reminderTime == null) "Задать" else "Изменить")
                    }
                }
            }

            // Изображение
            val imageFile = imagePath?.let { File(it) }?.takeIf { it.exists() }
            if (imageFile != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = imageFile,
                        contentDescription = "Прикреплённое фото",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                ImageStorageHelper.deleteStoredImage(imagePath)
                                imagePath = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Удалить изображение"
                            )
                        }
                    }
                }
            }

            // Кнопки доп. действий: фото, экспорт, поделиться
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (imageFile == null) "Добавить фото" else "Заменить фото")
                }

                OutlinedButton(
                    onClick = {
                        val safeName = title.ifBlank { "note" }
                            .replace(Regex("[^a-zA-Zа-яА-Я0-9_-]"), "_")
                            .take(30)
                        exportFileLauncher.launch("${safeName}.txt")
                    }
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Экспорт .txt")
                }

                OutlinedButton(
                    onClick = {
                        val previewDetails = NoteWithDetails(
                            note = NoteEntity(
                                id = loadedExistingId,
                                title = title,
                                content = content,
                                categoryId = selectedCategoryId,
                                createdAt = existingCreatedAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis(),
                                isPinned = isPinned,
                                isArchived = isArchived,
                                reminderTime = reminderTime,
                                isChecklist = isChecklist
                            ),
                            category = categories.firstOrNull { it.id == selectedCategoryId },
                            checklistItems = checklistRows.mapIndexed { idx, row ->
                                ChecklistItemEntity(noteId = loadedExistingId, text = row.text, isChecked = row.isChecked, position = idx)
                            }
                        )
                        ExportHelper.shareNoteText(context, title, ExportHelper.formatSingleNote(previewDetails))
                    }
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Поделиться")
                }
            }

            if (existingCreatedAt != null) {
                Text(
                    text = "Создано: ${DateTimeFormatterUtil.formatDateTime(existingCreatedAt!!)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить заметку?") },
            text = { Text("Эта заметка будет удалена из базы данных SQLite.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteNote(
                            NoteEntity(
                                id = loadedExistingId,
                                title = title,
                                content = content,
                                imagePath = imagePath
                            )
                        )
                        showDeleteDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}
