package io.github.radoslawbiesek.tankowania

/** Folder wskazany przez użytkownika, do którego trafia kopia CSV. */
interface BackupFolder {
    /** Nazwa wybranego folderu albo null, gdy go nie wybrano lub dostęp wygasł. */
    fun selectedName(): String?

    /** Otwiera systemowy wybór folderu. Anulowanie daje null. */
    fun pick(onResult: (Result<String?>) -> Unit)

    /** Zwraca null, gdy pliku jeszcze nie ma. Rzuca wyjątek, gdy nie da się go odczytać. */
    fun read(fileName: String): String?

    fun write(fileName: String, content: String)
}

class BackupConflictException : Exception(
    "Kopia zawiera wpisy, których nie ma w aplikacji. Nie nadpisano jej.",
)

/**
 * Nadpisuje kopię tylko wtedy, gdy nic z niej nie zginie. Chroni to dane po
 * ponownej instalacji, kiedy lokalny plik jest pusty, a kopia pełna.
 */
fun backUp(folder: BackupFolder, content: String) {
    val existing = folder.read(CSV_FILE_NAME)
    if (existing != null && !csvRows(content).containsAll(csvRows(existing))) {
        throw BackupConflictException()
    }
    folder.write(CSV_FILE_NAME, content)
    check(folder.read(CSV_FILE_NAME) == content) { "Kopia różni się od danych w aplikacji." }
}
