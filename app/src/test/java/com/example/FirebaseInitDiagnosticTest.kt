package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.configureAppCheck
import com.example.auth.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.ai
import com.google.firebase.auth.auth
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseInitDiagnosticTest {

    @Test
    fun `firebase options and initialization succeed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgName = context.packageName
        val commonId = context.resources.getIdentifier("common_google_play_services_unknown_issue", "string", pkgName)
        val resPkg = if (commonId != 0) context.resources.getResourcePackageName(commonId) else "MISSING"
        val appIdRes = context.resources.getIdentifier("google_app_id", "string", resPkg)
        val options = FirebaseOptions.fromResource(context)
        println("pkgName=$pkgName commonId=$commonId resPkg=$resPkg appIdRes=$appIdRes options=$options")
        println("appsBefore=${FirebaseApp.getApps(context)}")
        assertNotNull("Expected FirebaseOptions.fromResource(context) to be non-null", options)
        val result = com.example.auth.ensureFirebaseInitializedWithDiagnostics(context)
        assertTrue("Expected FirebaseInitResult.Ready but got $result", result is com.example.auth.FirebaseInitResult.Ready)
        val initialized = ensureFirebaseInitialized(context)
        println("initialized=$initialized appsAfter=${FirebaseApp.getApps(context)}")
        assertTrue("Expected ensureFirebaseInitialized to return true", initialized)
        configureAppCheck(context, null)
        assertNotNull("Expected Firebase.auth", Firebase.auth)
        assertNotNull("Expected Firebase.ai", Firebase.ai)
    }
}
