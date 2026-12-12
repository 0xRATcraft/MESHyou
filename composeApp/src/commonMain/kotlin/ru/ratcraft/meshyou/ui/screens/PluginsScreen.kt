package ru.ratcraft.meshyou.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import ru.ratcraft.meshyou.data.remote.PluginCatalog
import ru.ratcraft.meshyou.data.remote.PluginCatalogEntry
import ru.ratcraft.meshyou.data.remote.PluginCatalogService
import ru.ratcraft.meshyou.plugin.InstalledPlugin
import ru.ratcraft.meshyou.plugin.PluginLayout
import ru.ratcraft.meshyou.plugin.PluginAction
import ru.ratcraft.meshyou.plugin.PluginLinkPolicy
import ru.ratcraft.meshyou.plugin.PluginManager
import ru.ratcraft.meshyou.plugin.PluginRules
import ru.ratcraft.meshyou.plugin.PluginSandbox
import ru.ratcraft.meshyou.plugin.PluginManifest
import ru.ratcraft.meshyou.plugin.PluginRegistry
import ru.ratcraft.meshyou.plugin.PluginCallResult
import ru.ratcraft.meshyou.plugin.PluginCatalogValidator
import ru.ratcraft.meshyou.plugin.PluginRegistries
import ru.ratcraft.meshyou.plugin.PluginRuntimeHost
import ru.ratcraft.meshyou.plugin.PluginSettingsStore
import ru.ratcraft.meshyou.plugin.PluginUiParser
import ru.ratcraft.meshyou.plugin.PluginWidgetEntry
import ru.ratcraft.meshyou.plugin.PluginPrefs
import ru.ratcraft.meshyou.plugin.PluginStrings
import ru.ratcraft.meshyou.ui.components.LocalPluginStrings
import ru.ratcraft.meshyou.ui.theme.LocalUiStyle
import ru.ratcraft.meshyou.ui.theme.UiStyle
import ru.ratcraft.meshyou.ui.theme.liquidGlass
import ru.ratcraft.meshyou.ui.components.PluginWidgetViewport
import ru.ratcraft.meshyou.plugin.fsDelete
import ru.ratcraft.meshyou.plugin.fsEnsureDir
import ru.ratcraft.meshyou.plugin.fsWriteBytes
import ru.ratcraft.meshyou.plugin.joinPath
import ru.ratcraft.meshyou.ui.platform.rememberFilePickerLauncher
import kotlinx.serialization.json.Json

/**
 * Вкладка «Плагины»: установленные пакеты и каталог.
 *
 * Установка всегда требует подтверждения прав; обновления проверяются только
 * при открытии вкладки.
 */
