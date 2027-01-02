package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.backupDataStore by preferencesDataStore(name = "cashier_backup_prefs")

enum class AppThemeMode(val labelAr: String) {
    SYSTEM("تلقائي"),
    LIGHT("نهاري"),
    DARK("ليلي");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            enumValues<AppThemeMode>().firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class AppAccentPreset(val labelAr: String, val hexColor: Long) {
    EMERALD("أخضر زمردي", 0xFF0F5132),
    ROYAL_BLUE("أزرق ملكي", 0xFF1D4ED8),
    AMBER("عنبري ذهبي", 0xFFB45309),
    PURPLE("بنفسجي راقي", 0xFF6D28D9),
    CRIMSON("أحمر ياقوتي", 0xFFB91C1C);

    companion object {
        fun fromRaw(raw: String?): AppAccentPreset =
            enumValues<AppAccentPreset>().firstOrNull { it.name == raw } ?: EMERALD
    }
}

data class BackupPreferences(
    val localAutoEnabled: Boolean = true,
    val localIncludePdfExcel: Boolean = true,
    val localLastBackupAt: Long = 0L,
    val localFolderUri: String = "",
    val localFolderName: String = "",
    val linkedAccountUid: String = "",
    val linkedWorkspaceOwnerUid: String = "",
    val linkedWorkspaceStoreName: String = "",
    val sellerDisplayName: String = "",
    val driveAutoEnabled: Boolean = true,
    val driveAccountConnected: Boolean = false,
    val driveAccountEmail: String = "",
    val driveCloudFolderId: String = "",
    val driveFolderUri: String = "",
    val driveFolderName: String = "",
    val driveLastBackupAt: Long = 0L,
    val telegramAutoEnabled: Boolean = true,
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val telegramSendDocument: Boolean = true,
    val telegramLastBackupAt: Long = 0L,
    val telegramSentBackupsJson: String = "",
    val whatsappAutoOpenOnSale: Boolean = false,
    val whatsappBackupPhone: String = "",
    val whatsappCloudEnabled: Boolean = false,
    val whatsappPhoneNumberId: String = "",
    val whatsappCloudAccessToken: String = "",
    val whatsappLastBackupAt: Long = 0L,

    // Full app customization settings
    val themeMode: String = AppThemeMode.LIGHT.name,
    val accentColor: String = AppAccentPreset.EMERALD.name,
    val customBackgroundColorHex: Long = 0L,
    val customSurfaceColorHex: Long = 0L,
    val customButtonColorHex: Long = 0L,
    val defaultSaleType: String = SaleType.RETAIL.name,
    val defaultLowStockBirds: Int = 10,
    val invoicePrefix: String = "INV",
    val storeAddress: String = "",
    val invoiceFooter: String = "شكراً لتعاملكم معنا • نتشرف بخدمتكم دائماً",
    val showCostInPos: Boolean = false,
    val pdfShowPhoneAddress: Boolean = true,
    val pdfShowCrateDetails: Boolean = true,
    val pdfShowSignature: Boolean = true,
    val quickNotes: String = "",
    val reportResetEpochMs: Long = 0L,
    val homeHiddenTileIds: String = "",
    val homeTileLabelsJson: String = "",
    val homeCustomShortcutsJson: String = "",
    val sideDockToolsJson: String = "",
    val overdueGraceDays: Int = 7,
    val showOverdueBanner: Boolean = true,
    val geminiUserApiKey: String = "",
    val assistantVoiceEnabled: Boolean = true,
    val assistantVoiceLocale: String = "ar-EG",
    val assistantVoiceName: String = "",
    val assistantVoiceRate: Float = 1.0f,
    val assistantVoicePitch: Float = 1.0f,
    val managerBiometricEnabled: Boolean = true,
    val lockEditingWithFace: Boolean = true,
    val lockAppWithFace: Boolean = true,
    val lockStoreWithFace: Boolean = true,
    val managerUnlockMinutes: Int = 5
) {
    val isTelegramConfigured: Boolean
        get() = telegramBotToken.isNotBlank() && telegramChatId.isNotBlank()

    val isDriveCloudConfigured: Boolean
        get() = driveAccountConnected

    val isDriveFolderConfigured: Boolean
        get() = driveFolderUri.isNotBlank()

    val isLocalFolderConfigured: Boolean
        get() = localFolderUri.isNotBlank()

    val isWhatsappCloudConfigured: Boolean
        get() = whatsappCloudEnabled && whatsappPhoneNumberId.isNotBlank() &&
            whatsappCloudAccessToken.isNotBlank() && whatsappBackupPhone.isNotBlank()

    fun themeModeEnum(): AppThemeMode = AppThemeMode.fromRaw(themeMode)
    fun accentPresetEnum(): AppAccentPreset = AppAccentPreset.fromRaw(accentColor)
    fun defaultSaleTypeEnum(): SaleType = SaleType.fromRaw(defaultSaleType)
}

class BackupSettingsStore(private val context: Context) {

