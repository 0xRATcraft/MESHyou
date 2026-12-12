package ru.ratcraft.meshyou.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.ratcraft.meshyou.data.remote.PluginCatalog
import ru.ratcraft.meshyou.data.remote.PluginCatalogEntry
import ru.ratcraft.meshyou.data.remote.PluginCatalogService
import ru.ratcraft.meshyou.plugin.InstalledPlugin
import ru.ratcraft.meshyou.plugin.PluginLayout
import ru.ratcraft.meshyou.plugin.PluginManager
import ru.ratcraft.meshyou.plugin.PluginManifest
import ru.ratcraft.meshyou.plugin.PluginRegistry
import ru.ratcraft.meshyou.plugin.PluginSettingsStore
import ru.ratcraft.meshyou.plugin.fsDelete
import ru.ratcraft.meshyou.plugin.joinPath
import ru.ratcraft.meshyou.plugin.pickPluginArchive

/**
 * Вкладка «Плагины»: установленные пакеты и каталог.
 *
 * Установка всегда требует подтверждения прав; обновления проверяются только
 * при открытии вкладки.
 */
@Composable
fun PluginsScreen(modifier: Modifier = Modifier) {
    var segment by remember { mutableStateOf(0) }
    var registry by remember { mutableStateOf(PluginManager.loadRegistry()) }
    var catalog by remember { mutableStateOf<PluginCatalog?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingManifest by remember { mutableStateOf<PluginManifest?>(null) }
    var pendingArchive by remember { mutableStateOf<String?>(null) }
    var pendingSha by remember { mutableStateOf<String?>(null) }
    var settingsManifest by remember { mutableStateOf<PluginManifest?>(null) }

    val scope = rememberCoroutineScope()
    val catalogService = remember { PluginCatalogService() }

    fun reload() {
        registry = PluginManager.loadRegistry()
    }

    LaunchedEffect(Unit) {
        isLoading = true
        catalogService.fetch(force = true)
            .onSuccess { catalog = it }
            .onFailure { message = it.message ?: "Каталог недоступен" }
        isLoading = false
    }

    fun requestInstall(archivePath: String, sha: String?) {
        runCatching { PluginManager.inspect(archivePath) }
            .onSuccess {
                pendingManifest = it
                pendingArchive = archivePath
                pendingSha = sha
            }
            .onFailure { message = it.message ?: "Не удалось прочитать пакет" }
    }

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegmentButton("Установленные", segment == 0) { segment = 0 }
            SegmentButton("Каталог", segment == 1) { segment = 1 }
        }
        Spacer(Modifier.height(12.dp))

        message?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
        }

        if (!ru.ratcraft.meshyou.plugin.isPluginEngineAvailable()) {
            Text(
                "Движок плагинов (QuickJS) не подключён в этой сборке: пакеты устанавливаются, " +
                    "но JS-код пока не исполняется.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }

        if (segment == 0) {
            InstalledList(
                plugins = registry.plugins,
                catalog = catalog,
                onInstallFile = {
                    val path = pickPluginArchive()
                    if (path == null) {
                        message = "Выбор файла недоступен на этой платформе или отменён"
                    } else {
                        requestInstall(path, null)
                    }
                },
                onToggle = { plugin, enabled ->
                    PluginManager.setEnabled(plugin.id, enabled)
                    reload()
                },
                onDelete = { plugin ->
                    PluginManager.uninstall(plugin.id)
                    reload()
                },
                onSettings = { plugin ->
                    settingsManifest = PluginManager.installedManifest(plugin)
                    if (settingsManifest == null) message = "Не удалось прочитать манифест плагина"
                }
            )
        } else {
            CatalogList(
                catalog = catalog,
                installed = registry,
                isLoading = isLoading,
                onRefresh = {
                    scope.launch {
                        isLoading = true
                        catalogService.fetch(force = true)
                            .onSuccess { catalog = it; message = null }
                            .onFailure { message = it.message }
                        isLoading = false
                    }
                },
                onInstall = { entry ->
                    if (entry.sha256.isBlank()) {
                        message = "В каталоге нет sha256 — установка запрещена"
                    } else {
                        scope.launch {
                            val target = joinPath(PluginLayout.tmpDir(), "${entry.id}-${entry.version}.myp")
                            if (!ru.ratcraft.meshyou.plugin.fsEnsureDir(PluginLayout.tmpDir())) {
                                message = "Нет доступа к временной папке плагинов"
                                return@launch
                            }
                            catalogService.downloadPackage(entry, target)
                                .onSuccess { requestInstall(target, entry.sha256) }
                                .onFailure { message = it.message }
                        }
                    }
                }
            )
        }
    }

    pendingManifest?.let { manifest ->
        PermissionsDialog(
            manifest = manifest,
            onConfirm = {
                val path = pendingArchive
                if (path != null) {
                    runCatching { PluginManager.install(path, pendingSha) }
                        .onSuccess {
                            message = "Плагин «${it.name}» установлен"
                            reload()
                        }
                        .onFailure { message = it.message ?: "Ошибка установки" }
                    runCatching { fsDelete(path) }
                }
                pendingManifest = null
                pendingArchive = null
                pendingSha = null
            },
            onDismiss = {
                pendingArchive?.let { runCatching { fsDelete(it) } }
                pendingManifest = null
                pendingArchive = null
                pendingSha = null
            }
        )
    }

    settingsManifest?.let { manifest ->
        PluginSettingsDialog(manifest) { settingsManifest = null }
    }
}

