package com.example

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.BackupPasswordDialog
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ConversationsScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AlMaatanTheme
import com.example.ui.viewmodel.BackupOperationState
import com.example.ui.viewmodel.ChatDetailViewModel
import com.example.ui.viewmodel.ConversationsViewModel
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ROUTE_CONVERSATIONS = "conversations"
private const val ROUTE_ARCHIVE = "archive"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_CHAT_DETAIL = "chat_detail/{conversationId}"

private sealed interface PendingBackupRequest {
    data class ExportAll(val uri: Uri) : PendingBackupRequest
    data class ExportSingle(val conversationId: String, val uri: Uri) : PendingBackupRequest
    data class Restore(val uri: Uri) : PendingBackupRequest
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val themePreferences by mainViewModel.themePreferences.collectAsStateWithLifecycle()
            val securityPreferences by mainViewModel.securityPreferences.collectAsStateWithLifecycle()
            val isAuthChecked by mainViewModel.isAuthChecked.collectAsStateWithLifecycle()
            val isUnlocked by mainViewModel.isUnlocked.collectAsStateWithLifecycle()
            val lockError by mainViewModel.lockError.collectAsStateWithLifecycle()
            val backupState by mainViewModel.backupState.collectAsStateWithLifecycle()

            LaunchedEffect(securityPreferences.lockEnabled) {
                if (securityPreferences.lockEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            AlMaatanTheme(themePreferences = themePreferences) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (!isAuthChecked) {
                        Box(modifier = Modifier.fillMaxSize())
                    } else if (securityPreferences.lockEnabled && !isUnlocked) {
                        LockScreen(
                            biometricEnabled = securityPreferences.biometricEnabled,
                            errorMessage = lockError,
                            onUnlockWithPassword = mainViewModel::verifyAndUnlock,
                            onUnlockWithBiometric = mainViewModel::unlockWithBiometric,
                            onClearError = mainViewModel::clearLockError
                        )
                    } else {
                        AlMaatanAppShell(
                            mainViewModel = mainViewModel,
                            backupState = backupState
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlMaatanAppShell(
    mainViewModel: MainViewModel,
    backupState: BackupOperationState
) {
    val navController = rememberNavController()
    val conversationsViewModel: ConversationsViewModel = viewModel()
    val chatDetailViewModel: ChatDetailViewModel = viewModel()

    val themePreferences by mainViewModel.themePreferences.collectAsStateWithLifecycle()
    val securityPreferences by mainViewModel.securityPreferences.collectAsStateWithLifecycle()

    val activeConversations by conversationsViewModel.activeConversations.collectAsStateWithLifecycle()
    val archivedConversations by conversationsViewModel.archivedConversations.collectAsStateWithLifecycle()
    val archivedCount by conversationsViewModel.archivedCount.collectAsStateWithLifecycle()
    val searchQuery by conversationsViewModel.searchQuery.collectAsStateWithLifecycle()
    val archiveSearchQuery by conversationsViewModel.archiveSearchQuery.collectAsStateWithLifecycle()

    var pendingSingleConvId by remember { mutableStateOf<String?>(null) }
    var pendingBackupRequest by remember { mutableStateOf<PendingBackupRequest?>(null) }

    val exportAllLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        uri?.let { pendingBackupRequest = PendingBackupRequest.ExportAll(it) }
    }

    val exportSingleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val convId = pendingSingleConvId
        pendingSingleConvId = null
        if (uri != null && convId != null) {
            pendingBackupRequest = PendingBackupRequest.ExportSingle(convId, uri)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { pendingBackupRequest = PendingBackupRequest.Restore(it) }
    }

    fun buildBackupFileName(prefix: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "${prefix}_$stamp.matn"
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_CONVERSATIONS
    ) {
        composable(ROUTE_CONVERSATIONS) {
            ConversationsScreen(
                isArchiveMode = false,
                conversations = activeConversations,
                archivedCount = archivedCount,
                searchQuery = searchQuery,
                onSearchQueryChange = conversationsViewModel::onSearchQueryChange,
                onOpenConversation = { id ->
                    navController.navigate("chat_detail/$id")
                },
                onCreateConversation = { title, accent ->
                    conversationsViewModel.createConversation(title, accent) { newId ->
                        navController.navigate("chat_detail/$newId")
                    }
                },
                onRenameConversation = conversationsViewModel::renameConversation,
                onTogglePin = conversationsViewModel::togglePin,
                onToggleArchive = { conv -> conversationsViewModel.setArchived(conv.id, true) },
                onExportConversation = { conv ->
                    pendingSingleConvId = conv.id
                    exportSingleLauncher.launch(buildBackupFileName("almataan_${conv.title.take(12)}"))
                },
                onDeleteConversation = { conv -> conversationsViewModel.deleteConversation(conv.id) },
                onOpenArchive = { navController.navigate(ROUTE_ARCHIVE) },
                onBackFromArchive = {},
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
            )
        }

        composable(ROUTE_ARCHIVE) {
            ConversationsScreen(
                isArchiveMode = true,
                conversations = archivedConversations,
                archivedCount = archivedCount,
                searchQuery = archiveSearchQuery,
                onSearchQueryChange = conversationsViewModel::onArchiveSearchQueryChange,
                onOpenConversation = { id ->
                    navController.navigate("chat_detail/$id")
                },
                onCreateConversation = { _, _ -> },
                onRenameConversation = conversationsViewModel::renameConversation,
                onTogglePin = conversationsViewModel::togglePin,
                onToggleArchive = { conv -> conversationsViewModel.setArchived(conv.id, false) },
                onExportConversation = { conv ->
                    pendingSingleConvId = conv.id
                    exportSingleLauncher.launch(buildBackupFileName("almataan_${conv.title.take(12)}"))
                },
                onDeleteConversation = { conv -> conversationsViewModel.deleteConversation(conv.id) },
                onOpenArchive = {},
                onBackFromArchive = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
            )
        }

        composable(
            route = ROUTE_CHAT_DETAIL,
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId") ?: return@composable
            ChatDetailScreen(
                conversationId = conversationId,
                viewModel = chatDetailViewModel,
                onBack = { navController.popBackStack() },
                onExportConversation = { convId, title ->
                    pendingSingleConvId = convId
                    exportSingleLauncher.launch(buildBackupFileName("almataan_${title.take(12)}"))
                }
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                themePreferences = themePreferences,
                securityPreferences = securityPreferences,
                onSelectTheme = mainViewModel::setTheme,
                onSelectCustomColor = mainViewModel::setCustomSeedColor,
                onSelectCustomDark = mainViewModel::setCustomIsDark,
                onSetPassword = mainViewModel::setPasswordAndEnableLock,
                onToggleLock = mainViewModel::toggleLockEnabled,
                onToggleBiometric = mainViewModel::toggleBiometricEnabled,
                onRemovePassword = mainViewModel::removePasswordLock,
                onExportAllBackup = {
                    exportAllLauncher.launch(buildBackupFileName("almataan_all"))
                },
                onRestoreBackup = {
                    restoreLauncher.launch(arrayOf("*/*"))
                },
                onBack = { navController.popBackStack() }
            )
        }
    }

    pendingBackupRequest?.let { req ->
        val isRestore = req is PendingBackupRequest.Restore
        BackupPasswordDialog(
            title = if (isRestore) "استعادة" else "تصدير",
            subtitle = if (isRestore) {
                "أدخل كلمة المرور لفك تشفير واستعادة النسخة."
            } else {
                "اختر كلمة مرور لتشفير النسخة الاحتياطية وحماية الوسائط."
            },
            requireConfirmation = !isRestore,
            confirmLabel = if (isRestore) "استعادة" else "تصدير",
            onConfirm = { password ->
                pendingBackupRequest = null
                when (req) {
                    is PendingBackupRequest.ExportAll -> mainViewModel.exportAllBackup(req.uri, password)
                    is PendingBackupRequest.ExportSingle -> mainViewModel.exportSingleConversationBackup(req.conversationId, req.uri, password)
                    is PendingBackupRequest.Restore -> mainViewModel.restoreBackup(req.uri, password)
                }
            },
            onDismiss = { pendingBackupRequest = null }
        )
    }

    when (backupState) {
        BackupOperationState.Idle -> Unit
        is BackupOperationState.Running -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("النسخ") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(backupState.message, style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { backupState.progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {}
            )
        }
        is BackupOperationState.Success -> {
            AlertDialog(
                onDismissRequest = mainViewModel::clearBackupState,
                title = { Text("تم") },
                text = { Text(backupState.message) },
                confirmButton = {
                    Button(onClick = mainViewModel::clearBackupState) {
                        Text("موافق")
                    }
                }
            )
        }
        is BackupOperationState.Error -> {
            AlertDialog(
                onDismissRequest = mainViewModel::clearBackupState,
                title = { Text("تنبيه") },
                text = { Text(backupState.message) },
                confirmButton = {
                    Button(onClick = mainViewModel::clearBackupState) {
                        Text("إغلاق")
                    }
                }
            )
        }
    }
}
