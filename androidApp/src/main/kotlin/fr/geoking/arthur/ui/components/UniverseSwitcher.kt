package fr.geoking.arthur.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.geoking.arthur.R
import fr.geoking.arthur.shared.domain.ArtUniverse

@Composable
internal fun UniverseSwitcher(
    activeUniverse: ArtUniverse,
    onUniverseChange: (ArtUniverse) -> Unit,
    modifier: Modifier = Modifier,
    showSwitchHint: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("universe_switcher"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UniverseChip(
                selected = activeUniverse == ArtUniverse.Gallery,
                label = stringResource(R.string.universe_gallery),
                testTag = "universe_chip_gallery",
                onClick = { onUniverseChange(ArtUniverse.Gallery) },
            )
            UniverseChip(
                selected = activeUniverse == ArtUniverse.Generative,
                label = stringResource(R.string.universe_generative),
                testTag = "universe_chip_generative",
                onClick = { onUniverseChange(ArtUniverse.Generative) },
            )
        }
        if (showSwitchHint) {
            Text(
                text = stringResource(R.string.universe_switch_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag("universe_switch_hint"),
            )
        }
    }
}

@Composable
private fun UniverseChip(
    selected: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    val scheme = MaterialTheme.colorScheme
    // Selected uses purple container; teal dual-ring is reserved for focus (couch-visible).
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        interactionSource = focusState.interactionSource,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
        ),
        modifier = Modifier
            .observeTvFocus(focusState)
            .tvFocusHighlight(
                focused = focused,
                selected = selected && !focused,
                shape = RoundedCornerShape(8.dp),
                enableScale = false,
            )
            .testTag(testTag),
    )
}
