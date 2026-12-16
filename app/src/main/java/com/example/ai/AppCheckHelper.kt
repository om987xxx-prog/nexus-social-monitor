package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val APPCHECK_TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val NEXUS_APPCHECK_PREFS = "nexus_appcheck_prefs"
private const val HAS_INJECTED_DEBUG_TOKEN_KEY = "has_injected_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object AppCheckDiagnostics {
    @Volatile
    var activeProvider: String = "Uninitialized"
        internal set

    @Volatile
    var initError: String? = null
        internal set
}

/**
 * Configures Firebase App Check before Compose UI or Firebase calls execute.
 * Passes launch intent so debug/test harnesses can inject FIREBASE_APPCHECK_DEBUG_TOKEN.
 * When launched standalone via an installed debug APK (no injected debug token), falls back to
 * RecaptchaAppCheckProviderFactory using the provisioned reCAPTCHA Enterprise site key so real
 * devices get valid App Check tokens instead of an unregistered random debug UUID.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugStorePrefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val tokenStorePrefs = context.getSharedPreferences(
                "$APPCHECK_TOKEN_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val markerPrefs = context.getSharedPreferences(
                NEXUS_APPCHECK_PREFS,
                Context.MODE_PRIVATE
            )

            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                // Synchronous commit() avoids races with DebugAppCheckProviderFactory initialization.
                debugStorePrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                markerPrefs.edit()
                    .putBoolean(HAS_INJECTED_DEBUG_TOKEN_KEY, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured from launch intent.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckDiagnostics.activeProvider = "Debug (Injected Token)"
                AppCheckDiagnostics.initError = null
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            } else if (markerPrefs.getBoolean(HAS_INJECTED_DEBUG_TOKEN_KEY, false) &&
                !debugStorePrefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()
            ) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckDiagnostics.activeProvider = "Debug (Persisted Token)"
                AppCheckDiagnostics.initError = null
                Log.d(TAG, "DebugAppCheckProviderFactory installed using persisted harness token.")
            } else {
                // Standalone APK on a real phone: clear any unregistered random debug secret
                // or stale cached App Check token and use reCAPTCHA Enterprise App Check.
                if (debugStorePrefs.contains(DEBUG_SECRET_KEY)) {
                    debugStorePrefs.edit().remove(DEBUG_SECRET_KEY).commit()
                }
                if (tokenStorePrefs.all.isNotEmpty()) {
                    tokenStorePrefs.edit().clear().commit()
                }
                if (!installRecaptchaProvider(context)) {
                    Log.w(TAG, "No debug token or reCAPTCHA key available; falling back to DebugAppCheckProviderFactory.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    AppCheckDiagnostics.activeProvider = "Debug (Unregistered Fallback)"
                }
            }
        } else {
            installRecaptchaProvider(context)
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.initError = e.localizedMessage ?: e.javaClass.simpleName
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProvider(context: Context): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        AppCheckDiagnostics.initError = "recaptcha_site_key string resource not found."
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank()) {
        AppCheckDiagnostics.initError = "recaptcha_site_key string resource is blank."
        Log.e(TAG, "recaptcha_site_key resource string is blank.")
        return false
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    AppCheckDiagnostics.activeProvider = "reCAPTCHA Enterprise"
    AppCheckDiagnostics.initError = null
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}
