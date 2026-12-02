package com.pilldev.zenith.feature.search.ui

import org.jetbrains.compose.resources.StringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.genre_action
import zenith.core.ui.generated.resources.genre_adventure
import zenith.core.ui.generated.resources.genre_comedy
import zenith.core.ui.generated.resources.genre_drama
import zenith.core.ui.generated.resources.genre_fantasy
import zenith.core.ui.generated.resources.genre_romance
import zenith.core.ui.generated.resources.genre_scifi
import zenith.core.ui.generated.resources.genre_slice_of_life
import zenith.core.ui.generated.resources.genre_supernatural

public val POPULAR_GENRES: List<Pair<Int, StringResource>> =
    listOf(
        1 to Res.string.genre_action,
        2 to Res.string.genre_adventure,
        4 to Res.string.genre_comedy,
        8 to Res.string.genre_drama,
        10 to Res.string.genre_fantasy,
        22 to Res.string.genre_romance,
        24 to Res.string.genre_scifi,
        36 to Res.string.genre_slice_of_life,
        37 to Res.string.genre_supernatural,
    )
