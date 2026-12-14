package com.personal.investmenttracker.ui.pin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.personal.investmenttracker.data.security.PinStore

@Composable
fun AppPinGate(
    pinStore: PinStore,
    content: @Composable () -> Unit,
) {
    var locked by remember { mutableStateOf(pinStore.hasPin()) }

    DisposableEffect(pinStore) {
        val owner = ProcessLifecycleOwner.get()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && pinStore.hasPin()) {
                locked = true
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

  if (pinStore.hasPin() && locked) {
        PinLockScreen(
            mode = PinFlowMode.Unlock,
            pinStore = pinStore,
            onSuccess = { locked = false },
        )
    } else {
        content()
    }
}