package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun FloatingQuickToolsOverlay(
    isDarkTheme: Boolean,
    sideDockToolsJson: String,
    onUpdateSideDockToolsJson: (String) -> Unit,
    onOpenPos: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBulkPrices: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLocalBackups: () -> Unit,
    onOpenTeamSync: () -> Unit,
    onPrintFullBackupPdf: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onCopyCalculatorResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCalculator by remember { mutableStateOf(false) }
    var showSideDock by remember { mutableStateOf(false) }
    var editSideDockMode by remember { mutableStateOf(false) }
    var showAddToolDialog by remember { mutableStateOf(false) }
    var editingTool by remember { mutableStateOf<SideDockToolSpec?>(null) }

    val toolSpecs = remember(sideDockToolsJson) {
        parseSideDockTools(sideDockToolsJson)
    }

    fun executeAction(actionKey: String) {
        when (actionKey) {
            "pos" -> onOpenPos()
            "calculator" -> showCalculator = true
            "prices" -> onOpenBulkPrices()
            "inventory" -> onOpenInventory()
            "customers" -> onOpenCustomers()
            "reports" -> onOpenReports()
            "local_backups" -> onOpenLocalBackups()
            "team_sync" -> onOpenTeamSync()
            "backup" -> onOpenBackup()
            "print_pdf" -> onPrintFullBackupPdf()
            "theme" -> onToggleTheme()
            "settings" -> onOpenSettings()
            else -> onOpenPos()
        }
    }

    fun saveTools(updated: List<SideDockToolSpec>) {
        onUpdateSideDockToolsJson(encodeSideDockTools(updated))
    }

    BackHandler(enabled = showCalculator || showSideDock) {
        when {
            showCalculator -> showCalculator = false
            editSideDockMode -> editSideDockMode = false
            else -> showSideDock = false
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val calcBtnSizePx = with(density) { 54.dp.toPx() }
        val edgePadPx = with(density) { 12.dp.toPx() }
        val bottomClearancePx = with(density) { 92.dp.toPx() }
        val handleHeightPx = with(density) { 92.dp.toPx() }

        var calcOffsetX by remember { mutableFloatStateOf(Float.NaN) }
        var calcOffsetY by remember { mutableFloatStateOf(Float.NaN) }
        var handleOffsetY by remember { mutableFloatStateOf(Float.NaN) }

        LaunchedEffect(maxWidthPx, maxHeightPx) {
            if (calcOffsetX.isNaN() || calcOffsetY.isNaN()) {
                calcOffsetX = edgePadPx
                calcOffsetY = (maxHeightPx - calcBtnSizePx - bottomClearancePx).coerceAtLeast(edgePadPx)
            } else {
                calcOffsetX = calcOffsetX.coerceIn(edgePadPx, (maxWidthPx - calcBtnSizePx - edgePadPx).coerceAtLeast(edgePadPx))
                calcOffsetY = calcOffsetY.coerceIn(edgePadPx, (maxHeightPx - calcBtnSizePx - edgePadPx).coerceAtLeast(edgePadPx))
            }

            if (handleOffsetY.isNaN()) {
                handleOffsetY = ((maxHeightPx - handleHeightPx) * 0.44f).coerceAtLeast(edgePadPx)
            } else {
                handleOffsetY = handleOffsetY.coerceIn(edgePadPx, (maxHeightPx - handleHeightPx - edgePadPx).coerceAtLeast(edgePadPx))
            }
        }

        // 1. Translucent Side Edge Handle
        if (!showSideDock) {
            Surface(
                onClick = { showSideDock = true },
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        IntOffset(0, if (handleOffsetY.isNaN()) 0 else handleOffsetY.roundToInt())
                    }
                    .minimumInteractiveComponentSize()
                    .pointerInput(maxHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val maxY = (maxHeightPx - handleHeightPx - edgePadPx).coerceAtLeast(edgePadPx)
                            handleOffsetY = (handleOffsetY + dragAmount.y).coerceIn(edgePadPx, maxY)
                        }
                    }
                    .testTag("side_quick_tools_handle")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = "أدوات الوصول السريع",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 2. Draggable Floating Calculator Button
        Surface(
            onClick = { showCalculator = !showCalculator },
            shape = CircleShape,
            color = if (showCalculator) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
            },
            contentColor = if (showCalculator) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            tonalElevation = 3.dp,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .offset {
                    IntOffset(
                        if (calcOffsetX.isNaN()) 0 else calcOffsetX.roundToInt(),
                        if (calcOffsetY.isNaN()) 0 else calcOffsetY.roundToInt()
                    )
                }
                .size(54.dp)
                .pointerInput(maxWidthPx, maxHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxX = (maxWidthPx - calcBtnSizePx - edgePadPx).coerceAtLeast(edgePadPx)
                        val maxY = (maxHeightPx - calcBtnSizePx - edgePadPx).coerceAtLeast(edgePadPx)
                        calcOffsetX = (calcOffsetX + dragAmount.x).coerceIn(edgePadPx, maxX)
                        calcOffsetY = (calcOffsetY + dragAmount.y).coerceIn(edgePadPx, maxY)
                    }
                }
                .testTag("floating_calculator_button")
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = "حاسبة عائمة",
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // 3. Backdrop Scrim for Side Quick-Tools Panel
        AnimatedVisibility(visible = showSideDock, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        editSideDockMode = false
                        showSideDock = false
                    }
            )
        }

        // 4. Translucent Side Quick-Tools Dock Panel with Add / Edit / Delete
        AnimatedVisibility(
            visible = showSideDock,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .widthIn(min = 256.dp, max = 296.dp)
                    .padding(vertical = 20.dp)
                    .testTag("side_quick_tools_panel")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (editSideDockMode) "تعديل الأدوات" else "الوصول السريع",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showAddToolDialog = true },
                            modifier = Modifier.testTag("side_dock_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "إضافة أداة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { editSideDockMode = !editSideDockMode },
                            modifier = Modifier.testTag("side_dock_edit_mode_button")
                        ) {
                            Icon(
                                imageVector = if (editSideDockMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (editSideDockMode) "إنهاء التعديل" else "تعديل أو حذف الأدوات",
                                tint = if (editSideDockMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                editSideDockMode = false
                                showSideDock = false
                            },
                            modifier = Modifier.testTag("close_side_quick_tools_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق أدوات الوصول السريع")
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (toolSpecs.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "لا توجد أدوات في القائمة حالياً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { showAddToolDialog = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("إضافة أداة")
                                    }
                                }
                            }
                        } else {
                            toolSpecs.forEachIndexed { index, spec ->
                                val meta = sideDockActionMetaFor(spec.actionKey)
                                val tint = sideDockColorFor(spec.colorKey)
                                val resolvedIcon = if (spec.actionKey == "theme" && isDarkTheme) {
                                    Icons.Rounded.LightMode
                                } else {
                                    meta.icon
                                }

                                Surface(
                                    onClick = {
                                        if (editSideDockMode) {
                                            editingTool = spec
                                        } else {
                                            showSideDock = false
                                            executeAction(spec.actionKey)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
                                    border = BorderStroke(
                                        width = if (editSideDockMode) 1.2.dp else 1.dp,
                                        color = if (editSideDockMode) tint.copy(alpha = 0.55f) else tint.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_tool_${spec.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tint.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = resolvedIcon,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = spec.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = meta.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (editSideDockMode) {
                                            if (index > 0) {
                                                IconButton(
                                                    onClick = {
                                                        val mutable = toolSpecs.toMutableList()
                                                        val moved = mutable.removeAt(index)
                                                        mutable.add(index - 1, moved)
                                                        saveTools(mutable)
                                                    },
                                                    modifier = Modifier.testTag("side_dock_move_up_${spec.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                                        contentDescription = "رفع ${spec.title} لأعلى"
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { editingTool = spec },
                                                modifier = Modifier.testTag("side_dock_edit_${spec.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "تعديل ${spec.title}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    saveTools(toolSpecs.filterNot { it.id == spec.id })
                                                },
                                                modifier = Modifier.testTag("side_dock_delete_${spec.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف ${spec.title}",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (editSideDockMode) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showAddToolDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("side_dock_add_footer_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة أداة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(
                                onClick = {
                                    onUpdateSideDockToolsJson("")
                                    editSideDockMode = false
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("side_dock_reset_button")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("الافتراضي")
                            }
                        }
                    }
                }
            }
        }

        // 5. Floating Interactive Calculator Card Overlay
        AnimatedVisibility(
            visible = showCalculator,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showCalculator = false },
                contentAlignment = Alignment.Center
            ) {
                FloatingCalculatorCard(
                    onCopyResult = onCopyCalculatorResult,
                    onClose = { showCalculator = false },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consume clicks inside card */ }
                )
            }
        }
    }

    if (showAddToolDialog) {
        SideDockToolEditorDialog(
            existing = null,
            onSave = { added ->
                saveTools(toolSpecs + added)
                showAddToolDialog = false
            },
            onDelete = null,
            onDismiss = { showAddToolDialog = false }
        )
    }

    editingTool?.let { target ->
        SideDockToolEditorDialog(
            existing = target,
            onSave = { updated ->
                saveTools(toolSpecs.map { if (it.id == target.id) updated else it })
                editingTool = null
            },
            onDelete = {
                saveTools(toolSpecs.filterNot { it.id == target.id })
                editingTool = null
            },
            onDismiss = { editingTool = null }
        )
    }
}
