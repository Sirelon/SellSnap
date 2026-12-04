package com.sirelon.sellsnap.features.media

import com.mohamedrejeb.calf.io.KmpFile

interface ImageFormatConverter {
    /**
     * Returns [file] redrawn as an upright, downscaled JPEG. Throws
     * [UndecodableImageException] when the file's bytes were read but the platform cannot
     * decode them as an image. A file whose bytes cannot be read is returned unchanged: Calf's
     * Android read needs the picker's context, which screenshot-mode photos never have.
     */
    suspend fun convert(
        file: KmpFile,
    ): KmpFile
}

class PassthroughImageFormatConverter : ImageFormatConverter {
    override suspend fun convert(
        file: KmpFile,
    ): KmpFile = file
}

expect fun imageFormatConverter(): ImageFormatConverter

/** The selected file is not an image the platform can decode, so it cannot be uploaded. */
class UndecodableImageException : Exception("The selected file is not an image this device can open.")
