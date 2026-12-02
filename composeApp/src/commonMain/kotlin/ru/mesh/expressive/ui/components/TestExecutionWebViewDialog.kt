package ru.mesh.expressive.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.mesh.expressive.ui.viewmodel.MeshMainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestExecutionWebViewDialog(viewModel: MeshMainViewModel) {
    val activeUrl by viewModel.activeTestExecutionUrl.collectAsState()
    val activeTitle by viewModel.activeTestExecutionTitle.collectAsState()
    val profile by viewModel.studentProfile.collectAsState()
    val uriHandler = LocalUriHandler.current

    if (activeUrl != null) {
        val targetUrl = activeUrl!!
        var progress by remember { mutableIntStateOf(0) }
        var isPageLoading by remember { mutableStateOf(true) }
        var loadErrorText by remember(targetUrl) { mutableStateOf<String?>(null) }
        val controller = rememberPlatformTestWebViewController()

        val token = viewModel.sessionManager.authToken?.replace("Bearer ", "")?.trim() ?: ""
        val contingentGuid = profile.contingentGuid.trim()
        val activeRegion = viewModel.sessionManager.getActiveRegion()

        Dialog(
            onDismissRequest = { viewModel.closeTestExecution() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            PlatformBackHandler {
                viewModel.closeTestExecution()
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = activeTitle ?: "Выполнение задания",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            ExpressiveIconButton(
                                tooltipText = "Закрыть",
                                onClick = { viewModel.closeTestExecution() }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                            }
                        },
                        actions = {
                            if (controller.supportsAiExtraction) {
                                ExpressiveIconButton(
                                    tooltipText = "Копировать задания для ИИ",
                                    onClick = { controller.extractAiTasks() }
                                ) {
                                    AiCopyTasksIcon()
                                }
                            }
                            ExpressiveIconButton(
                                tooltipText = "Обновить",
                                onClick = { controller.reload() }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
                            }
                            ExpressiveIconButton(
                                tooltipText = "В браузере",
                                onClick = { runCatching { uriHandler.openUri(targetUrl) } }
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = "В браузере")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    PlatformTestWebView(
                        url = targetUrl,
                        title = activeTitle.orEmpty(),
                        authToken = token,
                        contingentGuid = contingentGuid,
                        isCollege = activeRegion.isCollege,
                        apiSchoolUrl = activeRegion.apiSchoolUrl,
                        apiBaseUrl = activeRegion.apiBaseUrl,
                        controller = controller,
                        onProgressChanged = { progress = it },
                        onLoadingChanged = { isPageLoading = it },
                        onErrorChanged = { loadErrorText = it },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isPageLoading && progress in 0..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .height(3.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!loadErrorText.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = loadErrorText!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiCopyTasksIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(26.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.SmartToy,
            contentDescription = "Копировать задания в JSON для ИИ",
            modifier = Modifier
                .size(21.dp)
                .align(Alignment.TopStart)
        )
        Box(
            modifier = Modifier
                .size(13.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(9.dp)
            )
        }
    }
}

@Preview
@Composable
fun AiCopyTasksIconPreview() {
    MaterialTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            AiCopyTasksIcon()
        }
    }
}
