package fr.geoking.arthur.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import fr.geoking.arthur.R
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.ui.components.isFocused
import fr.geoking.arthur.ui.components.isTelevisionUi
import fr.geoking.arthur.ui.components.observeTvFocus
import fr.geoking.arthur.ui.components.rememberTvFocusState
import fr.geoking.arthur.ui.components.tvFocusHighlight

@Composable
fun UpdateAvailableDialog(
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    messageResId: Int = R.string.update_available_message,
    confirmLabelResId: Int = R.string.action_update,
) {
    val isTelevision = isTelevisionUi()
    val confirmFocus = remember { FocusRequester() }
    val confirmFocusState = rememberTvFocusState()
    val confirmFocused = confirmFocusState.isFocused()
    val cancelFocusState = rememberTvFocusState()
    val cancelFocused = cancelFocusState.isFocused()

    // Belt-and-suspenders: Dialog onDismissRequest + Activity-level BackHandler.
    // Robolectric / some TV hosts do not always deliver system Back to AlertDialog alone.
    BackHandler(onBack = onCancel)

    LaunchedEffect(Unit) {
        if (isTelevision) {
            runCatching { confirmFocus.requestFocus() }
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = true,
        ),
        modifier = Modifier.testTag("update_available_dialog"),
        title = { Text(stringResource(R.string.update_available_title)) },
        text = { Text(stringResource(messageResId)) },
        confirmButton = {
            TextButton(
                onClick = onUpdate,
                interactionSource = confirmFocusState.interactionSource,
                modifier = Modifier
                    .then(if (isTelevision) Modifier.focusRequester(confirmFocus) else Modifier)
                    .observeTvFocus(confirmFocusState)
                    .tvFocusHighlight(
                        focused = confirmFocused,
                        shape = RoundedCornerShape(8.dp),
                        enableScale = false,
                    )
                    .testTag("update_available_confirm"),
            ) {
                Text(stringResource(confirmLabelResId))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                interactionSource = cancelFocusState.interactionSource,
                modifier = Modifier
                    .observeTvFocus(cancelFocusState)
                    .tvFocusHighlight(
                        focused = cancelFocused,
                        shape = RoundedCornerShape(8.dp),
                        enableScale = false,
                    )
                    .testTag("update_available_cancel"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Preview
@Composable
private fun UpdateAvailableDialogPreview() {
    ArthurTheme {
        UpdateAvailableDialog(onCancel = {}, onUpdate = {})
    }
}
