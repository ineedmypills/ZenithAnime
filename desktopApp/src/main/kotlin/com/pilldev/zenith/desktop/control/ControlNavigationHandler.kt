package com.pilldev.zenith.desktop.control

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.navigation.MainComponent
import com.pilldev.zenith.navigation.RootComponent
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal class ControlNavigationHandler(
    private val getRootComponent: () -> RootComponent?,
    private val dispatchers: AppDispatchers,
) {
    suspend fun handle(params: JsonObject): JsonObject {
        val route = requireNotNull(params["route"]?.jsonPrimitive?.content) { "Missing 'route'" }
        val args = params["args"]?.jsonObject ?: JsonObject(emptyMap())
        val root = checkNotNull(getRootComponent()) { "RootComponent is not attached" }

        withContext(dispatchers.main) {
            navigate(route, args, root)
        }
        return buildJsonObject {
            put("navigated", JsonPrimitive(true))
            put("route", JsonPrimitive(route))
        }
    }

    private fun navigate(
        route: String,
        args: JsonObject,
        root: RootComponent,
    ) {
        when (route.lowercase()) {
            "home" -> root.navigateToMain(MainComponent.Tab.HOME)
            "search" -> root.navigateToMain(MainComponent.Tab.SEARCH)
            "bookmarks" -> root.navigateToMain(MainComponent.Tab.BOOKMARKS)
            "settings" -> root.navigateToMain(MainComponent.Tab.SETTINGS)
            "details" -> root.navigateToDetails(args.toAnime())
            "character" -> root.navigateToCharacter(args["characterId"]?.jsonPrimitive?.intOrNull ?: 1)
            "person" -> root.navigateToPerson(args["personId"]?.jsonPrimitive?.intOrNull ?: 1)
            "manga" -> root.navigateToManga(args["mangaId"]?.jsonPrimitive?.intOrNull ?: 1)
            "player" ->
                root.navigateToPlayer(
                    anime = args.toAnime(),
                    episodeNumber = args["episode"]?.jsonPrimitive?.intOrNull ?: 1,
                    isTestMode = args["isTestMode"]?.jsonPrimitive?.booleanOrNull ?: false,
                )
            "providersettings" ->
                root.navigateToProviderSettings(
                    args["providerId"]?.jsonPrimitive?.content ?: "community",
                )
            "bookmarkimport" -> root.navigateToBookmarkImport()
            "memorymanagement" -> root.navigateToMemoryManagement()
            "commandpalette" -> root.openCommandPalette()
            "shortcuts" -> root.openShortcutsDialog()
            "dismissoverlay" -> root.dismissOverlay()
            "onboarding" -> root.navigateToOnboarding()
            "back" -> root.onBack()
            else -> require(false) { "Unknown route: '$route'" }
        }
    }

    private fun JsonObject.toAnime(): Anime =
        Anime(
            id = this["animeId"]?.jsonPrimitive?.intOrNull ?: 1,
            name = this["name"]?.jsonPrimitive?.content ?: "Test Anime",
            russian = this["russian"]?.jsonPrimitive?.content,
            kind = this["kind"]?.jsonPrimitive?.content ?: "tv",
            status = this["status"]?.jsonPrimitive?.content ?: "ongoing",
            episodes = this["episodes"]?.jsonPrimitive?.intOrNull ?: 12,
            episodesAired = this["episodesAired"]?.jsonPrimitive?.intOrNull ?: 1,
        )
}
