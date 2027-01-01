@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package io.github.radoslawbiesek.tankowania

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.BooleanVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSCocoaErrorDomain
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSError
import platform.Foundation.NSFileCoordinator
import platform.Foundation.NSFileCoordinatorWritingForReplacing
import platform.Foundation.NSFileReadNoSuchFileError
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeFolder
import platform.darwin.NSObject

private const val BOOKMARK_KEY = "backupFolderBookmark"

private class NSErrorException(val error: NSError) : Exception(error.localizedDescription)

/** Folder z systemowego wyboru plików, zapamiętany jako zakładka z prawem dostępu. */
class IosBackupFolder(private val presenter: () -> UIViewController) : BackupFolder {
    private val defaults = NSUserDefaults.standardUserDefaults

    // UIDocumentPicker trzyma delegata słabą referencją, więc musi żyć tutaj.
    private var pickerDelegate: PickerDelegate? = null

    override fun selectedName(): String? = runCatching { resolve()?.lastPathComponent }.getOrNull()

    override fun pick(onResult: (Result<String?>) -> Unit) {
        val delegate = PickerDelegate { url ->
            pickerDelegate = null
            onResult(
                runCatching {
                    url?.let {
                        withAccess(it) { saveBookmark(it) }
                        it.lastPathComponent
                    }
                },
            )
        }
        pickerDelegate = delegate
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeFolder))
        picker.delegate = delegate
        presenter().presentViewController(picker, animated = true, completion = null)
    }

    override fun read(fileName: String): String? = inFolder { folder ->
        var data: NSData? = null
        try {
            coordinated { coordinator, error ->
                coordinator.coordinateReadingItemAtURL(
                    url = folder.child(fileName),
                    options = 0u,
                    error = error,
                ) { url ->
                    guarded { data = throwing { NSData.dataWithContentsOfURL(url!!, 0u, it) } }
                }
            }
        } catch (e: NSErrorException) {
            val missing = e.error.domain == NSCocoaErrorDomain && e.error.code == NSFileReadNoSuchFileError
            if (missing) return@inFolder null
            throw e
        }
        val bytes = checkNotNull(data) { "Nie udało się odczytać kopii" }
        checkNotNull(NSString.create(bytes, NSUTF8StringEncoding)) { "Kopia nie jest w UTF-8" }.toString()
    }

    override fun write(fileName: String, content: String) = inFolder { folder ->
        val data = checkNotNull(NSString.create(string = content).dataUsingEncoding(NSUTF8StringEncoding))
        coordinated { coordinator, error ->
            coordinator.coordinateWritingItemAtURL(
                url = folder.child(fileName),
                options = NSFileCoordinatorWritingForReplacing,
                error = error,
            ) { url ->
                guarded { throwing { data.writeToURL(url!!, NSDataWritingAtomic, it) } }
            }
        }
    }

    private fun NSURL.child(name: String): NSURL = checkNotNull(URLByAppendingPathComponent(name))

    private fun <T> inFolder(block: (NSURL) -> T): T {
        val folder = checkNotNull(resolve()) { "Nie wybrano folderu" }
        return withAccess(folder) { block(folder) }
    }

    private fun <T> withAccess(url: NSURL, block: () -> T): T {
        val granted = url.startAccessingSecurityScopedResource()
        try {
            return block()
        } finally {
            if (granted) url.stopAccessingSecurityScopedResource()
        }
    }

    private fun saveBookmark(url: NSURL) {
        val bookmark = throwing {
            url.bookmarkDataWithOptions(0u, includingResourceValuesForKeys = null, relativeToURL = null, error = it)
        }
        defaults.setObject(checkNotNull(bookmark), forKey = BOOKMARK_KEY)
    }

    private fun resolve(): NSURL? = memScoped {
        val bookmark = defaults.dataForKey(BOOKMARK_KEY) ?: return null
        val stale = alloc<BooleanVar>()
        val url = throwing {
            NSURL.URLByResolvingBookmarkData(
                bookmark,
                options = 0u,
                relativeToURL = null,
                bookmarkDataIsStale = stale.ptr,
                error = it,
            )
        } ?: return null
        if (stale.value) withAccess(url) { saveBookmark(url) }
        url
    }
}

private fun <T> throwing(block: (CPointer<ObjCObjectVar<NSError?>>) -> T): T = memScoped {
    val error = alloc<ObjCObjectVar<NSError?>>()
    val result = block(error.ptr)
    error.value?.let { throw NSErrorException(it) }
    result
}

/**
 * Wyjątek Kotlina nie może przejść przez kod Objective-C koordynatora, dlatego
 * blok dostępu łapie go po swojej stronie, a tutaj rzucamy go ponownie.
 */
private fun coordinated(
    block: CoordinationScope.(NSFileCoordinator, CPointer<ObjCObjectVar<NSError?>>) -> Unit,
) {
    val scope = CoordinationScope()
    throwing { scope.block(NSFileCoordinator(filePresenter = null), it) }
    scope.failure?.let { throw it }
}

private class CoordinationScope {
    var failure: Throwable? = null

    fun guarded(block: () -> Unit) {
        failure = runCatching(block).exceptionOrNull()
    }
}

private class PickerDelegate(private val onPicked: (NSURL?) -> Unit) :
    NSObject(), UIDocumentPickerDelegateProtocol {

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) =
        onPicked(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onPicked(null)
}
