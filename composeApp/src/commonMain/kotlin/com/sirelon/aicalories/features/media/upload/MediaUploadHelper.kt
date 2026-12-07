package com.sirelon.sellsnap.features.media.upload

import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.getName
import com.sirelon.sellsnap.features.media.ImageFormatConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MediaUploadHelper(
    private val imageFormatConverter: ImageFormatConverter,
    private val repository: MediaUploadRepository,
) {

    suspend fun publicUrl(path: String): String = repository.publicUrl(path)

    /**
     * Converts selected files without uploading them.
     * Store the returned list in your ViewModel and call [uploadPreparedFiles] when ready.
     *
     * There is no file-type allow-list: every file goes to [ImageFormatConverter], which turns
     * whatever the platform can decode into a JPEG and throws for a file it cannot decode
     * (SIR-220: an allow-list refused photos iOS opens fine, such as ProRAW `.dng`).
     */
    suspend fun prepareFiles(
        selectionResult: Result<List<KmpFile>>,
    ): Result<List<KmpFile>> {
        val selectedFiles = selectionResult.getOrElse { error ->
            return Result.failure(Exception(error.message ?: "Unable to access selected files."))
        }

        if (selectedFiles.isEmpty()) {
            return Result.failure(Exception("No files were selected."))
        }

        return runCatching {
            withContext(Dispatchers.Default) {
                selectedFiles.map { file ->
                    imageFormatConverter.convert(file)
                }
            }
        }
    }

    /**
     * Uploads all previously prepared files in parallel.
     * Call this when the user confirms (e.g. taps a confirm button).
     */
    fun uploadPreparedFiles(files: List<KmpFile>): Flow<MediaUploadUpdate> = channelFlow {
        if (files.isEmpty()) {
            send(MediaUploadUpdate.Error("No files to upload."))
            return@channelFlow
        }

        send(MediaUploadUpdate.Started)
        files.forEach { file ->
            send(MediaUploadUpdate.AddPlaceholder(file))
        }
        files.forEach { file ->
            send(MediaUploadUpdate.UploadStarted(file))
            launch {
                repository.uploadFile(file)
                    .onEach { status ->
                        when (status) {
                            is PhotoUploadStatus.Progress -> {
                                send(
                                    MediaUploadUpdate.Progress(
                                        file = file,
                                        progress = status.toProgressPercent(),
                                    ),
                                )
                            }

                            is PhotoUploadStatus.Success -> {
                                send(
                                    MediaUploadUpdate.Success(
                                        file = file,
                                        uploadedFile = UploadedFile(
                                            id = status.id,
                                            path = status.path,
                                        ),
                                    ),
                                )
                            }
                        }
                    }
                    .catch { error ->
                        println("MediaUploadHelper: upload failed for ${file.getName()}: ${error.stackTraceToString()}")
                        send(
                            MediaUploadUpdate.Failure(
                                file = file,
                                message = error.message ?: "Failed to upload file.",
                                cause = error,
                            )
                        )
                    }
                    .collect()
            }
        }
    }

    fun uploadSelectedFiles(selectionResult: Result<List<KmpFile>>): Flow<MediaUploadUpdate> =
        channelFlow {
            val prepared = prepareFiles(selectionResult)
            val files = prepared.getOrElse { error ->
                send(MediaUploadUpdate.Error(error.message ?: "Unable to process selected files."))
                return@channelFlow
            }

            uploadPreparedFiles(files).collect { send(it) }
        }
}

sealed interface MediaUploadUpdate {
    data object Started : MediaUploadUpdate
    data class AddPlaceholder(val file: KmpFile) : MediaUploadUpdate

    /** Emitted per file when batch upload begins. Flip item status to [UploadingStatus.Uploading]. */
    data class UploadStarted(val file: KmpFile) : MediaUploadUpdate
    data class Progress(
        val file: KmpFile,
        val progress: Double,
    ) : MediaUploadUpdate

    data class Success(
        val file: KmpFile,
        val uploadedFile: UploadedFile,
    ) : MediaUploadUpdate

    data class Failure(
        val file: KmpFile,
        val message: String,
        val cause: Throwable,
    ) : MediaUploadUpdate

    data class Error(val message: String) : MediaUploadUpdate
}

private fun PhotoUploadStatus.Progress.toProgressPercent(): Double {
    return if (totalBytes > 0) {
        (bytesSent.toDouble() / totalBytes.toDouble()) * 100.0
    } else {
        0.0
    }
}
