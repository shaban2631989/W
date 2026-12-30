package com.example.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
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
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
const val DRIVE_BACKUP_FOLDER_NAME = "كاشير بلس - النسخ الاحتياطية"
const val DRIVE_CLOUD_URI_PREFIX = "gdrive://file/"

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Failed(val message: String) : DriveAuthOutcome
}

object GoogleDriveApiHelper {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun buildRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()

    suspend fun requestDriveAccessToken(context: Context): DriveAuthOutcome {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .authorize(buildRequest())
                .await()
            val pending = result.pendingIntent
            when {
                result.hasResolution() && pending != null -> DriveAuthOutcome.NeedsResolution(pending)
                !result.accessToken.isNullOrBlank() -> DriveAuthOutcome.Authorized(result.accessToken!!)
                else -> DriveAuthOutcome.Failed("تعذر الحصول على تصريح الوصول إلى قوقل درايف.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DriveAuthOutcome.Failed(
                friendlyDriveAuthError(e.localizedMessage ?: e.message.orEmpty())
            )
        }
    }

    suspend fun tryGetCachedDriveAccessToken(context: Context): String? {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .authorize(buildRequest())
                .await()
            if (!result.hasResolution()) result.accessToken?.takeIf { it.isNotBlank() } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun extractAccessTokenFromIntent(context: Context, data: Intent?): Result<String> {
        if (data == null) {
            return Result.failure(IllegalStateException("تم إلغاء ربط حساب قوقل درايف."))
        }
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                Result.success(token)
            } else {
                Result.failure(IllegalStateException("لم يتم استلام رمز الوصول من قوقل درايف."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyDriveAuthError(e.localizedMessage ?: e.message.orEmpty())))
        }
    }

