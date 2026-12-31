package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.ProtectedScope
import com.example.data.localizeNumber
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.delay

@Composable
fun ManagerUnlockedBanner(
    unlockUntilMillis: Long,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(unlockUntilMillis) {
        while (System.currentTimeMillis() < unlockUntilMillis) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
        nowMillis = System.currentTimeMillis()
    }
    val remainingSec = ((unlockUntilMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    if (remainingSec <= 0L) return

    val mins = remainingSec / 60L
    val secs = remainingSec % 60L
    val formatted = "${localizeNumber(mins)}:${localizeNumber(secs.toString().padStart(2, '0'))}"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhatsAppGreen.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("manager_unlocked_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = "وضع المدير مفتوح",
                    tint = WhatsAppGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "وضع المدير مفعّل ببصمة الوجه • متبقي $formatted",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = WhatsAppGreen
                )
            }
            TextButton(
                onClick = onLockNow,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lock_manager_session_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "قفل الآن",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ManagerFaceEnrollDialog(
    scope: ProtectedScope,
    isJoinedSeller: Boolean,
    onOpenSecuritySettings: () -> Unit,
    onContinueOnceForOwner: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AmberWholesale.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Face,
                    contentDescription = "بصمة وجه المدير غير مفعلة",
                    tint = AmberWholesale,
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        title = {
            Text(
                text = "بصمة وجه المدير غير مفعّلة",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "لحماية «${scope.labelAr}»، يجب أولاً تفعيل بصمة الوجه (أو قفل الشاشة) في إعدادات هذا الهاتف.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isJoinedSeller) {
                                "لا يمكن تنفيذ هذا التعديل على هاتف فريق العمل بدون التحقق ببصمة وجه المدير."
                            } else {
                                "اضغط «إعداد بصمة الوجه» لتفعيل الحماية الكاملة على هاتفك الآن."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenSecuritySettings()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_face_security_settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إعداد بصمة الوجه")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isJoinedSeller) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onContinueOnceForOwner()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("owner_continue_no_lock_button")
                    ) {
                        Text("متابعة مؤقتاً")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء")
                }
            }
        }
    )
}
