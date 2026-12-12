package ru.ratcraft.meshyou.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.ratcraft.meshyou.plugin.PluginAction
import ru.ratcraft.meshyou.plugin.PluginStrings
import ru.ratcraft.meshyou.plugin.PluginUiNode

/** Строки плагина для {{key}} в текстах виджета. */
val LocalPluginStrings = staticCompositionLocalOf<Map<String, String>> { emptyMap() }

/**
 * Рендер декларативного дерева плагина M3-компонентами (§8.1).
 *
 * Плагин не присылает цвета, размеры и произвольный код — только узлы из
 * вайтлиста, поэтому виджет выглядит одинаково во всех темах и на всех ОС.
 */
@Composable
fun PluginWidgetViewport(
    node: PluginUiNode,
    modifier: Modifier = Modifier,
    onAction: (PluginAction) -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RenderNode(node, onAction)
    }
}

@Composable
private fun RenderNode(node: PluginUiNode, onAction: (PluginAction) -> Unit) {
    when (node) {
        is PluginUiNode.Card -> Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                node.title?.let {
                    Text(
                        PluginStrings.resolve(it, LocalPluginStrings.current),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                node.children.forEach { RenderNode(it, onAction) }
            }
        }

        is PluginUiNode.Row -> Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            node.children.forEach { child ->
                Box(Modifier.weight(1f, fill = false)) { RenderNode(child, onAction) }
            }
        }

        is PluginUiNode.Column -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            node.children.forEach { RenderNode(it, onAction) }
        }

        is PluginUiNode.ListItem -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            node.children.forEach { RenderNode(it, onAction) }
        }

        is PluginUiNode.TextNode -> Text(
            text = PluginStrings.resolve(node.value, LocalPluginStrings.current),
            style = when (node.style) {
                "title" -> MaterialTheme.typography.titleMedium
                "caption" -> MaterialTheme.typography.labelSmall
                "label" -> MaterialTheme.typography.labelLarge
                else -> MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (node.style == "title") FontWeight.SemiBold else FontWeight.Normal,
            color = if (node.style == "caption") MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface
        )

        is PluginUiNode.IconNode -> Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = node.name,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        is PluginUiNode.Progress -> LinearProgressIndicator(
            progress = { node.value },
            modifier = Modifier.fillMaxWidth().height(6.dp)
        )

        is PluginUiNode.Button -> TextButton(onClick = { node.action?.let(onAction) }) {
            Text(PluginStrings.resolve(node.label, LocalPluginStrings.current))
        }

        is PluginUiNode.Spacer -> Spacer(Modifier.height(node.heightDp.dp))

        is PluginUiNode.Chart -> Row(
            Modifier.fillMaxWidth().height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val max = node.values.maxOrNull()?.takeIf { it > 0f } ?: 1f
            node.values.forEach { value ->
                val ratio = (value / max).coerceIn(0.05f, 1f)
                Box(
                    Modifier
                        .weight(1f)
                        .height((48 * ratio).dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            RoundedCornerShape(3.dp)
                        )
                )
            }
        }

        is PluginUiNode.Unknown -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Неподдерживаемый элемент: ${node.type}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
