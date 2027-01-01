package io.github.radoslawbiesek.tankowania

import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

private class FakeBackupFolder(var content: String? = null) : BackupFolder {
    override fun selectedName() = "iCloud"
    override fun pick(onResult: (Result<String?>) -> Unit) = onResult(Result.success("iCloud"))
    override fun read(fileName: String) = content
    override fun write(fileName: String, content: String) { this.content = content }
}

class StorageTest {
    private val fs = FakeFileSystem()
    private val file = "/data/$CSV_FILE_NAME".toPath()
    private val store = CsvStore(fs, file)

    @Test
    fun missingFileHasOnlyHeader() = assertEquals("$CSV_HEADER\n", store.read())

    @Test
    fun appendedRowsSurviveReopening() {
        store.appendRow("a")
        store.appendRow("b")
        assertEquals("$CSV_HEADER\na\nb\n", CsvStore(fs, file).read())
        assertFalse(fs.exists("/data/$CSV_FILE_NAME.tmp".toPath()))
    }

    @Test
    fun appendsAfterFileWithoutTrailingNewline() {
        fs.createDirectories("/data".toPath())
        fs.write(file) { writeUtf8("$CSV_HEADER\na") }
        store.appendRow("b")
        assertEquals(listOf("a", "b"), csvRows(store.read()))
    }

    @Test
    fun backupIsCreatedAndUpdated() {
        val folder = FakeBackupFolder()
        backUp(folder, "$CSV_HEADER\na\n")
        backUp(folder, "$CSV_HEADER\na\nb\n")
        assertEquals("$CSV_HEADER\na\nb\n", folder.content)
    }

    @Test
    fun emptyAppDoesNotOverwriteFullBackup() {
        val full = "$CSV_HEADER\na\nb\n"
        val folder = FakeBackupFolder(full)
        assertFailsWith<BackupConflictException> { backUp(folder, "$CSV_HEADER\n") }
        assertEquals(full, folder.content)
    }
}
