package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.example.data.matchesSearch
import com.example.ui.components.AppSearchField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.ProtectedScope
import com.example.data.BackupPreferences
import com.example.data.LocalBackupEntry
import com.example.data.StoreInvite
import com.example.data.StoreMember
import com.example.data.SyncStatusUi
import com.example.data.TeamRole
import com.example.data.formatTimeShort
import com.example.data.localizeNumber
import com.example.ui.components.InviteQrDialog
import com.example.ui.components.StatusChip
import com.example.ui.components.launchInviteQrScanner
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import java.util.Locale

@Composable
fun SyncStatusPill(
    syncStatus: SyncStatusUi,
    isLocalMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (tint, label, icon) = when {
        isLocalMode -> Triple(AmberWholesale, "وضع محلي • اضغط للمزامنة/الحساب", Icons.Rounded.CloudOff)
        syncStatus.syncingNow -> Triple(TelegramBlue, "جاري المزامنة الآن...", Icons.Rounded.Sync)
        !syncStatus.online && syncStatus.pendingWritesCount > 0 -> Triple(
            AmberWholesale,
            "أوفلاين (${localizeNumber(syncStatus.pendingWritesCount)} عملية معلقة)",
            Icons.Rounded.CloudQueue
        )
        !syncStatus.online -> Triple(Color(0xFFDC2626), "بدون إنترنت • بيع أوفلاين متاح", Icons.Rounded.CloudOff)
        syncStatus.pendingWritesCount > 0 -> Triple(
            TelegramBlue,
            "جاري مزامنة ${localizeNumber(syncStatus.pendingWritesCount)} عملية...",
            Icons.Rounded.Sync
        )
        syncStatus.joinedAsSeller -> Triple(
            WhatsAppGreen,
            "متزامن (${syncStatus.workspaceStoreName.ifBlank { "فريق المحل" }})",
            Icons.Rounded.Groups
        )
        else -> Triple(WhatsAppGreen, "متصل ومتزامن • فريق متعدد الهواتف", Icons.Rounded.CloudDone)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("sync_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (syncStatus.syncingNow && !isLocalMode) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = tint,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamSyncSheet(
    syncStatus: SyncStatusUi,
    isLocalMode: Boolean,
    isJoinedSeller: Boolean,
    isBusy: Boolean,
    userEmail: String,
    sellerDisplayName: String,
    invites: List<StoreInvite>,
    members: List<StoreMember>,
    onUpdateSellerName: (String) -> Unit,
    onSyncNow: () -> Unit,
    onCreateInvite: () -> Unit,
    onDeactivateInvite: (String) -> Unit,
    onJoinByCode: (String, String) -> Unit,
    onLeaveWorkspace: () -> Unit,
    onUpdateMemberPermissions: (StoreMember) -> Unit = {},
    onRemoveMember: (String) -> Unit,
    onRequireManagerAuth: (ProtectedScope, () -> Unit) -> Unit = { _, action -> action() },
    onRequestSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var sellerNameField by remember(sellerDisplayName) { mutableStateOf(sellerDisplayName) }
    var inviteCodeInput by remember { mutableStateOf("") }
    var joinSellerNameInput by remember(sellerDisplayName) { mutableStateOf(sellerDisplayName) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }
    var activeQrInvite by remember { mutableStateOf<StoreInvite?>(null) }
    var editingMember by remember { mutableStateOf<StoreMember?>(null) }
    var scanNotice by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "المزامنة وفريق العمل (أكثر من هاتف)",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "البيع أوفلاين والمزامنة التلقائية فور توفر الإنترنت",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Live Network & Pending Writes Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isLocalMode -> "الوضع المحلي (بدون حساب سحابي)"
                                    syncStatus.online -> "متصل بالإنترنت — المزامنة التلقائية فعّالة"
                                    else -> "غير متصل بالإنترنت — البيع محفوظ محلياً"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    isLocalMode -> AmberWholesale
                                    syncStatus.online -> WhatsAppGreen
                                    else -> Color(0xFFDC2626)
                                }
                            )
                            Text(
                                text = if (!isLocalMode) {
                                    "عمليات معلقة: ${localizeNumber(syncStatus.pendingWritesCount)} • آخر مزامنة: ${formatTimeShort(syncStatus.lastSyncedAtMillis)}"
                                } else {
                                    "سجّل الدخول بحساب قوقل لمزامنة البيع مع الهواتف الأخرى"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isLocalMode) {
                            OutlinedButton(
                                onClick = onSyncNow,
                                enabled = !syncStatus.syncingNow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("team_sync_now_button")
                            ) {
                                if (syncStatus.syncingNow) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("مزامنة الآن")
                                }
                            }
                        }
                    }
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = "الحساب: $userEmail",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isLocalMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberWholesale.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, AmberWholesale.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "لتشغيل البيع المشترك والمزامنة التلقائية بين أكثر من هاتف، يرجى تسجيل الدخول بحساب قوقل على كل هاتف ثم ربطهم بكود المحل.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onRequestSignIn()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("team_sync_sign_in_button")
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل الدخول بحساب قوقل")
                        }
                    }
                }
            } else {
                // Seller Name Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "اسم البائع على هذا الهاتف",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = sellerNameField,
                                onValueChange = { sellerNameField = it },
                                label = { Text("اسم البائع (يظهر في الفواتير)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onUpdateSellerName(sellerNameField.trim()) },
                                enabled = sellerNameField.trim().isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("حفظ")
                            }
                        }
                    }
                }

                if (isJoinedSeller) {
                    // Joined seller banner
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "أنت متصل كبائع في محل: ${syncStatus.workspaceStoreName.ifBlank { "فريق المحل" }}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "كل فواتيرك وسنداتك تتزامن تلقائياً مع صاحب المحل وبقية الهواتف.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onLeaveWorkspace,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("leave_workspace_button")
                            ) {
                                Text("العودة إلى متجري الخاص")
                            }
                        }
                    }
                } else {
                    // Owner invites & team members
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "دعوة بائعين آخرين لمحلك",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "أنشئ كوداً أو اعرض الباركود ليمسحه البائع بهاتفه فوراً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onRequireManagerAuth(ProtectedScope.TEAM_PERMISSIONS, onCreateInvite) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("create_invite_code_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("كود دعوة")
                                }
                            }

                            val latestActiveInvite = invites.firstOrNull { it.active }
                            if (latestActiveInvite != null) {
                                Button(
                                    onClick = { activeQrInvite = latestActiveInvite },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TelegramBlue.copy(alpha = 0.14f),
                                        contentColor = TelegramBlue
                                    ),
                                    border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("open_latest_invite_qr_button")
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "عرض باركود الدعوة السريعة (${latestActiveInvite.inviteCode})",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            copiedNotice?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WhatsAppGreen
                                )
                            }

                            if (invites.isEmpty()) {
                                Text(
                                    text = "لا توجد أكواد دعوة منشأة بعد.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                invites.take(5).forEach { inv ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = inv.inviteCode,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (inv.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = if (inv.active) "فعّال • جاهز للربط" else "موقوف",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (inv.active) WhatsAppGreen else MaterialTheme.colorScheme.error
                                                )
                                            }
                                            if (inv.active) {
                                                IconButton(
                                                    onClick = { activeQrInvite = inv },
                                                    modifier = Modifier.testTag("show_invite_qr_${inv.inviteCode}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.QrCode2,
                                                        contentDescription = "عرض باركود الكود ${inv.inviteCode}",
                                                        tint = TelegramBlue
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(inv.inviteCode))
                                                    copiedNotice = "تم نسخ الكود: ${inv.inviteCode}"
                                                }
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الكود")
                                            }
                                            IconButton(
                                                onClick = {
                                                    val text = "كود الانضمام للعمل معي على تطبيق كاشير بلس للدواجن (${inv.storeName}): ${inv.inviteCode}"
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, text)
                                                    }
                                                    runCatching {
                                                        context.startActivity(Intent.createChooser(intent, "مشاركة كود الدعوة"))
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة الكود")
                                            }
                                            if (inv.active) {
                                                TextButton(
                                                    onClick = {
                                                        onRequireManagerAuth(ProtectedScope.TEAM_PERMISSIONS) {
                                                            onDeactivateInvite(inv.inviteCode)
                                                        }
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("إيقاف", color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Team Members List
                    if (members.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "أعضاء الفريق وصلاحياتهم (${localizeNumber(members.size)})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "اضغط على أيقونة الصلاحيات لتعديل دور العضو أو تحديد ما يمكنه فعله أو إيقافه مؤقتاً.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                members.forEach { m ->
                                    val roleEnum = m.roleEnum()
                                    val roleTint = when {
                                        !m.active -> MaterialTheme.colorScheme.error
                                        roleEnum == TeamRole.OWNER -> MaterialTheme.colorScheme.primary
                                        roleEnum == TeamRole.MANAGER -> AmberWholesale
                                        roleEnum == TeamRole.VIEWER -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> TelegramBlue
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = m.displayName.ifBlank { m.email.ifBlank { "عضو" } },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (m.email.isNotBlank()) {
                                                    Text(
                                                        text = m.email,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (!m.isStoreOwnerRole()) {
                                                    Spacer(Modifier.height(2.dp))
                                                    val permSummary = if (m.active) {
                                                        val base = "${localizeNumber(m.enabledPermissionsCount())} من ٧ صلاحيات مفعّلة"
                                                        if (m.requireManagerBiometric) "$base • ببصمة وجه المدير" else base
                                                    } else {
                                                        "الحساب موقوف مؤقتاً"
                                                    }
                                                    Text(
                                                        text = permSummary,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (m.active) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                            StatusChip(
                                                text = if (!m.active) "موقوف" else roleEnum.labelAr,
                                                tint = roleTint,
                                                containerColor = roleTint.copy(alpha = 0.14f)
                                            )
                                            if (!m.isStoreOwnerRole()) {
                                                IconButton(
                                                    onClick = {
                                                        onRequireManagerAuth(ProtectedScope.TEAM_PERMISSIONS) {
                                                            editingMember = m
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("edit_member_permissions_${m.uid}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.AdminPanelSettings,
                                                        contentDescription = "تعديل صلاحيات ${m.displayName}",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        onRequireManagerAuth(ProtectedScope.TEAM_PERMISSIONS) {
                                                            onRemoveMember(m.uid)
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("remove_member_${m.uid}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "إزالة ${m.displayName}",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Join Another Store Workspace
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AddLink, contentDescription = null, tint = TelegramBlue)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "الانضمام إلى محل آخر بكود أو باركود",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Button(
                                onClick = {
                                    scanNotice = null
                                    launchInviteQrScanner(
                                        context = context,
                                        onCodeScanned = { code ->
                                            inviteCodeInput = code
                                            scanNotice = "تم مسح الكود ($code) — جاري الانضمام..." to false
                                            onJoinByCode(code, joinSellerNameInput.trim())
                                        },
                                        onError = { errMsg ->
                                            scanNotice = errMsg to true
                                        }
                                    )
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("scan_invite_qr_button")
                            ) {
                                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مسح باركود الدعوة (QR)", fontWeight = FontWeight.Bold)
                            }
                            scanNotice?.let { (msg, isError) ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isError) MaterialTheme.colorScheme.error else WhatsAppGreen
                                )
                            }
                            OutlinedTextField(
                                value = inviteCodeInput,
                                onValueChange = {
                                    inviteCodeInput = it.uppercase(Locale.US).filter { ch -> ch.isLetterOrDigit() }.take(8)
                                },
                                label = { Text("كود الدعوة (٨ أحرف/أرقام)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_invite_code_input")
                            )
                            OutlinedTextField(
                                value = joinSellerNameInput,
                                onValueChange = { joinSellerNameInput = it },
                                label = { Text("اسمك كبائع داخل المحل") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onJoinByCode(inviteCodeInput.trim(), joinSellerNameInput.trim())
                                },
                                enabled = !isBusy && inviteCodeInput.trim().length >= 6,
                                colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("join_workspace_button")
                            ) {
                                Text("انضمام الآن ومزامنة البيانات")
                            }
                        }
                    }
                }
            }
        }
    }

    activeQrInvite?.let { invite ->
        InviteQrDialog(
            invite = invite,
            onDismiss = { activeQrInvite = null }
        )
    }

    editingMember?.let { target ->
        EditMemberPermissionsSheet(
            member = target,
            isBusy = isBusy,
            onSave = { updated ->
                onUpdateMemberPermissions(updated)
                editingMember = null
            },
            onDismiss = { editingMember = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditMemberPermissionsSheet(
    member: StoreMember,
    isBusy: Boolean,
    onSave: (StoreMember) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(member.uid, member.role, member.active) { mutableStateOf(member) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تعديل صلاحيات ${member.displayName.ifBlank { "العضو" }}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (member.email.isNotBlank()) {
                        Text(
                            text = member.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Account Active / Suspend switch
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (draft.active) WhatsAppGreen.copy(alpha = 0.09f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (draft.active) WhatsAppGreen.copy(alpha = 0.35f) else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { draft = draft.copy(active = !draft.active) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("member_active_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (draft.active) "حساب العضو مفعّل" else "حساب العضو موقوف مؤقتاً",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (draft.active) WhatsAppGreen else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = if (draft.active) {
                                "يمكنه الدخول والعمل حسب الصلاحيات المحددة بالأسفل"
                            } else {
                                "لن يتمكن من قراءة أو تعديل بيانات المحل حتى تعيد التفعيل"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draft.active,
                        onCheckedChange = { draft = draft.copy(active = it) }
                    )
                }
            }

            // Manager Face Biometric Requirement toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (draft.requireManagerBiometric) AmberWholesale.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (draft.requireManagerBiometric) AmberWholesale.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { draft = draft.copy(requireManagerBiometric = !draft.requireManagerBiometric) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("perm_require_manager_biometric"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حماية التعديل والبرنامج والمحل ببصمة وجه المدير",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (draft.requireManagerBiometric) AmberWholesale else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (draft.requireManagerBiometric) {
                                "لا يمكن للعضو تعديل السجلات أو إعدادات البرنامج أو المحل إلا بعد تحقق بصمة وجه المدير."
                            } else {
                                "مُعفى من بصمة وجه المدير (يُنصح بإبقائها مفعّلة لأعلى أمان)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = draft.requireManagerBiometric,
                        onCheckedChange = { draft = draft.copy(requireManagerBiometric = it) }
                    )
                }
            }

            // Quick Role Preset Chips
            Text(
                text = "الدور الوظيفي (يضبط الصلاحيات تلقائياً)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(TeamRole.MANAGER, TeamRole.SELLER, TeamRole.VIEWER).forEach { role ->
                    val selected = draft.roleEnum() == role
                    Surface(
                        onClick = { draft = StoreMember.presetForRole(draft, role) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("member_role_preset_${role.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                            Text(
                                text = role.labelAr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Granular permission switches
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    PermissionSwitchRow(
                        title = "البيع وإنشاء الفواتير",
                        subtitle = "إنشاء فواتير البيع والشراء وخصم المخزون تلقائياً",
                        checked = draft.canSell,
                        onCheckedChange = { draft = draft.copy(canSell = it) },
                        testTag = "perm_can_sell"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionSwitchRow(
                        title = "تعديل وإلغاء الفواتير",
                        subtitle = "تعديل بنود الفواتير السابقة أو إلغائها",
                        checked = draft.canEditInvoices,
                        onCheckedChange = { draft = draft.copy(canEditInvoices = it) },
                        testTag = "perm_can_edit_invoices"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionSwitchRow(
                        title = "إدارة الأصناف والأسعار والمخزون",
                        subtitle = "إضافة وحذف الأصناف وتعديل الأسعار والكميات",
                        checked = draft.canManageProducts,
                        onCheckedChange = { draft = draft.copy(canManageProducts = it) },
                        testTag = "perm_can_manage_products"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionSwitchRow(
                        title = "إدارة العملاء والموردين",
                        subtitle = "إضافة وتعديل وحذف بيانات العملاء والموردين",
                        checked = draft.canManageCustomers,
                        onCheckedChange = { draft = draft.copy(canManageCustomers = it) },
                        testTag = "perm_can_manage_customers"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionSwitchRow(
                        title = "تسجيل المصروفات والنافق",
                        subtitle = "إضافة وتعديل وحذف المصروفات اليومية وخسائر النافق",
                        checked = draft.canManageExpenses,
                        onCheckedChange = { draft = draft.copy(canManageExpenses = it) },
                        testTag = "perm_can_manage_expenses"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionSwitchRow(
                        title = "تحصيل الدفعات وصرف الموردين",
                        subtitle = "تسجيل سندات القبض والصرف للعملاء والموردين",
                        checked = draft.canCollectPayments,
                        onCheckedChange = { draft = draft.copy(canCollectPayments = it) },
                        testTag = "perm_can_collect_payments"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PermissionSwitchRow(
                        title = "عرض التقارير والأرباح",
                        subtitle = "الاطلاع على صافي الأرباح والملخصات المالية",
                        checked = draft.canViewReports,
                        onCheckedChange = { draft = draft.copy(canViewReports = it) },
                        testTag = "perm_can_view_reports"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 50.dp)
                ) {
                    Text("إلغاء")
                }
                Button(
                    onClick = { onSave(draft) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("save_member_permissions_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ الصلاحيات", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalBackupsManagerSheet(
    backupPrefs: BackupPreferences,
    backups: List<LocalBackupEntry>,
    isBackingUp: Boolean,
    isBusy: Boolean,
    onToggleLocalAuto: (Boolean) -> Unit,
    onToggleIncludePdfExcel: (Boolean) -> Unit,
    onPickLocalFolder: (Uri) -> Unit,
    onRunBackupNow: () -> Unit,
    onRestoreBackup: (LocalBackupEntry) -> Unit,
    onShareFile: (String) -> Unit,
    onDeleteBackup: (LocalBackupEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var confirmingRestore by remember { mutableStateOf<LocalBackupEntry?>(null) }

    val localFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            onPickLocalFolder(uri)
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
                        .background(DriveAmber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = DriveAmber)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "النسخ المحلي التلقائي على الهاتف",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "يحتفظ بآخر ٣٠ نسخة تلقائياً بدون إنترنت • آخر نسخة: ${formatTimeShort(backupPrefs.localLastBackupAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleLocalAuto(!backupPrefs.localAutoEnabled) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("نسخ محلي تلقائي بعد كل عملية", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text("يحفظ لقطة JSON قابلة للاستعادة الفورية في أي وقت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = backupPrefs.localAutoEnabled, onCheckedChange = onToggleLocalAuto)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleIncludePdfExcel(!backupPrefs.localIncludePdfExcel) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("إرفاق ملفات PDF و Excel مع النسخة المحلية", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text("حفظ نسخة مقروءة للمراجعة والطباعة حتى بدون نت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = backupPrefs.localIncludePdfExcel, onCheckedChange = onToggleIncludePdfExcel)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { localFolderLauncher.launch(null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pick_local_folder_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (backupPrefs.isLocalFolderConfigured) backupPrefs.localFolderName else "مجلد إضافي بالهاتف",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onRunBackupNow,
                            enabled = !isBackingUp,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("local_backup_now_button")
                        ) {
                            if (isBackingUp) {
                                CircularProgressIndicator(Modifier.size(16.dp), Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("نسخ محلي الآن")
                            }
                        }
                    }
                }
            }

            Text(
                text = "النسخ المحلية المحفوظة (${localizeNumber(backups.size)})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )

            if (backups.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لم تُحفظ نسخ محلية بعد — ستُنشأ تلقائياً بعد أول فاتورة أو اضغط «نسخ محلي الآن».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                var localBackupQuery by remember { mutableStateOf("") }
                val filteredBackups = remember(backups, localBackupQuery) {
                    if (localBackupQuery.isBlank()) backups
                    else backups.filter {
                        matchesSearch(localBackupQuery, it.timestampKey, formatTimeShort(it.createdAtMillis))
                    }
                }
                AppSearchField(
                    value = localBackupQuery,
                    onValueChange = { localBackupQuery = it },
                    placeholder = "ابحث في النسخ المحلية بالتاريخ أو الاسم...",
                    testTag = "local_backups_search_input"
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 330.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredBackups, key = { it.timestampKey }) { entry ->
                        val kb = (entry.totalSizeBytes / 1024L).coerceAtLeast(1L)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "نسخة ${formatTimeShort(entry.createdAtMillis)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${entry.timestampKey} • الحجم $kb ك.ب",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBackup(entry) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف النسخة",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!entry.jsonFilePath.isNullOrBlank() ||
                                        !entry.excelFilePath.isNullOrBlank() ||
                                        !entry.pdfFilePath.isNullOrBlank()
                                    ) {
                                        Button(
                                            onClick = { confirmingRestore = entry },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("استعادة", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    entry.pdfFilePath?.let { path ->
                                        OutlinedButton(
                                            onClick = { onShareFile(path) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("PDF", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    entry.excelFilePath?.let { path ->
                                        OutlinedButton(
                                            onClick = { onShareFile(path) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("Excel", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    entry.receiptPdfFilePath?.let { path ->
                                        OutlinedButton(
                                            onClick = { onShareFile(path) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("إيصال", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmingRestore?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmingRestore = null },
            title = { Text("تأكيد استعادة النسخة المحلية") },
            text = {
                Text("سيتم استعادة الأصناف والعملاء والموردين والفواتير من نسخة (${formatTimeShort(target.createdAtMillis)}). هل تريد المتابعة؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingRestore = null
                        onRestoreBackup(target)
                    }
                ) {
                    Text("استعادة الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingRestore = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
