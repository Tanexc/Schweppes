package ru.mephi.schweppes.feature.redactor.data

import ru.mephi.schweppes.domain.model.ProjectFile

interface RedactorFileSystem {
    suspend fun chooseProjectDir(): ProjectFile?

    fun getFile(path: String): ProjectFile?

    fun readText(path: String): String

    fun writeText(path: String, text: String)

    fun createFile(parentDirPath: String, filename: String): ProjectFile?

    fun createDirectory(parentDirPath: String, name: String): ProjectFile?
}
