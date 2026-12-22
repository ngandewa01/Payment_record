package com.paylog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.paylog.app.model.PayApp
import com.paylog.app.ui.AppViewModel
import com.paylog.app.ui.FormScreen
import com.paylog.app.ui.GpayDetail
import com.paylog.app.ui.GpaySuccess
import com.paylog.app.ui.HomeScreen
import com.paylog.app.ui.PayLogTheme
import com.paylog.app.ui.Pal
import com.paylog.app.ui.PhonePeDetail
import com.paylog.app.ui.PhonePeSuccess
import com.paylog.app.ui.Screen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PayLogTheme { AppRoot(vm, onLeave = { finish() }) }
        }
    }
}

@Composable
private fun AppRoot(vm: AppViewModel, onLeave: () -> Unit) {
    val payments by vm.payments.collectAsState()
    val screen = vm.current
    var askLeave by remember { mutableStateOf(false) }
    var askDiscard by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf<Long?>(null) }
    val snackbar = remember { SnackbarHostState() }

    // Back goes one step. On Home it asks before leaving; a dirty form asks before discarding.
    val goBack: () -> Unit = {
        when {
            screen is Screen.Home -> askLeave = true
            screen is Screen.Form && vm.isFormDirty -> askDiscard = true
            screen is Screen.Success -> vm.finishSuccess(screen.id)
            else -> vm.pop()
        }
    }
    BackHandler(onBack = goBack)

    LaunchedEffect(vm.homeMessage) {
        vm.homeMessage?.let {
            snackbar.showSnackbar(it)
            vm.clearHomeMessage()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = screen, label = "screen") { s ->
            when (s) {
                Screen.Home -> HomeScreen(
                    payments = payments,
                    reading = vm.reading,
                    onPhonePe = { vm.startNew(PayApp.PHONEPE) },
                    onGpay = { vm.startNew(PayApp.GPAY) },
                    onPickImage = { vm.scanImage(it, null) },
                    onOpen = vm::openDetail,
                    onEdit = { vm.startEdit(it) },
                    onDelete = { askDelete = it },
                )
                is Screen.Form -> FormScreen(
                    app = s.app,
                    editing = s.editId != null,
                    form = vm.form,
                    autoFilled = vm.autoFilled,
                    scan = vm.scan,
                    showErrors = vm.showErrors,
                    onBack = goBack,
                    onChange = vm::setField,
                    onWhen = vm::setWhen,
                    onPickImage = { vm.scanImage(it, s.app) },
                    onSave = vm::save,
                )
                is Screen.Success -> {
                    val p = payments.firstOrNull { it.id == s.id }
                    if (p != null) {
                        val done = { vm.finishSuccess(s.id) }
                        if (p.payApp == PayApp.PHONEPE) {
                            PhonePeSuccess(p.amount, vm.savedAt.takeIf { it > 0 } ?: p.whenMillis, done)
                        } else {
                            GpaySuccess(p, done)
                        }
                    }
                }
                is Screen.Detail -> {
                    val p = payments.firstOrNull { it.id == s.id }
                    if (p != null) {
                        val onBack = goBack
                        val onEdit = { vm.startEdit(p) }
                        val onDelete = { askDelete = p.id }
                        if (p.payApp == PayApp.PHONEPE) {
                            com.paylog.app.ui.PhonePeDarkDetail(
                                p,
                                bankTransfer = com.paylog.app.ui.isBankTransfer(p),
                                history = payments.filter { it.app == p.app && it.upi == p.upi }.sortedByDescending { it.whenMillis },
                                onBack = onBack,
                                onSendAgain = { vm.sendAgain(p) },
                                onOpen = vm::openDetail,
                            )
                        }
                        else GpayDetail(p, onBack, onEdit, onDelete)
                    }
                }
            }
        }
        SnackbarHost(
            snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        ) { Snackbar(it) }
    }

    if (askLeave) {
        AlertDialog(
            onDismissRequest = { askLeave = false },
            title = { Text("Leave PayLog?") },
            text = { Text("Your saved payments stay on this phone.") },
            confirmButton = {
                Button(
                    onClick = { askLeave = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.Ink, contentColor = Pal.White),
                ) { Text("Stay") }
            },
            dismissButton = {
                TextButton(onClick = {
                    askLeave = false
                    onLeave()
                }) { Text("Leave", color = Pal.Muted) }
            },
        )
    }

    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("What you typed on this form won't be saved.") },
            confirmButton = {
                Button(
                    onClick = { askDiscard = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.Ink, contentColor = Pal.White),
                ) { Text("Keep editing") }
            },
            dismissButton = {
                TextButton(onClick = {
                    askDiscard = false
                    vm.pop()
                }) { Text("Discard", color = Pal.Error) }
            },
        )
    }

    askDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { askDelete = null },
            title = { Text("Delete this payment?") },
            text = { Text("It will be removed from this phone. This can't be undone.") },
            confirmButton = {
                Button(
                    onClick = { askDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.Ink, contentColor = Pal.White),
                ) { Text("Keep") }
            },
            dismissButton = {
                TextButton(onClick = {
                    askDelete = null
                    vm.delete(id)
                }) { Text("Delete", color = Pal.Error) }
            },
        )
    }
}
