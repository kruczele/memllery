package com.gallery.meme.data

import android.content.Context
import com.gallery.meme.util.TagParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class ImageRepository(context: Context) {

    private val dao = ImageDatabase.get(context).imageDao()

    fun observeAll(): Flow<List<Image>> = dao.observeAll()

    suspend fun getAll(): List<Image> = dao.getAll()

    suspend fun updateTags(image: Image, newTags: String) {
        dao.update(image.copy(tagsOverride = newTags.trim().ifBlank { null }))
    }

    /**
     * Scans [folderPath] for images and syncs the database:
     *  - Inserts newly found images (IGNORE on conflict preserves existing user edits)
     *  - Prunes rows whose files have been deleted
     */
    suspend fun rescan(folderPath: String) = withContext(Dispatchers.IO) {
        val folder = File(folderPath)
        if (!folder.exists() || !folder.isDirectory) return@withContext

        val supportedExtensions = setOf("jpg", "jpeg", "png", "gif", "webp")
        val imageFiles = folder.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in supportedExtensions }
            .toList()

        val newImages = imageFiles.map { file ->
            Image(
                path      = file.absolutePath,
                fileName  = file.nameWithoutExtension,
                extension = file.extension,
                tagsAuto  = TagParser.mergeAsString(file),
            )
        }

        dao.insertAll(newImages)

        val livePaths = imageFiles.map { it.absolutePath }
        if (livePaths.isNotEmpty()) {
            dao.pruneDeleted(livePaths)
        } else {
            dao.deleteAll()
        }
    }
}
