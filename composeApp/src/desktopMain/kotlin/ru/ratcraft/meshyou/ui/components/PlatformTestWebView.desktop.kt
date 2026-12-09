package ru.ratcraft.meshyou.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.ratcraft.meshyou.ui.theme.ExpressiveCardShape
import ru.ratcraft.meshyou.ui.theme.PillShape

@Composable
actual fun rememberPlatformTestWebViewController(): PlatformTestWebViewController {
    return remember { PlatformTestWebViewController(supportsAiExtraction = false) }
}

@Composable
actual fun PlatformTestWebView(
    url: String,
    title: String,
    authToken: String,
    contingentGuid: String,
    isCollege: Boolean,
    apiSchoolUrl: String,
    apiBaseUrl: String,
    isGosuslugiProvider: Boolean,
    epguSessionId: String,
    epguAccessToken: String,
    epguUserId: String,
    isDarkTheme: Boolean,
    controller: PlatformTestWebViewController,
    onProgressChanged: (Int) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    onErrorChanged: (String?) -> Unit,
    onAiPromptExtracted: (String) -> Unit,
    modifier: Modifier
) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(url) {
        onLoadingChanged(false)
        onProgressChanged(100)
        onErrorChanged(null)
    }

    Box(
        modifier = modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = ExpressiveCardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInBrowser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = title.ifBlank { "Выполнение задания" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "На десктопе тесты МЭШ и ЦДЗ открываются в системном браузере.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(url)) },
                        shape = PillShape
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Копировать")
                    }
                    Button(
                        onClick = { runCatching { uriHandler.openUri(url) } },
                        shape = PillShape
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Открыть в браузере")
                    }
                }
            }
        }
    }
}
