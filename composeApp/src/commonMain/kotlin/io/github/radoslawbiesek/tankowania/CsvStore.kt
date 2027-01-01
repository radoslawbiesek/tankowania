package io.github.radoslawbiesek.tankowania

import okio.FileSystem
import okio.Path

const val CSV_FILE_NAME = "tankowania.csv"
const val CSV_HEADER = "date,city,station,mileage,amount,cost,deduction"

/** Główne źródło danych: jeden plik CSV w katalogu aplikacji. */
class CsvStore(private val fileSystem: FileSystem, private val file: Path) {

    fun read(): String =
        if (fileSystem.exists(file)) fileSystem.read(file) { readUtf8() } else "$CSV_HEADER\n"

    fun appendRow(row: String) {
        val current = read()
        val separator = if (current.endsWith("\n")) "" else "\n"
        write("$current$separator$row\n")
    }

    /** Zapis przez plik tymczasowy: przerwany nie uszkodzi istniejącego CSV. */
    private fun write(content: String) {
        val temp = file.parent!! / "${file.name}.tmp"
        file.parent?.let(fileSystem::createDirectories)
        fileSystem.write(temp) { writeUtf8(content) }
        fileSystem.atomicMove(temp, file)
    }
}

fun csvRows(content: String): List<String> = content.lines().drop(1).filter { it.isNotBlank() }
