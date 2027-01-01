package io.github.radoslawbiesek.tankowania

import androidx.compose.ui.window.ComposeUIViewController
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSBundle
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

@Suppress("unused", "FunctionName") // Wywoływane ze Swifta.
fun MainViewController(): UIViewController {
    val documents = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .first() as String
    val store = CsvStore(FileSystem.SYSTEM, documents.toPath() / CSV_FILE_NAME)
    val info = NSBundle.mainBundle
    val version = listOf("CFBundleShortVersionString", "CFBundleVersion")
        .joinToString(" / ") { info.objectForInfoDictionaryKey(it)?.toString() ?: "?" }

    lateinit var controller: UIViewController
    val folder = IosBackupFolder { controller }
    controller = ComposeUIViewController { App(store, folder, version) }
    return controller
}
