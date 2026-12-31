package com.example.auth

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class ProtectedScope(
    val labelAr: String,
    val descriptionAr: String
) {
    EDITING(
        labelAr = "تعديل البيانات والسجلات",
        descriptionAr = "تعديل أو حذف الفواتير، الأصناف، الأسعار، العملاء، المصروفات، أو السندات."
    ),
    APP_SETTINGS(
        labelAr = "إعدادات البرنامج والنسخ",
        descriptionAr = "تغيير إعدادات التطبيق، المظهر، النسخ الاحتياطي، الاستعادة، أو تصفير البيانات."
    ),
    STORE_SETTINGS(
        labelAr = "إعدادات المحل الأساسية",
        descriptionAr = "تعديل اسم المحل، رقم الهاتف، العملة، وزن القفص، أو بيانات الفاتورة."
    ),
    TEAM_PERMISSIONS(
        labelAr = "إدارة الفريق والصلاحيات",
        descriptionAr = "تعديل صلاحيات أعضاء الفريق، إنشاء أو إيقاف أكواد الدعوة، أو إزالة عضو."
    ),
    SECURITY_SETTINGS(
        labelAr = "إعدادات بصمة وجه المدير",
        descriptionAr = "تفعيل أو إيقاف أو تعديل حماية بصمة وجه المدير على هذا الجهاز."
    )
}

enum class BiometricAvailability {
    AVAILABLE_BIOMETRIC,
    AVAILABLE_DEVICE_CREDENTIAL,
    NONE_ENROLLED,
    NOT_AVAILABLE
}

object ManagerBiometricAuth {

    private fun allowedAuthenticators(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK
        }

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        val biometricOnly = manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
        if (biometricOnly == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricAvailability.AVAILABLE_BIOMETRIC
        }
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val hasDeviceCredential = keyguard?.isDeviceSecure == true
        if (hasDeviceCredential) {
            return BiometricAvailability.AVAILABLE_DEVICE_CREDENTIAL
        }
        return when (biometricOnly) {
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> BiometricAvailability.NOT_AVAILABLE
        }
    }

    fun availabilityLabelAr(availability: BiometricAvailability): String = when (availability) {
        BiometricAvailability.AVAILABLE_BIOMETRIC -> "جاهز • بصمة الوجه / القياسات الحيوية مفعّلة"
        BiometricAvailability.AVAILABLE_DEVICE_CREDENTIAL -> "جاهز • قفل الشاشة (رمز/نقش) مفعّل كبديل"
        BiometricAvailability.NONE_ENROLLED -> "غير مفعّلة • يرجى تسجيل بصمة الوجه من إعدادات الهاتف"
        BiometricAvailability.NOT_AVAILABLE -> "الجهاز لا يدعم بصمة الوجه أو قفل الشاشة حالياً"
    }

    fun authenticate(
        activity: FragmentActivity,
        scope: ProtectedScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onNotConfigured: () -> Unit
    ) {
        val availability = checkAvailability(activity)
        if (availability == BiometricAvailability.NONE_ENROLLED || availability == BiometricAvailability.NOT_AVAILABLE) {
            onNotConfigured()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED -> {
                            onError("تم إلغاء التحقق ببصمة وجه المدير.")
                        }
                        BiometricPrompt.ERROR_NO_BIOMETRICS,
                        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> {
                            onNotConfigured()
                        }
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                            onError("تم قفل المحاولات مؤقتاً لكثرة الأخطاء. استخدم رمز قفل الهاتف.")
                        }
                        else -> {
                            onError(errString.toString().ifBlank { "تعذر التحقق ببصمة وجه المدير." })
                        }
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // Keep dialog open so the user can retry face scan
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("تحقق بصمة وجه المدير")
            .setSubtitle(scope.labelAr)
            .setDescription("يتطلب هذا الإجراء مصادقة المدير ببصمة الوجه للمتابعة.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(allowedAuthenticators())
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        runCatching {
            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onError(err.localizedMessage ?: "تعذر تشغيل نافذة التحقق ببصمة الوجه.")
        }
    }

    fun openSecuritySettings(context: Context) {
        val intents = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(Intent(Settings.ACTION_BIOMETRIC_ENROLL))
            }
            add(Intent(Settings.ACTION_SECURITY_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching { context.startActivity(intent) }.isSuccess
            if (started) return
        }
    }
}
