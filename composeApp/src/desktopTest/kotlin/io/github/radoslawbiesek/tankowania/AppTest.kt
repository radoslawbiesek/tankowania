package io.github.radoslawbiesek.tankowania

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.io.File
import javax.imageio.ImageIO
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AppTest {
    @Test
    fun addingRowSavesItLocallyAndInBackup() = runComposeUiTest {
        val dir = createTempDirectory("tankowania").toOkioPath()
        val backupDir = (dir / "iCloud").also(FileSystem.SYSTEM::createDirectories)
        FileSystem.SYSTEM.write(dir / "folder.txt") { writeUtf8(backupDir.toString()) }
        val store = CsvStore(FileSystem.SYSTEM, dir / CSV_FILE_NAME)
        setContent { App(store, DesktopBackupFolder(dir / "folder.txt"), "test") }

        onNodeWithText("Dodaj testowy wiersz").performClick()
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithText("Kopia zapisana", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Wiersze w CSV: 1").assertExists()
        assertEquals(1, csvRows(store.read()).size)
        assertEquals(store.read(), FileSystem.SYSTEM.read(backupDir / CSV_FILE_NAME) { readUtf8() })
        File("build/screenshots").mkdirs()
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File("build/screenshots/app.png"))
    }
}