    private object Keys {
        val LOCAL_AUTO = booleanPreferencesKey("local_auto_enabled")
        val LOCAL_PDF_EXCEL = booleanPreferencesKey("local_include_pdf_excel")
        val LOCAL_LAST = longPreferencesKey("local_last_backup_at")
        val LOCAL_URI = stringPreferencesKey("local_folder_uri")
        val LOCAL_NAME = stringPreferencesKey("local_folder_name")
        val LINKED_ACCOUNT_UID = stringPreferencesKey("team_linked_account_uid")
        val LINKED_OWNER_UID = stringPreferencesKey("team_linked_owner_uid")
        val LINKED_STORE_NAME = stringPreferencesKey("team_linked_store_name")
        val SELLER_DISPLAY_NAME = stringPreferencesKey("team_seller_display_name")

        val DRIVE_AUTO = booleanPreferencesKey("drive_auto")
        val DRIVE_ACCOUNT_CONNECTED = booleanPreferencesKey("drive_account_connected")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val DRIVE_CLOUD_FOLDER_ID = stringPreferencesKey("drive_cloud_folder_id")
        val DRIVE_URI = stringPreferencesKey("drive_folder_uri")
        val DRIVE_NAME = stringPreferencesKey("drive_folder_name")
        val DRIVE_LAST = longPreferencesKey("drive_last_backup_at")

        val TG_AUTO = booleanPreferencesKey("tg_auto")
        val TG_TOKEN = stringPreferencesKey("tg_bot_token")
        val TG_CHAT_ID = stringPreferencesKey("tg_chat_id")
        val TG_SEND_DOC = booleanPreferencesKey("tg_send_doc")
        val TG_LAST = longPreferencesKey("tg_last_backup_at")
        val TG_SENT_BACKUPS_JSON = stringPreferencesKey("tg_sent_backups_json")

        val WA_AUTO_OPEN = booleanPreferencesKey("wa_auto_open")
        val WA_PHONE = stringPreferencesKey("wa_backup_phone")
        val WA_CLOUD_ENABLED = booleanPreferencesKey("wa_cloud_enabled")
        val WA_PHONE_ID = stringPreferencesKey("wa_phone_number_id")
        val WA_CLOUD_TOKEN = stringPreferencesKey("wa_cloud_token")
        val WA_LAST = longPreferencesKey("wa_last_backup_at")

