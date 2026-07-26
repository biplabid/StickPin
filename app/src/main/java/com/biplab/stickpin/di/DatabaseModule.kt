package com.biplab.stickpin.di

import android.content.Context
import androidx.room.Room
import com.biplab.stickpin.data.local.NoteDao
import com.biplab.stickpin.data.local.StickPinDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideStickPinDatabase(@ApplicationContext context: Context): StickPinDatabase =
        Room.databaseBuilder(context, StickPinDatabase::class.java, "stickpin.db")
            .build()

    @Provides
    fun provideNoteDao(database: StickPinDatabase): NoteDao = database.noteDao()
}
