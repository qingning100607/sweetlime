package com.qingning.sweetlime.ui.nav

import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface Route : NavKey {

    @Serializable
    data object Home : Route

    @Serializable
    data class Group(val groupId: String) : Route

    @Serializable
    data class Item(val styleId: String, val input: String) : Route

    @Serializable
    data class Tool(val id: String) : Route

    @Serializable
    data class Symbols(val index: Int) : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Appearance : Route
    @Serializable
    data object BackgroundImage : Route
    @Serializable
    data object ManageFavorites : Route
    @Serializable
    data class Search(val scope: Int = 0) : Route
    @Serializable
    data class FavoriteGroup(val group: String) : Route

    @Serializable
    data object Privacy : Route

    @Serializable
    data object About : Route

    @Serializable
    data object Licenses : Route
}