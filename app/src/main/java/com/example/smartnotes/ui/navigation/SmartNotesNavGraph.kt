package com.example.smartnotes.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.smartnotes.ui.screens.ArchiveScreen
import com.example.smartnotes.ui.screens.CategoriesScreen
import com.example.smartnotes.ui.screens.ChecklistsScreen
import com.example.smartnotes.ui.screens.NoteEditorScreen
import com.example.smartnotes.ui.screens.NotesListScreen
import com.example.smartnotes.ui.screens.SearchScreen
import com.example.smartnotes.ui.screens.SettingsScreen
import com.example.smartnotes.ui.viewmodel.SmartNotesViewModel

object Routes {
    const val NOTES = "notes"
    const val CATEGORIES = "categories"
    const val CHECKLISTS = "checklists"
    const val ARCHIVE = "archive"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val EDITOR = "editor/{noteId}?checklist={checklist}"

    fun editor(noteId: Long = -1L, checklist: Boolean = false): String =
        "editor/$noteId?checklist=$checklist"
}

private data class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomDestinations = listOf(
    BottomNavDestination(Routes.NOTES, "Заметки", Icons.AutoMirrored.Filled.Notes),
    BottomNavDestination(Routes.CATEGORIES, "Категории", Icons.Filled.Folder),
    BottomNavDestination(Routes.CHECKLISTS, "Чек-листы", Icons.Filled.Checklist),
    BottomNavDestination(Routes.ARCHIVE, "Архив", Icons.Filled.Archive),
    BottomNavDestination(Routes.SETTINGS, "Настройки", Icons.Filled.Settings)
)

@Composable
fun SmartNotesApp(
    viewModel: SmartNotesViewModel,
    initialNoteId: Long = -1L
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = bottomDestinations.any { it.route == currentRoute }

    LaunchedEffect(initialNoteId) {
        if (initialNoteId > 0L) {
            navController.navigate(Routes.editor(noteId = initialNoteId))
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomDestinations.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.NOTES,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(Routes.NOTES) {
                NotesListScreen(
                    viewModel = viewModel,
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenEditor = { noteId, checklist ->
                        navController.navigate(Routes.editor(noteId, checklist))
                    }
                )
            }

            composable(Routes.CATEGORIES) {
                CategoriesScreen(
                    viewModel = viewModel,
                    onCategorySelected = { categoryId ->
                        viewModel.selectCategory(categoryId)
                        navController.navigate(Routes.NOTES) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.CHECKLISTS) {
                ChecklistsScreen(
                    viewModel = viewModel,
                    onOpenEditor = { noteId, checklist ->
                        navController.navigate(Routes.editor(noteId, checklist))
                    }
                )
            }

            composable(Routes.ARCHIVE) {
                ArchiveScreen(
                    viewModel = viewModel,
                    onOpenEditor = { noteId, checklist ->
                        navController.navigate(Routes.editor(noteId, checklist))
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(viewModel = viewModel)
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenEditor = { noteId, checklist ->
                        navController.navigate(Routes.editor(noteId, checklist))
                    }
                )
            }

            composable(
                route = Routes.EDITOR,
                arguments = listOf(
                    navArgument("noteId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("checklist") { type = NavType.BoolType; defaultValue = false }
                )
            ) { entry ->
                val noteId = entry.arguments?.getLong("noteId") ?: -1L
                val isChecklist = entry.arguments?.getBoolean("checklist") ?: false
                NoteEditorScreen(
                    noteId = noteId,
                    initialChecklistMode = isChecklist,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
