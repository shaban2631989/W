package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SideDockToolSpec(
    val id: String,
    val title: String,
    val actionKey: String,
    val colorKey: String
)

data class SideDockActionMeta(
    val key: String,
    val defaultTitle: String,
    val subtitle: String,
    val icon: ImageVector,
    val defaultColorKey: String
)

val SIDE_DOCK_ACTION_CATALOG: List<SideDockActionMeta> = listOf(
    SideDockActionMeta("pos", "الكاشير السريع", "إنشاء فاتورة بيع أو شراء", Icons.Rounded.PointOfSale, "green"),
    SideDockActionMeta("calculator", "الحاسبة العائمة", "حساب الأوزان والأسعار فوراً", Icons.Rounded.Calculate, "blue"),
    SideDockActionMeta("prices", "تعديل أسعار اليوم", "تحديث قطاعي وجملة وتكلفة", Icons.Rounded.PriceChange, "amber"),
    SideDockActionMeta("inventory", "المخزون والأصناف", "الوارد والنافق والأرصدة", Icons.Rounded.Inventory2, "orange"),
    SideDockActionMeta("customers", "العملاء والموردون", "الديون والسندات وكشف الحساب", Icons.Rounded.Groups, "blue"),
    SideDockActionMeta("reports", "التقارير والأرباح", "ملخص المبيعات والمصروفات", Icons.Rounded.Assessment, "emerald"),
    SideDockActionMeta("local_backups", "النسخ المحلي التلقائي", "نسخ واسترجاع على الهاتف", Icons.Rounded.FolderCopy, "amber"),
    SideDockActionMeta("team_sync", "مزامنة الفريق", "أكثر من هاتف وكود الدعوة", Icons.Rounded.PhoneAndroid, "blue"),
    SideDockActionMeta("backup", "النسخ السحابي", "درايف وتيليجرام وواتساب", Icons.Rounded.Backup, "orange"),
    SideDockActionMeta("print_pdf", "طباعة PDF شاملة", "تصدير التقرير الكامل فوراً", Icons.Rounded.Print, "emerald"),
    SideDockActionMeta("theme", "تبديل المظهر", "الوضع الليلي والنهاري", Icons.Rounded.DarkMode, "amber"),
    SideDockActionMeta("settings", "الإعدادات", "تخصيص المحل والعملة", Icons.Rounded.Settings, "green")
)

private val SIDE_DOCK_COLORS: List<Pair<String, Color>> = listOf(
    "emerald" to EmeraldPrimary,
    "green" to WhatsAppGreen,
    "blue" to TelegramBlue,
    "amber" to AmberWholesale,
    "orange" to DriveAmber,
    "red" to DangerRed
)

fun sideDockColorFor(colorKey: String): Color =
    SIDE_DOCK_COLORS.firstOrNull { it.first == colorKey }?.second ?: EmeraldPrimary

fun sideDockActionMetaFor(actionKey: String): SideDockActionMeta =
    SIDE_DOCK_ACTION_CATALOG.firstOrNull { it.key == actionKey }
        ?: SIDE_DOCK_ACTION_CATALOG.first()

fun defaultSideDockTools(): List<SideDockToolSpec> = listOf(
    "pos", "calculator", "prices", "inventory", "customers",
    "reports", "local_backups", "team_sync", "backup", "theme", "settings"
).map { key ->
    val meta = sideDockActionMetaFor(key)
    SideDockToolSpec(
        id = "def_$key",
        title = meta.defaultTitle,
        actionKey = key,
        colorKey = meta.defaultColorKey
    )
}

fun parseSideDockTools(rawJson: String): List<SideDockToolSpec> {
    if (rawJson.isEmpty()) return defaultSideDockTools()
    return runCatching {
        val arr = JSONArray(rawJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                val actionKey = obj.optString("actionKey", "pos").trim()
                val colorKey = obj.optString("colorKey", sideDockActionMetaFor(actionKey).defaultColorKey).trim()
                if (id.isNotEmpty() && title.isNotEmpty()) {
                    add(SideDockToolSpec(id, title, actionKey, colorKey))
                }
            }
        }
    }.getOrElse { defaultSideDockTools() }
}

fun encodeSideDockTools(tools: List<SideDockToolSpec>): String {
    val arr = JSONArray()
    tools.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("title", item.title.trim().take(28))
                put("actionKey", item.actionKey)
                put("colorKey", item.colorKey)
            }
        )
    }
    return arr.toString()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SideDockToolEditorDialog(
    existing: SideDockToolSpec?,
    onSave: (SideDockToolSpec) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val initialMeta = sideDockActionMetaFor(existing?.actionKey ?: "pos")
    var selectedActionKey by remember(existing) { mutableStateOf(initialMeta.key) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: initialMeta.defaultTitle) }
    var selectedColorIndex by remember(existing) {
        val idx = SIDE_DOCK_COLORS.indexOfFirst { it.first == (existing?.colorKey ?: initialMeta.defaultColorKey) }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "إضافة أداة للزر الشفاف" else "تعديل أداة الزر الشفاف",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(28) },
                    label = { Text("اسم الأداة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("side_dock_tool_title_input")
                )

                Text(
                    text = "اختر الوظيفة",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SIDE_DOCK_ACTION_CATALOG.forEach { option ->
                        val isSelected = selectedActionKey == option.key
                        Surface(
                            onClick = {
                                val oldDefault = sideDockActionMetaFor(selectedActionKey).defaultTitle
                                selectedActionKey = option.key
                                if (title.isBlank() || title == oldDefault) {
                                    title = option.defaultTitle
                                }
                                val cIdx = SIDE_DOCK_COLORS.indexOfFirst { it.first == option.defaultColorKey }
                                if (cIdx >= 0 && existing == null) {
                                    selectedColorIndex = cIdx
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("side_dock_action_${option.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = sideDockColorFor(option.defaultColorKey),
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = option.defaultTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "لون الأيقونة",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SIDE_DOCK_COLORS.forEachIndexed { idx, (key, color) ->
                        val chosen = idx == selectedColorIndex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (chosen) 2.5.dp else 1.dp,
                                    color = if (chosen) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { selectedColorIndex = idx }
                                .testTag("side_dock_color_$key"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (chosen) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "لون مختار",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosenMeta = sideDockActionMetaFor(selectedActionKey)
                    val cleanTitle = title.trim().ifBlank { chosenMeta.defaultTitle }.take(28)
                    val chosenColorKey = SIDE_DOCK_COLORS.getOrNull(selectedColorIndex)?.first ?: chosenMeta.defaultColorKey
                    onSave(
                        SideDockToolSpec(
                            id = existing?.id ?: "tool_${UUID.randomUUID().toString().take(8)}",
                            title = cleanTitle,
                            actionKey = selectedActionKey,
                            colorKey = chosenColorKey
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("side_dock_save_tool_button")
            ) {
                Text(if (existing == null) "إضافة" else "حفظ")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("side_dock_dialog_delete_button")
                    ) {
                        Text("حذف", color = MaterialTheme.colorScheme.error)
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
