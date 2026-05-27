package ru.mephi.schweppes.domain.repository

interface CurrentProjectRepository {
    var currentProjectDir: String
    var currentFilePath: String
    var openedFilesPaths: List<String>
}