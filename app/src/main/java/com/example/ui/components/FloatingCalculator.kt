package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.localizeNumber
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
fun FloatingCalculatorCard(
    onCopyResult: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var expression by remember { mutableStateOf("") }
    var lastHistory by remember { mutableStateOf("") }
    var errorNotice by remember { mutableStateOf<String?>(null) }

    val previewValue = remember(expression) {
        if (expression.isBlank()) {
            "٠"
        } else {
            val trimmed = expression.trimEnd { it in setOf('+', '−', '×', '÷', '.') }
            if (trimmed.isBlank()) {
                "٠"
            } else {
                evaluateCalcExpression(trimmed).fold(
                    onSuccess = { localizeNumber(formatCalcNumber(it)) },
                    onFailure = { "" }
                )
            }
        }
    }

    fun appendToken(token: String) {
        errorNotice = null
        val ops = setOf('+', '−', '×', '÷')
        when {
            token == "C" -> {
                expression = ""
                lastHistory = ""
            }
            token == "⌫" -> {
                if (expression.isNotEmpty()) {
                    expression = expression.dropLast(1)
                }
            }
            token == "=" -> {
                if (expression.isBlank()) return
                val trimmed = expression.trimEnd { it in ops || it == '.' }
                if (trimmed.isBlank()) return
                evaluateCalcExpression(trimmed).fold(
                    onSuccess = { value ->
                        val formatted = formatCalcNumber(value)
                        lastHistory = "${localizeNumber(trimmed)} ="
                        expression = formatted.replace(",", "")
                    },
                    onFailure = { err ->
                        errorNotice = err.message ?: "عملية غير صالحة"
                    }
                )
            }
            token.length == 1 && token[0] in ops -> {
                if (expression.isEmpty()) {
                    if (token == "−") expression = "−"
                } else {
                    val last = expression.last()
                    expression = if (last in ops) {
                        expression.dropLast(1) + token
                    } else {
                        expression + token
                    }
                }
            }
            token == "." -> {
                val currentSegment = expression.takeLastWhile { it !in ops }
                if (!currentSegment.contains('.')) {
                    expression += if (currentSegment.isEmpty()) "0." else "."
                }
            }
            token == "%" -> {
                if (expression.isNotEmpty() && expression.last() !in ops && expression.last() != '%') {
                    expression += "%"
                }
            }
            else -> {
                if (expression == "0" && token != ".") {
                    expression = if (token == "00") "0" else token
                } else {
                    expression += token
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 10.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .testTag("floating_calculator_panel")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "الحاسبة السريعة",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val valueToCopy = previewValue.ifBlank { "0" }.replace(",", "")
                        clipboard.setText(AnnotatedString(valueToCopy))
                        onCopyResult(valueToCopy)
                    },
                    modifier = Modifier.testTag("calc_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ النتيجة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("calc_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق الحاسبة")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (lastHistory.isNotBlank()) {
                        Text(
                            text = lastHistory,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = localizeNumber(expression.ifBlank { "0" }),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_expression_text")
                    )
                    Text(
                        text = errorNotice ?: if (previewValue.isNotBlank()) "= $previewValue" else " ",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp
                        ),
                        color = if (errorNotice != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_result_text")
                    )
                }
            }

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("٧", "٨", "٩", "×"),
                listOf("٤", "٥", "٦", "−"),
                listOf("١", "٢", "٣", "+"),
                listOf("٠", "٠٠", ".", "=")
            )

            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        val isEqual = key == "="
                        val isClear = key == "C"
                        val isOperator = key in setOf("÷", "×", "−", "+", "%", "⌫")
                        val containerColor = when {
                            isEqual -> MaterialTheme.colorScheme.primary
                            isClear -> MaterialTheme.colorScheme.errorContainer
                            isOperator -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val contentColor = when {
                            isEqual -> MaterialTheme.colorScheme.onPrimary
                            isClear -> MaterialTheme.colorScheme.onErrorContainer
                            isOperator -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val tokenValue = when (key) {
                            "٧" -> "7"
                            "٨" -> "8"
                            "٩" -> "9"
                            "٤" -> "4"
                            "٥" -> "5"
                            "٦" -> "6"
                            "١" -> "1"
                            "٢" -> "2"
                            "٣" -> "3"
                            "٠" -> "0"
                            "٠٠" -> "00"
                            else -> key
                        }

                        FilledTonalButton(
                            onClick = { appendToken(tokenValue) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = containerColor,
                                contentColor = contentColor
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("calc_key_$key")
                        ) {
                            if (key == "⌫") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "حذف رقم",
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val calcSymbols = DecimalFormatSymbols(Locale.US)
private val calcDecimalFormat = ThreadLocal.withInitial { DecimalFormat("#,##0.######", calcSymbols) }

private fun formatCalcNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "٠"
    val clean = if (kotlin.math.abs(value) < 1e-12) 0.0 else value
    return calcDecimalFormat.get()!!.format(clean)
}

private fun evaluateCalcExpression(raw: String): Result<Double> = runCatching {
    val expr = raw
        .replace(" ", "")
        .replace("×", "*")
        .replace("÷", "/")
        .replace("−", "-")
    require(expr.isNotEmpty()) { "أدخل عملية حسابية" }

    var index = 0

    fun parseFactor(): Double {
        if (index < expr.length && expr[index] == '+') {
            index++
            return parseFactor()
        }
        if (index < expr.length && expr[index] == '-') {
            index++
            return -parseFactor()
        }
        val start = index
        while (index < expr.length && (expr[index].isDigit() || expr[index] == '.')) {
            index++
        }
        if (index == start) {
            error("صيغة غير مكتملة")
        }
        var num = expr.substring(start, index).toDouble()
        while (index < expr.length && expr[index] == '%') {
            index++
            num /= 100.0
        }
        return num
    }

    fun parseTerm(): Double {
        var x = parseFactor()
        while (index < expr.length) {
            when (expr[index]) {
                '*' -> {
                    index++
                    x *= parseFactor()
                }
                '/' -> {
                    index++
                    val divisor = parseFactor()
                    if (kotlin.math.abs(divisor) < 1e-12) {
                        error("لا يمكن القسمة على صفر")
                    }
                    x /= divisor
                }
                else -> return x
            }
        }
        return x
    }

    fun parseExpression(): Double {
        var x = parseTerm()
        while (index < expr.length) {
            when (expr[index]) {
                '+' -> {
                    index++
                    x += parseTerm()
                }
                '-' -> {
                    index++
                    x -= parseTerm()
                }
                else -> return x
            }
        }
        return x
    }

    val result = parseExpression()
    require(index == expr.length) { "صيغة غير مكتملة" }
    result
}
