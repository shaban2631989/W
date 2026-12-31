package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PoultryCategory(val labelAr: String) {
    WHITE("فراخ بيضاء"),
    SASSO("فراخ ساسو"),
    BALADI("فراخ بلدي"),
    DUCK("بط وطيور"),
    MOTHERS("أمهات"),
    CHICKS("كتاكيت"),
    OTHER("أخرى");

    companion object {
        fun fromRaw(raw: String?): PoultryCategory =
            enumValues<PoultryCategory>().firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class InvoiceKind(val labelAr: String, val badgeAr: String) {
    SALE("فاتورة بيع", "بيع"),
    PURCHASE("فاتورة شراء", "شراء");

    companion object {
        fun fromRaw(raw: String?): InvoiceKind =
            enumValues<InvoiceKind>().firstOrNull { it.name == raw } ?: SALE
    }
}

enum class SaleType(val labelAr: String) {
    RETAIL("قطاعي"),
    WHOLESALE("جملة");

    companion object {
        fun fromRaw(raw: String?): SaleType =
            enumValues<SaleType>().firstOrNull { it.name == raw } ?: RETAIL
    }
}

enum class CustomerType(val labelAr: String, val badgeAr: String) {
    RETAIL("عميل قطاعي", "قطاعي"),
    WHOLESALE("تاجر جملة", "جملة"),
    SUPPLIER("مورد / مزرعة", "مورد");

    companion object {
        fun fromRaw(raw: String?): CustomerType =
            enumValues<CustomerType>().firstOrNull { it.name == raw } ?: WHOLESALE
    }
}

enum class PaymentKind(val labelAr: String) {
    COLLECTION("سند قبض"),
    SUPPLIER_PAYOUT("سند صرف لمورد");

    companion object {
        fun fromRaw(raw: String?): PaymentKind =
            enumValues<PaymentKind>().firstOrNull { it.name == raw } ?: COLLECTION
    }
}

enum class PaymentMethod(val labelAr: String) {
    CASH("نقدي"),
    TRANSFER("تحويل / محفظة"),
    CREDIT("آجل");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            enumValues<PaymentMethod>().firstOrNull { it.name == raw } ?: CASH
    }
}

enum class InvoiceStatus(val labelAr: String) {
    COMPLETED("مكتملة"),
    VOIDED("ملغاة");

    companion object {
        fun fromRaw(raw: String?): InvoiceStatus =
            enumValues<InvoiceStatus>().firstOrNull { it.name == raw } ?: COMPLETED
    }
}

enum class ExpenseCategory(val labelAr: String) {
    FEED("علف"),
    WAGES("عمالة"),
    ELECTRICITY("كهرباء ومياه"),
    TRANSPORT("نقل"),
    MORTALITY("نافق / هالك"),
    OTHER("مصروفات أخرى");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            enumValues<ExpenseCategory>().firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class BackupChannel(val labelAr: String) {
    LOCAL("نسخ محلي"),
    CLOUD("السحابة"),
    GDRIVE("قوقل درايف"),
    TELEGRAM("تيليجرام"),
    WHATSAPP("واتساب");

    companion object {
        fun fromRaw(raw: String?): BackupChannel =
            enumValues<BackupChannel>().firstOrNull { it.name == raw } ?: CLOUD
    }
}

enum class BackupStatus(val labelAr: String) {
    SUCCESS("ناجح"),
    FAILED("فشل"),
    TRIGGERED("تم التجهيز");

    companion object {
        fun fromRaw(raw: String?): BackupStatus =
            enumValues<BackupStatus>().firstOrNull { it.name == raw } ?: TRIGGERED
    }
}

@Keep
@IgnoreExtraProperties
data class StoreSettings(
    @DocumentId val id: String = "store",
    val storeName: String = "كاشير بلس للدواجن",
    val phone: String = "",
    val currency: String = "ج.م",
    val defaultCrateWeightKg: Double = 5.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PoultryProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = PoultryCategory.WHITE.name,
    val retailPricePerKg: Double = 0.0,
    val wholesalePricePerKg: Double = 0.0,
    val costPerKg: Double = 0.0,
    val stockBirds: Long = 0L,
    val stockKg: Double = 0.0,
    val lowStockBirds: Long = 10L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): PoultryCategory = PoultryCategory.fromRaw(category)
    fun priceFor(saleType: SaleType, invoiceKind: InvoiceKind = InvoiceKind.SALE): Double =
        when {
            invoiceKind == InvoiceKind.PURCHASE -> costPerKg
            saleType == SaleType.WHOLESALE -> wholesalePricePerKg
            else -> retailPricePerKg
        }
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val customerType: String = CustomerType.WHOLESALE.name,
    val debtBalance: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): CustomerType = CustomerType.fromRaw(customerType)
}