        // App customization keys
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("app_accent_color")
        val CUSTOM_BG_COLOR = longPreferencesKey("app_custom_bg_color")
        val CUSTOM_SURFACE_COLOR = longPreferencesKey("app_custom_surface_color")
        val CUSTOM_BUTTON_COLOR = longPreferencesKey("app_custom_button_color")
        val DEFAULT_SALE_TYPE = stringPreferencesKey("app_default_sale_type")
        val DEFAULT_LOW_STOCK = intPreferencesKey("app_default_low_stock")
        val INVOICE_PREFIX = stringPreferencesKey("app_invoice_prefix")
        val STORE_ADDRESS = stringPreferencesKey("app_store_address")
        val INVOICE_FOOTER = stringPreferencesKey("app_invoice_footer")
        val SHOW_COST_POS = booleanPreferencesKey("app_show_cost_pos")
        val PDF_SHOW_CONTACT = booleanPreferencesKey("pdf_show_contact")
        val PDF_SHOW_CRATES = booleanPreferencesKey("pdf_show_crates")
        val PDF_SHOW_SIGNATURE = booleanPreferencesKey("pdf_show_signature")
        val QUICK_NOTES = stringPreferencesKey("app_quick_notes")
        val REPORT_RESET_EPOCH = longPreferencesKey("app_report_reset_epoch")
        val HOME_HIDDEN_TILES = stringPreferencesKey("home_hidden_tile_ids")
        val HOME_TILE_LABELS = stringPreferencesKey("home_tile_labels_json")
        val HOME_CUSTOM_SHORTCUTS = stringPreferencesKey("home_custom_shortcuts_json")
        val SIDE_DOCK_TOOLS = stringPreferencesKey("side_dock_tools_json")
        val OVERDUE_GRACE_DAYS = intPreferencesKey("app_overdue_grace_days")
        val SHOW_OVERDUE_BANNER = booleanPreferencesKey("app_show_overdue_banner")
        val GEMINI_USER_API_KEY = stringPreferencesKey("gemini_user_api_key")
        val ASSISTANT_VOICE_ENABLED = booleanPreferencesKey("assistant_voice_enabled")
        val ASSISTANT_VOICE_LOCALE = stringPreferencesKey("assistant_voice_locale")
        val ASSISTANT_VOICE_NAME = stringPreferencesKey("assistant_voice_name")
        val ASSISTANT_VOICE_RATE = floatPreferencesKey("assistant_voice_rate")
        val ASSISTANT_VOICE_PITCH = floatPreferencesKey("assistant_voice_pitch")
        val MGR_BIO_ENABLED = booleanPreferencesKey("mgr_bio_enabled")
        val MGR_LOCK_EDITING = booleanPreferencesKey("mgr_lock_editing")
        val MGR_LOCK_APP = booleanPreferencesKey("mgr_lock_app")
        val MGR_LOCK_STORE = booleanPreferencesKey("mgr_lock_store")
        val MGR_UNLOCK_MINUTES = intPreferencesKey("mgr_unlock_minutes")
    }