@Composable
private fun PluginSettingsDialog(manifest: PluginManifest, onDismiss: () -> Unit) {
    val fields = manifest.contributes.settings.fields
    val initial = remember(manifest.id) { PluginSettingsStore.load(manifest.id) }
    val values = remember(manifest.id) {
        mutableStateMapOf<String, String>().apply {
            fields.forEach { field ->
                put(field.key, initial[field.key] ?: field.default.orEmpty())
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки «${manifest.name}»") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (fields.isEmpty()) {
                    Text("У плагина нет настроек", style = MaterialTheme.typography.bodyMedium)
                }
                fields.forEach { field ->
                    val current = values[field.key].orEmpty()
                    Text(
                        field.title.ifBlank { field.key },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    field.description?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when (field.type) {
                        "boolean" -> Switch(
                            checked = current.equals("true", ignoreCase = true),
                            onCheckedChange = { values[field.key] = it.toString() }
                        )
                        "enum" -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            field.options.forEach { option ->
                                TextButton(onClick = { values[field.key] = option }) {
                                    Text(if (option == current) "✓ $option" else option)
                                }
                            }
                        }
                        else -> OutlinedTextField(
                            value = current,
                            onValueChange = { values[field.key] = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                PluginSettingsStore.save(manifest.id, values.toMap())
                onDismiss()
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun SegmentButton(title: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick) { Text(title) }
    } else {
        OutlinedButton(onClick = onClick) { Text(title) }
    }
}

@Composable
private fun InstalledList(
    plugins: List<InstalledPlugin>,
    catalog: PluginCatalog?,
    onInstallFile: () -> Unit,
    onToggle: (InstalledPlugin, Boolean) -> Unit,
    onDelete: (InstalledPlugin) -> Unit,
    onSettings: (InstalledPlugin) -> Unit
) {
    Column {
        Button(onClick = onInstallFile) { Text("Установить из файла (.myp)") }
        Spacer(Modifier.height(12.dp))
        if (plugins.isEmpty()) {
            Text(
                "Плагинов пока нет. Установите пакет или выберите плагин в каталоге.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(plugins, key = { it.id }) { plugin ->
                val catalogVersion = catalog?.plugins?.firstOrNull { it.id == plugin.id }?.version
                val updateAvailable = catalogVersion != null &&
                    PluginManager.isUpdateAvailable(plugin, catalogVersion)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(plugin.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Версия ${plugin.version}" + if (updateAvailable) " · доступно обновление" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateAvailable) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = plugin.enabled, onCheckedChange = { onToggle(plugin, it) })
                            Spacer(Modifier.width(12.dp))
                            TextButton(onClick = { onSettings(plugin) }) { Text("Настройки") }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { onDelete(plugin) }) { Text("Удалить") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogList(
    catalog: PluginCatalog?,
    installed: PluginRegistry,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onInstall: (PluginCatalogEntry) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (catalog == null) "Каталог не загружен"
                else "Обновлено: ${catalog.updatedAt.ifBlank { "—" }} · Плагинов: ${catalog.pluginsCount}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRefresh, enabled = !isLoading) {
                Text(if (isLoading) "Загрузка…" else "Проверить")
            }
        }
        Spacer(Modifier.height(8.dp))
        val entries = catalog?.plugins.orEmpty()
        if (entries.isEmpty()) {
            Text(
                "В каталоге пока пусто.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.id }) { entry ->
                val installedPlugin = installed.plugins.firstOrNull { it.id == entry.id }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(entry.name, fontWeight = FontWeight.SemiBold)
                        entry.description?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "Версия ${entry.version}" + if (entry.verified) " · проверен" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        val label = when {
                            installedPlugin == null -> "Установить"
                            PluginManager.isUpdateAvailable(installedPlugin, entry.version) -> "Обновить"
                            else -> "Установлено"
                        }
                        Button(
                            onClick = { onInstall(entry) },
                            enabled = installedPlugin == null ||
                                PluginManager.isUpdateAvailable(installedPlugin, entry.version)
                        ) { Text(label) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsDialog(
    manifest: PluginManifest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Установить «${manifest.name}»?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Версия ${manifest.version}", style = MaterialTheme.typography.bodySmall)
                manifest.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(6.dp))
                Text("Плагин запросит доступ:", fontWeight = FontWeight.SemiBold)
                if (manifest.permissions.isEmpty()) {
                    Text("Разрешения не требуются", style = MaterialTheme.typography.bodySmall)
                } else {
                    manifest.permissions.forEach { permission ->
                        Text("• $permission", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Доступ к аккаунту, токенам и изменение данных на сервере плагину недоступны.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Установить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
