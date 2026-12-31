package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class BackupChannelResult(
    val channel: BackupChannel,
    val status: BackupStatus,
    val summary: String,
    val errorMessage: String = ""
)

class BackupManager(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    fun buildBackupJson(
        store: StoreSettings,
        products: List<PoultryProduct>,
        customers: List<Customer>,
        invoices: List<Invoice>,
        expenses: List<Expense>,
        payments: List<CustomerPayment>,
        triggerEvent: String
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("app", "كاشير بلس للدواجن")
        root.put("triggerEvent", triggerEvent)
        root.put(
            "exportedAt",
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date())
        )

        root.put("store", JSONObject().apply {
            put("storeName", store.storeName)
            put("phone", store.phone)
            put("currency", store.currency)
            put("defaultCrateWeightKg", store.defaultCrateWeightKg)
        })

        val productsArr = JSONArray()
        products.forEach { p ->
            productsArr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("category", p.category)
                put("retailPricePerKg", p.retailPricePerKg)
                put("wholesalePricePerKg", p.wholesalePricePerKg)
                put("costPerKg", p.costPerKg)
                put("stockBirds", p.stockBirds)
                put("stockKg", p.stockKg)
                put("lowStockBirds", p.lowStockBirds)
                put("notes", p.notes)
            })
        }
        root.put("products", productsArr)

        val customersArr = JSONArray()
        customers.forEach { c ->
            customersArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("phone", c.phone)
                put("customerType", c.customerType)
                put("debtBalance", c.debtBalance)
                put("totalPurchases", c.totalPurchases)
                put("notes", c.notes)
            })
        }
        root.put("customers", customersArr)

        val invoicesArr = JSONArray()
        invoices.forEach { inv ->
            val itemsArr = JSONArray()
            inv.items.forEach { item ->
                itemsArr.put(JSONObject().apply {
                    put("productId", item.productId)
                    put("productName", item.productName)
                    put("birdCount", item.birdCount)
                    put("crateCount", item.crateCount)
                    put("tarePerCrateKg", item.tarePerCrateKg)
                    put("grossWeightKg", item.grossWeightKg)
                    put("tareWeightKg", item.tareWeightKg)
                    put("netWeightKg", item.netWeightKg)
                    put("pricePerKg", item.pricePerKg)
                    put("costPerKg", item.costPerKg)
                    put("lineTotal", item.lineTotal)
                })
            }
            invoicesArr.put(JSONObject().apply {
                put("id", inv.id)
                put("invoiceNumber", inv.invoiceNumber)
                put("invoiceKind", inv.invoiceKind)
                put("saleType", inv.saleType)
                put("customerId", inv.customerId)
                put("customerName", inv.customerName)
                put("paymentMethod", inv.paymentMethod)
                put("status", inv.status)
                put("totalBirds", inv.totalBirds)
                put("totalGrossKg", inv.totalGrossKg)
                put("totalTareKg", inv.totalTareKg)
                put("totalNetKg", inv.totalNetKg)
                put("subtotal", inv.subtotal)
                put("discount", inv.discount)
                put("totalAmount", inv.totalAmount)
                put("paidAmount", inv.paidAmount)
                put("remainingAmount", inv.remainingAmount)
                put("previousDebt", inv.previousDebt)
                put("oldDebtPaid", inv.oldDebtPaid)
                put("estimatedCost", inv.estimatedCost)
                put("sellerUid", inv.sellerUid)
                put("sellerName", inv.sellerName)
                put("notes", inv.notes)
                put("createdAtMs", inv.createdAt?.toDate()?.time ?: 0L)
                put("items", itemsArr)
            })
        }
        root.put("invoices", invoicesArr)

        val expensesArr = JSONArray()
        expenses.forEach { e ->
            expensesArr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("category", e.category)
                put("amount", e.amount)
                put("mortalityBirds", e.mortalityBirds)
                put("mortalityKg", e.mortalityKg)
                put("sellerUid", e.sellerUid)
                put("sellerName", e.sellerName)
                put("notes", e.notes)
                put("createdAtMs", e.createdAt?.toDate()?.time ?: 0L)
            })
        }
        root.put("expenses", expensesArr)

        val paymentsArr = JSONArray()
        payments.forEach { pay ->
            paymentsArr.put(JSONObject().apply {
                put("id", pay.id)
                put("customerId", pay.customerId)
                put("customerName", pay.customerName)
                put("amount", pay.amount)
                put("paymentMethod", pay.paymentMethod)
                put("paymentKind", pay.paymentKind)
                put("sellerUid", pay.sellerUid)
                put("sellerName", pay.sellerName)
                put("notes", pay.notes)
                put("createdAtMs", pay.createdAt?.toDate()?.time ?: 0L)
            })
        }
        root.put("payments", paymentsArr)

        return root.toString(2)
    }

    suspend fun writeLocalBackupFile(fileName: String, content: String): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "backups")
            if (!dir.exists()) dir.mkdirs()
            // Keep cache tidy (max 15 recent files)
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(14)?.forEach {
                it.delete()
            }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)
            file
        }

    fun mimeTypeForFile(file: File): String = when (file.extension.lowercase(Locale.US)) {
        "pdf" -> "application/pdf"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "json" -> "application/json"
        "csv" -> "text/csv"
        "tsv" -> "text/tab-separated-values"
        "xml" -> "application/xml"
        "zip" -> "application/zip"
        "txt" -> "text/plain"
        else -> "application/octet-stream"
    }

    suspend fun saveFileToDocumentUri(uri: Uri, file: File): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val out = context.contentResolver.openOutputStream(uri, "w")
                    ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف للكتابة"))
                out.use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveTextToDocumentUri(uri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val out = context.contentResolver.openOutputStream(uri, "wt")
                    ?: return@withContext Result.failure(IllegalStateException("تعذر فتح الملف للكتابة"))
                out.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readTextFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("تعذر قراءة الملف المحدد"))
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseBackupBytes(bytes: ByteArray, fileNameHint: String = ""): Result<String> =
        UniversalBackupImporter.parseToBackupJson(bytes, fileNameHint)

    private fun resolveDisplayNameFromUri(uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        }.getOrNull().orEmpty().ifBlank { uri.lastPathSegment.orEmpty() }
    }

    suspend fun readBackupPayloadFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileNameHint = resolveDisplayNameFromUri(uri)
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("تعذر قراءة الملف المحدد"))
            val bytes = input.use { it.readBytes() }
            parseBackupBytes(bytes, fileNameHint)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun localAutoDir(): File =
        File(context.filesDir, "local_auto_backups").apply {
            if (!exists()) mkdirs()
        }

    private fun extractStampKey(fileName: String): String {
        val m = Regex("(\\d{8}_\\d{6})").find(fileName)
        return m?.value ?: fileName.substringBeforeLast('.')
    }

    suspend fun saveAutoLocalBackup(
        stamp: String,
        jsonContent: String,
        extraFiles: List<File> = emptyList(),
        customFolderUri: String = ""
    ): Result<LocalBackupEntry> = withContext(Dispatchers.IO) {
        try {
            val dir = localAutoDir()
            val savedFiles = mutableListOf<File>()

            val jsonFile = File(dir, "cashier_backup_$stamp.json")
            jsonFile.writeText(jsonContent, Charsets.UTF_8)
            savedFiles.add(jsonFile)

            extraFiles.forEach { src ->
                if (!src.exists()) return@forEach
                val targetName = when {
                    src.name.startsWith("invoice_") -> "receipt_$stamp.pdf"
                    src.extension.equals("pdf", ignoreCase = true) -> "cashier_backup_$stamp.pdf"
                    src.extension.equals("xlsx", ignoreCase = true) -> "cashier_backup_$stamp.xlsx"
                    else -> "${src.nameWithoutExtension}_$stamp.${src.extension}"
                }
                val dst = File(dir, targetName)
                src.inputStream().use { input ->
                    dst.outputStream().use { output -> input.copyTo(output) }
                }
                savedFiles.add(dst)
            }

            // Retain up to 30 most recent snapshot timestamp groups
            val allGroups = dir.listFiles().orEmpty()
                .filter { it.isFile }
                .groupBy { extractStampKey(it.name) }
                .entries
                .sortedByDescending { (_, files) -> files.maxOfOrNull { it.lastModified() } ?: 0L }
            allGroups.drop(30).forEach { (_, files) ->
                files.forEach { runCatching { it.delete() } }
            }

            if (customFolderUri.isNotBlank()) {
                saveFilesToSafTreeUri(customFolderUri, savedFiles, BackupChannel.LOCAL)
            }

            val entry = buildLocalEntry(stamp, savedFiles)
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildLocalEntry(stampKey: String, files: List<File>): LocalBackupEntry {
        val json = files.firstOrNull { it.extension.equals("json", ignoreCase = true) }
        val pdf = files.firstOrNull {
            it.extension.equals("pdf", ignoreCase = true) && !it.name.startsWith("receipt_")
        }
        val excel = files.firstOrNull { it.extension.equals("xlsx", ignoreCase = true) }
        val receipt = files.firstOrNull {
            it.extension.equals("pdf", ignoreCase = true) && it.name.startsWith("receipt_")
        }
        val createdMs = files.maxOfOrNull { it.lastModified() } ?: System.currentTimeMillis()
        val totalBytes = files.sumOf { it.length() }
        return LocalBackupEntry(
            timestampKey = stampKey,
            createdAtMillis = createdMs,
            jsonFilePath = json?.absolutePath,
            pdfFilePath = pdf?.absolutePath,
            excelFilePath = excel?.absolutePath,
            receiptPdfFilePath = receipt?.absolutePath,
            totalSizeBytes = totalBytes
        )
    }

    suspend fun listLocalAutoBackups(): List<LocalBackupEntry> = withContext(Dispatchers.IO) {
        val dir = localAutoDir()
        dir.listFiles().orEmpty()
            .filter { it.isFile }
            .groupBy { extractStampKey(it.name) }
            .map { (stampKey, files) -> buildLocalEntry(stampKey, files) }
            .sortedByDescending { it.createdAtMillis }
    }

    suspend fun deleteLocalAutoBackup(entry: LocalBackupEntry): Boolean = withContext(Dispatchers.IO) {
        val paths = listOfNotNull(
            entry.jsonFilePath,
            entry.pdfFilePath,
            entry.excelFilePath,
            entry.receiptPdfFilePath
        )
        paths.map { path -> runCatching { File(path).delete() }.getOrDefault(false) }.any { it }
    }

    suspend fun saveFilesToSafTreeUri(
        treeUriString: String,
        files: List<File>,
        channel: BackupChannel = BackupChannel.GDRIVE
    ): BackupChannelResult = withContext(Dispatchers.IO) {
        val targetLabel = if (channel == BackupChannel.LOCAL) "مجلد الجهاز" else "قوقل درايف"
        try {
            val treeUri = Uri.parse(treeUriString)
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

            val savedNames = mutableListOf<String>()
            for (file in files) {
                if (!file.exists()) continue
                val mime = mimeTypeForFile(file)
                val docUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    mime,
                    file.name
                ) ?: continue
                context.contentResolver.openOutputStream(docUri, "w")?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                savedNames.add(file.name)
            }

            if (savedNames.isEmpty()) {
                return@withContext BackupChannelResult(
                    channel = channel,
                    status = BackupStatus.FAILED,
                    summary = "تعذر إنشاء ملفات النسخ داخل $targetLabel",
                    errorMessage = "No documents created"
                )
            }

            BackupChannelResult(
                channel = channel,
                status = BackupStatus.SUCCESS,
                summary = "تم حفظ ${savedNames.joinToString(" + ")} في $targetLabel"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackupChannelResult(
                channel = channel,
                status = BackupStatus.FAILED,
                summary = "فشل الحفظ التلقائي في $targetLabel — أعد اختيار المجلد",
                errorMessage = e.message.orEmpty()
            )
        }
    }

    suspend fun backupFilesToDriveTreeUri(
        treeUriString: String,
        files: List<File>
    ): BackupChannelResult = saveFilesToSafTreeUri(treeUriString, files, BackupChannel.GDRIVE)

    suspend fun tryGetDriveAccessToken(): String? =
        GoogleDriveApiHelper.tryGetCachedDriveAccessToken(context)

    suspend fun ensureDriveCloudFolder(accessToken: String): Result<String> =
        GoogleDriveApiHelper.ensureBackupFolder(accessToken)

    suspend fun uploadFilesToGoogleDrive(
        accessToken: String,
        folderId: String,
        files: List<File>
    ): BackupChannelResult = GoogleDriveApiHelper.uploadFilesToDrive(
        accessToken = accessToken,
        folderId = folderId,
        files = files,
        mimeTypeFor = ::mimeTypeForFile
    )

    suspend fun listDriveAccountBackups(
        accessToken: String,
        folderId: String,
        limit: Int = 20
    ): Result<List<DriveBackupEntry>> =
        GoogleDriveApiHelper.listBackupJsonFiles(accessToken, folderId, limit)

    suspend fun downloadDriveAccountBackup(
        accessToken: String,
        fileId: String,
        fileNameHint: String = ""
    ): Result<String> {
        val bytesRes = GoogleDriveApiHelper.downloadDriveFileBytes(accessToken, fileId)
        return bytesRes.fold(
            onSuccess = { bytes -> parseBackupBytes(bytes, fileNameHint) },
            onFailure = { Result.failure(it) }
        )
    }

    suspend fun downloadDriveAccountFile(
        accessToken: String,
        fileId: String
    ): Result<String> =
        downloadDriveAccountBackup(accessToken, fileId, "")

    private fun isSupportedDriveFile(name: String, mime: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext in setOf("json", "xlsx", "pdf", "csv", "tsv", "zip", "xml")) return true
        return mime.equals("application/json", ignoreCase = true) ||
            mime.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ignoreCase = true) ||
            mime.equals("application/pdf", ignoreCase = true) ||
            mime.equals("text/csv", ignoreCase = true) ||
            mime.equals("application/zip", ignoreCase = true)
    }

    private fun driveFormatPriority(name: String): Int =
        when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
            "json" -> 0
            "xlsx" -> 1
            "pdf" -> 2
            "zip" -> 3
            "xml" -> 4
            "csv", "tsv" -> 5
            else -> 6
        }

    suspend fun listDriveBackupsFromTreeUri(
        treeUriString: String,
        limit: Int = 20
    ): Result<List<DriveBackupEntry>> = withContext(Dispatchers.IO) {
        try {
            if (treeUriString.isBlank()) {
                return@withContext Result.failure(IllegalStateException("لم يتم ربط مجلد قوقل درايف بعد."))
            }
            val treeUri = Uri.parse(treeUriString)
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE
            )
            val results = mutableListOf<DriveBackupEntry>()
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    if (docId.isBlank() || name.isBlank()) continue
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    if (!isSupportedDriveFile(name, mime)) continue
                    val rawModified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    val parsedStamp = extractStampKey(name)
                    val fallbackMs = runCatching {
                        if (Regex("\\d{8}_\\d{6}").matches(parsedStamp)) {
                            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).parse(parsedStamp)?.time ?: 0L
                        } else 0L
                    }.getOrDefault(0L)
                    val lastModified = if (rawModified > 0L) rawModified else fallbackMs
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    results.add(
                        DriveBackupEntry(
                            documentId = docId,
                            name = name,
                            uriString = docUri.toString(),
                            lastModifiedMillis = lastModified,
                            sizeBytes = size
                        )
                    )
                }
            } ?: return@withContext Result.failure(
                IllegalStateException("تعذر قراءة محتويات مجلد قوقل درايف. أعد ربط المجلد وحاول مرة أخرى.")
            )

            val sorted = results
                .groupBy { extractStampKey(it.name) }
                .values
                .mapNotNull { group -> group.minByOrNull { driveFormatPriority(it.name) } }
                .sortedWith(
                    compareByDescending<DriveBackupEntry> { it.lastModifiedMillis }
                        .thenByDescending { it.name }
                )
                .take(limit.coerceIn(1, 50))
            Result.success(sorted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = botToken.trim()
            val cleanChatId = chatId.trim()
            val url = "https://api.telegram.org/bot$cleanToken/sendMessage"
            val bodyJson = JSONObject().apply {
                put("chat_id", cleanChatId)
                put("text", message.take(4000))
            }.toString()
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val err = resp.body?.string().orEmpty().take(200)
                    Result.failure(IllegalStateException("HTTP ${resp.code}: $err"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendTelegramDocument(
        botToken: String,
        chatId: String,
        file: File,
        caption: String
    ): Result<TelegramBackupEntry?> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = botToken.trim()
            val cleanChatId = chatId.trim()
            val url = "https://api.telegram.org/bot$cleanToken/sendDocument"
            val mimeType = mimeTypeForFile(file)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", cleanChatId)
                .addFormDataPart("caption", caption.take(1000))
                .addFormDataPart(
                    "document",
                    file.name,
                    file.asRequestBody(mimeType.toMediaType())
                )
                .build()
            val request = Request.Builder()
                .url(url)
                .post(multipart)
                .build()
            httpClient.newCall(request).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    val entry = runCatching {
                        val root = JSONObject(rawBody)
                        val result = root.optJSONObject("result")
                        val doc = result?.optJSONObject("document")
                        val fileId = doc?.optString("file_id").orEmpty().trim()
                        if (fileId.isBlank()) null else TelegramBackupEntry(
                            fileId = fileId,
                            fileName = doc?.optString("file_name").orEmpty().ifBlank { file.name },
                            chatId = result?.optJSONObject("chat")?.optLong("id")?.toString().orEmpty().ifBlank { cleanChatId },
                            dateMillis = (result?.optLong("date", 0L) ?: 0L).let {
                                if (it > 0L) it * 1000L else System.currentTimeMillis()
                            },
                            sizeBytes = doc?.optLong("file_size", file.length()) ?: file.length()
                        )
                    }.getOrNull()
                    Result.success(entry)
                } else {
                    val err = rawBody.take(200)
                    Result.failure(IllegalStateException("HTTP ${resp.code}: $err"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendWhatsappCloudText(
        phoneNumberId: String,
        accessToken: String,
        recipientPhone: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val digits = recipientPhone.filter { it.isDigit() }
            if (digits.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("رقم واتساب غير صالح"))
            }
            val url = "https://graph.facebook.com/v21.0/${phoneNumberId.trim()}/messages"
            val payload = JSONObject().apply {
                put("messaging_product", "whatsapp")
                put("to", digits)
                put("type", "text")
                put("text", JSONObject().put("body", message.take(4000)))
            }.toString()
            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${accessToken.trim()}")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val err = resp.body?.string().orEmpty().take(200)
                    Result.failure(IllegalStateException("HTTP ${resp.code}: $err"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchWhatsappShare(phone: String, message: String, attachmentFile: File? = null): Boolean {
        return try {
            val digits = phone.filter { it.isDigit() }
            if (attachmentFile != null && attachmentFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    attachmentFile
                )
                val mime = mimeTypeForFile(attachmentFile)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, message)
                    if (digits.length >= 8) {
                        putExtra("jid", "$digits@s.whatsapp.net")
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val pm = context.packageManager
                    if (pm.getLaunchIntentForPackage("com.whatsapp") != null) {
                        setPackage("com.whatsapp")
                    } else if (pm.getLaunchIntentForPackage("com.whatsapp.w4b") != null) {
                        setPackage("com.whatsapp.w4b")
                    }
                }
                context.startActivity(sendIntent)
                true
            } else if (digits.isNotEmpty()) {
                val waUrl = "https://wa.me/$digits?text=${Uri.encode(message)}"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } else {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val pm = context.packageManager
                    if (pm.getLaunchIntentForPackage("com.whatsapp") != null) {
                        setPackage("com.whatsapp")
                    } else if (pm.getLaunchIntentForPackage("com.whatsapp.w4b") != null) {
                        setPackage("com.whatsapp.w4b")
                    }
                }
                context.startActivity(Intent.createChooser(intent, "إرسال عبر واتساب").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            }
        } catch (_: Exception) {
            try {
                if (attachmentFile != null && attachmentFile.exists()) {
                    launchGenericFileShare(attachmentFile, mimeTypeForFile(attachmentFile), "مشاركة الملف")
                } else {
                    val fallback = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    }
                    context.startActivity(Intent.createChooser(fallback, "مشاركة النسخة الاحتياطية").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                    true
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    fun launchWhatsappShareMultiple(phone: String, message: String, files: List<File>): Boolean {
        val existing = files.filter { it.exists() }
        if (existing.isEmpty()) return launchWhatsappShare(phone, message, null)
        if (existing.size == 1) return launchWhatsappShare(phone, message, existing.first())
        return try {
            val digits = phone.filter { it.isDigit() }
            val uris = ArrayList(existing.map { file ->
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            })
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                putExtra(Intent.EXTRA_TEXT, message)
                if (digits.length >= 8) {
                    putExtra("jid", "$digits@s.whatsapp.net")
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val pm = context.packageManager
                if (pm.getLaunchIntentForPackage("com.whatsapp") != null) {
                    setPackage("com.whatsapp")
                } else if (pm.getLaunchIntentForPackage("com.whatsapp.w4b") != null) {
                    setPackage("com.whatsapp.w4b")
                }
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            launchGenericFileShare(existing.first(), mimeTypeForFile(existing.first()), "مشاركة النسخة الاحتياطية")
        }
    }

    fun launchGenericFileShare(file: File, mimeType: String, title: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun isSupportedBackupFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return ext in setOf("json", "xlsx", "pdf", "csv", "tsv", "zip", "xml")
    }

    suspend fun listTelegramRecentDocuments(
        botToken: String,
        chatId: String,
        limit: Int = 20
    ): Result<List<TelegramBackupEntry>> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = botToken.trim()
            val cleanChatId = chatId.trim()
            if (cleanToken.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("يرجى إدخال Bot Token في إعدادات تيليجرام أولاً.")
                )
            }
            val url = "https://api.telegram.org/bot$cleanToken/getUpdates?limit=100"
            val request = Request.Builder().url(url).get().build()
            httpClient.newCall(request).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (resp.code == 409) {
                    // Webhook active on this bot — getUpdates is unavailable, rely on saved sent backups.
                    return@withContext Result.success(emptyList())
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("تعذر الاتصال ببوت تيليجرام (HTTP ${resp.code})")
                    )
                }
                val root = JSONObject(rawBody)
                if (!root.optBoolean("ok", false)) {
                    val desc = root.optString("description").ifBlank { "خطأ من خادم تيليجرام" }
                    return@withContext Result.failure(IllegalStateException(desc))
                }
                val results = root.optJSONArray("result") ?: JSONArray()
                val matchedEntries = mutableListOf<TelegramBackupEntry>()
                val allBotEntries = mutableListOf<TelegramBackupEntry>()
                val seenIds = mutableSetOf<String>()
                for (i in 0 until results.length()) {
                    val update = results.optJSONObject(i) ?: continue
                    val msg = update.optJSONObject("message")
                        ?: update.optJSONObject("channel_post")
                        ?: update.optJSONObject("edited_message")
                        ?: update.optJSONObject("edited_channel_post")
                        ?: continue
                    val doc = msg.optJSONObject("document") ?: continue
                    val fileId = doc.optString("file_id").trim()
                    val fileName = doc.optString("file_name").trim()
                    if (fileId.isBlank() || fileName.isBlank()) continue
                    if (!isSupportedBackupFileName(fileName)) continue
                    if (!seenIds.add(fileId)) continue
                    val chatObj = msg.optJSONObject("chat")
                    val msgChatId = chatObj?.optLong("id")?.toString().orEmpty()
                    val msgChatUser = chatObj?.optString("username").orEmpty()
                    val entry = TelegramBackupEntry(
                        fileId = fileId,
                        fileName = fileName,
                        chatId = msgChatId,
                        dateMillis = msg.optLong("date", 0L) * 1000L,
                        sizeBytes = doc.optLong("file_size", 0L)
                    )
                    allBotEntries.add(entry)
                    val matchesChat = cleanChatId.isBlank() ||
                        msgChatId == cleanChatId ||
                        (msgChatUser.isNotBlank() && "@$msgChatUser".equals(cleanChatId, ignoreCase = true))
                    if (matchesChat) {
                        matchedEntries.add(entry)
                    }
                }
                val chosen = if (matchedEntries.isNotEmpty()) matchedEntries else allBotEntries
                Result.success(
                    chosen.sortedWith(
                        compareByDescending<TelegramBackupEntry> { it.dateMillis }
                            .thenBy { driveFormatPriority(it.fileName) }
                    ).take(limit.coerceIn(1, 50))
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadTelegramDocument(
        botToken: String,
        fileId: String,
        fileNameHint: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = botToken.trim()
            if (cleanToken.isBlank() || fileId.isBlank()) {
                return@withContext Result.failure(IllegalStateException("بيانات ملف تيليجرام غير مكتملة."))
            }
            val metaUrl = "https://api.telegram.org/bot$cleanToken/getFile?file_id=${Uri.encode(fileId)}"
            val filePath = httpClient.newCall(Request.Builder().url(metaUrl).get().build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("تعذر جلب مسار الملف من تيليجرام (HTTP ${resp.code})")
                    )
                }
                val json = JSONObject(raw)
                if (!json.optBoolean("ok", false)) {
                    return@withContext Result.failure(
                        IllegalStateException(json.optString("description").ifBlank { "تعذر قراءة الملف من تيليجرام" })
                    )
                }
                json.optJSONObject("result")?.optString("file_path").orEmpty()
            }
            if (filePath.isBlank()) {
                return@withContext Result.failure(IllegalStateException("رابط تحميل الملف من تيليجرام فارغ."))
            }
            val dlUrl = "https://api.telegram.org/file/bot$cleanToken/$filePath"
            val bytes = httpClient.newCall(Request.Builder().url(dlUrl).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("فشل تنزيل ملف النسخة من تيليجرام (HTTP ${resp.code})")
                    )
                }
                resp.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("ملف النسخة فارغ."))
            }
            parseBackupBytes(bytes, fileNameHint.ifBlank { filePath.substringAfterLast('/') })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchTelegramApp(): Boolean {
        val pm = context.packageManager
        val candidates = listOf(
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.thunderdog.challegram"
        )
        for (pkg in candidates) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
            }
        }
        return false
    }

    fun launchWhatsappApp(phone: String = ""): Boolean {
        val pm = context.packageManager
        val digits = phone.filter { it.isDigit() }
        if (digits.length >= 8) {
            val urlIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching {
                context.startActivity(urlIntent)
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching {
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
            }
        }
        return false
    }

    fun resolveFolderDisplayName(uri: Uri): String {
        val raw = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull().orEmpty()
        return raw.substringAfterLast(':').substringAfterLast('/').ifBlank { "مجلد النسخ الاحتياطي" }
    }
}
