package com.biplab.stickpin.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.biplab.stickpin.domain.Note
import com.biplab.stickpin.ui.theme.NoteColor

/** The always-on floating launcher icon, fixed at the bottom-right corner of the screen. */
@Composable
fun BubbleIcon(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = NoteColor.YELLOW.light,
        shadowElevation = 6.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("📌", fontSize = 24.sp)
        }
    }
}

/** Full-screen transparent tap-catcher shown behind the drawer so tapping outside dismisses it. */
@Composable
fun DrawerScrim(visible: Boolean, onDismiss: () -> Unit) {
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss,
                ),
        )
    }
}

/** The Sticky-Notes-style quick menu that slides out to the left of the bubble. */
@Composable
fun DrawerPanel(
    visible: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    notes: List<Note>,
    onNewNote: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onQuickInk: () -> Unit,
    onSync: () -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(animationSpec = tween(220)) { it } + fadeIn(),
        exit = slideOutHorizontally(animationSpec = tween(220)) { it } + fadeOut(),
    ) {
        Surface(
            modifier = Modifier
                .width(320.dp)
                .heightIn(max = 480.dp),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "StickPin",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search notes") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    val actionButtonPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    FilledTonalButton(
                        onClick = onNewNote,
                        modifier = Modifier.weight(1f),
                        contentPadding = actionButtonPadding,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("New", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onQuickInk,
                        modifier = Modifier.weight(1f),
                        contentPadding = actionButtonPadding,
                    ) {
                        Text("Ink", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSync,
                        modifier = Modifier.weight(1f),
                        contentPadding = actionButtonPadding,
                    ) {
                        Text("Sync", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Text(
                    "Recent notes",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                if (notes.isEmpty()) {
                    Text(
                        "No notes yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(notes, key = { it.id }) { note ->
                            DrawerNoteRow(note = note, onClick = { onOpenNote(note.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerNoteRow(note: Note, onClick: () -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(note.color.background(darkTheme)),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                note.displayTitle.ifBlank { "Untitled note" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
            if (note.content.isNotBlank()) {
                Text(
                    note.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