    private fun readPrefs(prefs: androidx.datastore.preferences.core.Preferences): BackupPreferences =
        BackupPreferences(
            localAutoEnabled = prefs[Keys.LOCAL_AUTO] ?: true,
            localIncludePdfExcel = prefs[Keys.LOCAL_PDF_EXCEL] ?: true,
            localLastBackupAt = prefs[Keys.LOCAL_LAST] ?: 0L,
            localFolderUri = prefs[Keys.LOCAL_URI] ?: "",
            localFolderName = prefs[Keys.LOCAL_NAME] ?: "",
            linkedAccountUid = prefs[Keys.LINKED_ACCOUNT_UID] ?: "",
            linkedWorkspaceOwnerUid = prefs[Keys.LINKED_OWNER_UID] ?: "",
            linkedWorkspaceStoreName = prefs[Keys.LINKED_STORE_NAME] ?: "",
            sellerDisplayName = prefs[Keys.SELLER_DISPLAY_NAME] ?: "",
            driveAutoEnabled = prefs[Keys.DRIVE_AUTO] ?: true,
            driveAccountConnected = prefs[Keys.DRIVE_ACCOUNT_CONNECTED] ?: false,
            driveAccountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL] ?: "",
            driveCloudFolderId = prefs[Keys.DRIVE_CLOUD_FOLDER_ID] ?: "",
            driveFolderUri = prefs[Keys.DRIVE_URI] ?: "",
            driveFolderName = prefs[Keys.DRIVE_NAME] ?: "",
            driveLastBackupAt = prefs[Keys.DRIVE_LAST] ?: 0L,
            telegramAutoEnabled = prefs[Keys.TG_AUTO] ?: true,
            telegramBotToken = prefs[Keys.TG_TOKEN] ?: "",
            telegramChatId = prefs[Keys.TG_CHAT_ID] ?: "",
            telegramSendDocument = prefs[Keys.TG_SEND_DOC] ?: true,
            telegramLastBackupAt = prefs[Keys.TG_LAST] ?: 0L,
            telegramSentBackupsJson = prefs[Keys.TG_SENT_BACKUPS_JSON] ?: "",
            whatsappAutoOpenOnSale = prefs[Keys.WA_AUTO_OPEN] ?: false,
            whatsappBackupPhone = prefs[Keys.WA_PHONE] ?: "",
            whatsappCloudEnabled = prefs[Keys.WA_CLOUD_ENABLED] ?: false,
            whatsappPhoneNumberId = prefs[Keys.WA_PHONE_ID] ?: "",
            whatsappCloudAccessToken = prefs[Keys.WA_CLOUD_TOKEN] ?: "",
            whatsappLastBackupAt = prefs[Keys.WA_LAST] ?: 0L,
            themeMode = prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name,
            accentColor = prefs[Keys.ACCENT_COLOR] ?: AppAccentPreset.EMERALD.name,
            customBackgroundColorHex = prefs[Keys.CUSTOM_BG_COLOR] ?: 0L,
            customSurfaceColorHex = prefs[Keys.CUSTOM_SURFACE_COLOR] ?: 0L,
            customButtonColorHex = prefs[Keys.CUSTOM_BUTTON_COLOR] ?: 0L,
            defaultSaleType = prefs[Keys.DEFAULT_SALE_TYPE] ?: SaleType.RETAIL.name,
            defaultLowStockBirds = prefs[Keys.DEFAULT_LOW_STOCK] ?: 10,
            invoicePrefix = prefs[Keys.INVOICE_PREFIX] ?: "INV",
            storeAddress = prefs[Keys.STORE_ADDRESS] ?: "",
            invoiceFooter = prefs[Keys.INVOICE_FOOTER] ?: "شكراً لتعاملكم معنا • نتشرف بخدمتكم دائماً",
            showCostInPos = prefs[Keys.SHOW_COST_POS] ?: false,
            pdfShowPhoneAddress = prefs[Keys.PDF_SHOW_CONTACT] ?: true,
            pdfShowCrateDetails = prefs[Keys.PDF_SHOW_CRATES] ?: true,
            pdfShowSignature = prefs[Keys.PDF_SHOW_SIGNATURE] ?: true,
            quickNotes = prefs[Keys.QUICK_NOTES] ?: "",
            reportResetEpochMs = prefs[Keys.REPORT_RESET_EPOCH] ?: 0L,
            homeHiddenTileIds = prefs[Keys.HOME_HIDDEN_TILES] ?: "",
            homeTileLabelsJson = prefs[Keys.HOME_TILE_LABELS] ?: "",
            homeCustomShortcutsJson = prefs[Keys.HOME_CUSTOM_SHORTCUTS] ?: "",
            sideDockToolsJson = prefs[Keys.SIDE_DOCK_TOOLS] ?: "",
            overdueGraceDays = prefs[Keys.OVERDUE_GRACE_DAYS] ?: 7,
            showOverdueBanner = prefs[Keys.SHOW_OVERDUE_BANNER] ?: true,
            geminiUserApiKey = prefs[Keys.GEMINI_USER_API_KEY] ?: "",
            assistantVoiceEnabled = prefs[Keys.ASSISTANT_VOICE_ENABLED] ?: true,
            assistantVoiceLocale = prefs[Keys.ASSISTANT_VOICE_LOCALE] ?: "ar-EG",
            assistantVoiceName = prefs[Keys.ASSISTANT_VOICE_NAME] ?: "",
            assistantVoiceRate = (prefs[Keys.ASSISTANT_VOICE_RATE] ?: 1.0f).coerceIn(0.5f, 1.8f),
            assistantVoicePitch = (prefs[Keys.ASSISTANT_VOICE_PITCH] ?: 1.0f).coerceIn(0.5f, 1.6f),
            managerBiometricEnabled = prefs[Keys.MGR_BIO_ENABLED] ?: true,
            lockEditingWithFace = prefs[Keys.MGR_LOCK_EDITING] ?: true,
            lockAppWithFace = prefs[Keys.MGR_LOCK_APP] ?: true,
            lockStoreWithFace = prefs[Keys.MGR_LOCK_STORE] ?: true,
            managerUnlockMinutes = prefs[Keys.MGR_UNLOCK_MINUTES] ?: 5
        )

    val preferencesFlow: Flow<BackupPreferences> = context.backupDataStore.data.map(::readPrefs)

    suspend fun getCurrent(): BackupPreferences = preferencesFlow.first()