@Composable
fun PluginsScreen(modifier: Modifier = Modifier) {
    var catalogOpen by remember { mutableStateOf(false) }
    var selectedEntry by remember { mutableStateOf<PluginCatalogEntry?>(null) }
    var registry by remember { mutableStateOf(PluginManager.loadRegistry()) }
    var catalog by remember { mutableStateOf<PluginCatalog?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingManifest by remember { mutableStateOf<PluginManifest?>(null) }
    var pendingArchive by remember { mutableStateOf<String?>(null) }
    var pendingSha by remember { mutableStateOf<String?>(null) }
    var settingsManifest by remember { mutableStateOf<PluginManifest?>(null) }
    var previewWidget by remember { mutableStateOf<PluginWidgetEntry?>(null) }
    var stringsLocale by remember { mutableStateOf(PluginPrefs.stringsLocale()) }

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

    fun requestInstall(archivePath: String, sha: String?, entry: PluginCatalogEntry? = null) {
        runCatching { PluginManager.inspect(archivePath) }
            .onSuccess { manifest ->
                if (entry != null && !PluginCatalogValidator.matchesCatalog(manifest, entry)) {
                    message = "Манифест не совпадает с записью каталога — установка заблокирована"
                    runCatching { fsDelete(archivePath) }
                    return@onSuccess
                }
                pendingManifest = manifest
                pendingArchive = archivePath
                pendingSha = sha
            }
            .onFailure { message = it.message ?: "Не удалось прочитать пакет" }
    }

    fun installFromCatalog(entry: PluginCatalogEntry) {
        if (entry.sha256.isBlank()) {
            message = "В каталоге нет sha256 — установка запрещена"
            return
        }
        scope.launch {
            val target = joinPath(PluginLayout.tmpDir(), "${entry.id}-${entry.version}.myp")
            if (!fsEnsureDir(PluginLayout.tmpDir())) {
                message = "Нет доступа к временной папке плагинов"
                return@launch
            }
            catalogService.downloadPackage(entry, target)
                .onSuccess { requestInstall(target, entry.sha256, entry) }
                .onFailure { message = it.message }
        }
    }

    val pickPackage = rememberFilePickerLauncher { picked ->
        if (picked == null) {
            message = "Файл не выбран"
        } else {
            val safeName = picked.name.substringAfterLast('/').ifBlank { "plugin.myp" }
            val target = joinPath(PluginLayout.tmpDir(), safeName)
            runCatching {
                fsEnsureDir(PluginLayout.tmpDir())
                if (!fsWriteBytes(target, picked.bytes)) error("не удалось записать файл")
            }.onSuccess {
                requestInstall(target, null)
            }.onFailure {
                message = "Не удалось сохранить пакет: ${it.message}"
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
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

        if (selectedEntry == null && !catalogOpen) {
            PluginSectionCard("Установка из файла") {
                Text(
                    "Выберите скачанный пакет .myp — приложение проверит манифест и покажет права.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { pickPackage() }) { Text("Выбрать .myp") }
            }
            Spacer(Modifier.height(12.dp))
            PluginSectionCard("Каталог плагинов") {
                Text(
                    "Плагины, собранные сообществом. Внутри каталога можно открыть страницу плагина и скачать его.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { catalogOpen = true }) { Text("Открыть каталог") }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Установленные",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            val stringOverrides = remember(registry) { PluginRegistries.stringOverrides(registry) }
            if (stringOverrides.isNotEmpty()) {
                Text(
                    "Надписи изменены плагином ${stringOverrides.first()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }
            val pluginLocales = remember(registry) { PluginStrings.availableLocales(registry) }
            if (pluginLocales.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    Text(
                        "Язык надписей:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp, top = 10.dp)
                    )
                    TextButton(onClick = {
                        stringsLocale = null
                        PluginPrefs.setStringsLocale(null)
                    }) {
                        Text(
                            "Общий",
                            fontWeight = if (stringsLocale == null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    pluginLocales.forEach { (code, name) ->
                        TextButton(onClick = {
                            stringsLocale = code
                            PluginPrefs.setStringsLocale(code)
                        }) {
                            Text(
                                name,
                                fontWeight = if (stringsLocale == code) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            InstalledList(
                plugins = registry.plugins,
                catalog = catalog,
                widgetsByPlugin = remember(registry) {
                    PluginRegistries.widgets(registry).groupBy { it.pluginId }
                },
                commandsByPlugin = remember(registry) {
                    PluginRegistries.commands(registry)
                        .groupBy { it.first }
                        .mapValues { entry -> entry.value.map { it.third } }
                },
                onCommand = { plugin, command ->
                    message = when (val result = PluginRuntimeHost.callCommand(plugin.id, command)) {
                        is PluginCallResult.Success -> "Команда «$command» выполнена"
                        is PluginCallResult.Failure -> "Ошибка команды: ${result.message}"
                        PluginCallResult.EngineUnavailable ->
                            "Движок плагинов не подключён в этой сборке"
                    }
                },
                onInstallFile = { pickPackage() },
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
                },
                onResetCrashes = { plugin ->
                    PluginSandbox.resetCrashes(plugin.id)
                    reload()
                },
                onPreview = { widget -> previewWidget = widget }
            )
        } else if (selectedEntry != null) {
            val entry = selectedEntry!!
            PluginEntryDetail(
                entry = entry,
                installed = registry.plugins.firstOrNull { it.id == entry.id },
                onBack = { selectedEntry = null },
                onInstall = { installFromCatalog(it) }
            )
        } else if (catalogOpen) {
            CatalogScreen(
                catalog = catalog,
                installed = registry,
                isLoading = isLoading,
                onBack = { catalogOpen = false },
                onRefresh = {
                    scope.launch {
                        isLoading = true
                        catalogService.fetch(force = true)
                            .onSuccess { catalog = it; message = null }
                            .onFailure { message = it.message }
                        isLoading = false
                    }
                },
                onInstall = { installFromCatalog(it) },
                onSelect = { selectedEntry = it }
            )
        }
    }

    pendingManifest?.let { manifest ->
        PermissionsDialog(
            manifest = manifest,
            onConfirm = { memoryMb ->
                val path = pendingArchive
                if (path != null) {
                    runCatching { PluginManager.install(path, pendingSha, memoryMb) }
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

    previewWidget?.let { widget ->
        PluginPreviewDialog(widget, onDismiss = { previewWidget = null }, locale = stringsLocale)
    }
}

@Composable
private fun PluginPreviewDialog(
    widget: PluginWidgetEntry,
    onDismiss: () -> Unit,
    locale: String? = null
) {
    val result = remember(widget) { PluginRuntimeHost.callWidget(widget.pluginId, widget.widgetId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${widget.title} · ${widget.pluginName}") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when (result) {
                    is PluginCallResult.Success -> {
                        val node = remember(result.json) {
                            runCatching { PluginUiParser.parse(Json.parseToJsonElement(result.json)) }
                                .getOrDefault(ru.ratcraft.meshyou.plugin.PluginUiNode.Unknown("json"))
                        }
                        val strings = remember(locale) { PluginStrings.load(locale = locale).values }
                        CompositionLocalProvider(LocalPluginStrings provides strings) {
                            PluginWidgetViewport(node, onAction = { action ->
                                if (action is PluginAction.OpenUrl && PluginLinkPolicy.allows(widget.pluginId, action.url)) {
                                    ru.ratcraft.meshyou.ui.platform.openExternalUrl(action.url)
                                }
                            })
                        }
                    }
                    is PluginCallResult.Failure -> Text("Ошибка плагина: ${result.message}")
                    PluginCallResult.EngineUnavailable -> Text(
                        "Движок плагинов (QuickJS) не подключён в этой сборке — предпросмотр недоступен.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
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
    widgetsByPlugin: Map<String, List<PluginWidgetEntry>>,
    commandsByPlugin: Map<String, List<String>>,
    onInstallFile: () -> Unit,
    onToggle: (InstalledPlugin, Boolean) -> Unit,
    onDelete: (InstalledPlugin) -> Unit,
    onSettings: (InstalledPlugin) -> Unit,
    onResetCrashes: (InstalledPlugin) -> Unit,
    onCommand: (InstalledPlugin, String) -> Unit,
    onPreview: (PluginWidgetEntry) -> Unit
) {
    Column {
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
                val isGlass = LocalUiStyle.current == UiStyle.LIQUID_GLASS
                Card(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (isGlass) Modifier.liquidGlass(RoundedCornerShape(20.dp))
                            else Modifier
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isGlass) Color.Transparent
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(plugin.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Версия ${plugin.version}" + if (updateAvailable) " · доступно обновление" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateAvailable) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (plugin.permissions.isNotEmpty()) {
                            Text(
                                "Права: ${plugin.permissions.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (plugin.crashes > 0) {
                            Text(
                                if (plugin.enabled) {
                                    "Сбоев подряд: ${plugin.crashes} из ${PluginRules.MAX_CONSECUTIVE_CRASHES}"
                                } else {
                                    "Отключён после ${plugin.crashes} сбоев подряд"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = plugin.enabled, onCheckedChange = { onToggle(plugin, it) })
                            Spacer(Modifier.width(12.dp))
                                widgetsByPlugin[plugin.id]?.let { widgets ->
                                    widgets.forEach { widget ->
                                        TextButton(onClick = { onPreview(widget) }) {
                                            Text(if (widgets.size == 1) "Предпросмотр" else widget.title)
                                        }
                                        Spacer(Modifier.width(4.dp))
                                    }
                                }
                                commandsByPlugin[plugin.id]?.forEach { command ->
                                    TextButton(onClick = { onCommand(plugin, command) }) {
                                        Text(command)
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }
                            TextButton(onClick = { onSettings(plugin) }) { Text("Настройки") }
                            if (plugin.crashes > 0) {
                                Spacer(Modifier.width(4.dp))
                                TextButton(onClick = { onResetCrashes(plugin) }) { Text("Сбросить") }
                            }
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
    onInstall: (PluginCatalogEntry) -> Unit,
    onSelect: (PluginCatalogEntry) -> Unit = {}
) {
    Column {
        val check = remember(catalog) {
            catalog?.let {
                ru.ratcraft.meshyou.plugin.PluginCatalogValidator.validate(
                    it,
                    ru.ratcraft.meshyou.generated.APP_VERSION_NAME
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (catalog == null) "Каталог не загружен"
                else buildString {
                    append("Обновлено: ${catalog.updatedAt.ifBlank { "—" }}")
                    append(" · Плагинов: ${catalog.pluginsCount}")
                    val hidden = check?.hidden ?: 0
                    if (hidden > 0) append(" · скрыто: $hidden")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRefresh, enabled = !isLoading) {
                Text(if (isLoading) "Загрузка…" else "Проверить")
            }
        }
        Spacer(Modifier.height(8.dp))
        var query by remember { mutableStateOf("") }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text("Поиск по названию, id или тегу") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        val allEntries = check?.visible?.map { it.entry } ?: catalog?.plugins.orEmpty()
        val entries = allEntries.filter { entry ->
            query.isBlank() || listOfNotNull(
                entry.name,
                entry.id,
                entry.description,
                entry.author,
                entry.category
            ).plus(entry.tags).any { it.contains(query.trim(), ignoreCase = true) }
        }
        if (allEntries.isEmpty()) {
            Text(
                "В каталоге пока пусто.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        if (entries.isEmpty()) {
            Text(
                "Ничего не найдено по запросу «${query.trim()}».",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entries, key = { it.id }) { entry ->
                val installedPlugin = installed.plugins.firstOrNull { it.id == entry.id }
                val isGlass = LocalUiStyle.current == UiStyle.LIQUID_GLASS
                Card(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(entry) }
                        .then(
                            if (isGlass) Modifier.liquidGlass(RoundedCornerShape(20.dp))
                            else Modifier
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isGlass) Color.Transparent
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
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
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val limits = remember(manifest.id) {
        ru.ratcraft.meshyou.plugin.PluginMemoryPolicy.limits(
            recommendedMb = manifest.runtime.memory.recommendedMb,
            minMb = manifest.runtime.memory.minMb,
            libraries = manifest.runtime.libraries
        ).getOrNull() ?: ru.ratcraft.meshyou.plugin.PluginMemoryPolicy.Limits(
            effectiveMinMb = ru.ratcraft.meshyou.plugin.PluginMemoryPolicy.BASE_MB,
            recommendedMb = ru.ratcraft.meshyou.plugin.PluginMemoryPolicy.DEFAULT_MB
        )
    }
    val values = remember(limits) { limits.values }
    var memoryMb by remember(manifest.id) { mutableStateOf(limits.recommendedMb) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Установить «${manifest.name}»?") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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

                val libraries = manifest.runtime.libraries
                if (libraries.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Встроенные библиотеки:", fontWeight = FontWeight.SemiBold)
                    Text(libraries.joinToString(", ") { "mesh.lib.$it" }, style = MaterialTheme.typography.bodySmall)
                }
                val connectors = manifest.runtime.network.connectors
                if (connectors.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Сетевые коннекторы:", fontWeight = FontWeight.SemiBold)
                    Text(connectors.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Память: $memoryMb МБ" +
                        if (memoryMb < limits.recommendedMb) " · меньше рекомендованной ${limits.recommendedMb} МБ" else "",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Рекомендуется: ${limits.recommendedMb} МБ, минимум ${limits.effectiveMinMb} МБ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (values.size > 1) {
                    val index = values.indexOf(memoryMb).coerceAtLeast(0)
                    Slider(
                        value = index.toFloat(),
                        onValueChange = { raw ->
                            val position = raw.roundToInt().coerceIn(0, values.lastIndex)
                            memoryMb = values[position]
                        },
                        valueRange = 0f..values.lastIndex.toFloat(),
                        steps = (values.size - 2).coerceAtLeast(0)
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    "Доступ к аккаунту, токенам и изменение данных на сервере плагину недоступны.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(memoryMb) }) { Text("Установить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

/** Блок настроек в стиле остальных экранов: заголовок + содержимое. */
@Composable
private fun PluginSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val isGlass = LocalUiStyle.current == UiStyle.LIQUID_GLASS
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isGlass) Modifier.liquidGlass(shape)
                else Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun CatalogScreen(
    catalog: PluginCatalog?,
    installed: PluginRegistry,
    isLoading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onInstall: (PluginCatalogEntry) -> Unit,
    onSelect: (PluginCatalogEntry) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        LaunchedEffect(catalog == null) {
            if (catalog == null && !isLoading) onRefresh()
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Назад") }
            Spacer(Modifier.width(4.dp))
            Text(
                "Каталог плагинов",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        if (catalog == null) {
            Text(
                if (isLoading) "Загрузка каталога…" else "Каталог не загружен",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRefresh) { Text("Повторить") }
        } else {
            CatalogList(
                catalog = catalog,
                installed = installed,
                isLoading = isLoading,
                onRefresh = onRefresh,
                onInstall = onInstall,
                onSelect = onSelect
            )
        }
    }
}

@Composable
private fun PluginEntryDetail(
    entry: PluginCatalogEntry,
    installed: InstalledPlugin?,
    onBack: () -> Unit,
    onInstall: (PluginCatalogEntry) -> Unit
) {
    val canInstall = installed == null || PluginManager.isUpdateAvailable(installed, entry.version)
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Назад") }
            Spacer(Modifier.width(4.dp))
            Text(
                "Плагин",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
        PluginSectionCard(entry.name) {
            Text(
                "Версия ${entry.version}" + (entry.author?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            entry.description?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            if (entry.permissions.isNotEmpty()) {
                Text(
                    "Права: ${entry.permissions.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (entry.libraries.isNotEmpty()) {
                Text(
                    "Библиотеки: ${entry.libraries.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (entry.connectors.isNotEmpty()) {
                Text(
                    "Коннекторы: ${entry.connectors.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            entry.memoryRecommendedMb?.let {
                Text(
                    "Память: $it МБ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            installed?.let {
                Text(
                    "Установлено: версия ${it.version}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { onInstall(entry) }, enabled = canInstall) {
                Text(
                    when {
                        installed == null -> "Скачать и установить"
                        canInstall -> "Обновить до ${entry.version}"
                        else -> "Установлено"
                    }
                )
            }
        }
    }
}
