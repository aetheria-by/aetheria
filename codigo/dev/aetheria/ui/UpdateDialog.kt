@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.aetheria.ui
import dev.aetheria.ui.effects.touchPhysics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.aetheria.R
import androidx.compose.material3.Button
import dev.aetheria.data.Updater
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.aetheria.ui.components.AppCard

/** Dialog shown when a newer release is available (or while one downloads). */
@Composable
fun UpdateDialog(u: UpdateUi, onUpdate: () -> Unit, onLater: () -> Unit) {
    val release = u.release ?: return
    if (u.dismissed) return
    val downloading = u.progress != null
    // Negative progress means the total size is unknown (see
    // Updater.PROGRESS_INDETERMINATE): the download is running, but
    // there is no percent to show.
    val indeterminate = (u.progress ?: 0f) < 0f
    val availableText = stringResource(R.string.m_update_available, release.version)
    // A card, not a flat AlertDialog: it follows the theme and the
    // user's Visual mode (Preenchido / Translúcido / Fosco), like
    // every other card in the app.
    // Fosco (2026-12-10, pedido): o card de atualização é
    // fosco, não translúcido — a 85% quase não dava para ler, atrás
    // dele há texto. surfaceContainerHigh a 95%: véu leitoso bem
    // fechado, texto legível, ainda levemente translúcido.
    Dialog(onDismissRequest = { if (!downloading) onLater() }) {
        AppCard(
            Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.s_upd_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Spacer(Modifier.height(16.dp))
                UpdateDialogBody(u, release, availableText)
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onLater, enabled = !downloading, modifier = Modifier.touchPhysics()) {
                        Text(stringResource(R.string.s_upd_later))
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onUpdate, enabled = !downloading, modifier = Modifier.touchPhysics()) {
                        Text(
                            when {
                                !downloading -> stringResource(R.string.s_upd_update)
                                indeterminate -> stringResource(R.string.s_upd_downloading_unknown)
                                else -> stringResource(R.string.s_upd_downloading, ((u.progress ?: 0f) * 100).toInt())
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Body of the update dialog: description, release notes, download progress and status message. */
@Composable
private fun UpdateDialogBody(u: UpdateUi, release: dev.aetheria.data.Release, availableText: String) {
    val downloading = u.progress != null
    Column {
        Text(
            text = stringResource(R.string.s_upd_body, release.version, Updater.currentVersion),
            // Explicit onSurface: inside a Dialog, LocalContentColor
            // defaults to black, and the frosted card (transparent
            // surface) does not override it — the text came out black
            // on the dark card.
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (release.notes.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = release.notes.take(1500),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
            )
        }
        val progress = u.progress
        if (progress != null) {
            Spacer(Modifier.height(16.dp))
            if (progress < 0f) {
                // Total size unknown: the same component, indeterminate
                // overload — it animates instead of sitting at 0%.
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearWavyProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = { progress },
                )
            }
        }
        val message = u.message
        if (!downloading && message != null && message != availableText) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
