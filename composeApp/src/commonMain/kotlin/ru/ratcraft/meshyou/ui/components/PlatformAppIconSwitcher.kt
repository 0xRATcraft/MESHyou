package ru.ratcraft.meshyou.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class PlatformAppIconOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    val mipmapName: String
) {
    DEFAULT(
        id = "DEFAULT",
        title = "Expressive",
        subtitle = "По умолчанию",
        aliasClassName = "ru.ratcraft.meshyou.MainActivityAliasDefault",
        mipmapName = "ic_launcher"
    ),
    MESH(
        id = "MESH",
        title = "Обычный МЭШ",
        subtitle = "Классическая",
        aliasClassName = "ru.ratcraft.meshyou.MainActivityAliasMesh",
        mipmapName = "ic_launcher_mesh"
    ),
    COLLEGE(
        id = "COLLEGE",
        title = "МЭШ Колледж",
        subtitle = "Синяя",
        aliasClassName = "ru.ratcraft.meshyou.MainActivityAliasCollege",
        mipmapName = "ic_launcher_college"
    ),
    AUTIST1337(
        id = "AUTIST1337",
        title = "autist1337",
        subtitle = "Особая",
        aliasClassName = "ru.ratcraft.meshyou.MainActivityAliasAutist1337",
        mipmapName = "ic_launcher_autist1337"
    )
}

interface PlatformAppIconSwitcher {
    val isSupported: Boolean
    fun getActiveIcon(): PlatformAppIconOption
    fun setAppIcon(option: PlatformAppIconOption): Boolean

    @Composable
    fun IconPreview(option: PlatformAppIconOption, modifier: Modifier)
}

@Composable
expect fun rememberPlatformAppIconSwitcher(): PlatformAppIconSwitcher
