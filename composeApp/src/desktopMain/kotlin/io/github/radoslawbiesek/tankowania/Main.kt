package io.github.radoslawbiesek.tankowania

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import javax.swing.JFileChooser

fun main() {
    val dataDir = (System.getenv("TANKOWANIA_DIR")
        ?: "${System.getProperty("user.home")}/.local/share/tankowania").toPath()
    val store = CsvStore(FileSystem.SYSTEM, dataDir / CSV_FILE_NAME)
    val folder = DesktopBackupFolder(dataDir / "backup-folder.txt")
    singleWindowApplication(
        title = "Tankowania",
        state = WindowState(size = DpSize(390.dp, 844.dp)),
    ) {
        App(store, folder, "desktop")
    }
}

/** Wersja do pracy na komputerze; ścieżkę folderu pamięta w pliku tekstowym. */
class DesktopBackupFolder(private val config: Path) : BackupFolder {
    private val fs = FileSystem.SYSTEM

    private fun selected(): Path? =
        if (fs.exists(config)) fs.read(config) { readUtf8() }.toPath().takeIf(fs::exists) else null

    override fun selectedName(): String? = selected()?.name

    override fun pick(onResult: (Result<String?>) -> Unit) = onResult(
        runCatching {
            val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY }
            if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return@runCatching null
            fs.createDirectories(config.parent!!)
            fs.write(config) { writeUtf8(chooser.selectedFile.absolutePath) }
            selectedName()
        },
    )

    override fun read(fileName: String): String? {
        val file = checkNotNull(selected()) { "Nie wybrano folderu" } / fileName
        return if (fs.exists(file)) fs.read(file) { readUtf8() } else null
    }

    override fun write(fileName: String, content: String) {
        val file = checkNotNull(selected()) { "Nie wybrano folderu" } / fileName
        fs.write(file) { writeUtf8(content) }
    }
}
