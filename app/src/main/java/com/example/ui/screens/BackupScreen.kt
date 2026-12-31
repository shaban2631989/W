package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.data.parseNumberInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.BackupChannel
import com.example.data.BackupLog
import com.example.data.BackupPreferences
import com.example.data.BackupStatus
import com.example.data.StoreSettings
import com.example.data.SyncStatusUi
import com.example.data.UiState
import com.example.data.formatDateTime
import com.example.data.formatFileStamp
import com.example.data.formatTimeShort
import com.example.data.localizeNumber
import com.example.ui.BackupFileFormat
import com.example.ui.components.StatusChip
import com.example.data.DriveAuthOutcome
import com.example.data.GoogleDriveApiHelper
import com.example.data.DRIVE_BACKUP_FOLDER_NAME
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.launch

@Composable
fun BackupScreen(
    store: StoreSettings,
    userEmail: String,
    isLocalMode: Boolean,
    backupPrefs: BackupPreferences,
    logsState: UiState<List<BackupLog>>,
    isBackingUp: Boolean,
    syncStatus: SyncStatusUi = SyncStatusUi(),
    localBackupsCount: Int = 0,
    onSaveStoreSettings: (StoreSettings) -> Unit,
    onUpdateBackupPrefs: ((BackupPreferences) -> BackupPreferences) -> Unit,
    onDriveFolderPicked: (Uri) -> Unit,
    onDriveAccountAuthorized: (String) -> Unit = {},
    onRunDriveAccountBackupNow: (() -> Unit) -> Unit = {},
    onDisconnectDriveAccount: () -> Unit = {},
    onExportManualPdfToUri: (Uri) -> Unit,
    onExportManualExcelToUri: (Uri) -> Unit,
    onExportManualToUri: (Uri) -> Unit,
    onPrintFullBackupPdf: () -> Unit,
    onRestoreFromUri: (Uri) -> Unit,
    onOpenDriveRestore: () -> Unit = {},
    onRunFullBackupNow: () -> Unit,
    onRunLocalBackupNow: () -> Unit = {},
    onOpenLocalBackups: () -> Unit = {},
    onOpenTeamSync: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onTestTelegram: () -> Unit,
    onOpenTelegramRestore: () -> Unit = {},
    onShareWhatsappBackup: (BackupFileFormat) -> Unit,
    onOpenWhatsappRestore: () -> Unit = {},
    onSignOut: () -> Unit,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isConnectingDrive by remember { mutableStateOf(false) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        isConnectingDrive = false
        if (result.resultCode == Activity.RESULT_OK) {
            GoogleDriveApiHelper.extractAccessTokenFromIntent(context, result.data)
                .onSuccess { token -> onDriveAccountAuthorized(token) }
                .onFailure { err ->
                    Toast.makeText(context, err.message ?: "تعذر ربط حساب قوقل درايف.", Toast.LENGTH_LONG).show()
                }
        } else {
            Toast.makeText(context, "تم إلغاء ربط حساب قوقل درايف.", Toast.LENGTH_SHORT).show()
        }
    }

    val startDriveOAuth: () -> Unit = {
        if (!isConnectingDrive) {
            isConnectingDrive = true
            scope.launch {
                when (val outcome = GoogleDriveApiHelper.requestDriveAccessToken(context)) {
                    is DriveAuthOutcome.Authorized -> {
                        isConnectingDrive = false
                        onDriveAccountAuthorized(outcome.accessToken)
                    }
                    is DriveAuthOutcome.NeedsResolution -> {
                        runCatching {
                            driveAuthLauncher.launch(
                                IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                            )
                        }.onFailure { err ->
                            isConnectingDrive = false
                            Toast.makeText(
                                context,
                                err.localizedMessage ?: "تعذر فتح نافذة صلاحيات قوقل درايف.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    is DriveAuthOutcome.Failed -> {
                        isConnectingDrive = false
                        Toast.makeText(context, outcome.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // SAF launchers
    val driveTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            onDriveFolderPicked(uri)
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportManualPdfToUri(uri)
    }

    val exportExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) onExportManualExcelToUri(uri)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportManualToUri(uri)
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreFromUri(uri)
    }

    // Editable local states synced with store settings
    var storeName by remember(store.storeName) { mutableStateOf(store.storeName) }
    var storePhone by remember(store.phone) { mutableStateOf(store.phone) }
    var storeCurrency by remember(store.currency) { mutableStateOf(store.currency) }
    var defaultCrateKg by remember(store.defaultCrateWeightKg) { mutableStateOf(store.defaultCrateWeightKg.toString()) }

    // Telegram input states
    var tgToken by remember(backupPrefs.telegramBotToken) { mutableStateOf(backupPrefs.telegramBotToken) }
    var tgChatId by remember(backupPrefs.telegramChatId) { mutableStateOf(backupPrefs.telegramChatId) }
    var showTgToken by remember { mutableStateOf(false) }

    // WhatsApp input states
    var waPhone by remember(backupPrefs.whatsappBackupPhone) { mutableStateOf(backupPrefs.whatsappBackupPhone) }
    var waPhoneId by remember(backupPrefs.whatsappPhoneNumberId) { mutableStateOf(backupPrefs.whatsappPhoneNumberId) }
    var waCloudToken by remember(backupPrefs.whatsappCloudAccessToken) { mutableStateOf(backupPrefs.whatsappCloudAccessToken) }

    val logs = (logsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("النسخ الاحتياطي وإعدادات المحل", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "قوقل درايف • تيليجرام • واتساب • السحابة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onRunFullBackupNow,
                    enabled = !isBackingUp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("run_full_backup_button")
                ) {
                    if (isBackingUp) {
                        CircularProgressIndicator(Modifier.size(16.dp), Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نسخ الآن")
                    }
                }
            }
        }

        // 0A. Auto Local Backup Card (zero permissions, private app storage + optional SAF folder)
        item {
            ChannelCard(
                title = "النسخ المحلي التلقائي على الهاتف",
                subtitle = "حفظ لقطة JSON + PDF + Excel على الهاتف تلقائياً بعد كل عملية (${localizeNumber(localBackupsCount)} نسخة)",
                icon = Icons.Rounded.PhoneAndroid,
                tint = WhatsAppGreen,
                isEnabled = backupPrefs.localAutoEnabled,
                onToggle = { enabled -> onUpdateBackupPrefs { it.copy(localAutoEnabled = enabled) } }
            ) {
                Text(
                    text = "آخر نسخة محلية: ${formatTimeShort(backupPrefs.localLastBackupAt)}" +
                        if (backupPrefs.isLocalFolderConfigured) " • مجلد إضافي: ${backupPrefs.localFolderName}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenLocalBackups,
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("backup_open_local_manager")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إدارة النسخ (${localizeNumber(localBackupsCount)})")
                    }
                    OutlinedButton(
                        onClick = onRunLocalBackupNow,
                        enabled = !isBackingUp,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("backup_run_local_now")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نسخ محلي الآن")
                    }
                }
            }
        }

        // 0B. Team Multi-Phone Sync Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(TelegramBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المزامنة بين أكثر من هاتف (الفريق)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = when {
                                    isLocalMode -> "سجّل بقوقل لمشاركة نفس المحل والمخزون والبيع أوفلاين بين الهواتف"
                                    syncStatus.joinedAsSeller -> "بائع مشارك في: ${syncStatus.workspaceStoreName.ifBlank { store.storeName }}"
                                    !syncStatus.online -> "أوفلاين • العمليات محفوظة وستتم المزامنة تلقائياً فور توفر الإنترنت"
                                    else -> "متصل • المزامنة السحابية بين هواتف الفريق تعمل تلقائياً"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenTeamSync,
                            colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_open_team_sync")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دعوات وفريق العمل")
                        }
                        if (!isLocalMode) {
                            OutlinedButton(
                                onClick = onSyncNow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = 48.dp)
                                    .testTag("backup_sync_now_button")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مزامنة الآن")
                            }
                        }
                    }
                }
            }
        }

        // 1. Google Drive Auto-Backup Card
        item {
            ChannelCard(
                title = "قوقل درايف (Google Drive)",
                subtitle = "حفظ تلقائي لملفي PDF و Excel (.xlsx) وإيصال PDF بعد كل عملية",
                icon = Icons.Rounded.AddToDrive,
                tint = DriveAmber,
                isEnabled = backupPrefs.driveAutoEnabled,
                onToggle = { enabled -> onUpdateBackupPrefs { it.copy(driveAutoEnabled = enabled) } }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                backupPrefs.isDriveCloudConfigured ->
                                    "متصل بحساب قوقل درايف" +
                                        if (backupPrefs.driveAccountEmail.isNotBlank()) " (${backupPrefs.driveAccountEmail})" else ""
                                backupPrefs.isDriveFolderConfigured -> "المجلد المحلي المرتبط: ${backupPrefs.driveFolderName}"
                                else -> "لم يتم ربط حساب قوقل درايف بعد"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (backupPrefs.isDriveCloudConfigured || backupPrefs.isDriveFolderConfigured) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (backupPrefs.isDriveCloudConfigured) {
                            Text(
                                text = "مجلد درايف: $DRIVE_BACKUP_FOLDER_NAME",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "آخر نسخة: ${formatTimeShort(backupPrefs.driveLastBackupAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                // Direct Google Drive Account Button (OAuth2 + REST API v3)
                if (backupPrefs.isDriveCloudConfigured) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRunDriveAccountBackupNow(startDriveOAuth) },
                            enabled = !isBackingUp && !isConnectingDrive,
                            colors = ButtonDefaults.buttonColors(containerColor = DriveAmber),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("drive_cloud_backup_now_button")
                        ) {
                            if (isBackingUp || isConnectingDrive) {
                                CircularProgressIndicator(Modifier.size(16.dp), Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ إلى حسابي الآن")
                            }
                        }
                        OutlinedButton(
                            onClick = onDisconnectDriveAccount,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .heightIn(min = 48.dp)
                                .testTag("drive_cloud_disconnect_button")
                        ) {
                            Text("فصل الحساب", maxLines = 1)
                        }
                    }
                } else {
                    Button(
                        onClick = startDriveOAuth,
                        enabled = !isConnectingDrive && !isBackingUp,
                        colors = ButtonDefaults.buttonColors(containerColor = DriveAmber),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("drive_cloud_connect_button")
                    ) {
                        if (isConnectingDrive) {
                            CircularProgressIndicator(Modifier.size(16.dp), Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري ربط حساب قوقل درايف...")
                        } else {
                            Icon(Icons.Rounded.AddToDrive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تفعيل وربط حساب قوقل درايف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { driveTreeLauncher.launch(null) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_drive_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (backupPrefs.isDriveFolderConfigured) "تغيير المجلد" else "أو ربط مجلد محلي")
                    }
                    OutlinedButton(
                        onClick = onPrintFullBackupPdf,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("backup_print_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("طباعة PDF")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenDriveRestore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DriveAmber.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, DriveAmber.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_drive_restore_20_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = DriveAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استعادة من قوقل درايف (آخر ٢٠ نسخة)", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { exportPdfLauncher.launch("cashier_backup_${formatFileStamp()}.pdf") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير PDF")
                    }
                    OutlinedButton(
                        onClick = { exportExcelLauncher.launch("cashier_backup_${formatFileStamp()}.xlsx") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_excel_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تصدير Excel")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { exportJsonLauncher.launch("cashier_restore_${formatFileStamp()}.json") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ للاستعادة", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(
                        onClick = {
                            restoreJsonLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استعادة (جميع الصيغ)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 2. Telegram Bot Auto-Backup Card
        item {
            ChannelCard(
                title = "تيليجرام (Telegram Bot)",
                subtitle = "إرسال صامت تلقائي لملفات PDF و Excel (.xlsx) بعد كل عملية",
                icon = Icons.Rounded.Send,
                tint = TelegramBlue,
                isEnabled = backupPrefs.telegramAutoEnabled,
                onToggle = { enabled -> onUpdateBackupPrefs { it.copy(telegramAutoEnabled = enabled) } }
            ) {
                Text(
                    text = "آخر نسخة: ${formatTimeShort(backupPrefs.telegramLastBackupAt)} • ${if (backupPrefs.isTelegramConfigured) "جاهز للعمل" else "أدخل البيانات بالأسفل"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (backupPrefs.isTelegramConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = tgToken,
                    onValueChange = { tgToken = it },
                    label = { Text("Bot Token (من @BotFather)") },
                    singleLine = true,
                    visualTransformation = if (showTgToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showTgToken = !showTgToken }) {
                            Icon(
                                if (showTgToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "إظهار/إخفاء التوكن"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = tgChatId,
                    onValueChange = { tgChatId = it },
                    label = { Text("Chat ID (رقم المحادثة أو القناة)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("إرفاق ملفي PDF و Excel مع الرسالة", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = backupPrefs.telegramSendDocument,
                        onCheckedChange = { checked -> onUpdateBackupPrefs { it.copy(telegramSendDocument = checked) } }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onUpdateBackupPrefs {
                                it.copy(telegramBotToken = tgToken.trim(), telegramChatId = tgChatId.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ تيليجرام")
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateBackupPrefs {
                                it.copy(telegramBotToken = tgToken.trim(), telegramChatId = tgChatId.trim())
                            }
                            onTestTelegram()
                        },
                        enabled = !isBackingUp,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("test_telegram_button")
                    ) {
                        Text("اختبار الإرسال")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenTelegramRestore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TelegramBlue.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("restore_from_telegram_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استرجاع من تيليجرام", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. WhatsApp Backup Card
        item {
            ChannelCard(
                title = "واتساب (WhatsApp)",
                subtitle = "إرسال إيصال كل بيعة وملف النسخة الاحتياطية على رقمك",
                icon = Icons.Rounded.Share,
                tint = WhatsAppGreen,
                isEnabled = backupPrefs.whatsappAutoOpenOnSale,
                onToggle = { enabled -> onUpdateBackupPrefs { it.copy(whatsappAutoOpenOnSale = enabled) } }
            ) {
                Text(
                    text = "آخر مشاركة: ${formatTimeShort(backupPrefs.whatsappLastBackupAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = waPhone,
                    onValueChange = { waPhone = it },
                    label = { Text("رقم واتساب للنسخ الاحتياطي (مثال: 2010...)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تفعيل الإرسال الصامت (Cloud API اختياري)", style = MaterialTheme.typography.bodySmall)
                        Text("يتطلب رقم أعمال Meta Phone ID و Access Token", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = backupPrefs.whatsappCloudEnabled,
                        onCheckedChange = { checked -> onUpdateBackupPrefs { it.copy(whatsappCloudEnabled = checked) } }
                    )
                }
                if (backupPrefs.whatsappCloudEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = waPhoneId,
                        onValueChange = { waPhoneId = it },
                        label = { Text("Meta Phone Number ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = waCloudToken,
                        onValueChange = { waCloudToken = it },
                        label = { Text("WhatsApp Cloud Access Token") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onUpdateBackupPrefs {
                                it.copy(
                                    whatsappBackupPhone = waPhone.trim(),
                                    whatsappPhoneNumberId = waPhoneId.trim(),
                                    whatsappCloudAccessToken = waCloudToken.trim()
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("حفظ الإعدادات")
                    }
                    OutlinedButton(
                        onClick = { onShareWhatsappBackup(BackupFileFormat.BOTH) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("whatsapp_send_both_button")
                    ) {
                        Text("PDF + Excel")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onShareWhatsappBackup(BackupFileFormat.PDF) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إرسال PDF")
                    }
                    OutlinedButton(
                        onClick = { onShareWhatsappBackup(BackupFileFormat.EXCEL) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إرسال Excel")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onOpenWhatsappRestore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("restore_from_whatsapp_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استرجاع من واتساب", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. Store Settings (Editable Shop Profile)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعدادات المحل والوزن الافتراضي", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = storeName,
                        onValueChange = { storeName = it },
                        label = { Text("اسم المحل / الفروج") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = storePhone,
                        onValueChange = { storePhone = it },
                        label = { Text("هاتف المحل (يظهر على الفاتورة)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = storeCurrency,
                            onValueChange = { storeCurrency = it },
                            label = { Text("العملة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = defaultCrateKg,
                            onValueChange = { defaultCrateKg = it },
                            label = { Text("وزن القفص الفارغ (كجم)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ج.م", "ر.س", "د.إ", "د.ك", "ر.ق", "د.أ").forEach { cur ->
                            val sel = storeCurrency == cur
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { storeCurrency = cur }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        cur,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            onSaveStoreSettings(
                                store.copy(
                                    storeName = storeName.trim(),
                                    phone = storePhone.trim(),
                                    currency = storeCurrency.trim().ifEmpty { "ج.م" },
                                    defaultCrateWeightKg = parseNumberInput(defaultCrateKg) ?: 5.5
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ إعدادات المحل")
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLocalMode) "الوضع الحالي" else "الحساب المتصل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isLocalMode) "وضع محلي (بدون حساب قوقل)" else userEmail.ifBlank { "حساب قوقل متصل" },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (isLocalMode) {
                            Button(
                                onClick = onRequestSignIn,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("link_google_account_button")
                            ) {
                                Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تسجيل بقوقل")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignOut,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("خروج")
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Backup Logs
        item {
            Text(
                text = "سجل عمليات النسخ الاحتياطي (${logs.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "سيظهر هنا سجل كل نسخة احتياطية تلقائية بعد كل فاتورة أو تعديل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs.take(25), key = { it.id }) { log ->
                val statusColor = when (log.statusEnum()) {
                    BackupStatus.SUCCESS -> MaterialTheme.colorScheme.primary
                    BackupStatus.FAILED -> MaterialTheme.colorScheme.error
                    BackupStatus.TRIGGERED -> DriveAmber
                }
                val statusBg = when (log.statusEnum()) {
                    BackupStatus.SUCCESS -> MaterialTheme.colorScheme.primaryContainer
                    BackupStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                    BackupStatus.TRIGGERED -> Color(0xFFFEF3C7)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (log.channelEnum()) {
                                BackupChannel.LOCAL -> Icons.Rounded.PhoneAndroid
                                BackupChannel.GDRIVE -> Icons.Rounded.AddToDrive
                                BackupChannel.TELEGRAM -> Icons.Rounded.Send
                                BackupChannel.WHATSAPP -> Icons.Rounded.Share
                                BackupChannel.CLOUD -> Icons.Rounded.CloudDone
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${log.channelEnum().labelAr} • ${log.triggerEvent}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = log.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDateTime(log.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusChip(
                            text = log.statusEnum().labelAr,
                            tint = statusColor,
                            containerColor = statusBg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isEnabled, onCheckedChange = onToggle)
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
