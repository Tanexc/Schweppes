package ru.mephi.schweppes.feature.redactor.data

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.path
import ru.mephi.schweppes.domain.model.ProjectFile
import java.io.File

class DesktopRedactorFileSystem : RedactorFileSystem {
    override suspend fun chooseProjectDir(): ProjectFile? =
        FileKit.openDirectoryPicker()
            ?.path
            ?.let(::File)
            ?.takeIf { it.exists() && it.isDirectory }
            ?.toProjectFile()

    override fun getFile(path: String): ProjectFile? =
        File(path)
            .takeIf(File::exists)
            ?.toProjectFile()

    override fun readText(path: String): String =
        runCatching { File(path).readText() }.getOrDefault("")

    override fun writeText(path: String, text: String) {
        runCatching { File(path).writeText(text) }
    }

    override fun createFile(parentDirPath: String, filename: String): ProjectFile? {
        val parentDir = File(parentDirPath).takeIf { it.exists() && it.isDirectory } ?: return null
        val file = File(parentDir, filename)

        return runCatching {
            file.parentFile?.mkdirs()
            file.createNewFile()
            file.toProjectFile()
        }.getOrNull()
    }

    override fun createDirectory(parentDirPath: String, name: String): ProjectFile? {
        val parentDir = File(parentDirPath).takeIf { it.exists() && it.isDirectory } ?: return null
        val directory = File(parentDir, name)

        return runCatching {
            directory.mkdirs()
            directory.toProjectFile()
        }.getOrNull()
    }

    private fun File.toProjectFile(): ProjectFile =
        ProjectFile(
            name = name.ifBlank { path },
            path = absolutePath,
            isDirectory = isDirectory,
            children = when {
                isDirectory -> listFiles()
                    ?.asSequence()
                    ?.filterNot { it.shouldHideFromProjectTree() }
                    ?.sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
                    ?.map { it.toProjectFile() }
                    ?.toList()
                    .orEmpty()

                else -> emptyList()
            },
        )

    private fun File.shouldHideFromProjectTree(): Boolean =
        name in ignoredProjectTreeNames

    private companion object {
        val ignoredProjectTreeNames = setOf(".git", ".gradle", ".idea", ".kotlin", "build")
    }
}
