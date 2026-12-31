package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BackupPreferences
import com.example.data.TelegramBackupEntry
import com.example.data.formatDateTime
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import com.google.firebase.Timestamp
import java.util.Date

enum class MessagingRestoreChannel {
    TELEGRAM,
    WHATSAPP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingRestoreSheet(
    channel: MessagingRestoreChannel,
    backupPrefs: BackupPreferences,
    telegramBackups: List<TelegramBackupEntry> = emptyList(),
    isLoadingTelegram: Boolean = false,
    telegramError: String? = null,
    isBusy: Boolean = false,
    onRefreshTelegram: () -> Unit = {},
    onRestoreTelegramEntry: (TelegramBackupEntry) -> Unit = {},
    onOpenChannelApp: () -> Unit,
    onRestoreFileUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isTelegram = channel == MessagingRestoreChannel.TELEGRAM
    val accentColor = if (isTelegram) TelegramBlue else WhatsAppGreen
    val title = if (isTelegram) "استرجاع من تيليجرام" else "استرجاع من واتساب"
    val subtitle = if (isTelegram) {
        "استعد نسخة محفوظة من محادثة تيليجرام أو مباشرة من البوت"
    } else {
        "استعد ملف النسخة الاحتياطية المرسل أو المحفوظ عبر واتساب"
    }
    val channelIcon = if (isTelegram) Icons.Rounded.Send else Icons.Rounded.Share

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onRestoreFileUri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = channelIcon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Primary zero-permission file picker CTA
            Button(
                onClick = { pickFileLauncher.launch(arrayOf("*/*")) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("messaging_restore_pick_file_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isTelegram) {
                        "اختيار ملف النسخة من تيليجرام"
                    } else {
                        "اختيار ملف النسخة من واتساب"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            // Open app (+ Refresh Telegram Bot when in Telegram mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChannelApp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("messaging_restore_open_app_button")
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isTelegram) "فتح تيليجرام" else "فتح واتساب")
                }
                if (isTelegram) {
                    OutlinedButton(
                        onClick = onRefreshTelegram,
                        enabled = !isLoadingTelegram && !isBusy && backupPrefs.telegramBotToken.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("messaging_restore_refresh_telegram_button")
                    ) {
                        if (isLoadingTelegram) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TelegramBlue
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("جاري الفحص...")
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("جلب من البوت")
                        }
                    }
                }
            }

            // Guidance info card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isTelegram) {
                            "يدعم الاستعادة من ملفات PDF و Excel و JSON و CSV و XML و ZIP.\nيمكنك حفظ الملف من محادثة تيليجرام واختياره بالأعلى، أو إعادة توجيه/إرسال الملف إلى البوت ثم الضغط على «جلب من البوت»."
                        } else {
                            "١. افتح محادثة واتساب واضغط على حفظ/تنزيل ملف النسخة الاحتياطية (PDF أو Excel أو JSON).\n٢. ارجع واضغط «اختيار ملف النسخة من واتساب» بالأعلى للاستعادة الفورية."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Telegram Bot API recent documents list
            if (isTelegram) {
                Text(
                    text = "الملفات المستلمة عبر بوت تيليجرام",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                when {
                    backupPrefs.telegramBotToken.isBlank() -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لجلب الملفات تلقائياً من البوت، أدخل Bot Token و Chat ID في بطاقة تيليجرام أولاً، أو استخدم زر «اختيار ملف النسخة من تيليجرام» بالأعلى.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    isLoadingTelegram -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = TelegramBlue
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "جاري جلب ملفات النسخ من بوت تيليجرام...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    !telegramError.isNullOrBlank() -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = telegramError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    telegramBackups.isEmpty() -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "أي نسخة جديدة يرسلها التطبيق للبوت ستُحفظ وتظهر هنا تلقائياً للاسترجاع بضغطة واحدة.\n\nأما إن كانت النسخة قديمة (أُرسلت قبل هذا التحديث): فافتح تيليجرام وأعد توجيه رسالة الملف إلى نفس البوت ثم اضغط «جلب من البوت»، أو احفظ الملف على هاتفك واختره من الزر الأزرق بالأعلى.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(telegramBackups, key = { it.fileId }) { entry ->
                                TelegramBackupRow(
                                    entry = entry,
                                    isBusy = isBusy,
                                    onRestore = { onRestoreTelegramEntry(entry) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelegramBackupRow(
    entry: TelegramBackupEntry,
    isBusy: Boolean,
    onRestore: () -> Unit
) {
    val sizeLabel = if (entry.sizeBytes > 0L) {
        val kb = entry.sizeBytes / 1024.0
        if (kb >= 1024.0) "%.1f MB".format(kb / 1024.0) else "%.0f KB".format(kb.coerceAtLeast(1.0))
    } else ""
    val dateLabel = if (entry.dateMillis > 0L) {
        formatDateTime(Timestamp(Date(entry.dateMillis)))
    } else ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TelegramBlue.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.InsertDriveFile,
                    contentDescription = null,
                    tint = TelegramBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOf(dateLabel, sizeLabel).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onRestore,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("restore_telegram_entry_${entry.fileId.take(12)}")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("استعادة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
