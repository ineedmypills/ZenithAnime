package com.pilldev.zenith.feature.details.ui.person

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.CharacterId
import com.pilldev.zenith.domain.model.Person
import com.pilldev.zenith.feature.details.component.PersonComponent
import com.pilldev.zenith.feature.details.ui.DetailsEntityEmptyCard
import com.pilldev.zenith.feature.details.ui.DetailsEntityLoadingSkeleton
import com.pilldev.zenith.feature.details.ui.DetailsErrorCard
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.back_content_description
import zenith.core.ui.generated.resources.entity_person
import zenith.core.ui.generated.resources.error_loading
import zenith.core.ui.generated.resources.no_cover
import zenith.core.ui.generated.resources.person_birthday_short
import zenith.core.ui.generated.resources.person_roles_format
import zenith.core.ui.generated.resources.person_works_format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun PersonScreen(
    component: PersonComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()
    val horizontalMargin = LocalZenithWidthSizeClass.current.horizontalMargin
    val backInteraction = remember { MutableInteractionSource() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.person?.russian ?: state.person?.name ?: stringResource(Res.string.entity_person),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    val backLabel = stringResource(Res.string.back_content_description)
                    ZenithTooltip(text = backLabel) {
                        IconButton(
                            onClick = { component.onOutput(PersonComponent.Output.NavigateBack) },
                            interactionSource = backInteraction,
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = backInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val person = state.person
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DetailsEntityLoadingSkeleton(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 1040.dp)
                                    .padding(horizontal = horizontalMargin, vertical = 16.dp),
                        )
                    }
                }

                state.error != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = horizontalMargin),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetailsErrorCard(
                            error = state.error ?: stringResource(Res.string.error_loading),
                            onRetry = component::onRefresh,
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                }

                person != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp),
                            contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(118.dp, 165.dp),
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        val fallbackPainter = painterResource(Res.drawable.no_cover)
                                        AsyncImage(
                                            model = person.imageUrl,
                                            contentDescription = person.name,
                                            contentScale = ContentScale.Crop,
                                            error = fallbackPainter,
                                            fallback = fallbackPainter,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }

                                    PersonMetadata(person = person, modifier = Modifier.weight(1f))
                                }
                            }

                            item {
                                PersonContentSections(person = person, component = component)
                            }
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = horizontalMargin),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetailsEntityEmptyCard(
                            onRetry = component::onRefresh,
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonContentSections(
    person: Person,
    component: PersonComponent,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (person.voiceRoles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.person_roles_format, person.voiceRoles.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                person.voiceRoles.forEach { role ->
                    VoiceRoleCard(
                        role = role,
                        onCharacterClick = { component.onOutput(PersonComponent.Output.NavigateToCharacter(CharacterId(role.characterId))) },
                        onAnimeClick = { component.onOutput(PersonComponent.Output.NavigateToAnime(AnimeId(role.animeId))) },
                    )
                }
            }
        }

        if (person.works.isNotEmpty()) {
            val isExpanded = LocalZenithWidthSizeClass.current.isAtLeastExpandedWidth
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.person_works_format, person.works.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (isExpanded && person.works.size > 1) {
                    person.works.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { work ->
                                PersonWorkCard(
                                    work = work,
                                    onAnimeClick = { component.onOutput(PersonComponent.Output.NavigateToAnime(AnimeId(work.animeId))) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    person.works.forEach { work ->
                        PersonWorkCard(
                            work = work,
                            onAnimeClick = { component.onOutput(PersonComponent.Output.NavigateToAnime(AnimeId(work.animeId))) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonMetadata(
    person: Person,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = person.russian ?: person.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (person.russian != null && person.russian != person.name) {
            Text(
                text = person.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val jobTitle = person.jobTitle
        if (!jobTitle.isNullOrBlank()) {
            Text(
                text = jobTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        val birthDate = person.birthDate
        if (!birthDate.isNullOrBlank()) {
            Text(
                text = stringResource(Res.string.person_birthday_short, birthDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
