package fr.geoking.arthur.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geoking.arthur.R
import fr.geoking.arthur.shared.domain.ArtUniverse
import fr.geoking.arthur.ui.components.isFocused
import fr.geoking.arthur.ui.components.isTelevisionUi
import fr.geoking.arthur.ui.components.observeTvFocus
import fr.geoking.arthur.ui.components.rememberTvFocusState
import fr.geoking.arthur.ui.components.tvFocusHighlight

/**
 * First-run preference for Gallery vs Generative. Does not lock the other universe —
 * the home switcher remains available after dismiss.
 */
@Composable
fun UniversePickerScreen(
    onUniverseChosen: (ArtUniverse) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTelevision = isTelevisionUi()
    val firstCardFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (isTelevision) {
            runCatching { firstCardFocus.requestFocus() }
        }
    }
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("universe_picker"),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // TV: overscan-safe gutters (~5% of 960 dp) + room for focus ring
                // (scale disabled on these full-width cards, but stroke still needs inset).
                .padding(
                    horizontal = if (isTelevision) 72.dp else 24.dp,
                    vertical = if (isTelevision) 28.dp else 16.dp,
                ),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.universe_picker_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("universe_picker_title"),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.universe_picker_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            UniversePickCard(
                titleRes = R.string.universe_gallery,
                blurbRes = R.string.universe_gallery_blurb,
                coverRes = R.drawable.pack_museum,
                testTag = "universe_pick_gallery",
                onClick = { onUniverseChosen(ArtUniverse.Gallery) },
                focusRequester = firstCardFocus,
            )
            Spacer(Modifier.height(16.dp))
            UniversePickCard(
                titleRes = R.string.universe_generative,
                blurbRes = R.string.universe_generative_blurb,
                coverRes = R.drawable.pack_genart,
                testTag = "universe_pick_generative",
                onClick = { onUniverseChosen(ArtUniverse.Generative) },
            )
        }
    }
}

@Composable
private fun UniversePickCard(
    titleRes: Int,
    blurbRes: Int,
    coverRes: Int,
    testTag: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    Card(
        onClick = onClick,
        interactionSource = focusState.interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            // Full-width cards: no scale — scale would clip against screen edges.
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .observeTvFocus(focusState)
            .tvFocusHighlight(
                focused = focused,
                shape = MaterialTheme.shapes.large,
                enableScale = false,
            )
            .testTag(testTag),
        colors = CardDefaults.cardColors(
            containerColor = if (focused) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (focused) 8.dp else 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PaddingValues(16.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(coverRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(96.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(blurbRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
