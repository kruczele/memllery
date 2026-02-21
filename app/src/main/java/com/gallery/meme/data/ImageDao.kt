package com.gallery.meme.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageDao {

    @Query("SELECT * FROM images ORDER BY fileName ASC")
    fun observeAll(): Flow<List<Image>>

    @Query("SELECT * FROM images ORDER BY fileName ASC")
    suspend fun getAll(): List<Image>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(images: List<Image>)

    @Update
    suspend fun update(image: Image)

    /** Remove rows whose paths are no longer on disk. */
    @Query("DELETE FROM images WHERE path NOT IN (:livePaths)")
    suspend fun pruneDeleted(livePaths: List<String>)

    @Query("DELETE FROM images")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM images")
    suspend fun count(): Int
}
