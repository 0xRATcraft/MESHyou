package ru.mesh.expressive.ui.platform

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSUUID
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerModeImport
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceTypeCamera
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private val retainedPickerDelegates = mutableSetOf<Any>()

private fun currentPresenter(): UIViewController? {
    val application = UIApplication.sharedApplication
    val window = application.keyWindow
        ?: application.windows.firstOrNull { (it as? UIWindow)?.isKeyWindow == true } as? UIWindow
    var controller = window?.rootViewController ?: return null
    while (controller.presentedViewController != null) {
        controller = controller.presentedViewController!!
    }
    return controller
}

private fun presentPicker(controller: UIViewController, delegate: Any): Boolean {
    val presenter = currentPresenter() ?: return false
    retainedPickerDelegates.add(delegate)
    presenter.presentViewController(controller, animated = true, completion = null)
    return true
}

private fun dismissPicker(controller: UIViewController, delegate: Any, completion: () -> Unit) {
    controller.dismissViewControllerAnimated(true) {
        retainedPickerDelegates.remove(delegate)
        completion()
    }
}

private fun temporaryPath(prefix: String, extension: String): String {
    val safeExtension = extension.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "bin" }
    val directory = NSTemporaryDirectory().trimEnd('/')
    return "$directory/$prefix-${NSUUID().UUIDString}.$safeExtension"
}

private fun writeTemporaryData(data: NSData, prefix: String, extension: String): String? {
    val path = temporaryPath(prefix, extension)
    return path.takeIf { data.writeToFile(it, atomically = true) }
}

private fun copyPickedFile(url: NSURL, prefix: String): String? {
    val data = NSData.dataWithContentsOfURL(url) ?: return null
    val extension = url.pathExtension?.takeIf { it.isNotBlank() } ?: "jpg"
    return writeTemporaryData(data, prefix, extension)
}

internal fun NSData.toByteArrayOrNull(): ByteArray? {
    val count = length.toInt()
    if (count <= 0) return null
    val source = bytes?.reinterpret<ByteVar>() ?: return null
    return ByteArray(count) { index -> source[index] }
}

internal fun iosMimeTypeForExtension(extension: String): String = when (extension.lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "heic" -> "image/heic"
    "heif" -> "image/heif"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "pdf" -> "application/pdf"
    "txt" -> "text/plain"
    "csv" -> "text/csv"
    "doc" -> "application/msword"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "xls" -> "application/vnd.ms-excel"
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "ppt" -> "application/vnd.ms-powerpoint"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    "zip" -> "application/zip"
    else -> "application/octet-stream"
}

internal fun launchIosPhotoPicker(onPicked: (String?) -> Unit) {
    val configuration = PHPickerConfiguration().apply {
        selectionLimit = 1
        filter = PHPickerFilter.imagesFilter()
    }
    val picker = PHPickerViewController(configuration = configuration)
    val delegate = PhotoPickerDelegate(onPicked)
    picker.delegate = delegate
    if (!presentPicker(picker, delegate)) onPicked(null)
}

internal fun launchIosDocumentPicker(onPicked: (PickedFile?) -> Unit) {
    val picker = UIDocumentPickerViewController(
        documentTypes = listOf("public.item"),
        inMode = UIDocumentPickerModeImport
    )
    picker.allowsMultipleSelection = false
    val delegate = DocumentPickerDelegate(onPicked)
    picker.delegate = delegate
    if (!presentPicker(picker, delegate)) onPicked(null)
}

internal fun launchIosCamera(onCaptured: (String?) -> Unit) {
    if (!UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceTypeCamera)) {
        showPlatformToast("Камера недоступна на этом устройстве")
        onCaptured(null)
        return
    }
    val picker = UIImagePickerController()
    picker.sourceType = UIImagePickerControllerSourceTypeCamera
    picker.mediaTypes = listOf("public.image")
    picker.allowsEditing = false
    val delegate = CameraPickerDelegate(onCaptured)
    picker.delegate = delegate
    if (!presentPicker(picker, delegate)) onCaptured(null)
}

internal fun createIosBrokenCameraJpegPath(): String? {
    val invalidJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x00, 0x00)
    val data = invalidJpeg.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = invalidJpeg.size.toULong())
    }
    return writeTemporaryData(data, "BROKEN_IMG", "jpg")
}

private class PhotoPickerDelegate(
    private val onPicked: (String?) -> Unit
) : platform.Foundation.NSObject(), PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
        if (result == null) {
            dismissPicker(picker, this) { onPicked(null) }
            return
        }
        result.itemProvider.loadFileRepresentationForTypeIdentifier("public.image") { url, _ ->
            val path = url?.let { copyPickedFile(it, "PICKED_IMG") }
            dispatch_async(dispatch_get_main_queue()) {
                dismissPicker(picker, this) { onPicked(path) }
            }
        }
    }
}

private class DocumentPickerDelegate(
    private val onPicked: (PickedFile?) -> Unit
) : platform.Foundation.NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>
    ) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        val pickedFile = url?.let { selected ->
            val name = selected.lastPathComponent?.takeIf { it.isNotBlank() } ?: "file"
            val extension = selected.pathExtension?.takeIf { it.isNotBlank() }
                ?: name.substringAfterLast('.', "")
            val copiedPath = copyPickedFile(selected, "PICKED_FILE")
            val copiedUrl = copiedPath?.let { NSURL.fileURLWithPath(it) }
            val data = copiedUrl?.let { NSData.dataWithContentsOfURL(it) }
            val bytes = data?.toByteArrayOrNull()
            if (bytes == null) null else PickedFile(
                name = name,
                bytes = bytes,
                mimeType = iosMimeTypeForExtension(extension)
            )
        }
        dismissPicker(controller, this) { onPicked(pickedFile) }
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        dismissPicker(controller, this) { onPicked(null) }
    }
}

private class CameraPickerDelegate(
    private val onCaptured: (String?) -> Unit
) : platform.Foundation.NSObject(),
    UIImagePickerControllerDelegateProtocol,
    UINavigationControllerDelegateProtocol {
    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>
    ) {
        val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
        val path = image?.let { UIImageJPEGRepresentation(it, 0.92) }
            ?.let { writeTemporaryData(it, "CAMERA_IMG", "jpg") }
        dismissPicker(picker, this) { onCaptured(path) }
    }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
        dismissPicker(picker, this) { onCaptured(null) }
    }
}
