package fr.geoking.arthur.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import fr.geoking.arthur.R
import fr.geoking.arthur.phone.theme.ArthurTheme

@Composable
fun SettingsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val focusState = rememberTvFocusState()
    val focused = focusState.isFocused()
    IconButton(
        onClick = onClick,
        interactionSource = focusState.interactionSource,
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .observeTvFocus(focusState)
            .tvFocusHighlight(
                focused = focused,
                shape = CircleShape,
                enableScale = false,
            )
            .testTag("settings_button"),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_settings),
            contentDescription = stringResource(R.string.cd_settings),
            tint = if (focused) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsButtonPreview() {
    ArthurTheme {
        SettingsButton(onClick = {})
    }
}
