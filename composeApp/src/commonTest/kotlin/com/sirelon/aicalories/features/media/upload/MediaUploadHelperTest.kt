package com.sirelon.sellsnap.features.media.upload

import com.mohamedrejeb.calf.io.KmpFile
import com.sirelon.sellsnap.features.media.ImageFormatConverter
import com.sirelon.sellsnap.features.media.PassthroughImageFormatConverter
import com.sirelon.sellsnap.features.media.UndecodableImageException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** SIR-220: the converter decides which files are usable, not the file's extension. */
class MediaUploadHelperTest {

    private val noUploads = object : PhotoUploader {
        override suspend fun publicUrl(path: String): String = path
        override fun uploadFile(path: String, byteArray: ByteArray): Flow<PhotoUploadStatus> = emptyFlow()
    }

    private fun helper(converter: ImageFormatConverter) = MediaUploadHelper(
        imageFormatConverter = converter,
        repository = MediaUploadRepository(uploader = noUploads),
    )

    @Test
    fun `a file with an extension outside jpg png webp heic is passed to the converter`() = runTest {
        val files = listOf("IMG_0001.DNG", "anim.gif", "scan.tiff", "photo.avif").map { KmpFile(File(it)) }

        val result = helper(PassthroughImageFormatConverter()).prepareFiles(Result.success(files))

        assertTrue(result.isSuccess, "expected success, got ${result.exceptionOrNull()}")
    }

    @Test
    fun `a file the converter cannot decode fails the batch`() = runTest {
        val undecodable = object : ImageFormatConverter {
            override suspend fun convert(file: KmpFile): KmpFile = throw UndecodableImageException()
        }

        val result = helper(undecodable).prepareFiles(Result.success(listOf(KmpFile(File("notes.txt")))))

        assertIs<UndecodableImageException>(result.exceptionOrNull())
    }
}
