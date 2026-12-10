package com.katzkore.vkard

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.katzkore.vkard.ui.screens.CustomizeScreen
import com.katzkore.vkard.ui.screens.EditProfileScreen
import com.katzkore.vkard.ui.screens.ShareScreen
import com.katzkore.vkard.ui.theme.VKardTheme
import com.katzkore.vkard.ui.viewmodel.VKardUiEvent
import com.katzkore.vkard.ui.viewmodel.VKardViewModel

private enum class VKardTab(val label: String) {
    SHARE("Share"),
    EDIT("Edit Info"),
    CUSTOMIZE("Customize")
}

/**
 * Main single-activity host for V-Kard navigation, foreground NFC priority, and SAF pickers.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: VKardViewModel by viewModels {
        VKardViewModel.Factory((application as VKardApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VKardRoot(activity = this, viewModel = viewModel)
        }
    }
}

@Composable
private fun VKardRoot(
    activity: ComponentActivity,
    viewModel: VKardViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.pickAvatar(uri)
        }
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.pickCompanyLogo(uri)
        }
    }

    val importVcfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importVcfFromUri(uri)
        }
    }

    val exportVcfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vcard")
    ) { uri ->
        if (uri != null) {
            viewModel.exportVcfToUri(uri)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNfcStatus()
                viewModel.setForegroundNfcPriority(activity, true)
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.setForegroundNfcPriority(activity, false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is VKardUiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is VKardUiEvent.ShareVcfUri -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/x-vcard"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        putExtra(Intent.EXTRA_SUBJECT, "${event.displayName} vCard")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, "Share ${event.displayName}'s vCard")
                    )
                }
            }
        }
    }

    val isDarkTheme = when (state.themeConfig.appThemeMode) {
        com.katzkore.vkard.domain.model.AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        com.katzkore.vkard.domain.model.AppThemeMode.LIGHT -> false
        com.katzkore.vkard.domain.model.AppThemeMode.DARK -> true
    }

    LaunchedEffect(isDarkTheme) {
        val barStyle = if (isDarkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(
            statusBarStyle = barStyle,
            navigationBarStyle = barStyle
        )
    }

    VKardTheme(
        appThemeMode = state.themeConfig.appThemeMode,
        dynamicColors = state.themeConfig.dynamicSystemColors
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    VKardTab.entries.forEachIndexed { idx, tab ->
                        val icon = when (tab) {
                            VKardTab.SHARE -> Icons.Rounded.Contactless
                            VKardTab.EDIT -> Icons.Rounded.Edit
                            VKardTab.CUSTOMIZE -> Icons.Rounded.Palette
                        }
                        NavigationBarItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (VKardTab.entries[selectedTab]) {
                VKardTab.SHARE -> ShareScreen(
                    state = state,
                    onShareVcf = viewModel::shareAsVcfFile,
                    onExportVcfBackup = {
                        val safeName = state.profile.displayFullName()
                            .replace(Regex("[^A-Za-z0-9_-]"), "_")
                            .ifBlank { "vkard" }
                        exportVcfPicker.launch("$safeName.vcf")
                    },
                    onOpenCustomize = { selectedTab = VKardTab.CUSTOMIZE.ordinal },
                    modifier = contentModifier
                )
                VKardTab.EDIT -> EditProfileScreen(
                    state = state,
                    viewModel = viewModel,
                    onPickAvatar = {
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickCompanyLogo = {
                        logoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onImportVcf = {
                        importVcfPicker.launch(arrayOf("text/x-vcard", "text/vcard", "*/*"))
                    },
                    onExportVcf = {
                        val safeName = state.profile.displayFullName()
                            .replace(Regex("[^A-Za-z0-9_-]"), "_")
                            .ifBlank { "vkard" }
                        exportVcfPicker.launch("$safeName.vcf")
                    },
                    modifier = contentModifier
                )
                VKardTab.CUSTOMIZE -> CustomizeScreen(
                    state = state,
                    viewModel = viewModel,
                    modifier = contentModifier
                )
            }
        }
    }
}
