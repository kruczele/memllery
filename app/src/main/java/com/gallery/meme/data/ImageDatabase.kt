package com.gallery.meme.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Image::class], version = 1, exportSchema = false)
abstract class ImageDatabase : RoomDatabase() {
    abstract fun imageDao(): ImageDao

    companion object {
        @Volatile private var instance: ImageDatabase? = null

        fun get(context: Context): ImageDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ImageDatabase::class.java,
                "meme_gallery.db"
            ).build().also { instance = it }
        }
    }
}
