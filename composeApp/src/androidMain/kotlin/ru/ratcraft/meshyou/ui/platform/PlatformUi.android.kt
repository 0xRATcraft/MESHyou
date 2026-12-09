package ru.ratcraft.meshyou.ui.platform

import android.graphics.BitmapFactory
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

private var appContextRef: Context? = null

/**
 * Единая инициализация Android-контекста для всех platform-холдеров.
 *
 * Вызывается из MainActivity.onCreate() до setContent(), поэтому к моменту
 * первого нажатия «Войти» контекст уже доступен. Без этого openBrowserUrl()
 * падал с «Android Context не инициализирован».
 */
fun initAndroidPlatform(context: Context) {
    val app = context.applicationContext
    appContextRef = app
    ru.ratcraft.meshyou.data.remote.AndroidPlatformHolder.appContext = app
    ru.ratcraft.meshyou.util.initAndroidPlatformUtils(app)
    initAndroidFileOps(app)
    runCatching { ru.ratcraft.meshyou.ui.screens.initAndroidWidgetsSection(app) }
}

@Composable
actual fun InitPlatformUi() {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(context) {
        initAndroidPlatform(context)
    }
}

actual fun showPlatformToast(message: String) {
    PlatformMessages.emit(message)
    val ctx = appContextRef ?: return
    Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
}

actual fun openExternalUrl(url: String) {
    val ctx = appContextRef ?: return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    } catch (_: Exception) {}
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberImagePickerLauncher(onPicked: (pathOrUri: String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
        }
        onPicked(uri?.toString())
    }
    return { launcher.launch("image/*") }
}

@Composable
actual fun rememberFilePickerLauncher(onPicked: (PickedFile?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            onPicked(null)
            return@rememberLauncherForActivityResult
        }
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var name = "file_${System.currentTimeMillis()}"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    name = cursor.getString(idx) ?: name
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                onPicked(PickedFile(name = name, bytes = bytes, mimeType = mimeType))
            } else {
                onPicked(null)
            }
        } catch (_: Exception) {
            onPicked(null)
        }
    }
    return { launcher.launch(arrayOf("*/*")) }
}

actual fun isAndroidPlatform(): Boolean = true

actual fun isDesktopPlatform(): Boolean = false

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? = runCatching {
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()
