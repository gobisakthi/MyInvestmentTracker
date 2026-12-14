package com.personal.investmenttracker.ui.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.personal.investmenttracker.InvestmentTrackerApplication
import com.personal.investmenttracker.ui.auth.AuthViewModel
import com.personal.investmenttracker.ui.pin.PinSettingsSection
import com.personal.investmenttracker.ui.components.PremiumGlassCard
import com.personal.investmenttracker.ui.di.investmentViewModelFactory
import com.personal.investmenttracker.ui.theme.TealPrimary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataBackupScreen(
    viewModel: DataBackupViewModel,
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authViewModel: AuthViewModel = viewModel(factory = investmentViewModelFactory())
    val signedInEmail = FirebaseAuth.getInstance().currentUser?.email
    val context = LocalContext.current
    val pinStore = (context.applicationContext as InvestmentTrackerApplication).container.pinStore
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.exportTo(uri.toString()) { uriString, json ->
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(Uri.parse(uriString))?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open file for writing.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        pendingImportUri = uri
    }

    if (pendingImportUri != null) {
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("Replace all data on this device?") },
            text = {
                Text(
                    "Import will replace every account, deposit, and rate on this phone with the backup file. " +
                        "Export first if you need a copy of what is here now.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uri = pendingImportUri!!
                        pendingImportUri = null
                        viewModel.importFrom(uri.toString()) { uriString ->
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(Uri.parse(uriString))?.use { stream ->
                                    stream.readBytes().toString(Charsets.UTF_8)
                                } ?: error("Could not read backup file.")
                            }
                        }
                    },
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Export / import", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            PremiumGlassCard {
                Text(
                    "Back up your portfolio to a JSON file (accounts, monthly deposits, interest rates). " +
                        "On a new phone, install the app and import the same file to restore everything.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(16.dp))
            PremiumGlassCard {
                Text("Cloud sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    signedInEmail?.let { "Signed in as $it. Edits sync automatically across your devices." }
                        ?: "Sign in from the app start screen to sync across devices.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { viewModel.clearMessages(); viewModel.pullFromCloudNow() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isBusy && signedInEmail != null,
            ) {
                Text("Pull latest from cloud")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { viewModel.clearMessages(); viewModel.syncToCloudNow() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isBusy && signedInEmail != null,
            ) {
                Text("Push to cloud now")
            }
            if (signedInEmail != null) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { authViewModel.signOut() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isBusy,
                ) {
                    Text("Sign out")
                }
            }
            Spacer(Modifier.height(16.dp))
            PinSettingsSection(pinStore)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    viewModel.clearMessages()
                    val date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                    exportLauncher.launch("MyInvestmentTracker-backup-$date.json")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isBusy,
            ) {
                Text("Export data")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    viewModel.clearMessages()
                    importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isBusy,
            ) {
                Text("Import data")
            }
            uiState.message?.let { msg ->
                Spacer(Modifier.height(16.dp))
                Text(msg, color = TealPrimary, style = MaterialTheme.typography.bodyMedium)
            }
            uiState.errorMessage?.let { msg ->
                Spacer(Modifier.height(16.dp))
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}