    suspend fun update(transform: (BackupPreferences) -> BackupPreferences) {
        context.backupDataStore.edit { prefs ->
            val updated = transform(readPrefs(prefs))
            prefs[Keys.LOCAL_AUTO] = updated.localAutoEnabled
            prefs[Keys.LOCAL_PDF_EXCEL] = updated.localIncludePdfExcel
            prefs[Keys.LOCAL_LAST] = updated.localLastBackupAt
            prefs[Keys.LOCAL_URI] = updated.localFolderUri
            prefs[Keys.LOCAL_NAME] = updated.localFolderName
            prefs[Keys.LINKED_ACCOUNT_UID] = updated.linkedAccountUid
            prefs[Keys.LINKED_OWNER_UID] = updated.linkedWorkspaceOwnerUid
            prefs[Keys.LINKED_STORE_NAME] = updated.linkedWorkspaceStoreName.trim().take(80)
            prefs[Keys.SELLER_DISPLAY_NAME] = updated.sellerDisplayName.trim().take(80)
            prefs[Keys.DRIVE_AUTO] = updated.driveAutoEnabled
            prefs[Keys.DRIVE_ACCOUNT_CONNECTED] = updated.driveAccountConnected
            prefs[Keys.DRIVE_ACCOUNT_EMAIL] = updated.driveAccountEmail.trim().take(120)
            prefs[Keys.DRIVE_CLOUD_FOLDER_ID] = updated.driveCloudFolderId.trim().take(128)
            prefs[Keys.DRIVE_URI] = updated.driveFolderUri
            prefs[Keys.DRIVE_NAME] = updated.driveFolderName
            prefs[Keys.DRIVE_LAST] = updated.driveLastBackupAt
            prefs[Keys.TG_AUTO] = updated.telegramAutoEnabled
            prefs[Keys.TG_TOKEN] = updated.telegramBotToken.trim()
            prefs[Keys.TG_CHAT_ID] = updated.telegramChatId.trim()
            prefs[Keys.TG_SEND_DOC] = updated.telegramSendDocument
            prefs[Keys.TG_LAST] = updated.telegramLastBackupAt
            prefs[Keys.TG_SENT_BACKUPS_JSON] = updated.telegramSentBackupsJson.take(24000)
            prefs[Keys.WA_AUTO_OPEN] = updated.whatsappAutoOpenOnSale
            prefs[Keys.WA_PHONE] = updated.whatsappBackupPhone.trim()
            prefs[Keys.WA_CLOUD_ENABLED] = updated.whatsappCloudEnabled
            prefs[Keys.WA_PHONE_ID] = updated.whatsappPhoneNumberId.trim()
            prefs[Keys.WA_CLOUD_TOKEN] = updated.whatsappCloudAccessToken.trim()
            prefs[Keys.WA_LAST] = updated.whatsappLastBackupAt
            prefs[Keys.THEME_MODE] = updated.themeMode
            prefs[Keys.ACCENT_COLOR] = updated.accentColor
            prefs[Keys.CUSTOM_BG_COLOR] = updated.customBackgroundColorHex
            prefs[Keys.CUSTOM_SURFACE_COLOR] = updated.customSurfaceColorHex
            prefs[Keys.CUSTOM_BUTTON_COLOR] = updated.customButtonColorHex
            prefs[Keys.DEFAULT_SALE_TYPE] = updated.defaultSaleType
            prefs[Keys.DEFAULT_LOW_STOCK] = updated.defaultLowStockBirds.coerceIn(0, 10000)
            prefs[Keys.INVOICE_PREFIX] = updated.invoicePrefix.trim().uppercase().take(8).ifEmpty { "INV" }
            prefs[Keys.STORE_ADDRESS] = updated.storeAddress.trim().take(120)
            prefs[Keys.INVOICE_FOOTER] = updated.invoiceFooter.trim().take(160)
            prefs[Keys.SHOW_COST_POS] = updated.showCostInPos
            prefs[Keys.PDF_SHOW_CONTACT] = updated.pdfShowPhoneAddress
            prefs[Keys.PDF_SHOW_CRATES] = updated.pdfShowCrateDetails
            prefs[Keys.PDF_SHOW_SIGNATURE] = updated.pdfShowSignature
            prefs[Keys.QUICK_NOTES] = updated.quickNotes.take(2000)
            prefs[Keys.REPORT_RESET_EPOCH] = updated.reportResetEpochMs
            prefs[Keys.HOME_HIDDEN_TILES] = updated.homeHiddenTileIds.take(1000)
            prefs[Keys.HOME_TILE_LABELS] = updated.homeTileLabelsJson.take(4000)
            prefs[Keys.HOME_CUSTOM_SHORTCUTS] = updated.homeCustomShortcutsJson.take(8000)
            prefs[Keys.SIDE_DOCK_TOOLS] = updated.sideDockToolsJson.take(8000)
            prefs[Keys.OVERDUE_GRACE_DAYS] = updated.overdueGraceDays.coerceIn(1, 365)
            prefs[Keys.SHOW_OVERDUE_BANNER] = updated.showOverdueBanner
            prefs[Keys.GEMINI_USER_API_KEY] = updated.geminiUserApiKey.trim().take(256)
            prefs[Keys.ASSISTANT_VOICE_ENABLED] = updated.assistantVoiceEnabled
            prefs[Keys.ASSISTANT_VOICE_LOCALE] = updated.assistantVoiceLocale.trim().take(16).ifEmpty { "ar-EG" }
            prefs[Keys.ASSISTANT_VOICE_NAME] = updated.assistantVoiceName.trim().take(128)
            prefs[Keys.ASSISTANT_VOICE_RATE] = updated.assistantVoiceRate.coerceIn(0.5f, 1.8f)
            prefs[Keys.ASSISTANT_VOICE_PITCH] = updated.assistantVoicePitch.coerceIn(0.5f, 1.6f)
            prefs[Keys.MGR_BIO_ENABLED] = updated.managerBiometricEnabled
            prefs[Keys.MGR_LOCK_EDITING] = updated.lockEditingWithFace
            prefs[Keys.MGR_LOCK_APP] = updated.lockAppWithFace
            prefs[Keys.MGR_LOCK_STORE] = updated.lockStoreWithFace
            prefs[Keys.MGR_UNLOCK_MINUTES] = updated.managerUnlockMinutes.coerceIn(0, 60)
        }
    }

