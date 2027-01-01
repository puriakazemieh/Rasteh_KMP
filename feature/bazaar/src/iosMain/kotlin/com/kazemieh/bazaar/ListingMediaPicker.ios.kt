package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.*
import platform.UIKit.UIApplication
import platform.darwin.NSObject
import platform.Foundation.NSData
import platform.Foundation.getBytes
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned

actual class ListingMediaPicker actual constructor() {
    private var delegate: PHPickerViewControllerDelegateProtocol? = null
    private var onMediaSelect: ((ByteArray, Boolean) -> Unit)? = null

    @Composable
    actual fun InitializeListingMediaPicker(onMediaSelect: (bytes: ByteArray, isVideo: Boolean) -> Unit) {
        this.onMediaSelect = onMediaSelect
    }

    private var cameraDelegate: NSObject? = null
    actual val supportsCamera: Boolean
        get() = UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)

    @OptIn(ExperimentalForeignApi::class)
    actual fun capture(unavailable: () -> Unit) {
        var presenter = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return unavailable()
        while (presenter.presentedViewController != null) presenter = presenter.presentedViewController ?: break
        if (!supportsCamera) return unavailable()
        val camera = UIImagePickerController()
        camera.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        val listener = object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
            override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                picker.dismissViewControllerAnimated(true, null)
                cameraDelegate = null
            }

            override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
                val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                picker.dismissViewControllerAnimated(true, null)
                cameraDelegate = null
                val jpeg = image?.let { UIImageJPEGRepresentation(it, 0.72) }
                if (jpeg != null && jpeg.length <= 4194304uL) onMediaSelect?.invoke(jpeg.toByteArray(), false)
                else onMediaSelect?.invoke(byteArrayOf(), false)
            }
        }
        cameraDelegate = listener
        camera.delegate = listener
        presenter.presentViewController(camera, true, null)
    }

    actual fun open() {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter
        configuration.selectionLimit = 1

        val picker = PHPickerViewController(configuration)
        delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
            override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                picker.dismissViewControllerAnimated(true, null)
                val result = didFinishPicking.firstOrNull() as? PHPickerResult
                val itemProvider = result?.itemProvider

                if (itemProvider != null) {
                    val isVideo = itemProvider.hasItemConformingToTypeIdentifier("public.movie")
                    val typeIdentifier = if (isVideo) "public.movie" else "public.image"

                    itemProvider.loadDataRepresentationForTypeIdentifier(typeIdentifier) { data, error ->
                        if (data != null) {
                            platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) {
                                onMediaSelect?.invoke(if (data.length > 4194304uL) ByteArray(0) else data.toByteArray(), isVideo)
                            }
                        }
                    }
                }
            }
        }

        picker.delegate = delegate
        var presenter = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        while (presenter.presentedViewController != null) presenter = presenter.presentedViewController ?: break
        presenter.presentViewController(picker, true, null)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val byteArray = ByteArray(size)
    if (size > 0) {
        byteArray.usePinned { pinned ->
            getBytes(pinned.addressOf(0), length)
        }
    }
    return byteArray
}
