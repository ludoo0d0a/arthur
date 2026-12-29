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
import androidx.compose.ui.zIndex
import fr.geoking.arthur.R
import fr.geoking.arthur.phone.theme.ArthurTheme
import fr.geoking.arthur.ui.components.isFocused
import fr.geoking.arthur.ui.components.isTelevisionUi
import fr.geoking.arthur.ui.components.observeTvFocus
import fr.geoking.arthur.ui.components.rememberTvFocusState
import fr.geoking.arthur.ui.components.tvFocusHighlight

/** Feedback after Settings → Check for updates when already up to date or on error. */
@Composable
fun UpdateCheckFeedbackDialog(
    isError: Boolean,
    errorMessage: String = "",
    onDismiss: () -> Unit,
) {
    val isTelevision = isTelevisionUi()
    val title = if (isError) {
        stringResource(R.string.update_check_error_title)
    } else {
        stringResource(R.string.update_check_up_to_date)
    }
    val body = when {
        isError && errorMessage.isNotEmpty() -> errorMessage
        isError -> stringResource(R.string.update_check_error_message)
        else -> null
    }
    val okFocus = remember { FocusRequester() }
    val okFocusState = rememberTvFocusState()
    val okFocused = okFocusState.isFocused()

    BackHandler(onBack = onDismiss)

    if (isTelevision) {
        LaunchedEffect(Unit) {
            repeat(12) {
                val ok = runCatching { okFocus.requestFocus() }.getOrDefault(false)
                if (ok) return@LaunchedEffect
                kotlinx.coroutines.delay(40)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .background(Color.Black.copy(alpha = 0.55f))
                .testTag("update_check_feedback_dialog"),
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
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (body != null) {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            interactionSource = okFocusState.interactionSource,
                            modifier = Modifier
                                .focusRequester(okFocus)
                                .observeTvFocus(okFocusState)
                                .tvFocusHighlight(
                                    focused = okFocused,
                                    shape = RoundedCornerShape(8.dp),
                                    enableScale = false,
                                )
                                .testTag("update_check_feedback_ok"),
                        ) {
                            Text(stringResource(R.string.update_check_ok))
                        }
                    }
                }
            }
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.testTag("update_check_feedback_dialog"),
            title = { Text(title) },
            text = body?.let { { Text(it) } },
            confirmButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("update_check_feedback_ok"),
                ) {
                    Text(stringResource(R.string.update_check_ok))
                }
            },
        )
    }
}

@Preview
@Composable
private fun UpdateCheckFeedbackUpToDatePreview() {
    ArthurTheme {
        UpdateCheckFeedbackDialog(isError = false, onDismiss = {})
    }
}

@Preview
@Composable
private fun UpdateCheckFeedbackErrorPreview() {
    ArthurTheme {
        UpdateCheckFeedbackDialog(
            isError = true,
            errorMessage = "API not available",
            onDismiss = {},
        )
    }
}
