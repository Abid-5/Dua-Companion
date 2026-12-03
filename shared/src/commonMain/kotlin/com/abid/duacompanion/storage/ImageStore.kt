package com.abid.duacompanion.storage

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

expect fun appStorageRoot(): String

class ImageStore(
    private val rootProvider: () -> String = ::appStorageRoot,
) {
    private val fs: FileSystem = FileSystem.SYSTEM

    private fun rootPath(): Path = rootProvider().toPath()

    private fun imagesDir(): Path {
        val dir = rootPath() / "images"
        if (!fs.exists(dir)) {
            fs.createDirectories(dir)
        }
        return dir
    }

    private fun resolveRelative(relativePath: String): Path? {
        val clean = relativePath.trimStart('/')
        if (clean.contains("..")) return null
        val path = rootPath() / clean
        return path
    }

    @OptIn(ExperimentalUuidApi::class)
    fun saveJpeg(bytes: ByteArray): String {
        val dir = imagesDir()
        val fileName = "${Uuid.random()}.jpg"
        val target = dir / fileName
        fs.write(target) {
            write(bytes)
        }
        return "images/$fileName"
    }

    fun writeRelative(relativePath: String, bytes: ByteArray) {
        val target = resolveRelative(relativePath) ?: return
        target.parent?.let { parent ->
            if (!fs.exists(parent)) {
                fs.createDirectories(parent)
            }
        }
        fs.write(target) {
            write(bytes)
        }
    }

    fun readBytes(relativePath: String): ByteArray? {
        val target = resolveRelative(relativePath) ?: return null
        if (!fs.exists(target)) return null
        return runCatching {
            fs.read(target) {
                readByteArray()
            }
        }.getOrNull()
    }

    fun delete(relativePath: String) {
        val target = resolveRelative(relativePath) ?: return
        if (fs.exists(target)) {
            runCatching { fs.delete(target) }
        }
    }

    fun listImages(): List<String> {
        val dir = imagesDir()
        if (!fs.exists(dir)) return emptyList()
        return runCatching {
            fs.list(dir)
                .filter { fs.metadataOrNull(it)?.isRegularFile == true }
                .map { "images/${it.name}" }
        }.getOrDefault(emptyList())
    }

    fun usage(): Pair<Long, Int> {
        val dir = imagesDir()
        if (!fs.exists(dir)) return 0L to 0
        var totalBytes = 0L
        var fileCount = 0
        runCatching {
            for (child in fs.list(dir)) {
                val meta = fs.metadataOrNull(child)
                if (meta != null && meta.isRegularFile) {
                    totalBytes += meta.size ?: 0L
                    fileCount += 1
                }
            }
        }
        return totalBytes to fileCount
    }
}
