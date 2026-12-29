package fr.geoking.arthur.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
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

    BackHandler(onBack = onCancel)

    LaunchedEffect(Unit) {
        if (!isTelevision) return@LaunchedEffect
        // Prefer overlay focus over any sibling control-plane tiles.
        repeat(12) {
            val ok = runCatching { confirmFocus.requestFocus() }.getOrDefault(false)
            if (ok) return@LaunchedEffect
            kotlinx.coroutines.delay(40)
        }
    }

    if (isTelevision) {
        // In-composition overlay (not a separate Dialog/AlertDialog window): FocusRequester
        // works under Robolectric NATIVE. Call sites should avoid competing focusables
        // underneath when possible; LaunchedEffect retries steal focus onto Confirm.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .background(Color.Black.copy(alpha = 0.55f))
                .testTag("update_available_dialog"),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.update_available_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(messageResId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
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
                        TextButton(
                            onClick = onUpdate,
                            interactionSource = confirmFocusState.interactionSource,
                            modifier = Modifier
                                .focusRequester(confirmFocus)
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
                    }
                }
            }
        }
    } else {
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
}

@Preview
@Composable
private fun UpdateAvailableDialogPreview() {
    ArthurTheme {
        UpdateAvailableDialog(onCancel = {}, onUpdate = {})
    }
}
