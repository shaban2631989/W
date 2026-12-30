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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BackupPreferences
import com.example.data.DriveBackupEntry
import com.example.data.DriveAuthOutcome
import com.example.data.GoogleDriveApiHelper
import com.example.data.formatTimeShort
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.ui.components.AppSearchField
import com.example.ui.theme.DriveAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveBackupsRestoreSheet(
    backupPrefs: BackupPreferences,
    backups: List<DriveBackupEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    isBusy: Boolean,
    onPickDriveFolder: (Uri) -> Unit,
    onDriveAccountAuthorized: (String) -> Unit = {},
    onRefresh: () -> Unit,
    onRestoreBackup: (DriveBackupEntry) -> Unit,
    onRestoreManualFile: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmingEntry by remember { mutableStateOf<DriveBackupEntry?>(null) }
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

    val driveFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            onPickDriveFolder(uri)
        }
    }

    val manualJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreManualFile(uri)
            onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DriveAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AddToDrive, contentDescription = null, tint = DriveAmber)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "استعادة من قوقل درايف",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = when {
                            backupPrefs.isDriveCloudConfigured ->
                                "متصل بحساب قوقل درايف • أحدث ${localizeNumber(20)} نسخة"
                            backupPrefs.isDriveFolderConfigured ->
                                "المجلد: ${backupPrefs.driveFolderName} • أحدث ${localizeNumber(20)} نسخة"
                            else ->
                                "اربط حساب قوقل درايف أو اختر مجلداً لجلب أحدث ${localizeNumber(20)} نسخة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = startDriveOAuth,
                    enabled = !isConnectingDrive,
                    colors = ButtonDefaults.buttonColors(containerColor = DriveAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("drive_restore_connect_account_button")
                ) {
                    Icon(Icons.Rounded.AddToDrive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (backupPrefs.isDriveCloudConfigured) "تحديث الإذن" else "ربط حساب درايف",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (backupPrefs.isDriveCloudConfigured || backupPrefs.isDriveFolderConfigured) {
                    OutlinedButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("drive_restore_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحديث")
                    }
                } else {
                    OutlinedButton(
                        onClick = { driveFolderLauncher.launch(null) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("drive_restore_pick_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مجلد محلي")
                    }
                }
            }

            when {
                isLoading -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = DriveAmber,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "جاري جلب أحدث ${localizeNumber(20)} نسخة من قوقل درايف...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                errorMessage != null -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(
                                onClick = { manualJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اختيار ملف نسخة يدوياً من درايف")
                            }
                        }
                    }
                }

                !backupPrefs.isDriveCloudConfigured && !backupPrefs.isDriveFolderConfigured -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "اضغط على «ربط مجلد درايف» واختر مجلد النسخ الاحتياطي داخل Google Drive على هاتفك. بعد ذلك سيقوم هذا الزر بجلب أحدث ${localizeNumber(20)} نسخة بضغطة واحدة في كل مرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { manualJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("أو اختيار ملف JSON واحد مباشرةً")
                            }
                        }
                    }
                }

                backups.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "لا توجد ملفات استعادة (JSON) في هذا المجلد حتى الآن. تأكد من أن هذا هو نفس مجلد النسخ الاحتياطي، أو نفّذ عملية نسخ احتياطي الآن لحفظ ملف JSON في قوقل درايف.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { manualJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اختيار ملف نسخة من مكان آخر")
                            }
                        }
                    }
                }

                else -> {
                    var backupSearchQuery by remember { mutableStateOf("") }
                    val filteredBackups = remember(backups, backupSearchQuery) {
                        if (backupSearchQuery.isBlank()) backups
                        else backups.filter {
                            matchesSearch(backupSearchQuery, it.name, formatTimeShort(it.lastModifiedMillis))
                        }
                    }
                    Text(
                        text = "أحدث النسخ المتاحة (${localizeNumber(filteredBackups.size)} من أصل ${localizeNumber(20)})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    AppSearchField(
                        value = backupSearchQuery,
                        onValueChange = { backupSearchQuery = it },
                        placeholder = "ابحث في نسخ قوقل درايف بالاسم أو التاريخ...",
                        testTag = "drive_backups_search_input"
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredBackups, key = { it.documentId }) { entry ->
                            val kb = (entry.sizeBytes / 1024L).coerceAtLeast(1L)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DriveAmber.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.AddToDrive,
                                            contentDescription = null,
                                            tint = DriveAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = if (entry.lastModifiedMillis > 0L) {
                                                "نسخة ${formatTimeShort(entry.lastModifiedMillis)}"
                                            } else {
                                                entry.name
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${localizeNumber(entry.name)} • ${localizeNumber(kb)} ك.ب",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { confirmingEntry = entry },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = DriveAmber),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("drive_restore_item_button_${entry.documentId}")
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("استعادة", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    TextButton(
                        onClick = { manualJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اختيار ملف JSON آخر يدوياً")
                    }
                }
            }
        }
    }

    confirmingEntry?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmingEntry = null },
            title = { Text("تأكيد الاستعادة من قوقل درايف") },
            text = {
                Text(
                    "سيتم استعادة الأصناف والعملاء والموردين والفواتير من النسخة (${localizeNumber(target.name)}). هل تريد المتابعة؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingEntry = null
                        onRestoreBackup(target)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DriveAmber)
                ) {
                    Text("استعادة الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingEntry = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
