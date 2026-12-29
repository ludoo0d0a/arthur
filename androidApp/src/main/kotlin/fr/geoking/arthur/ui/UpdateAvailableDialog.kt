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

/**
 * Update notice / confirm dialog.
 *
 * On TV ([tvNoticeOnly] = true): informational only — dismiss with OK / Back.
 * An optional "Open Play Store" action may open the listing; it never installs.
 * On phone: classic confirm that starts the Play flexible update flow.
 */
@Composable
fun UpdateAvailableDialog(
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    messageResId: Int = R.string.update_available_message,
    messageText: String? = null,
    confirmLabelResId: Int = R.string.action_update,
    dismissLabelResId: Int = R.string.action_cancel,
    /** TV notice: OK dismisses; Play Store button is optional and does not install. */
    tvNoticeOnly: Boolean = false,
    showPlayStoreAction: Boolean = true,
) {
    val isTelevision = isTelevisionUi()
    val message = messageText ?: stringResource(messageResId)
    val primaryFocus = remember { FocusRequester() }
    val okFocusState = rememberTvFocusState()
    val okFocused = okFocusState.isFocused()
    val playFocusState = rememberTvFocusState()
    val playFocused = playFocusState.isFocused()
    val phoneConfirmFocusState = rememberTvFocusState()
    val phoneConfirmFocused = phoneConfirmFocusState.isFocused()
    val phoneCancelFocusState = rememberTvFocusState()
    val phoneCancelFocused = phoneCancelFocusState.isFocused()

    BackHandler(onBack = onCancel)

    LaunchedEffect(Unit) {
        if (!isTelevision) return@LaunchedEffect
        repeat(12) {
            val ok = runCatching { primaryFocus.requestFocus() }.getOrDefault(false)
            if (ok) return@LaunchedEffect
            kotlinx.coroutines.delay(40)
        }
    }

    if (isTelevision) {
        // In-composition overlay (not a separate Dialog/AlertDialog window).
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
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        if (tvNoticeOnly) {
                            if (showPlayStoreAction) {
                                TextButton(
                                    onClick = onUpdate,
                                    interactionSource = playFocusState.interactionSource,
                                    modifier = Modifier
                                        .observeTvFocus(playFocusState)
                                        .tvFocusHighlight(
                                            focused = playFocused,
                                            shape = RoundedCornerShape(8.dp),
                                            enableScale = false,
                                        )
                                        .testTag("update_available_play_store"),
                                ) {
                                    Text(stringResource(R.string.action_open_play_store))
                                }
                            }
                            TextButton(
                                onClick = onCancel,
                                interactionSource = okFocusState.interactionSource,
                                modifier = Modifier
                                    .focusRequester(primaryFocus)
                                    .observeTvFocus(okFocusState)
                                    .tvFocusHighlight(
                                        focused = okFocused,
                                        shape = RoundedCornerShape(8.dp),
                                        enableScale = false,
                                    )
                                    .testTag("update_available_ok"),
                            ) {
                                Text(stringResource(dismissLabelResId))
                            }
                        } else {
                            TextButton(
                                onClick = onCancel,
                                interactionSource = phoneCancelFocusState.interactionSource,
                                modifier = Modifier
                                    .observeTvFocus(phoneCancelFocusState)
                                    .tvFocusHighlight(
                                        focused = phoneCancelFocused,
                                        shape = RoundedCornerShape(8.dp),
                                        enableScale = false,
                                    )
                                    .testTag("update_available_cancel"),
                            ) {
                                Text(stringResource(dismissLabelResId))
                            }
                            TextButton(
                                onClick = onUpdate,
                                interactionSource = phoneConfirmFocusState.interactionSource,
                                modifier = Modifier
                                    .focusRequester(primaryFocus)
                                    .observeTvFocus(phoneConfirmFocusState)
                                    .tvFocusHighlight(
                                        focused = phoneConfirmFocused,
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
            text = { Text(message) },
            confirmButton = {
                TextButton(
                    onClick = onUpdate,
                    interactionSource = phoneConfirmFocusState.interactionSource,
                    modifier = Modifier
                        .observeTvFocus(phoneConfirmFocusState)
                        .tvFocusHighlight(
                            focused = phoneConfirmFocused,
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
                    interactionSource = phoneCancelFocusState.interactionSource,
                    modifier = Modifier
                        .observeTvFocus(phoneCancelFocusState)
                        .tvFocusHighlight(
                            focused = phoneCancelFocused,
                            shape = RoundedCornerShape(8.dp),
                            enableScale = false,
                        )
                        .testTag("update_available_cancel"),
                ) {
                    Text(stringResource(dismissLabelResId))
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
