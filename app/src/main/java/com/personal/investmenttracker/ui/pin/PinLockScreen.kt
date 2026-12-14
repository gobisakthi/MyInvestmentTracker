package com.personal.investmenttracker.ui.pin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.personal.investmenttracker.data.security.PinStore

enum class PinFlowMode {
    Create,
    Unlock,
    Change,
    Disable,
}

@Composable
fun PinLockScreen(
    mode: PinFlowMode,
    pinStore: PinStore,
    onSuccess: () -> Unit,
    onCancel: (() -> Unit)? = null,
) {
    var entry by remember(mode) { mutableStateOf("") }
    var step by remember(mode) { mutableIntStateOf(0) }
    var firstPin by remember(mode) { mutableStateOf<String?>(null) }
    var error by remember(mode) { mutableStateOf<String?>(null) }

    fun clearEntry() {
        entry = ""
    }

    val headline = when (mode) {
        PinFlowMode.Unlock -> "Enter PIN"
        PinFlowMode.Disable -> "Enter PIN to turn off lock"
        PinFlowMode.Create -> if (step == 0) "Create a 4-digit PIN" else "Confirm your PIN"
        PinFlowMode.Change -> when (step) {
            0 -> "Enter current PIN"
            1 -> "Enter new PIN"
            else -> "Confirm new PIN"
        }
    }

    fun onPinComplete(value: String) {
        when (mode) {
            PinFlowMode.Unlock -> {
                if (pinStore.verify(value)) onSuccess() else {
                    error = "Wrong PIN. Try again."
                    clearEntry()
                }
            }
            PinFlowMode.Disable -> {
                if (pinStore.verify(value)) {
                    pinStore.clearPin()
                    onSuccess()
                } else {
                    error = "Wrong PIN."
                    clearEntry()
                }
            }
            PinFlowMode.Create -> if (step == 0) {
                firstPin = value
                step = 1
                clearEntry()
            } else if (value == firstPin) {
                pinStore.setPin(value)
                onSuccess()
            } else {
                error = "PINs did not match. Start again."
                step = 0
                firstPin = null
                clearEntry()
            }
            PinFlowMode.Change -> when (step) {
                0 -> if (pinStore.verify(value)) {
                    step = 1
                    clearEntry()
                } else {
                    error = "Wrong PIN."
                    clearEntry()
                }
                1 -> {
                    firstPin = value
                    step = 2
                    clearEntry()
                }
                else -> if (value == firstPin) {
                    pinStore.setPin(value)
                    onSuccess()
                } else {
                    error = "PINs did not match."
                    step = 1
                    firstPin = null
                    clearEntry()
                }
            }
        }
    }

    LaunchedEffect(entry) {
        if (entry.length == PinStore.PIN_LENGTH) {
            onPinComplete(entry)
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            Text(
                headline,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Required when you open the app or switch back to it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            PinDots(entry.length)
            error?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(32.dp))
            PinNumpad(
                onDigit = { d ->
                    if (entry.length < PinStore.PIN_LENGTH) {
                        error = null
                        entry += d
                    }
                },
                onBackspace = {
                    if (entry.isNotEmpty()) entry = entry.dropLast(1)
                    error = null
                },
            )
            if (onCancel != null) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}