    suspend fun ensureBackupFolder(
        accessToken: String,
        folderName: String = DRIVE_BACKUP_FOLDER_NAME
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val escapedName = folderName.replace("'", "\\'")
            val query = "mimeType='application/vnd.google-apps.folder' and name='$escapedName' and trashed=false"
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val searchUrl = "https://www.googleapis.com/drive/v3/files?q=$encodedQuery&fields=files(id,name)&pageSize=5"

            val searchReq = Request.Builder()
                .url(searchUrl)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(searchReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(friendlyDriveHttpError(resp.code, bodyStr)))
                }
                val files = JSONObject(bodyStr).optJSONArray("files")
                if (files != null && files.length() > 0) {
                    val existingId = files.getJSONObject(0).optString("id")
                    if (existingId.isNotBlank()) {
                        return@withContext Result.success(existingId)
                    }
                }
            }

            // Create the folder if it doesn't exist yet
            val meta = JSONObject().apply {
                put("name", folderName)
                put("mimeType", "application/vnd.google-apps.folder")
            }
            val createReq = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files?fields=id,name")
                .header("Authorization", "Bearer $accessToken")
                .post(meta.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(createReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(friendlyDriveHttpError(resp.code, bodyStr)))
                }
                val id = JSONObject(bodyStr).optString("id")
                if (id.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("تعذر إنشاء مجلد النسخ الاحتياطي داخل قوقل درايف."))
                }
                Result.success(id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyDriveNetworkError(e)))
        }
    }

    suspend fun uploadFilesToDrive(
        accessToken: String,
        folderId: String,
        files: List<File>,
        mimeTypeFor: (File) -> String
    ): BackupChannelResult = withContext(Dispatchers.IO) {
        val uploadedNames = mutableListOf<String>()
        var lastError = ""
        try {
            for (file in files) {
                if (!file.exists() || file.length() == 0L) continue
                val mime = mimeTypeFor(file)
                val metadataJson = JSONObject().apply {
                    put("name", file.name)
                    put("parents", JSONArray().put(folderId))
                }.toString()

                val multipartBody = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(
                        metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                    )
                    .addPart(
                        file.asRequestBody(mime.toMediaType())
                    )
                    .build()

                val req = Request.Builder()
                    .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name")
                    .header("Authorization", "Bearer $accessToken")
                    .post(multipartBody)
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        uploadedNames.add(file.name)
                    } else {
                        lastError = friendlyDriveHttpError(resp.code, bodyStr)
                    }
                }
            }

            if (uploadedNames.isEmpty()) {
                BackupChannelResult(
                    channel = BackupChannel.GDRIVE,
                    status = BackupStatus.FAILED,
                    summary = "تعذر رفع النسخة إلى حساب قوقل درايف",
                    errorMessage = lastError.ifBlank { "No files uploaded" }
                )
            } else {
                BackupChannelResult(
                    channel = BackupChannel.GDRIVE,
                    status = BackupStatus.SUCCESS,
                    summary = "تم رفع ${uploadedNames.joinToString(" + ")} إلى حساب قوقل درايف"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackupChannelResult(
                channel = BackupChannel.GDRIVE,
                status = BackupStatus.FAILED,
                summary = "تعذر الاتصال بحساب قوقل درايف",
                errorMessage = friendlyDriveNetworkError(e)
            )
        }
    }

    suspend fun listBackupJsonFiles(
        accessToken: String,
        folderId: String,
        limit: Int = 20
    ): Result<List<DriveBackupEntry>> = withContext(Dispatchers.IO) {
        try {
            val safeLimit = limit.coerceIn(1, 50)
            val fetchSize = (safeLimit * 3).coerceAtMost(100)
            val query = "'$folderId' in parents and trashed=false and mimeType!='application/vnd.google-apps.folder'"
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val fields = URLEncoder.encode("files(id,name,mimeType,modifiedTime,size)", "UTF-8")
            val url = "https://www.googleapis.com/drive/v3/files?q=$encodedQuery&orderBy=modifiedTime%20desc&pageSize=$fetchSize&fields=$fields"

            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(friendlyDriveHttpError(resp.code, bodyStr)))
                }
                val arr = JSONObject(bodyStr).optJSONArray("files") ?: JSONArray()
                val rawEntries = mutableListOf<DriveBackupEntry>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val mime = obj.optString("mimeType")
                    if (id.isBlank() || name.isBlank()) continue
                    if (!isSupportedBackupFile(name, mime)) continue
                    val modIso = obj.optString("modifiedTime")
                    val modMs = parseIsoTime(modIso)
                    val size = obj.optString("size").toLongOrNull() ?: obj.optLong("size", 0L)
                    rawEntries.add(
                        DriveBackupEntry(
                            documentId = id,
                            name = name,
                            uriString = "$DRIVE_CLOUD_URI_PREFIX$id",
                            lastModifiedMillis = modMs,
                            sizeBytes = size
                        )
                    )
                }

                // Group snapshots by timestamp stamp so JSON/PDF/Excel for the same snapshot don't clutter the list
                val deduped = rawEntries
                    .groupBy { extractStampOrBase(it.name) }
                    .values
                    .mapNotNull { group -> group.minByOrNull { formatPriority(it.name) } }
                    .sortedByDescending { it.lastModifiedMillis }
                    .take(safeLimit)

                Result.success(deduped)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyDriveNetworkError(e)))
        }
    }

    suspend fun downloadDriveFileBytes(
        accessToken: String,
        fileId: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyBytes = resp.body?.bytes() ?: ByteArray(0)
                if (!resp.isSuccessful) {
                    val errText = String(bodyBytes, Charsets.UTF_8)
                    return@withContext Result.failure(IllegalStateException(friendlyDriveHttpError(resp.code, errText)))
                }
                Result.success(bodyBytes)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(friendlyDriveNetworkError(e)))
        }
    }

    suspend fun downloadDriveFileText(
        accessToken: String,
        fileId: String
    ): Result<String> = downloadDriveFileBytes(accessToken, fileId).map { String(it, Charsets.UTF_8) }

    private fun isSupportedBackupFile(name: String, mime: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext in setOf("json", "xlsx", "pdf", "csv", "tsv", "zip", "xml")) return true
        return mime.equals("application/json", true) ||
            mime.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", true) ||
            mime.equals("application/pdf", true) ||
            mime.equals("text/csv", true) ||
            mime.equals("application/zip", true)
    }

    private fun formatPriority(name: String): Int = when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
        "json" -> 0
        "xlsx" -> 1
        "pdf" -> 2
        "zip" -> 3
        "xml" -> 4
        "csv", "tsv" -> 5
        else -> 6
    }

    private fun extractStampOrBase(name: String): String {
        val match = Regex("(\\d{8}_\\d{6})").find(name)
        return match?.value ?: name
    }

    private fun parseIsoTime(iso: String): Long {
        if (iso.isBlank()) return 0L
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX")
        for (p in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    private fun friendlyDriveAuthError(raw: String): String = when {
        raw.contains("10:", ignoreCase = true) || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ->
            "تعذر ربط حساب قوقل درايف (تأكد من تطابق شهادة SHA-1 للتطبيق وتفعيل Google Drive API)."
        raw.contains("cancel", ignoreCase = true) ->
            "تم إلغاء ربط حساب قوقل درايف."
        raw.contains("network", ignoreCase = true) ->
            "تأكد من اتصال الإنترنت ثم أعد المحاولة."
        else -> "تعذر الحصول على إذن قوقل درايف: ${raw.ifBlank { "خطأ غير معروف" }}"
    }

    private fun friendlyDriveHttpError(code: Int, body: String): String = when (code) {
        401 -> "انتهت صلاحية ربط قوقل درايف. اضغط «إعادة ربط الحساب»."
        403 -> if (body.contains("accessNotConfigured", ignoreCase = true) || body.contains("SERVICE_DISABLED", ignoreCase = true)) {
            "يجب تفعيل Google Drive API في مشروع Google Cloud الخاص بالتطبيق."
        } else {
            "لا توجد صلاحية كافية للوصول إلى قوقل درايف. أعد ربط الحساب."
        }
        404 -> "مجلد أو ملف النسخ الاحتياطي غير موجود في قوقل درايف."
        else -> "خطأ من خادم قوقل درايف ($code)."
    }

    private fun friendlyDriveNetworkError(e: Exception): String =
        e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "تعذر الاتصال بخادم قوقل درايف. تأكد من الإنترنت وحاول مجدداً."
}
