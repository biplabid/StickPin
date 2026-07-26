package com.biplab.stickpin.ui.notes.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.biplab.stickpin.ui.theme.NoteColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val darkTheme = isSystemInDarkTheme()

    BackHandler {
        viewModel.flushSave()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.flushSave() }
    }

    val note = uiState.note
    val backgroundColor = note?.color?.background(darkTheme) ?: MaterialTheme.colorScheme.surface
    val onBackgroundColor = note?.color?.onBackground(darkTheme) ?: MaterialTheme.colorScheme.onSurface

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.flushSave()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (note != null) {
                        IconButton(onClick = viewModel::togglePinned) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { viewModel.archiveNote(onBack) }) {
                            Text("Archive")
                        }
                        TextButton(onClick = { viewModel.moveToTrash(onBack) }) {
                            Text("Trash")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (note == null) {
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            ColorPickerRow(
                selected = note.color,
                onSelect = viewModel::onColorChange,
            )
            TextField(
                value = note.title,
                onValueChange = viewModel::onTitleChange,
                placeholder = { Text("Title", color = onBackgroundColor.copy(alpha = 0.5f)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = onBackgroundColor,
                ),
                colors = transparentTextFieldColors(onBackgroundColor),
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                value = note.content,
                onValueChange = viewModel::onContentChange,
                placeholder = { Text("Note", color = onBackgroundColor.copy(alpha = 0.5f)) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = onBackgroundColor),
                colors = transparentTextFieldColors(onBackgroundColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun transparentTextFieldColors(contentColor: Color) = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    cursorColor = contentColor,
)

@Composable
private fun ColorPickerRow(selected: NoteColor, onSelect: (NoteColor) -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NoteColor.entries.forEach { color ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color.background(darkTheme))
                    .border(
                        width = if (color == selected) 2.dp else 1.dp,
                        color = if (color == selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(color) },
                contentAlignment = Alignment.Center,
            ) {}
        }
    }
}