    suspend fun markLastBackup(channel: BackupChannel, timestampMillis: Long) {
        context.backupDataStore.edit { prefs ->
            when (channel) {
                BackupChannel.LOCAL -> prefs[Keys.LOCAL_LAST] = timestampMillis
                BackupChannel.GDRIVE -> prefs[Keys.DRIVE_LAST] = timestampMillis
                BackupChannel.TELEGRAM -> prefs[Keys.TG_LAST] = timestampMillis
                BackupChannel.WHATSAPP -> prefs[Keys.WA_LAST] = timestampMillis
                BackupChannel.CLOUD -> Unit
            }
        }
    }

    suspend fun recordTelegramSentBackup(entry: TelegramBackupEntry, maxEntries: Int = 30) {
        context.backupDataStore.edit { prefs ->
            val current = decodeTelegramSentBackups(prefs[Keys.TG_SENT_BACKUPS_JSON].orEmpty())
            val merged = (listOf(entry) + current.filterNot { it.fileId == entry.fileId })
                .sortedByDescending { it.dateMillis }
                .take(maxEntries.coerceIn(1, 50))
            val arr = JSONArray()
            merged.forEach { e ->
                arr.put(JSONObject().apply {
                    put("fileId", e.fileId)
                    put("fileName", e.fileName)
                    put("chatId", e.chatId)
                    put("dateMillis", e.dateMillis)
                    put("sizeBytes", e.sizeBytes)
                })
            }
            prefs[Keys.TG_SENT_BACKUPS_JSON] = arr.toString().take(24000)
        }
    }

    fun decodeTelegramSentBackups(rawJson: String): List<TelegramBackupEntry> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val fileId = obj.optString("fileId").trim()
                    val fileName = obj.optString("fileName").trim()
                    if (fileId.isBlank() || fileName.isBlank()) continue
                    add(
                        TelegramBackupEntry(
                            fileId = fileId,
                            fileName = fileName,
                            chatId = obj.optString("chatId"),
                            dateMillis = obj.optLong("dateMillis", 0L),
                            sizeBytes = obj.optLong("sizeBytes", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
