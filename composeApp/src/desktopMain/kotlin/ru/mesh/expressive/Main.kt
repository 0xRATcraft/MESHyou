package ru.mesh.expressive

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Color
import java.awt.Dimension
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent

fun main() {
    System.setProperty("sun.awt.noerasebackground", "true")
    System.setProperty("skiko.vsync.enabled", "false")

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Дневник МЭШ Expressive",
            resizable = true,
            state = rememberWindowState(width = 1180.dp, height = 800.dp)
        ) {
            LaunchedEffect(window) {
                window.isResizable = true
                window.minimumSize = Dimension(380, 520)
                window.maximumSize = null
                val darkBg = Color(0x14, 0x15, 0x18)
                window.background = darkBg
                window.rootPane?.background = darkBg
                window.contentPane.background = darkBg
                window.addComponentListener(object : ComponentAdapter() {
                    override fun componentResized(e: ComponentEvent?) {
                        window.rootPane?.revalidate()
                        window.contentPane.revalidate()
                        window.repaint()
                    }
                })
            }
            App()
        }
    }
}
