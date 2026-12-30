package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.data.StoreInvite
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private const val INVITE_QR_SCHEME_PREFIX = "cashierplus://invite?code="

fun buildInviteQrPayload(inviteCode: String): String {
    return "$INVITE_QR_SCHEME_PREFIX${inviteCode.trim().uppercase(Locale.US)}"
}

private fun normalizeArabicDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        sb.append(
            when (ch) {
                in '٠'..'٩' -> '0' + (ch - '٠')
                in '۰'..'۹' -> '0' + (ch - '۰')
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun parseInviteCodeFromBarcode(rawValue: String): String? {
    val normalized = normalizeArabicDigits(rawValue.trim())
    if (normalized.isBlank()) return null

    // 1. Try parsing URI query parameter ?code=XXXXXX
    runCatching {
        val uri = Uri.parse(normalized)
        val paramCode = uri.getQueryParameter("code")
        if (!paramCode.isNullOrBlank()) {
            val cleaned = paramCode.uppercase(Locale.US).filter { it.isLetterOrDigit() }
            if (cleaned.length in 6..8) return cleaned
        }
    }

    // 2. Try matching "code=XXXXXX" anywhere in string
    val codeRegex = Regex("(?i)code=([A-Z0-9]{6,8})")
    codeRegex.find(normalized)?.groupValues?.getOrNull(1)?.let { match ->
        return match.uppercase(Locale.US)
    }

    // 3. Plain alphanumeric invite code
    val plain = normalized.uppercase(Locale.US).filter { it.isLetterOrDigit() }
    return if (plain.length in 6..8) plain else null
}

fun generateInviteQrBitmap(content: String, sizePx: Int = 720): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.onFailure { err ->
        Log.w("InviteQr", "Failed to generate QR bitmap", err)
    }.getOrNull()
}

fun shareInviteQrImage(context: Context, invite: StoreInvite, bitmap: Bitmap?) {
    val message = "امسح هذا الباركود أو أدخل الكود للانضمام لفريق محل (${invite.storeName}) على تطبيق كاشير بلس: ${invite.inviteCode}"
    if (bitmap == null) {
        val textIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(textIntent, "مشاركة دعوة الفريق"))
        }
        return
    }
    runCatching {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, "invite_qr_${invite.inviteCode}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة باركود الدعوة"))
    }.onFailure { err ->
        Log.w("InviteQr", "Failed to share QR image", err)
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(fallback, "مشاركة كود الدعوة"))
        }
    }
}

fun launchInviteQrScanner(
    context: Context,
    onCodeScanned: (String) -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit = {}
) {
    runCatching {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128)
            .enableAutoZoom()
            .build()
        val scanner = GmsBarcodeScanning.getClient(context, options)
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue.orEmpty()
                val parsed = parseInviteCodeFromBarcode(raw)
                if (parsed != null) {
                    onCodeScanned(parsed)
                } else {
                    onError("الباركود الممسوح لا يحتوي على كود دعوة صالح.")
                }
            }
            .addOnCanceledListener {
                onCancelled()
            }
            .addOnFailureListener { err ->
                Log.w("InviteQr", "Barcode scanner failed", err)
                onError("تعذر فتح ماسح الباركود على هذا الجهاز (تأكد من تحديث خدمات Google Play) أو أدخل الكود يدوياً.")
            }
    }.onFailure { err ->
        Log.w("InviteQr", "Could not start barcode scanner", err)
        onError("ماسح الباركود غير متاح حالياً، يمكنك إدخال الكود يدوياً.")
    }
}

@Composable
fun InviteQrDialog(
    invite: StoreInvite,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf(false) }

    val qrBitmap = remember(invite.inviteCode) {
        generateInviteQrBitmap(buildInviteQrPayload(invite.inviteCode), sizePx = 720)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("invite_qr_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TelegramBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = TelegramBlue
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "باركود دعوة فريق العمل",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = invite.storeName.ifBlank { "محل الدواجن" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_invite_qr_dialog")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                // Always keep white background around QR so camera scans reliably in dark & light themes
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.size(230.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "باركود دعوة الانضمام ${invite.inviteCode}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(202.dp)
                            )
                        } else {
                            Text(
                                text = "تعذر توليد الباركود",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.DarkGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "كود الدعوة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = invite.inviteCode,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 3.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = "افتح شاشة المزامنة على هاتف البائع واضغط «مسح باركود الدعوة» للانضمام فوراً بدون كتابة الكود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (copiedNotice) {
                    Text(
                        text = "تم نسخ كود الدعوة بنجاح",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WhatsAppGreen
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(invite.inviteCode))
                            copiedNotice = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("qr_dialog_copy_code_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نسخ")
                    }
                    Button(
                        onClick = { shareInviteQrImage(context, invite, qrBitmap) },
                        colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("qr_dialog_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاركة الباركود")
                    }
                }

                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
