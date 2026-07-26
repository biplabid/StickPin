package com.biplab.stickpin.data.local

import androidx.room.TypeConverter
import com.biplab.stickpin.ui.theme.NoteColor

class Converters {
    @TypeConverter
    fun fromNoteColor(color: NoteColor): String = color.name

    @TypeConverter
    fun toNoteColor(value: String): NoteColor = NoteColor.valueOf(value)
}
