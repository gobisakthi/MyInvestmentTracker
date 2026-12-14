package com.personal.investmenttracker.ui.pin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.personal.investmenttracker.data.security.PinStore
import com.personal.investmenttracker.ui.components.PremiumGlassCard

@Composable
fun PinSettingsSection(pinStore: PinStore) {
    var dialogMode by remember { mutableStateOf<PinFlowMode?>(null) }
    var pinEnabled by remember { mutableStateOf(pinStore.hasPin()) }

    PremiumGlassCard {
        Text("App PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (pinEnabled) {
                "4-digit PIN is on. You will be asked when reopening the app or switching back to it."
            } else {
                "Set a PIN to lock the app when it is in the background."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Spacer(Modifier.height(12.dp))
    if (pinEnabled) {
        OutlinedButton(
            onClick = { dialogMode = PinFlowMode.Change },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Change PIN") }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { dialogMode = PinFlowMode.Disable },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Turn off PIN") }
    } else {
        OutlinedButton(
            onClick = { dialogMode = PinFlowMode.Create },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Set 4-digit PIN") }
    }

    val mode = dialogMode
    if (mode != null) {
        Dialog(
            onDismissRequest = { dialogMode = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            PinLockScreen(
                mode = mode,
                pinStore = pinStore,
                onSuccess = {
                    dialogMode = null
                    pinEnabled = pinStore.hasPin()
                },
                onCancel = { dialogMode = null },
            )
        }
    }
}