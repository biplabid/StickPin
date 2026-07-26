package com.biplab.stickpin.data

import com.biplab.stickpin.data.local.NoteEntity
import com.biplab.stickpin.domain.Note

fun NoteEntity.toDomain(): Note = Note(
    id = id,
    title = title,
    content = content,
    color = color,
    isPinned = isPinned,
    isArchived = isArchived,
    trashedAt = trashedAt,
    createdAt = createdAt,
    modifiedAt = modifiedAt,
)

fun Note.toEntity(): NoteEntity = NoteEntity(
    id = id,
    title = title,
    content = content,
    color = color,
    isPinned = isPinned,
    isArchived = isArchived,
    trashedAt = trashedAt,
    createdAt = createdAt,
    modifiedAt = modifiedAt,
)
