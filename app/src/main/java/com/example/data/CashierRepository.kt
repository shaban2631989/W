package com.example.data

import android.content.Context
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom

class CashierRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    init {
        runCatching {
            val settings = firestoreSettings {
                setLocalCacheSettings(
                    persistentCacheSettings {
                        setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                    }
                )
            }
            db.firestoreSettings = settings
        }
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("يجب تسجيل الدخول بحساب قوقل أولاً.")
        }
        return uid
    }

    private fun resolveWorkspaceUid(workspaceOwnerUid: String): String =
        workspaceOwnerUid.trim().ifBlank { requireUserId() }

    private suspend fun <T> Task<T>.awaitQueuedOrOnline(timeoutMs: Long = 1500L): T? =
        withTimeoutOrNull(timeoutMs) { await() }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser != null) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    // ---- Observations ----

    fun observeSettings(userId: String): Flow<StoreSettings> = flow {
        val path = "users/$userId/settings/store"
        emitAll(
            userDoc(userId).collection("settings").document("store")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StoreSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: StoreSettings()
                    } else {
                        StoreSettings()
                    }
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    fun observeProducts(userId: String): Flow<List<PoultryProduct>> = flow {
        val path = "users/$userId/products"
        emitAll(
            userDoc(userId).collection("products")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(PoultryProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeCustomers(userId: String): Flow<List<Customer>> = flow {
        val path = "users/$userId/customers"
        emitAll(
            userDoc(userId).collection("customers")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.debtBalance }
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeInvoices(userId: String): Flow<List<Invoice>> = flow {
        val path = "users/$userId/invoices"
        emitAll(
            userDoc(userId).collection("invoices")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(250)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(Invoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeExpenses(userId: String): Flow<List<Expense>> = flow {
        val path = "users/$userId/expenses"
        emitAll(
            userDoc(userId).collection("expenses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observePayments(userId: String): Flow<List<CustomerPayment>> = flow {
        val path = "users/$userId/payments"
        emitAll(
            userDoc(userId).collection("payments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(CustomerPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeBackupLogs(userId: String): Flow<List<BackupLog>> = flow {
        val path = "users/$userId/backup_logs"
        emitAll(
            userDoc(userId).collection("backup_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(80)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(BackupLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observePendingWritesCount(workspaceUid: String): Flow<Int> {
        val doc = userDoc(workspaceUid)
        val pFlow = doc.collection("products").snapshots(MetadataChanges.INCLUDE).map { snap ->
            snap.documents.count { it.metadata.hasPendingWrites() }
        }.flowOn(Dispatchers.Default).distinctUntilChanged().catch { emit(0) }
        val cFlow = doc.collection("customers").snapshots(MetadataChanges.INCLUDE).map { snap ->
            snap.documents.count { it.metadata.hasPendingWrites() }
        }.flowOn(Dispatchers.Default).distinctUntilChanged().catch { emit(0) }
        val iFlow = doc.collection("invoices").orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
            .snapshots(MetadataChanges.INCLUDE).map { snap ->
                snap.documents.count { it.metadata.hasPendingWrites() }
            }.flowOn(Dispatchers.Default).distinctUntilChanged().catch { emit(0) }
        val eFlow = doc.collection("expenses").orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
            .snapshots(MetadataChanges.INCLUDE).map { snap ->
                snap.documents.count { it.metadata.hasPendingWrites() }
            }.flowOn(Dispatchers.Default).distinctUntilChanged().catch { emit(0) }
        val payFlow = doc.collection("payments").orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
            .snapshots(MetadataChanges.INCLUDE).map { snap ->
                snap.documents.count { it.metadata.hasPendingWrites() }
            }.flowOn(Dispatchers.Default).distinctUntilChanged().catch { emit(0) }

        return combine(pFlow, cFlow, iFlow, eFlow, payFlow) { counts ->
            counts.sum()
        }.distinctUntilChanged()
    }

    suspend fun waitForPendingSync(timeoutMs: Long = 8000L): Boolean {
        return try {
            withTimeoutOrNull(timeoutMs) {
                db.waitForPendingWrites().await()
                true
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // ---- Multi-Phone Team Invites & Members ----

    fun observeMyInvites(): Flow<List<StoreInvite>> = flow {
        val uid = requireUserId()
        val path = "store_invites"
        emitAll(
            db.collection("store_invites")
                .whereEqualTo("ownerUid", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(StoreInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeMembers(workspaceUid: String): Flow<List<StoreMember>> = flow {
        val targetUid = resolveWorkspaceUid(workspaceUid)
        val path = "users/$targetUid/members"
        emitAll(
            userDoc(targetUid).collection("members")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(StoreMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName }
                }
                .flowOn(Dispatchers.Default)
                .distinctUntilChanged()
                .logAndRethrow(targetUid, OperationType.LIST, path)
        )
    }

    private fun generateRandomInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString {
            repeat(8) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }

    suspend fun createTeamInvite(
        storeName: String,
        ownerName: String,
        ownerEmail: String
    ): Result<StoreInvite> {
        var path = "store_invites"
        return try {
            val uid = requireUserId()
            val code = generateRandomInviteCode()
            val ref = db.collection("store_invites").document(code)
            path = ref.path
            val cleanStore = storeName.trim().take(80).ifEmpty { "كاشير بلس للدواجن" }
            val cleanOwnerName = ownerName.trim().take(80).ifEmpty { "صاحب المحل" }
            val cleanOwnerEmail = ownerEmail.trim().take(120)

            ref.set(
                mapOf(
                    "ownerUid" to uid,
                    "ownerName" to cleanOwnerName,
                    "ownerEmail" to cleanOwnerEmail,
                    "storeName" to cleanStore,
                    "inviteCode" to code,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                StoreInvite(
                    id = code,
                    ownerUid = uid,
                    ownerName = cleanOwnerName,
                    ownerEmail = cleanOwnerEmail,
                    storeName = cleanStore,
                    inviteCode = code,
                    active = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deactivateInvite(inviteCode: String): Result<Unit> {
        val code = inviteCode.trim().uppercase()
        var path = "store_invites/$code"
        return try {
            requireUserId()
            require(code.isNotEmpty())
            val ref = db.collection("store_invites").document(code)
            path = ref.path
            ref.update(
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinWorkspaceByCode(
        inviteCode: String,
        sellerDisplayName: String
    ): Result<StoreInvite> {
        val code = inviteCode.trim().uppercase().replace(" ", "")
        var path = "store_invites/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9]{6,24}$"))) {
                "كود الدعوة غير صالح. أدخل الكود المكون من أحرف وأرقام."
            }
            val inviteSnap = db.collection("store_invites").document(code)
                .get(Source.SERVER)
                .await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("كود الدعوة غير موجود. تأكد من كتابته بشكل صحيح."))
            }
            val invite = inviteSnap.toObject(StoreInvite::class.java)
                ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات الدعوة."))
            if (!invite.active) {
                return Result.failure(IllegalStateException("تم إيقاف كود الدعوة هذا من صاحب المحل."))
            }
            if (invite.ownerUid == uid) {
                return Result.success(invite)
            }

            val cleanName = sellerDisplayName.trim().take(80)
                .ifEmpty { auth.currentUser?.displayName?.trim().orEmpty().take(80) }
                .ifEmpty { "بائع" }
            val email = auth.currentUser?.email.orEmpty().trim().take(120)
            val memberRef = userDoc(invite.ownerUid).collection("members").document(uid)
            path = memberRef.path

            val existingMember = runCatching { memberRef.get(Source.SERVER).await() }.getOrNull()
            if (existingMember?.exists() == true) {
                // Already registered; verify access
                return Result.success(invite)
            }

            memberRef.set(
                mapOf(
                    "uid" to uid,
                    "displayName" to cleanName,
                    "email" to email,
                    "role" to "SELLER",
                    "inviteCode" to code,
                    "active" to true,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberPermissions(
        workspaceUid: String,
        member: StoreMember
    ): Result<Unit> {
        val targetOwnerUid = resolveWorkspaceUid(workspaceUid)
        var path = "users/$targetOwnerUid/members/${member.uid}"
        return try {
            val uid = requireUserId()
            require(uid == targetOwnerUid) { "تعديل صلاحيات الفريق متاح لصاحب المحل فقط." }
            require(member.uid.isNotBlank() && member.uid != targetOwnerUid) { "بيانات العضو غير صالحة." }
            val safeRole = if (member.role in setOf("MANAGER", "SELLER", "VIEWER")) {
                member.role
            } else {
                "SELLER"
            }
            val ref = userDoc(targetOwnerUid).collection("members").document(member.uid)
            path = ref.path
            ref.update(
                mapOf(
                    "role" to safeRole,
                    "active" to member.active,
                    "canSell" to member.canSell,
                    "canEditInvoices" to member.canEditInvoices,
                    "canManageProducts" to member.canManageProducts,
                    "canManageCustomers" to member.canManageCustomers,
                    "canManageExpenses" to member.canManageExpenses,
                    "canCollectPayments" to member.canCollectPayments,
                    "canViewReports" to member.canViewReports,
                    "requireManagerBiometric" to member.requireManagerBiometric
                )
            ).awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeMember(workspaceUid: String, memberUid: String): Result<Unit> {
        val targetOwnerUid = resolveWorkspaceUid(workspaceUid)
        var path = "users/$targetOwnerUid/members/$memberUid"
        return try {
            requireUserId()
            val ref = userDoc(targetOwnerUid).collection("members").document(memberUid)
            path = ref.path
            ref.delete().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyMembership(workspaceUid: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        if (workspaceUid.isBlank() || workspaceUid == uid) return true
        return try {
            val snap = userDoc(workspaceUid).collection("members").document(uid)
                .get(Source.SERVER)
                .await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Preserve link while offline so cached work is never unexpectedly dropped
            true
        }
    }

    // ---- Store Settings ----

    suspend fun saveSettings(
        settings: StoreSettings,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/settings/store"
        return try {
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            requireUserId()
            val ref = userDoc(uid).collection("settings").document("store")
            path = ref.path
            val storeName = settings.storeName.trim().take(80)
            require(storeName.isNotEmpty()) { "يرجى إدخال اسم المحل." }
            val currency = settings.currency.trim().take(10).ifEmpty { "ج.م" }
            val crateWeight = settings.defaultCrateWeightKg.coerceIn(0.0, 50.0)
            val phone = settings.phone.trim().take(30)

            val existsInCache = settings.createdAt != null ||
                (withTimeoutOrNull(500L) { ref.get(Source.CACHE).await().exists() } == true)
            val exists = if (existsInCache) {
                true
            } else {
                withTimeoutOrNull(1200L) { ref.get().await().exists() } ?: false
            }

            if (exists) {
                ref.update(
                    mapOf(
                        "storeName" to storeName,
                        "phone" to phone,
                        "currency" to currency,
                        "defaultCrateWeightKg" to roundWeight(crateWeight),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedOrOnline()
            } else {
                ref.set(
                    mapOf(
                        "storeName" to storeName,
                        "phone" to phone,
                        "currency" to currency,
                        "defaultCrateWeightKg" to roundWeight(crateWeight),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedOrOnline()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Products ----

    suspend fun saveProduct(
        product: PoultryProduct,
        workspaceOwnerUid: String = ""
    ): Result<String> {
        var path = "users/unknown/products"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val name = product.name.trim().take(80)
            require(name.isNotEmpty()) { "يرجى إدخال اسم الصنف." }

            val col = userDoc(uid).collection("products")
            val isNew = product.id.isBlank()
            val ref = if (isNew) col.document() else col.document(product.id)
            path = ref.path

            val safeRetail = roundMoney(product.retailPricePerKg.coerceIn(0.0, 100000.0))
            val safeWholesale = roundMoney(product.wholesalePricePerKg.coerceIn(0.0, 100000.0))
            val safeCost = roundMoney(product.costPerKg.coerceIn(0.0, 100000.0))
            val safeBirds = product.stockBirds.coerceIn(0L, 1_000_000L)
            val safeKg = roundWeight(product.stockKg.coerceIn(0.0, 10_000_000.0))
            val safeLow = product.lowStockBirds.coerceIn(0L, 1_000_000L)
            val notes = product.notes.trim().take(200)
            val cat = PoultryCategory.fromRaw(product.category).name

            if (isNew) {
                ref.set(
                    mapOf(
                        "name" to name,
                        "category" to cat,
                        "retailPricePerKg" to safeRetail,
                        "wholesalePricePerKg" to safeWholesale,
                        "costPerKg" to safeCost,
                        "stockBirds" to safeBirds,
                        "stockKg" to safeKg,
                        "lowStockBirds" to safeLow,
                        "notes" to notes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedOrOnline()
            } else {
                ref.update(
                    mapOf(
                        "name" to name,
                        "category" to cat,
                        "retailPricePerKg" to safeRetail,
                        "wholesalePricePerKg" to safeWholesale,
                        "costPerKg" to safeCost,
                        "stockBirds" to safeBirds,
                        "stockKg" to safeKg,
                        "lowStockBirds" to safeLow,
                        "notes" to notes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedOrOnline()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(
        productId: String,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/products/$productId"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(productId.isNotBlank())
            val ref = userDoc(uid).collection("products").document(productId)
            path = ref.path
            ref.delete().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkUpdatePrices(
        updates: List<PoultryProduct>,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/products"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            if (updates.isEmpty()) return Result.success(Unit)
            val col = userDoc(uid).collection("products")
            path = col.path
            val batch = db.batch()
            updates.forEach { p ->
                if (p.id.isNotBlank()) {
                    batch.update(
                        col.document(p.id),
                        mapOf(
                            "retailPricePerKg" to roundMoney(p.retailPricePerKg.coerceIn(0.0, 100000.0)),
                            "wholesalePricePerKg" to roundMoney(p.wholesalePricePerKg.coerceIn(0.0, 100000.0)),
                            "costPerKg" to roundMoney(p.costPerKg.coerceIn(0.0, 100000.0)),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStarterProducts(workspaceOwnerUid: String = ""): Result<Unit> {
        var path = "users/unknown/products"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val col = userDoc(uid).collection("products")
            path = col.path
            val batch = db.batch()
            val starters = listOf(
                PoultryProduct(name = "فراخ بيضاء", category = PoultryCategory.WHITE.name, retailPricePerKg = 92.0, wholesalePricePerKg = 84.0, costPerKg = 79.0, stockBirds = 120, stockKg = 264.0, lowStockBirds = 20),
                PoultryProduct(name = "فراخ ساسو", category = PoultryCategory.SASSO.name, retailPricePerKg = 112.0, wholesalePricePerKg = 104.0, costPerKg = 96.0, stockBirds = 60, stockKg = 120.0, lowStockBirds = 15),
                PoultryProduct(name = "فراخ بلدي", category = PoultryCategory.BALADI.name, retailPricePerKg = 128.0, wholesalePricePerKg = 118.0, costPerKg = 108.0, stockBirds = 45, stockKg = 76.5, lowStockBirds = 10),
                PoultryProduct(name = "أمهات بيضاء", category = PoultryCategory.MOTHERS.name, retailPricePerKg = 76.0, wholesalePricePerKg = 68.0, costPerKg = 62.0, stockBirds = 35, stockKg = 122.5, lowStockBirds = 10),
                PoultryProduct(name = "بط مسكوفي", category = PoultryCategory.DUCK.name, retailPricePerKg = 135.0, wholesalePricePerKg = 122.0, costPerKg = 112.0, stockBirds = 20, stockKg = 74.0, lowStockBirds = 6),
                PoultryProduct(name = "كتاكيت بلدي", category = PoultryCategory.CHICKS.name, retailPricePerKg = 45.0, wholesalePricePerKg = 38.0, costPerKg = 32.0, stockBirds = 80, stockKg = 24.0, lowStockBirds = 20)
            )
            starters.forEach { p ->
                val doc = col.document()
                batch.set(
                    doc,
                    mapOf(
                        "name" to p.name,
                        "category" to p.category,
                        "retailPricePerKg" to p.retailPricePerKg,
                        "wholesalePricePerKg" to p.wholesalePricePerKg,
                        "costPerKg" to p.costPerKg,
                        "stockBirds" to p.stockBirds,
                        "stockKg" to p.stockKg,
                        "lowStockBirds" to p.lowStockBirds,
                        "notes" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordIncomingShipment(
        product: PoultryProduct,
        addedBirds: Long,
        addedKg: Double,
        newCostPerKg: Double,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/products/${product.id}"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(addedBirds > 0L || addedKg > 0.0) { "أدخل عدد الطيور أو الوزن الوارد." }
            val ref = userDoc(uid).collection("products").document(product.id)
            path = ref.path
            val safeAddBirds = addedBirds.coerceIn(0L, 500_000L)
            val safeAddKg = roundWeight(addedKg.coerceIn(0.0, 5_000_000.0))
            val safeCost = roundMoney(newCostPerKg.coerceIn(0.0, 100000.0))
            ref.update(
                mapOf(
                    "stockBirds" to FieldValue.increment(safeAddBirds),
                    "stockKg" to FieldValue.increment(safeAddKg),
                    "costPerKg" to safeCost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMortality(
        product: PoultryProduct,
        deadBirds: Long,
        deadKg: Double,
        notes: String,
        workspaceOwnerUid: String = "",
        sellerName: String = ""
    ): Result<Unit> {
        var path = "users/unknown/expenses"
        return try {
            val actorUid = requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(deadBirds > 0L || deadKg > 0.0) { "أدخل عدد أو وزن النافق." }
            val batch = db.batch()
            val productRef = userDoc(uid).collection("products").document(product.id)
            val expenseRef = userDoc(uid).collection("expenses").document()
            path = expenseRef.path

            val safeDeadBirds = deadBirds.coerceIn(0L, 100_000L)
            val safeDeadKg = roundWeight(deadKg.coerceIn(0.0, 500_000.0))
            val lossAmount = roundMoney(safeDeadKg * product.costPerKg)

            batch.update(
                productRef,
                mapOf(
                    "stockBirds" to FieldValue.increment(-safeDeadBirds),
                    "stockKg" to FieldValue.increment(-safeDeadKg),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                expenseRef,
                mapOf(
                    "title" to "نافق: ${product.name}",
                    "category" to ExpenseCategory.MORTALITY.name,
                    "amount" to lossAmount,
                    "mortalityBirds" to safeDeadBirds,
                    "mortalityKg" to safeDeadKg,
                    "sellerUid" to actorUid,
                    "sellerName" to sellerName.trim().take(80),
                    "notes" to notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Customers & Suppliers ----

    suspend fun saveCustomer(
        customer: Customer,
        workspaceOwnerUid: String = ""
    ): Result<String> {
        var path = "users/unknown/customers"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val name = customer.name.trim().take(80)
            require(name.isNotEmpty()) { "يرجى إدخال اسم العميل أو التاجر أو المورد." }
            val col = userDoc(uid).collection("customers")
            val isNew = customer.id.isBlank()
            val ref = if (isNew) col.document() else col.document(customer.id)
            path = ref.path
            val type = CustomerType.fromRaw(customer.customerType).name
            val phone = customer.phone.trim().take(30)
            val notes = customer.notes.trim().take(300)

            if (isNew) {
                ref.set(
                    mapOf(
                        "name" to name,
                        "phone" to phone,
                        "customerType" to type,
                        "debtBalance" to roundMoney(customer.debtBalance.coerceIn(-100_000_000.0, 100_000_000.0)),
                        "totalPurchases" to roundMoney(customer.totalPurchases.coerceIn(0.0, 100_000_000.0)),
                        "notes" to notes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedOrOnline()
            } else {
                ref.update(
                    mapOf(
                        "name" to name,
                        "phone" to phone,
                        "customerType" to type,
                        "debtBalance" to roundMoney(customer.debtBalance.coerceIn(-100_000_000.0, 100_000_000.0)),
                        "notes" to notes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedOrOnline()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(
        customerId: String,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/customers/$customerId"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(customerId.isNotBlank())
            val ref = userDoc(uid).collection("customers").document(customerId)
            path = ref.path
            ref.delete().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomersBatch(
        customerIds: List<String>,
        workspaceOwnerUid: String = ""
    ): Result<Int> {
        val cleanIds = customerIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(0)
        var path = "users/unknown/customers"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val col = userDoc(uid).collection("customers")
            path = col.path
            cleanIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(col.document(id)) }
                batch.commit().awaitQueuedOrOnline()
            }
            Result.success(cleanIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun mergeDuplicateCustomers(
        primary: Customer,
        duplicates: List<Customer>,
        workspaceOwnerUid: String = ""
    ): Result<Int> {
        val validDups = duplicates.filter { it.id.isNotBlank() && it.id != primary.id }.distinctBy { it.id }
        if (primary.id.isBlank() || validDups.isEmpty()) {
            return Result.failure(IllegalArgumentException("يرجى اختيار حساب أساسي وحساب مكرر واحد على الأقل."))
        }
        var path = "users/unknown/customers/${primary.id}"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val col = userDoc(uid).collection("customers")
            val primaryRef = col.document(primary.id)
            path = primaryRef.path

            val mergedDebt = roundMoney(
                (primary.debtBalance + validDups.sumOf { it.debtBalance })
                    .coerceIn(-100_000_000.0, 100_000_000.0)
            )
            val mergedPurchases = roundMoney(
                (primary.totalPurchases + validDups.sumOf { it.totalPurchases })
                    .coerceIn(0.0, 100_000_000.0)
            )
            val mergedPhone = primary.phone.trim()
                .ifBlank { validDups.firstNotNullOfOrNull { d -> d.phone.trim().takeIf { it.isNotBlank() } }.orEmpty() }
                .take(30)
            val extraNotes = validDups.mapNotNull { d -> d.notes.trim().takeIf { it.isNotBlank() } }.distinct()
            val dupNames = validDups.joinToString("، ") { it.name.trim() }
            val mergedNotes = buildString {
                if (primary.notes.isNotBlank()) append(primary.notes.trim())
                if (extraNotes.isNotEmpty()) {
                    if (isNotEmpty()) append(" | ")
                    append(extraNotes.joinToString(" | "))
                }
                if (isNotEmpty()) append(" | ")
                append("دمج (${validDups.size}): $dupNames")
            }.take(300)

            // Split updates to satisfy firestore.rules field-group update constraints
            val balancesBatch = db.batch()
            balancesBatch.update(
                primaryRef,
                mapOf(
                    "debtBalance" to mergedDebt,
                    "totalPurchases" to mergedPurchases,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            balancesBatch.commit().awaitQueuedOrOnline()

            val profileAndDeleteBatch = db.batch()
            profileAndDeleteBatch.update(
                primaryRef,
                mapOf(
                    "name" to primary.name.trim().take(80),
                    "phone" to mergedPhone,
                    "customerType" to CustomerType.fromRaw(primary.customerType).name,
                    "notes" to mergedNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            validDups.forEach { dup ->
                profileAndDeleteBatch.delete(col.document(dup.id))
            }
            profileAndDeleteBatch.commit().awaitQueuedOrOnline()

            Result.success(validDups.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCustomerPayment(
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        notes: String,
        paymentKind: PaymentKind = if (customer.typeEnum() == CustomerType.SUPPLIER || customer.debtBalance < 0.0) {
            PaymentKind.SUPPLIER_PAYOUT
        } else {
            PaymentKind.COLLECTION
        },
        workspaceOwnerUid: String = "",
        sellerName: String = ""
    ): Result<Unit> {
        var path = "users/unknown/payments"
        return try {
            val actorUid = requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val safeAmount = roundMoney(amount)
            require(safeAmount > 0.0) { "أدخل مبلغاً أكبر من صفر." }
            val safeMethod = if (method == PaymentMethod.TRANSFER) PaymentMethod.TRANSFER else PaymentMethod.CASH
            val deltaDebt = if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) {
                safeAmount // moves negative balance toward 0 ("له عندنا" decreases)
            } else {
                -safeAmount // reduces positive debt owed to store
            }

            val batch = db.batch()
            val customerRef = userDoc(uid).collection("customers").document(customer.id)
            val paymentRef = userDoc(uid).collection("payments").document()
            path = paymentRef.path

            batch.update(
                customerRef,
                mapOf(
                    "debtBalance" to FieldValue.increment(deltaDebt),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                paymentRef,
                mapOf(
                    "customerId" to customer.id,
                    "customerName" to customer.name.take(80),
                    "amount" to safeAmount,
                    "paymentMethod" to safeMethod.name,
                    "paymentKind" to paymentKind.name,
                    "sellerUid" to actorUid,
                    "sellerName" to sellerName.trim().take(80),
                    "notes" to notes.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomerPayment(
        original: CustomerPayment,
        newAmount: Double,
        newMethod: PaymentMethod,
        newKind: PaymentKind,
        newNotes: String,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/payments/${original.id}"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(original.id.isNotBlank()) { "معرّف السند غير صالح." }
            val safeAmount = roundMoney(newAmount)
            require(safeAmount > 0.0) { "أدخل مبلغاً أكبر من صفر." }
            val safeMethod = if (newMethod == PaymentMethod.TRANSFER) PaymentMethod.TRANSFER else PaymentMethod.CASH
            val oldDelta = if (original.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT) original.amount else -original.amount
            val newDelta = if (newKind == PaymentKind.SUPPLIER_PAYOUT) safeAmount else -safeAmount
            val netDelta = roundMoney(newDelta - oldDelta)

            val batch = db.batch()
            val paymentRef = userDoc(uid).collection("payments").document(original.id)
            path = paymentRef.path
            batch.update(
                paymentRef,
                mapOf(
                    "amount" to safeAmount,
                    "paymentMethod" to safeMethod.name,
                    "paymentKind" to newKind.name,
                    "notes" to newNotes.trim().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (original.customerId.isNotBlank() && kotlin.math.abs(netDelta) > 0.0001) {
                val customerRef = userDoc(uid).collection("customers").document(original.customerId)
                batch.update(
                    customerRef,
                    mapOf(
                        "debtBalance" to FieldValue.increment(netDelta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Invoices (Atomic Sale or Purchase Checkout) ----

    suspend fun createInvoice(
        invoiceNumber: String,
        invoiceKind: InvoiceKind,
        saleType: SaleType,
        customer: Customer?,
        paymentMethod: PaymentMethod,
        cartItems: List<CartItem>,
        productsSnapshot: List<PoultryProduct>,
        discount: Double,
        paidAmount: Double,
        notes: String,
        workspaceOwnerUid: String = "",
        sellerName: String = ""
    ): Result<Invoice> {
        var path = "users/unknown/invoices"
        return try {
            val actorUid = requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(cartItems.isNotEmpty() && cartItems.size <= 50) { "السلة يجب أن تحتوي على صنف واحد على الأقل." }

            val cleanSellerName = sellerName.trim().take(80)
            val lineItems = cartItems.map { it.toInvoiceLineItem() }
            val totalBirds = lineItems.sumOf { it.birdCount }
            val totalGrossKg = roundWeight(lineItems.sumOf { it.grossWeightKg })
            val totalTareKg = roundWeight(lineItems.sumOf { it.tareWeightKg })
            val totalNetKg = roundWeight(lineItems.sumOf { it.netWeightKg })
            val subtotal = roundMoney(lineItems.sumOf { it.lineTotal })
            val safeDiscount = roundMoney(discount.coerceIn(0.0, subtotal))
            val totalAmount = roundMoney((subtotal - safeDiscount).coerceAtLeast(0.0))

            val hasCustomer = customer != null && customer.id.isNotBlank()
            val previousDebt = roundMoney((customer?.debtBalance ?: 0.0).coerceIn(-100_000_000.0, 100_000_000.0))
            val payableOldBalance = if (invoiceKind == InvoiceKind.PURCHASE) {
                roundMoney((-previousDebt).coerceAtLeast(0.0))
            } else {
                roundMoney(previousDebt.coerceAtLeast(0.0))
            }
            val maxPayable = if (hasCustomer) roundMoney(totalAmount + payableOldBalance) else totalAmount
            val safeTotalCollected = roundMoney(paidAmount.coerceIn(0.0, maxPayable))
            val safePaid = roundMoney(safeTotalCollected.coerceAtMost(totalAmount))
            val remaining = roundMoney((totalAmount - safePaid).coerceAtLeast(0.0))
            require(!(invoiceKind == InvoiceKind.SALE && !hasCustomer && (paymentMethod == PaymentMethod.CREDIT || remaining > 0.009))) {
                "لا يمكن استكمال فاتورة بيع أجل دون اختيار عميل حقيقي."
            }
            val oldDebtPaid = if (hasCustomer) roundMoney((safeTotalCollected - safePaid).coerceIn(0.0, payableOldBalance)) else 0.0
            val estimatedCost = if (invoiceKind == InvoiceKind.PURCHASE) totalAmount else roundMoney(lineItems.sumOf { it.netWeightKg * it.costPerKg })

            val defaultPartyName = when {
                invoiceKind == InvoiceKind.PURCHASE -> "مورد نقدي"
                saleType == SaleType.WHOLESALE -> "تاجر نقدي"
                else -> "عميل نقدي"
            }
            val customerName = (customer?.name ?: defaultPartyName).take(80)
            val safeNotes = notes.trim().take(300)

            val invoiceRef = userDoc(uid).collection("invoices").document()
            path = invoiceRef.path
            val batch = db.batch()

            val payload = mutableMapOf<String, Any>(
                "invoiceNumber" to invoiceNumber.take(40),
                "invoiceKind" to invoiceKind.name,
                "saleType" to saleType.name,
                "customerName" to customerName,
                "paymentMethod" to paymentMethod.name,
                "status" to InvoiceStatus.COMPLETED.name,
                "items" to lineItems.map { it.toMap() },
                "totalBirds" to totalBirds,
                "totalGrossKg" to totalGrossKg,
                "totalTareKg" to totalTareKg,
                "totalNetKg" to totalNetKg,
                "subtotal" to subtotal,
                "discount" to safeDiscount,
                "totalAmount" to totalAmount,
                "paidAmount" to safePaid,
                "remainingAmount" to remaining,
                "previousDebt" to previousDebt,
                "oldDebtPaid" to oldDebtPaid,
                "estimatedCost" to estimatedCost,
                "sellerUid" to actorUid,
                "sellerName" to cleanSellerName,
                "notes" to safeNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (hasCustomer) {
                payload["customerId"] = customer!!.id
            }

            batch.set(invoiceRef, payload)

            // Atomic stock updates per product
            val productMap = productsSnapshot.associateBy { it.id }
            val birdsDeltaByProduct = mutableMapOf<String, Long>()
            val kgDeltaByProduct = mutableMapOf<String, Double>()
            val latestPurchasePriceByProduct = mutableMapOf<String, Double>()
            lineItems.forEach { item ->
                if (item.productId.isNotBlank() && productMap.containsKey(item.productId)) {
                    birdsDeltaByProduct[item.productId] = (birdsDeltaByProduct[item.productId] ?: 0L) + item.birdCount
                    kgDeltaByProduct[item.productId] = (kgDeltaByProduct[item.productId] ?: 0.0) + item.netWeightKg
                    if (invoiceKind == InvoiceKind.PURCHASE && item.pricePerKg > 0.0) {
                        latestPurchasePriceByProduct[item.productId] = item.pricePerKg
                    }
                }
            }
            birdsDeltaByProduct.forEach { (prodId, birds) ->
                val kg = roundWeight(kgDeltaByProduct[prodId] ?: 0.0)
                val sign = if (invoiceKind == InvoiceKind.PURCHASE) 1L else -1L
                val updateMap = mutableMapOf<String, Any>(
                    "stockBirds" to FieldValue.increment(sign * birds),
                    "stockKg" to FieldValue.increment(sign * kg),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                latestPurchasePriceByProduct[prodId]?.let { newCost ->
                    updateMap["costPerKg"] = roundMoney(newCost.coerceIn(0.0, 100000.0))
                }
                batch.update(
                    userDoc(uid).collection("products").document(prodId),
                    updateMap
                )
            }

            // Atomic customer / supplier ledger update
            if (hasCustomer) {
                val safeCustomer = customer!!
                val debtDelta = if (invoiceKind == InvoiceKind.PURCHASE) {
                    roundMoney(oldDebtPaid - remaining)
                } else {
                    roundMoney(remaining - oldDebtPaid)
                }
                batch.update(
                    userDoc(uid).collection("customers").document(safeCustomer.id),
                    mapOf(
                        "debtBalance" to FieldValue.increment(debtDelta),
                        "totalPurchases" to FieldValue.increment(totalAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (oldDebtPaid > 0.0) {
                    val ledgerMethod = if (paymentMethod == PaymentMethod.TRANSFER) PaymentMethod.TRANSFER.name else PaymentMethod.CASH.name
                    val payKind = if (invoiceKind == InvoiceKind.PURCHASE) PaymentKind.SUPPLIER_PAYOUT else PaymentKind.COLLECTION
                    val payRef = userDoc(uid).collection("payments").document()
                    batch.set(
                        payRef,
                        mapOf(
                            "customerId" to safeCustomer.id,
                            "customerName" to customerName,
                            "amount" to oldDebtPaid,
                            "paymentMethod" to ledgerMethod,
                            "paymentKind" to payKind.name,
                            "sellerUid" to actorUid,
                            "sellerName" to cleanSellerName,
                            "notes" to "سداد من الرصيد القديم مع فاتورة ${invoiceNumber.take(40)}".take(200),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().awaitQueuedOrOnline()

            val savedInvoice = Invoice(
                id = invoiceRef.id,
                invoiceNumber = invoiceNumber,
                invoiceKind = invoiceKind.name,
                saleType = saleType.name,
                customerId = customer?.id.orEmpty(),
                customerName = customerName,
                paymentMethod = paymentMethod.name,
                status = InvoiceStatus.COMPLETED.name,
                items = lineItems,
                totalBirds = totalBirds,
                totalGrossKg = totalGrossKg,
                totalTareKg = totalTareKg,
                totalNetKg = totalNetKg,
                subtotal = subtotal,
                discount = safeDiscount,
                totalAmount = totalAmount,
                paidAmount = safePaid,
                remainingAmount = remaining,
                previousDebt = previousDebt,
                oldDebtPaid = oldDebtPaid,
                estimatedCost = estimatedCost,
                sellerUid = actorUid,
                sellerName = cleanSellerName,
                notes = safeNotes
            )
            Result.success(savedInvoice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun voidInvoice(
        invoice: Invoice,
        productsSnapshot: List<PoultryProduct>,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/invoices/${invoice.id}"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(invoice.statusEnum() == InvoiceStatus.COMPLETED) { "الفاتورة ملغاة بالفعل." }
            val batch = db.batch()
            val invRef = userDoc(uid).collection("invoices").document(invoice.id)
            path = invRef.path
            batch.update(
                invRef,
                mapOf(
                    "status" to InvoiceStatus.VOIDED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val isPurchase = invoice.invoiceKindEnum() == InvoiceKind.PURCHASE
            val productMap = productsSnapshot.associateBy { it.id }
            val sign = if (isPurchase) -1L else 1L
            invoice.items.forEach { item ->
                val prod = productMap[item.productId] ?: return@forEach
                batch.update(
                    userDoc(uid).collection("products").document(prod.id),
                    mapOf(
                        "stockBirds" to FieldValue.increment(sign * item.birdCount),
                        "stockKg" to FieldValue.increment(sign * roundWeight(item.netWeightKg)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (invoice.customerId.isNotBlank()) {
                val debtRevert = if (isPurchase) invoice.remainingAmount else -invoice.remainingAmount
                batch.update(
                    userDoc(uid).collection("customers").document(invoice.customerId),
                    mapOf(
                        "debtBalance" to FieldValue.increment(roundMoney(debtRevert)),
                        "totalPurchases" to FieldValue.increment(-roundMoney(invoice.totalAmount)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInvoice(
        original: Invoice,
        updatedItems: List<InvoiceLineItem>,
        paymentMethod: PaymentMethod,
        discount: Double,
        paidAmount: Double,
        notes: String,
        productsSnapshot: List<PoultryProduct>,
        workspaceOwnerUid: String = ""
    ): Result<Invoice> {
        var path = "users/unknown/invoices/${original.id}"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(original.id.isNotBlank()) { "معرّف الفاتورة غير صالح." }
            require(original.statusEnum() == InvoiceStatus.COMPLETED) { "لا يمكن تعديل فاتورة ملغاة." }
            require(updatedItems.isNotEmpty() && updatedItems.size <= 50) { "يجب أن تحتوي الفاتورة على صنف واحد على الأقل." }

            val isPurchase = original.invoiceKindEnum() == InvoiceKind.PURCHASE
            val cleanItems = updatedItems.map { item ->
                val safeBirds = item.birdCount.coerceIn(0L, 1_000_000L)
                val safeNet = roundWeight(item.netWeightKg.coerceIn(0.0, 1_000_000.0))
                val safeTare = roundWeight(item.tareWeightKg.coerceIn(0.0, 1_000_000.0))
                val safeGross = roundWeight(maxOf(item.grossWeightKg, safeNet + safeTare).coerceIn(0.0, 1_000_000.0))
                val safePrice = roundMoney(item.pricePerKg.coerceIn(0.0, 100_000.0))
                item.copy(
                    birdCount = safeBirds,
                    grossWeightKg = safeGross,
                    tareWeightKg = safeTare,
                    netWeightKg = safeNet,
                    pricePerKg = safePrice,
                    lineTotal = roundMoney(safeNet * safePrice)
                )
            }

            val totalBirds = cleanItems.sumOf { it.birdCount }
            val totalGrossKg = roundWeight(cleanItems.sumOf { it.grossWeightKg })
            val totalTareKg = roundWeight(cleanItems.sumOf { it.tareWeightKg })
            val totalNetKg = roundWeight(cleanItems.sumOf { it.netWeightKg })
            val subtotal = roundMoney(cleanItems.sumOf { it.lineTotal })
            val safeDiscount = roundMoney(discount.coerceIn(0.0, subtotal))
            val totalAmount = roundMoney((subtotal - safeDiscount).coerceAtLeast(0.0))
            val safePaid = roundMoney(paidAmount.coerceIn(0.0, totalAmount))
            val remaining = roundMoney((totalAmount - safePaid).coerceAtLeast(0.0))
            require(!(!isPurchase && original.customerId.isBlank() && (paymentMethod == PaymentMethod.CREDIT || remaining > 0.009))) {
                "لا يمكن تحويل فاتورة بدون عميل حقيقي إلى بيع أجل."
            }
            val estimatedCost = if (isPurchase) {
                totalAmount
            } else {
                roundMoney(cleanItems.sumOf { it.netWeightKg * it.costPerKg })
            }
            val safeNotes = notes.trim().take(300)

            val invRef = userDoc(uid).collection("invoices").document(original.id)
            path = invRef.path
            val batch = db.batch()
            batch.update(
                invRef,
                mapOf(
                    "paymentMethod" to paymentMethod.name,
                    "items" to cleanItems.map { it.toMap() },
                    "totalBirds" to totalBirds,
                    "totalGrossKg" to totalGrossKg,
                    "totalTareKg" to totalTareKg,
                    "totalNetKg" to totalNetKg,
                    "subtotal" to subtotal,
                    "discount" to safeDiscount,
                    "totalAmount" to totalAmount,
                    "paidAmount" to safePaid,
                    "remainingAmount" to remaining,
                    "estimatedCost" to estimatedCost,
                    "notes" to safeNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Reconcile customer / supplier balance & total purchases deltas
            if (original.customerId.isNotBlank()) {
                val remainingDelta = roundMoney(remaining - original.remainingAmount)
                val debtDelta = if (isPurchase) -remainingDelta else remainingDelta
                val totalDelta = roundMoney(totalAmount - original.totalAmount)
                if (debtDelta != 0.0 || totalDelta != 0.0) {
                    batch.update(
                        userDoc(uid).collection("customers").document(original.customerId),
                        mapOf(
                            "debtBalance" to FieldValue.increment(debtDelta),
                            "totalPurchases" to FieldValue.increment(totalDelta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // Reconcile product stock deltas for matching products
            val productMap = productsSnapshot.associateBy { it.id }
            val oldBirdsByProd = original.items.filter { it.productId.isNotBlank() }
                .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.birdCount } }
            val newBirdsByProd = cleanItems.filter { it.productId.isNotBlank() }
                .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.birdCount } }
            val oldKgByProd = original.items.filter { it.productId.isNotBlank() }
                .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.netWeightKg } }
            val newKgByProd = cleanItems.filter { it.productId.isNotBlank() }
                .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.netWeightKg } }

            val allProdIds = (oldBirdsByProd.keys + newBirdsByProd.keys).intersect(productMap.keys)
            val sign = if (isPurchase) 1L else -1L
            allProdIds.forEach { prodId ->
                val birdsDiff = (newBirdsByProd[prodId] ?: 0L) - (oldBirdsByProd[prodId] ?: 0L)
                val kgDiff = roundWeight((newKgByProd[prodId] ?: 0.0) - (oldKgByProd[prodId] ?: 0.0))
                if (birdsDiff != 0L || kgDiff != 0.0) {
                    batch.update(
                        userDoc(uid).collection("products").document(prodId),
                        mapOf(
                            "stockBirds" to FieldValue.increment(sign * birdsDiff),
                            "stockKg" to FieldValue.increment(sign * kgDiff),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().awaitQueuedOrOnline()

            Result.success(
                original.copy(
                    paymentMethod = paymentMethod.name,
                    items = cleanItems,
                    totalBirds = totalBirds,
                    totalGrossKg = totalGrossKg,
                    totalTareKg = totalTareKg,
                    totalNetKg = totalNetKg,
                    subtotal = subtotal,
                    discount = safeDiscount,
                    totalAmount = totalAmount,
                    paidAmount = safePaid,
                    remainingAmount = remaining,
                    estimatedCost = estimatedCost,
                    notes = safeNotes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Expenses ----

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        notes: String,
        workspaceOwnerUid: String = "",
        sellerName: String = ""
    ): Result<Unit> {
        var path = "users/unknown/expenses"
        return try {
            val actorUid = requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال بيان المصروف." }
            val safeAmount = roundMoney(amount.coerceIn(0.0, 100_000_000.0))
            val ref = userDoc(uid).collection("expenses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "amount" to safeAmount,
                    "mortalityBirds" to 0L,
                    "mortalityKg" to 0.0,
                    "sellerUid" to actorUid,
                    "sellerName" to sellerName.trim().take(80),
                    "notes" to notes.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateExpense(
        expenseId: String,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        notes: String,
        mortalityBirds: Long = 0L,
        mortalityKg: Double = 0.0,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/expenses/$expenseId"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(expenseId.isNotBlank())
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال بيان السند أو المصروف." }
            val safeAmount = roundMoney(amount.coerceIn(0.0, 100_000_000.0))
            val ref = userDoc(uid).collection("expenses").document(expenseId)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "amount" to safeAmount,
                    "mortalityBirds" to mortalityBirds.coerceIn(0L, 1_000_000L),
                    "mortalityKg" to roundWeight(mortalityKg.coerceIn(0.0, 1_000_000.0)),
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(
        expenseId: String,
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/expenses/$expenseId"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            require(expenseId.isNotBlank())
            val ref = userDoc(uid).collection("expenses").document(expenseId)
            path = ref.path
            ref.delete().awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Backup Logs ----

    suspend fun logBackupEvent(
        channel: BackupChannel,
        status: BackupStatus,
        triggerEvent: String,
        summary: String,
        errorMessage: String = "",
        workspaceOwnerUid: String = ""
    ): Result<Unit> {
        var path = "users/unknown/backup_logs"
        return try {
            requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            val ref = userDoc(uid).collection("backup_logs").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "channel" to channel.name,
                "status" to status.name,
                "triggerEvent" to triggerEvent.trim().take(80).ifEmpty { "نسخ تلقائي" },
                "summary" to summary.trim().take(250).ifEmpty { "تمت عملية النسخ" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (errorMessage.isNotBlank()) {
                payload["errorMessage"] = errorMessage.trim().take(300)
            }
            ref.set(payload).awaitQueuedOrOnline()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Full JSON / Excel Backup Restore ----

    suspend fun restoreFromBackupJson(
        jsonContent: String,
        workspaceOwnerUid: String = ""
    ): Result<Int> {
        var path = "users/unknown"
        return try {
            val actorUid = requireUserId()
            val uid = resolveWorkspaceUid(workspaceOwnerUid)
            path = "users/$uid"
            val root = JSONObject(jsonContent)
            var restoredCount = 0

            if (uid == actorUid) {
                root.optJSONObject("store")?.let { storeJson ->
                    val ref = userDoc(uid).collection("settings").document("store")
                    val existsInCache = withTimeoutOrNull(500L) { ref.get(Source.CACHE).await().exists() } == true
                    val exists = if (existsInCache) true else withTimeoutOrNull(1200L) { ref.get().await().exists() } ?: false
                    val base = mapOf(
                        "storeName" to storeJson.optString("storeName", "كاشير بلس للدواجن").ifBlank { "كاشير بلس للدواجن" }.take(80),
                        "phone" to storeJson.optString("phone", "").take(30),
                        "currency" to storeJson.optString("currency", "ج.م").ifBlank { "ج.م" }.take(10),
                        "defaultCrateWeightKg" to roundWeight(storeJson.optDouble("defaultCrateWeightKg", 5.5).coerceIn(0.0, 50.0)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (exists) ref.update(base).awaitQueuedOrOnline()
                    else ref.set(base + ("createdAt" to FieldValue.serverTimestamp())).awaitQueuedOrOnline()
                }
            }

            // Look up existing IDs & names so Excel restores (which lack IDs) update instead of duplicating
            // and existing documents use compliant update() instead of failing createdAt rules.
            val existingProductIds = hashSetOf<String>()
            val existingProductByName = hashMapOf<String, String>()
            runCatching {
                val snap = withTimeoutOrNull(1200L) { userDoc(uid).collection("products").get().await() }
                    ?: withTimeoutOrNull(500L) { userDoc(uid).collection("products").get(Source.CACHE).await() }
                snap?.documents?.forEach { d ->
                    existingProductIds.add(d.id)
                    val n = d.getString("name")?.trim()?.lowercase().orEmpty()
                    if (n.isNotBlank()) existingProductByName.putIfAbsent(n, d.id)
                }
            }

            val existingCustomerIds = hashSetOf<String>()
            val existingCustomerByName = hashMapOf<String, String>()
            runCatching {
                val snap = withTimeoutOrNull(1200L) { userDoc(uid).collection("customers").get().await() }
                    ?: withTimeoutOrNull(500L) { userDoc(uid).collection("customers").get(Source.CACHE).await() }
                snap?.documents?.forEach { d ->
                    existingCustomerIds.add(d.id)
                    val n = d.getString("name")?.trim()?.lowercase().orEmpty()
                    if (n.isNotBlank()) existingCustomerByName.putIfAbsent(n, d.id)
                }
            }

            val resolvedProductIdsByName = hashMapOf<String, String>()
            val resolvedCustomerIdsByName = hashMapOf<String, String>()
            resolvedProductIdsByName.putAll(existingProductByName)
            resolvedCustomerIdsByName.putAll(existingCustomerByName)

            val batch = db.batch()
            val pendingBalanceUpdates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            val productsArr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until productsArr.length().coerceAtMost(120)) {
                val obj = productsArr.getJSONObject(i)
                val pName = obj.optString("name", "صنف").trim().ifBlank { "صنف" }.take(80)
                val rawId = obj.optString("id").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                val matchedId = rawId ?: existingProductByName[pName.lowercase()]
                val ref = if (matchedId != null) userDoc(uid).collection("products").document(matchedId)
                else userDoc(uid).collection("products").document()
                val alreadyExists = matchedId != null && existingProductIds.contains(matchedId)
                resolvedProductIdsByName[pName.lowercase()] = ref.id

                val fields = mapOf(
                    "name" to pName,
                    "category" to PoultryCategory.fromRaw(obj.optString("category")).name,
                    "retailPricePerKg" to roundMoney(obj.optDouble("retailPricePerKg", 0.0).coerceIn(0.0, 100000.0)),
                    "wholesalePricePerKg" to roundMoney(obj.optDouble("wholesalePricePerKg", 0.0).coerceIn(0.0, 100000.0)),
                    "costPerKg" to roundMoney(obj.optDouble("costPerKg", 0.0).coerceIn(0.0, 100000.0)),
                    "stockBirds" to obj.optLong("stockBirds", 0L).coerceIn(-100000L, 1000000L),
                    "stockKg" to roundWeight(obj.optDouble("stockKg", 0.0).coerceIn(-1000000.0, 10000000.0)),
                    "lowStockBirds" to obj.optLong("lowStockBirds", 10L).coerceIn(0L, 1000000L),
                    "notes" to obj.optString("notes", "").take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (alreadyExists) {
                    batch.update(ref, fields)
                } else {
                    batch.set(ref, fields + ("createdAt" to FieldValue.serverTimestamp()))
                }
                restoredCount++
            }

            val customersArr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until customersArr.length().coerceAtMost(150)) {
                val obj = customersArr.getJSONObject(i)
                val cName = obj.optString("name", "عميل").trim().ifBlank { "عميل" }.take(80)
                val rawId = obj.optString("id").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                val matchedId = rawId ?: existingCustomerByName[cName.lowercase()]
                val ref = if (matchedId != null) userDoc(uid).collection("customers").document(matchedId)
                else userDoc(uid).collection("customers").document()
                val alreadyExists = matchedId != null && existingCustomerIds.contains(matchedId)
                resolvedCustomerIdsByName[cName.lowercase()] = ref.id

                val debtVal = roundMoney(obj.optDouble("debtBalance", 0.0).coerceIn(-100_000_000.0, 100_000_000.0))
                val totalPurchVal = roundMoney(obj.optDouble("totalPurchases", 0.0).coerceIn(0.0, 100_000_000.0))
                val infoFields = mapOf(
                    "name" to cName,
                    "phone" to obj.optString("phone", "").take(30),
                    "customerType" to CustomerType.fromRaw(obj.optString("customerType")).name,
                    "notes" to obj.optString("notes", "").take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (alreadyExists) {
                    batch.update(ref, infoFields)
                    pendingBalanceUpdates.add(
                        ref to mapOf(
                            "debtBalance" to debtVal,
                            "totalPurchases" to totalPurchVal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        ref,
                        infoFields + mapOf(
                            "debtBalance" to debtVal,
                            "totalPurchases" to totalPurchVal,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                restoredCount++
            }

            if (restoredCount > 0) {
                batch.commit().awaitQueuedOrOnline()
            }

            if (pendingBalanceUpdates.isNotEmpty()) {
                val balBatch = db.batch()
                pendingBalanceUpdates.forEach { (ref, balFields) ->
                    balBatch.update(ref, balFields)
                }
                runCatching { balBatch.commit().awaitQueuedOrOnline() }
            }

            // Best-effort restore for invoices, expenses, and payments (separate batches so rule edge cases never fail main restore)
            val existingInvoiceNumbers = hashSetOf<String>()
            val existingInvoiceIds = hashSetOf<String>()
            runCatching {
                val snap = withTimeoutOrNull(1200L) { userDoc(uid).collection("invoices").limit(250).get().await() }
                    ?: withTimeoutOrNull(500L) { userDoc(uid).collection("invoices").limit(250).get(Source.CACHE).await() }
                snap?.documents?.forEach { d ->
                    existingInvoiceIds.add(d.id)
                    d.getString("invoiceNumber")?.trim()?.takeIf { it.isNotBlank() }?.let { existingInvoiceNumbers.add(it) }
                }
            }

            val invoicesArr = root.optJSONArray("invoices") ?: JSONArray()
            if (invoicesArr.length() > 0) {
                runCatching {
                    val invBatch = db.batch()
                    var invOps = 0
                    for (i in 0 until invoicesArr.length().coerceAtMost(150)) {
                        val o = invoicesArr.getJSONObject(i)
                        val invNum = o.optString("invoiceNumber").trim().take(40)
                        val rawId = o.optString("id").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                        if (invNum.isBlank() || existingInvoiceNumbers.contains(invNum)) continue
                        if (rawId != null && existingInvoiceIds.contains(rawId)) continue
                        if (InvoiceStatus.fromRaw(o.optString("status")) != InvoiceStatus.COMPLETED) continue
                        val itemsArr = o.optJSONArray("items") ?: JSONArray()
                        val itemMaps = mutableListOf<Map<String, Any>>()
                        for (j in 0 until itemsArr.length().coerceAtMost(50)) {
                            val io = itemsArr.getJSONObject(j)
                            val pName = io.optString("productName").trim()
                            if (pName.isBlank()) continue
                            val pId = io.optString("productId").trim().ifBlank {
                                resolvedProductIdsByName[pName.lowercase()].orEmpty()
                            }
                            itemMaps.add(
                                InvoiceLineItem(
                                    productId = pId,
                                    productName = pName,
                                    birdCount = io.optLong("birdCount", 0L).coerceAtLeast(0L),
                                    crateCount = io.optLong("crateCount", 0L).coerceAtLeast(0L),
                                    tarePerCrateKg = roundWeight(io.optDouble("tarePerCrateKg", 0.0).coerceAtLeast(0.0)),
                                    grossWeightKg = roundWeight(io.optDouble("grossWeightKg", 0.0).coerceAtLeast(0.0)),
                                    tareWeightKg = roundWeight(io.optDouble("tareWeightKg", 0.0).coerceAtLeast(0.0)),
                                    netWeightKg = roundWeight(io.optDouble("netWeightKg", 0.0).coerceAtLeast(0.0)),
                                    pricePerKg = roundMoney(io.optDouble("pricePerKg", 0.0).coerceAtLeast(0.0)),
                                    costPerKg = roundMoney(io.optDouble("costPerKg", 0.0).coerceAtLeast(0.0)),
                                    lineTotal = roundMoney(io.optDouble("lineTotal", 0.0).coerceAtLeast(0.0))
                                ).toMap()
                            )
                        }
                        if (itemMaps.isEmpty()) continue
                        val custName = o.optString("customerName", "عميل نقدي").trim().ifBlank { "عميل نقدي" }.take(80)
                        val custId = o.optString("customerId").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                            ?: resolvedCustomerIdsByName[custName.lowercase()].orEmpty()
                        val ref = if (rawId != null) userDoc(uid).collection("invoices").document(rawId)
                        else userDoc(uid).collection("invoices").document()
                        invBatch.set(
                            ref,
                            mapOf(
                                "invoiceNumber" to invNum,
                                "invoiceKind" to InvoiceKind.fromRaw(o.optString("invoiceKind")).name,
                                "saleType" to SaleType.fromRaw(o.optString("saleType")).name,
                                "customerId" to custId,
                                "customerName" to custName,
                                "paymentMethod" to PaymentMethod.fromRaw(o.optString("paymentMethod")).name,
                                "status" to InvoiceStatus.COMPLETED.name,
                                "items" to itemMaps,
                                "totalBirds" to o.optLong("totalBirds", 0L).coerceIn(0L, 1000000L),
                                "totalGrossKg" to roundWeight(o.optDouble("totalGrossKg", 0.0).coerceIn(0.0, 1000000.0)),
                                "totalTareKg" to roundWeight(o.optDouble("totalTareKg", 0.0).coerceIn(0.0, 1000000.0)),
                                "totalNetKg" to roundWeight(o.optDouble("totalNetKg", 0.0).coerceIn(0.0, 1000000.0)),
                                "subtotal" to roundMoney(o.optDouble("subtotal", 0.0).coerceIn(0.0, 100000000.0)),
                                "discount" to roundMoney(o.optDouble("discount", 0.0).coerceIn(0.0, 100000000.0)),
                                "totalAmount" to roundMoney(o.optDouble("totalAmount", 0.0).coerceIn(0.0, 100000000.0)),
                                "paidAmount" to roundMoney(o.optDouble("paidAmount", 0.0).coerceIn(0.0, 100000000.0)),
                                "remainingAmount" to roundMoney(o.optDouble("remainingAmount", 0.0).coerceIn(0.0, 100000000.0)),
                                "previousDebt" to roundMoney(o.optDouble("previousDebt", 0.0).coerceIn(-100000000.0, 100000000.0)),
                                "oldDebtPaid" to roundMoney(o.optDouble("oldDebtPaid", 0.0).coerceIn(0.0, 100000000.0)),
                                "estimatedCost" to roundMoney(o.optDouble("estimatedCost", 0.0).coerceIn(0.0, 100000000.0)),
                                "sellerUid" to actorUid,
                                "sellerName" to o.optString("sellerName", "").take(80),
                                "notes" to o.optString("notes", "").take(300),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        existingInvoiceNumbers.add(invNum)
                        invOps++
                    }
                    if (invOps > 0) {
                        invBatch.commit().awaitQueuedOrOnline()
                        restoredCount += invOps
                    }
                }
            }

            val existingExpenseKeys = hashSetOf<String>()
            val existingExpenseIds = hashSetOf<String>()
            runCatching {
                val snap = withTimeoutOrNull(1200L) { userDoc(uid).collection("expenses").limit(200).get().await() }
                    ?: withTimeoutOrNull(500L) { userDoc(uid).collection("expenses").limit(200).get(Source.CACHE).await() }
                snap?.documents?.forEach { d ->
                    existingExpenseIds.add(d.id)
                    val t = d.getString("title")?.trim()?.lowercase().orEmpty()
                    val a = d.getDouble("amount") ?: 0.0
                    if (t.isNotBlank()) existingExpenseKeys.add("$t|${roundMoney(a)}")
                }
            }

            val expensesArr = root.optJSONArray("expenses") ?: JSONArray()
            if (expensesArr.length() > 0) {
                runCatching {
                    val expBatch = db.batch()
                    var expOps = 0
                    for (i in 0 until expensesArr.length().coerceAtMost(120)) {
                        val o = expensesArr.getJSONObject(i)
                        val title = o.optString("title").trim().take(100)
                        val rawId = o.optString("id").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                        if (title.isBlank()) continue
                        if (rawId != null && existingExpenseIds.contains(rawId)) continue
                        val amount = roundMoney(o.optDouble("amount", 0.0).coerceIn(0.0, 100000000.0))
                        val key = "${title.lowercase()}|$amount"
                        if (rawId == null && existingExpenseKeys.contains(key)) continue
                        val ref = if (rawId != null) userDoc(uid).collection("expenses").document(rawId)
                        else userDoc(uid).collection("expenses").document()
                        expBatch.set(
                            ref,
                            mapOf(
                                "title" to title,
                                "category" to ExpenseCategory.fromRaw(o.optString("category")).name,
                                "amount" to amount,
                                "mortalityBirds" to o.optLong("mortalityBirds", 0L).coerceIn(0L, 1000000L),
                                "mortalityKg" to roundWeight(o.optDouble("mortalityKg", 0.0).coerceIn(0.0, 1000000.0)),
                                "sellerUid" to actorUid,
                                "sellerName" to o.optString("sellerName", "").take(80),
                                "notes" to o.optString("notes", "").take(300),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        existingExpenseKeys.add(key)
                        expOps++
                    }
                    if (expOps > 0) {
                        expBatch.commit().awaitQueuedOrOnline()
                        restoredCount += expOps
                    }
                }
            }

            val existingPaymentIds = hashSetOf<String>()
            val existingPaymentKeys = hashSetOf<String>()
            runCatching {
                val snap = withTimeoutOrNull(1200L) { userDoc(uid).collection("payments").limit(200).get().await() }
                    ?: withTimeoutOrNull(500L) { userDoc(uid).collection("payments").limit(200).get(Source.CACHE).await() }
                snap?.documents?.forEach { d ->
                    existingPaymentIds.add(d.id)
                    val cn = d.getString("customerName")?.trim()?.lowercase().orEmpty()
                    val a = d.getDouble("amount") ?: 0.0
                    if (cn.isNotBlank()) existingPaymentKeys.add("$cn|${roundMoney(a)}")
                }
            }

            val paymentsArr = root.optJSONArray("payments") ?: JSONArray()
            if (paymentsArr.length() > 0) {
                runCatching {
                    val payBatch = db.batch()
                    var payOps = 0
                    for (i in 0 until paymentsArr.length().coerceAtMost(120)) {
                        val o = paymentsArr.getJSONObject(i)
                        val custName = o.optString("customerName").trim().take(80)
                        val amount = roundMoney(o.optDouble("amount", 0.0))
                        if (custName.isBlank() || amount <= 0.0 || amount > 100000000.0) continue
                        val rawId = o.optString("id").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                        if (rawId != null && existingPaymentIds.contains(rawId)) continue
                        val key = "${custName.lowercase()}|$amount"
                        if (rawId == null && existingPaymentKeys.contains(key)) continue
                        val custId = o.optString("customerId").trim().takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
                            ?: resolvedCustomerIdsByName[custName.lowercase()]
                            ?: continue
                        val method = PaymentMethod.fromRaw(o.optString("paymentMethod")).let {
                            if (it == PaymentMethod.CREDIT) PaymentMethod.CASH else it
                        }.name
                        val ref = if (rawId != null) userDoc(uid).collection("payments").document(rawId)
                        else userDoc(uid).collection("payments").document()
                        payBatch.set(
                            ref,
                            mapOf(
                                "customerId" to custId,
                                "customerName" to custName,
                                "amount" to amount,
                                "paymentMethod" to method,
                                "paymentKind" to PaymentKind.fromRaw(o.optString("paymentKind")).name,
                                "sellerUid" to actorUid,
                                "sellerName" to o.optString("sellerName", "").take(80),
                                "notes" to o.optString("notes", "").take(200),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        existingPaymentKeys.add(key)
                        payOps++
                    }
                    if (payOps > 0) {
                        payBatch.commit().awaitQueuedOrOnline()
                        restoredCount += payOps
                    }
                }
            }

            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
