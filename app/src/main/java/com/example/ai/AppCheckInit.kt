package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.auth.FirebaseInitResult
import com.example.auth.ensureFirebaseInitializedWithDiagnostics
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val META_PREFS_NAME = "com.example.ai.appcheck_meta"
private const val EXPLICIT_DEBUG_TOKEN_FLAG_KEY = "explicit_intent_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var appCheckConfigured = false

@Volatile
var appCheckActiveProviderLabel: String = "unconfigured"
    private set

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    if (appCheckConfigured && intent?.hasExtra(DEBUG_TOKEN_EXTRA) != true) {
        return
    }
    try {
        when (val initResult = ensureFirebaseInitializedWithDiagnostics(context)) {
            is FirebaseInitResult.Ready -> Unit
            is FirebaseInitResult.MissingConfig -> {
                appCheckActiveProviderLabel = "missing_firebase_config"
                Log.e(TAG, "Skipping App Check setup: ${initResult.message}")
                return
            }
            is FirebaseInitResult.Failed -> {
                appCheckActiveProviderLabel = "firebase_init_failed"
                Log.e(TAG, "Skipping App Check setup: ${initResult.message}")
                return
            }
        }

        val appContext = context.applicationContext
        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugPrefs = appContext.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val metaPrefs = appContext.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val hasExplicitHarnessToken = metaPrefs.getBoolean(EXPLICIT_DEBUG_TOKEN_FLAG_KEY, false) &&
                !debugPrefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()

            if (!debugToken.isNullOrEmpty()) {
                // Synchronous commit() ensures the debug secret is persisted before provider initialization
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(EXPLICIT_DEBUG_TOKEN_FLAG_KEY, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully from Intent.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckActiveProviderLabel = "DebugToken(intent)"
                appCheckConfigured = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            } else if (hasExplicitHarnessToken) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckActiveProviderLabel = "DebugToken(saved)"
                appCheckConfigured = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed from explicit harness token.")
            } else {
                // Real device running a debug APK without a harness debug token:
                // clear any stale auto-generated debug UUID from older builds so reCAPTCHA Enterprise runs cleanly.
                if (!debugPrefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()) {
                    debugPrefs.edit().remove(DEBUG_SECRET_KEY).commit()
                    Log.d(TAG, "Cleared stale unregistered App Check debug UUID.")
                }
                val siteKey = resolveRecaptchaSiteKey(appContext)
                if (siteKey != null) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckActiveProviderLabel = "Recaptcha(${siteKey.take(8)}...)"
                    appCheckConfigured = true
                    Log.d(TAG, "No debug token provided; RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.w(TAG, "No debug token or recaptcha_site_key found; falling back to DebugAppCheckProviderFactory.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    appCheckActiveProviderLabel = "DebugFallback(no_site_key)"
                    appCheckConfigured = true
                }
            }
        } else {
            val siteKey = resolveRecaptchaSiteKey(appContext)
            if (siteKey != null) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                appCheckActiveProviderLabel = "Recaptcha(${siteKey.take(8)}...)"
                appCheckConfigured = true
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                appCheckActiveProviderLabel = "missing_site_key"
                Log.e(TAG, "recaptcha_site_key string resource missing or blank.")
            }
        }
    } catch (t: Throwable) {
        appCheckActiveProviderLabel = "init_error:${t.javaClass.simpleName}"
        Log.e(TAG, "Failed to initialize Firebase App Check", t)
    }
}
