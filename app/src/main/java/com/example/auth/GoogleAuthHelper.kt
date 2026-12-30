package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface FirebaseInitResult {
    data object Ready : FirebaseInitResult
    data class MissingConfig(val message: String) : FirebaseInitResult
    data class Failed(val message: String) : FirebaseInitResult
}

private fun readStringResource(context: Context, name: String): String? {
    val resId = context.resources.getIdentifier(name, "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun ensureFirebaseInitializedWithDiagnostics(context: Context): FirebaseInitResult {
    val appContext = context.applicationContext
    return try {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) {
            return FirebaseInitResult.Ready
        }
        val initialized = FirebaseApp.initializeApp(appContext)
        if (initialized != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
            return FirebaseInitResult.Ready
        }

        // Fallback: look up Firebase resources directly in appContext.packageName in case
        // StringResourceValueReader resolved an unexpected package name on certain devices/ROMs.
        val appId = readStringResource(appContext, "google_app_id")
        val apiKey = readStringResource(appContext, "google_api_key")
        if (appId == null || apiKey == null) {
            Log.e(
                "Auth",
                "Firebase resources missing in APK (pkg=${appContext.packageName}, hasAppId=${appId != null}, hasApiKey=${apiKey != null})"
            )
            return FirebaseInitResult.MissingConfig(
                "هذه النسخة المثبتة من التطبيق تم بناؤها بدون ملف إعدادات Firebase (google-services.json)، لذلك لن يعمل تسجيل الدخول أو المساعد الذكي فيها. حمّل أحدث نسخة APK مباشرة من AI Studio أو أضف الملف عند البناء على GitHub."
            )
        }

        val optionsBuilder = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
        readStringResource(appContext, "project_id")?.let(optionsBuilder::setProjectId)
        readStringResource(appContext, "gcm_defaultSenderId")?.let(optionsBuilder::setGcmSenderId)
        readStringResource(appContext, "google_storage_bucket")?.let(optionsBuilder::setStorageBucket)
        readStringResource(appContext, "firebase_database_url")?.let(optionsBuilder::setDatabaseUrl)

        val fallbackApp = FirebaseApp.initializeApp(appContext, optionsBuilder.build())
        if (fallbackApp != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
            Log.i("Auth", "Firebase initialized via explicit package resource lookup.")
            FirebaseInitResult.Ready
        } else {
            FirebaseInitResult.Failed(
                "تعذر تهيئة خدمات Firebase على هذا الجهاز رغم وجود الإعدادات."
            )
        }
    } catch (t: Throwable) {
        if (t is CancellationException) throw t
        Log.e("Auth", "Firebase initialization failed", t)
        val detail = t.localizedMessage?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
        FirebaseInitResult.Failed(
            "تعذر تهيئة خدمات Firebase ($detail). تأكد من تثبيت أحدث نسخة APK."
        )
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun ensureFirebaseInitialized(context: Context): Boolean {
    return ensureFirebaseInitializedWithDiagnostics(context) is FirebaseInitResult.Ready
}

fun safeFirebaseAuth(context: Context): FirebaseAuth? {
    return if (ensureFirebaseInitialized(context)) {
        runCatching { Firebase.auth }.getOrNull()
    } else null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val firebaseAuth = safeFirebaseAuth(context) ?: run {
        onUnauthenticated()
        return
    }
    if (firebaseAuth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        ""
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private fun getAppSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val sigBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        )
        val signingInfo = pkgInfo.signingInfo ?: return@runCatching null
        val certs = if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners
        } else {
            signingInfo.signingCertificateHistory
        }
        certs?.firstOrNull()?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_SIGNATURES
        )
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.firstOrNull()?.toByteArray()
    } ?: return@runCatching null

    val digest = java.security.MessageDigest.getInstance("SHA-1").digest(sigBytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {}
) {
    when (val initResult = ensureFirebaseInitializedWithDiagnostics(context)) {
        is FirebaseInitResult.Ready -> Unit
        is FirebaseInitResult.MissingConfig -> {
            onAuthError(initResult.message)
            return
        }
        is FirebaseInitResult.Failed -> {
            onAuthError(initResult.message)
            return
        }
    }
    val firebaseAuth = runCatching { Firebase.auth }.getOrNull() ?: run {
        onAuthError("تعذر الوصول إلى خدمة تسجيل الدخول في Firebase.")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر تشغيل تسجيل الدخول بدون سياق شاشة صالح.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        ""
    }
    if (clientId.isBlank()) {
        onAuthError("إعدادات تسجيل الدخول بحساب قوقل غير متوفرة حالياً.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير متوقع.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val sha1 = getAppSigningSha1(context)
            val detail = buildString {
                if (!e.message.isNullOrBlank()) append(e.message!!.take(120))
                if (sha1 != null) {
                    if (isNotEmpty()) append(" • ")
                    append("SHA-1: $sha1")
                }
            }.takeIf { it.isNotBlank() }
            onAuthCancelled(detail)
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential available: ${e.message}", e)
            val sha1 = getAppSigningSha1(context)?.let { "\nSHA-1: $it" }.orEmpty()
            onAuthError("لا يوجد حساب قوقل متاح على هذا الهاتف أو لم تتطابق شهادة توقيع التطبيق (SHA-1) مع Firebase.$sha1")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Credential Manager error (${e.type})", e)
            val sha1 = getAppSigningSha1(context)?.let { "\nSHA-1: $it" }.orEmpty()
            onAuthError("تعذر إكمال تسجيل الدخول (${e.localizedMessage ?: e.type}). تأكد من تطابق توقيع النسخة (SHA-1) مع Firebase.$sha1")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "فشل تسجيل الدخول بحساب قوقل.")
        }
    }
}

fun signOut(
    context: Context? = null,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                val auth = if (context != null) safeFirebaseAuth(context) else runCatching { Firebase.auth }.getOrNull()
                auth?.signOut()
                onSignOutComplete()
            }
        }
    }
}
