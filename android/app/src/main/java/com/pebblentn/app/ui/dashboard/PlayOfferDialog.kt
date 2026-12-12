package com.pebblentn.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pebblentn.app.R

/**
 * The question before an update from outside Google Play (REQ-ANDROID-026, #165): Google Play can
 * install it too, nothing is lost, and it is optional. Every button leads on to the update;
 * dismissing the dialog opens nothing and stores nothing.
 *
 * @param sourceName the source the user updates from today, as the update card names it.
 */
@Composable
internal fun PlayOfferDialog(
    sourceName: String,
    onOpenPlay: () -> Unit,
    onContinue: () -> Unit,
    onNeverAsk: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.play_offer_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.play_offer_body))
                Text(stringResource(R.string.play_offer_settings_kept))
                Text(stringResource(R.string.play_offer_optional, sourceName))
                Text(stringResource(R.string.play_offer_delay))
            }
        },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onOpenPlay, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.play_offer_open), textAlign = TextAlign.Center)
                }
                OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.play_offer_continue, sourceName), textAlign = TextAlign.Center)
                }
                TextButton(onClick = onNeverAsk, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.play_offer_never_ask), textAlign = TextAlign.Center)
                }
            }
        },
    )
}
