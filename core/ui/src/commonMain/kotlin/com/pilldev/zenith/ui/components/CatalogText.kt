package com.pilldev.zenith.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.spoiler_default_title
import zenith.core.ui.generated.resources.spoiler_hide
import zenith.core.ui.generated.resources.spoiler_show

@Composable
public fun CatalogText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    linkColor: Color? = null,
    onTagAction: (CatalogTag) -> Unit = {},
) {
    val primaryColor = linkColor ?: MaterialTheme.colorScheme.primary
    val blocks = remember(text) { parseCatalogBlocks(text) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is CatalogBlock.Text -> {
                    val annotated = remember(block.content, primaryColor) {
                        buildCatalogAnnotatedString(block.content, primaryColor, onTagAction)
                    }
                    Text(
                        text = annotated,
                        style = style.copy(color = color),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is CatalogBlock.Quote -> {
                    QuoteBlockView(
                        block = block,
                        primaryColor = primaryColor,
                        style = style,
                        onTagAction = onTagAction,
                    )
                }

                is CatalogBlock.Spoiler -> {
                    SpoilerBlockView(
                        block = block,
                        primaryColor = primaryColor,
                        style = style,
                        onTagAction = onTagAction,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuoteBlockView(
    block: CatalogBlock.Quote,
    primaryColor: Color,
    style: TextStyle,
    onTagAction: (CatalogTag) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(primaryColor),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (!block.author.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = primaryColor,
                        )
                        Text(
                            text = block.author,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                val annotated = remember(block.content, primaryColor) {
                    buildCatalogAnnotatedString(block.content, primaryColor, onTagAction)
                }
                Text(
                    text = annotated,
                    style = style.copy(
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SpoilerBlockView(
    block: CatalogBlock.Spoiler,
    primaryColor: Color,
    style: TextStyle,
    onTagAction: (CatalogTag) -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val titleText = block.title?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.spoiler_default_title)

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        onClick = { isExpanded = !isExpanded },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                val motion = MaterialTheme.zenithMotion
                val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
                val fadeSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()
                val expandSpec = if (reduceMotion) snap() else motion.defaultSpatial<androidx.compose.ui.unit.IntSize>()
                AnimatedContent(
                    targetState = isExpanded,
                    transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                    label = "SpoilerToggleLabel",
                ) { expanded ->
                    Text(
                        text = if (expanded) stringResource(Res.string.spoiler_hide) else stringResource(Res.string.spoiler_show),
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor,
                    )
                }
            }

            val spoilerMotion = MaterialTheme.zenithMotion
            val spoilerReduce = LocalIsLowPerf.current || spoilerMotion.isReducedMotion
            val spoilerFade = if (spoilerReduce) snap() else spoilerMotion.defaultEffects<Float>()
            val spoilerExpand = if (spoilerReduce) snap() else spoilerMotion.defaultSpatial<androidx.compose.ui.unit.IntSize>()
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(spoilerFade) + expandVertically(spoilerExpand),
                exit = fadeOut(spoilerFade) + shrinkVertically(spoilerExpand),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val annotated = remember(block.content, primaryColor) {
                        buildCatalogAnnotatedString(block.content, primaryColor, onTagAction)
                    }
                    Text(
                        text = annotated,
                        style = style.copy(color = MaterialTheme.colorScheme.onSurface),
                    )
                }
            }
        }
    }
}
