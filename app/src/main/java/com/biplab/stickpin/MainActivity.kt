package com.biplab.stickpin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.biplab.stickpin.ui.notes.editor.NoteEditorScreen
import com.biplab.stickpin.ui.notes.list.NotesListScreen
import com.biplab.stickpin.ui.theme.StickPinTheme
import dagger.hilt.android.AndroidEntryPoint

private const val ROUTE_NOTES_LIST = "notes_list"
private const val ROUTE_NOTE_EDITOR = "note_editor/{noteId}"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StickPinTheme {
                Surface(modifier = Modifier) {
                    StickPinNavHost()
                }
            }
        }
    }
}

@Composable
private fun StickPinNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = ROUTE_NOTES_LIST) {
        composable(ROUTE_NOTES_LIST) {
            NotesListScreen(
                onOpenNote = { noteId -> navController.navigate("note_editor/$noteId") },
            )
        }
        composable(
            route = ROUTE_NOTE_EDITOR,
            arguments = listOf(navArgument("noteId") { type = NavType.LongType }),
        ) {
            NoteEditorScreen(onBack = { navController.popBackStack() })
        }
    }
}