@Keep
@IgnoreExtraProperties
data class InvoiceLineItem(
    val productId: String = "",
    val productName: String = "",
    val birdCount: Long = 0L,
    val crateCount: Long = 0L,
    val tarePerCrateKg: Double = 0.0,
    val grossWeightKg: Double = 0.0,
    val tareWeightKg: Double = 0.0,
    val netWeightKg: Double = 0.0,
    val pricePerKg: Double = 0.0,
    val costPerKg: Double = 0.0,
    val lineTotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "birdCount" to birdCount,
        "crateCount" to crateCount,
        "tarePerCrateKg" to tarePerCrateKg,
        "grossWeightKg" to grossWeightKg,
        "tareWeightKg" to tareWeightKg,
        "netWeightKg" to netWeightKg,
        "pricePerKg" to pricePerKg,
        "costPerKg" to costPerKg,
        "lineTotal" to lineTotal
    )
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val invoiceNumber: String = "",
    val invoiceKind: String = InvoiceKind.SALE.name,
    val saleType: String = SaleType.RETAIL.name,
    val customerId: String = "",
    val customerName: String = "عميل نقدي",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val status: String = InvoiceStatus.COMPLETED.name,
    val items: List<InvoiceLineItem> = emptyList(),
    val totalBirds: Long = 0L,
    val totalGrossKg: Double = 0.0,
    val totalTareKg: Double = 0.0,
    val totalNetKg: Double = 0.0,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val previousDebt: Double = 0.0,
    val oldDebtPaid: Double = 0.0,
    val estimatedCost: Double = 0.0,
    val sellerUid: String = "",
    val sellerName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun invoiceKindEnum(): InvoiceKind = InvoiceKind.fromRaw(invoiceKind)
    fun saleTypeEnum(): SaleType = SaleType.fromRaw(saleType)
    fun paymentEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun statusEnum(): InvoiceStatus = InvoiceStatus.fromRaw(status)
    fun estimatedProfit(): Double =
        if (invoiceKindEnum() == InvoiceKind.PURCHASE) 0.0 else (totalAmount - estimatedCost)

    fun totalDebtAfter(): Double =
        if (invoiceKindEnum() == InvoiceKind.PURCHASE) {
            roundMoney(previousDebt - remainingAmount + oldDebtPaid)
        } else {
            roundMoney((previousDebt - oldDebtPaid + remainingAmount).coerceAtLeast(0.0))
        }

    fun totalCollected(): Double = roundMoney((paidAmount + oldDebtPaid).coerceAtLeast(0.0))
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amount: Double = 0.0,
    val mortalityBirds: Long = 0L,
    val mortalityKg: Double = 0.0,
    val sellerUid: String = "",
    val sellerName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class CustomerPayment(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentKind: String = PaymentKind.COLLECTION.name,
    val sellerUid: String = "",
    val sellerName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun paymentEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
    fun paymentKindEnum(): PaymentKind = PaymentKind.fromRaw(paymentKind)
}

