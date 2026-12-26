package com.pracely.android.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pracely.android.BuildConfig
import com.pracely.android.ui.notification.needsNotificationPermission
import com.pracely.core.ui.component.ActionRow
import com.pracely.core.ui.component.ReadableColumn
import com.pracely.core.ui.component.Rule
import com.pracely.core.ui.theme.PracelySpacing

private enum class SettingsDialog { UPDATES, PRIVACY, DELETE_ALL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onAboutClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    SettingsEffects(viewModel, snackbar)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(top = padding.calculateTopPadding())
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding() + PracelySpacing.lg),
        ) {
            ReadableColumn {
                Column(Modifier.padding(horizontal = PracelySpacing.screen)) {
                    UpdateSettings(viewModel, onChooseUpdates = { dialog = SettingsDialog.UPDATES })
                    Rule(Modifier.padding(top = PracelySpacing.sm))
                    AppearanceSettings(viewModel)
                    Rule(Modifier.padding(top = PracelySpacing.sm))
                    DataSettings(
                        viewModel,
                        onPrivacy = { dialog = SettingsDialog.PRIVACY },
                        onDeleteAll = { dialog = SettingsDialog.DELETE_ALL },
                    )
                    Rule(Modifier.padding(vertical = PracelySpacing.sm))
                    ActionRow(
                        title = "About Pracely",
                        supporting = "Version ${BuildConfig.VERSION_NAME.substringBefore("-").ifBlank { "1.0" }}",
                        opensMore = true,
                        onClick = onAboutClick,
                    )
                }
            }
        }
    }

    SettingsDialogs(viewModel, dialog, onDismiss = { dialog = null })
}

@Composable
private fun SettingsDialogs(viewModel: SettingsViewModel, dialog: SettingsDialog?, onDismiss: () -> Unit) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    when (dialog) {
        SettingsDialog.UPDATES -> ChooseUpdatesDialog(
            muted = prefs.mutedNotificationTopics,
            onToggle = viewModel::setNotificationTopicEnabled,
            onDismiss = onDismiss,
        )
        SettingsDialog.PRIVACY -> PrivacySheet(onDismiss)
        SettingsDialog.DELETE_ALL -> DeleteAllDialog(
            onDismiss = onDismiss,
            onConfirm = {
                viewModel.deleteAllData()
                onDismiss()
            },
        )
        null -> Unit
    }
    importPreview?.let { preview ->
        ImportBackupDialog(
            preview = preview,
            onDismiss = viewModel::dismissImportPreview,
            onConfirm = viewModel::confirmImport,
        )
    }
}

@Composable
private fun SettingsEffects(viewModel: SettingsViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbar.showSnackbar(message.text) }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshSystemNotifications()
        onPauseOrDispose { }
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshSystemNotifications() }
    LaunchedEffect(viewModel) {
        viewModel.askForNotifications.collect {
            if (needsNotificationPermission(context)) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