@Keep
@IgnoreExtraProperties
data class BackupLog(
    @DocumentId val id: String = "",
    val channel: String = BackupChannel.CLOUD.name,
    val status: String = BackupStatus.SUCCESS.name,
    val triggerEvent: String = "",
    val summary: String = "",
    val errorMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun channelEnum(): BackupChannel = BackupChannel.fromRaw(channel)
    fun statusEnum(): BackupStatus = BackupStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class StoreInvite(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val storeName: String = "",
    val inviteCode: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TeamRole(
    val labelAr: String,
    val descriptionAr: String
) {
    OWNER("المالك", "صلاحية كاملة على جميع أقسام المتجر والفريق"),
    MANAGER("مدير", "إدارة البيع والأصناف والعملاء والمصروفات والتقارير"),
    SELLER("بائع", "البيع السريع وإدارة العملاء وتحصيل الدفعات"),
    VIEWER("مشاهد", "عرض البيانات فقط بدون تعديل أو إضافة");

    companion object {
        fun fromRaw(raw: String?): TeamRole =
            enumValues<TeamRole>().firstOrNull { it.name == raw } ?: SELLER
    }
}

@Keep
@IgnoreExtraProperties
data class StoreMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = TeamRole.SELLER.name,
    val inviteCode: String = "",
    val active: Boolean = true,
    val canSell: Boolean = true,
    val canEditInvoices: Boolean = false,
    val canManageProducts: Boolean = false,
    val canManageCustomers: Boolean = true,
    val canManageExpenses: Boolean = false,
    val canCollectPayments: Boolean = true,
    val canViewReports: Boolean = false,
    val requireManagerBiometric: Boolean = true,
    @ServerTimestamp val joinedAt: Timestamp? = null
) {
    fun roleEnum(): TeamRole = TeamRole.fromRaw(role)
    fun isStoreOwnerRole(): Boolean = role == TeamRole.OWNER.name
    fun requiresManagerFace(): Boolean = !isStoreOwnerRole() && requireManagerBiometric

    fun effectiveCanSell(): Boolean = isStoreOwnerRole() || (active && canSell)
    fun effectiveCanEditInvoices(): Boolean = isStoreOwnerRole() || (active && canEditInvoices)
    fun effectiveCanManageProducts(): Boolean = isStoreOwnerRole() || (active && canManageProducts)
    fun effectiveCanManageCustomers(): Boolean = isStoreOwnerRole() || (active && canManageCustomers)
    fun effectiveCanManageExpenses(): Boolean = isStoreOwnerRole() || (active && canManageExpenses)
    fun effectiveCanCollectPayments(): Boolean = isStoreOwnerRole() || (active && canCollectPayments)
    fun effectiveCanViewReports(): Boolean = isStoreOwnerRole() || (active && canViewReports)

    fun enabledPermissionsCount(): Int =
        listOf(
            canSell,
            canEditInvoices,
            canManageProducts,
            canManageCustomers,
            canManageExpenses,
            canCollectPayments,
            canViewReports
        ).count { it }

    companion object {
        fun presetForRole(base: StoreMember, role: TeamRole): StoreMember = when (role) {
            TeamRole.OWNER -> base.copy(
                role = role.name,
                active = true,
                canSell = true,
                canEditInvoices = true,
                canManageProducts = true,
                canManageCustomers = true,
                canManageExpenses = true,
                canCollectPayments = true,
                canViewReports = true,
                requireManagerBiometric = false
            )
            TeamRole.MANAGER -> base.copy(
                role = role.name,
                canSell = true,
                canEditInvoices = true,
                canManageProducts = true,
                canManageCustomers = true,
                canManageExpenses = true,
                canCollectPayments = true,
                canViewReports = true,
                requireManagerBiometric = true
            )
            TeamRole.SELLER -> base.copy(
                role = role.name,
                canSell = true,
                canEditInvoices = false,
                canManageProducts = false,
                canManageCustomers = true,
                canManageExpenses = false,
                canCollectPayments = true,
                canViewReports = false,
                requireManagerBiometric = true
            )
            TeamRole.VIEWER -> base.copy(
                role = role.name,
                canSell = false,
                canEditInvoices = false,
                canManageProducts = false,
                canManageCustomers = false,
                canManageExpenses = false,
                canCollectPayments = false,
                canViewReports = true,
                requireManagerBiometric = true
            )
        }
    }
}

data class LocalBackupEntry(
    val timestampKey: String,
    val createdAtMillis: Long,
    val jsonFilePath: String?,
    val pdfFilePath: String?,
    val excelFilePath: String?,
    val receiptPdfFilePath: String?,
    val totalSizeBytes: Long
)

data class DriveBackupEntry(
    val documentId: String,
    val name: String,
    val uriString: String,
    val lastModifiedMillis: Long,
    val sizeBytes: Long
)

data class TelegramBackupEntry(
    val fileId: String,
    val fileName: String,
    val chatId: String,
    val dateMillis: Long,
    val sizeBytes: Long
)

data class SyncStatusUi(
    val online: Boolean = true,
    val pendingWritesCount: Int = 0,
    val lastSyncedAtMillis: Long = 0L,
    val workspaceOwnerUid: String = "",
    val workspaceStoreName: String = "",
    val joinedAsSeller: Boolean = false,
    val syncingNow: Boolean = false
)

data class CartItem(
    val localId: String,
    val productId: String,
    val productName: String,
    val birdCount: Long,
    val crateCount: Long,
    val tarePerCrateKg: Double,
    val grossWeightKg: Double,
    val tareWeightKg: Double,
    val netWeightKg: Double,
    val pricePerKg: Double,
    val costPerKg: Double
) {
    val lineTotal: Double get() = roundMoney(netWeightKg * pricePerKg)
    val averageBirdKg: Double get() = if (birdCount > 0) netWeightKg / birdCount else 0.0

    fun toInvoiceLineItem(): InvoiceLineItem = InvoiceLineItem(
        productId = productId,
        productName = productName,
        birdCount = birdCount,
        crateCount = crateCount,
        tarePerCrateKg = tarePerCrateKg,
        grossWeightKg = roundWeight(grossWeightKg),
        tareWeightKg = roundWeight(tareWeightKg),
        netWeightKg = roundWeight(netWeightKg),
        pricePerKg = roundMoney(pricePerKg),
        costPerKg = roundMoney(costPerKg),
        lineTotal = lineTotal
    )
}
