package com.pixelglass.launcher.system

import android.annotation.SuppressLint
import android.app.SearchManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Centralizes external system intents with safe fallbacks so tapping At a Glance segments,
 * Gemini search triggers, or gesture actions never throws ActivityNotFoundException.
 */
object SystemIntents {
    private const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"
    private const val GEMINI_PACKAGE = "com.google.android.apps.bard"
    private const val LENS_PACKAGE = "com.google.ar.lens"

    fun openCalendar(context: Context): Boolean {
        val calendarUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build()
        val primary = Intent(Intent.ACTION_VIEW).setData(calendarUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, primary) || startSafely(context, fallback)
    }

    fun openClock(context: Context): Boolean {
        val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallback = Intent(AlarmClock.ACTION_SET_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, showAlarms) || startSafely(context, fallback)
    }

    fun openWeather(context: Context): Boolean {
        val pixelWeather = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.weather")
        if (pixelWeather != null && startSafely(context, pixelWeather.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
        return openGoogleWebSearch(context, "weather")
    }

    fun openVoiceSearch(context: Context): Boolean {
        val voice = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val speech = Intent("android.speech.action.WEB_SEARCH").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, voice) || startSafely(context, speech)
    }

    fun openGoogleLens(context: Context): Boolean {
        val lensLaunch = context.packageManager.getLaunchIntentForPackage(LENS_PACKAGE)
        if (lensLaunch != null && startSafely(context, lensLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
        val lensDeepLink = Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens"))
            .setPackage(GOOGLE_APP_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, lensDeepLink) || openGoogleApp(context)
    }

    fun openGemini(context: Context): Boolean {
        val geminiLaunch = context.packageManager.getLaunchIntentForPackage(GEMINI_PACKAGE)
        if (geminiLaunch != null && startSafely(context, geminiLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
        val assist = Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val voice = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, assist) || startSafely(context, voice)
    }

    fun openGoogleApp(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(GOOGLE_APP_PACKAGE)
        if (launch != null && startSafely(context, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
        val search = Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, search)
    }

    fun openDiscoverFeed(context: Context): Boolean {
        val discover = Intent(Intent.ACTION_MAIN)
            .setPackage(GOOGLE_APP_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, discover) || openGoogleApp(context)
    }

    fun openGoogleWebSearch(context: Context, query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return openGoogleApp(context)
        val webSearch = Intent(Intent.ACTION_WEB_SEARCH)
            .putExtra(SearchManager.QUERY, trimmed)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (startSafely(context, webSearch)) return true

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        val browser = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, browser)
    }

    fun openDialer(context: Context, phoneNumber: String): Boolean {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun openSms(context: Context, phoneNumber: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun openEmail(context: Context, email: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(email)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun openUninstallDialog(context: Context, packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun openAccessibilitySettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun openHomeSettings(context: Context): Boolean {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        ) {
            val roleIntent = runCatching {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }.getOrNull()
            if (roleIntent != null && startSafely(context, roleIntent)) return true
        }
        val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, homeSettings)
    }

    /**
     * Expands the notifications shade via reflection on StatusBarManager when
     * the optional Accessibility Service is not enabled.
     */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotificationsFallback(context: Context): Boolean = runCatching {
        val statusBarService = context.getSystemService("statusbar") ?: return false
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        statusBarManager.getMethod("expandNotificationsPanel").invoke(statusBarService)
        true
    }.getOrDefault(false)

    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandQuickSettingsFallback(context: Context): Boolean = runCatching {
        val statusBarService = context.getSystemService("statusbar") ?: return false
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        statusBarManager.getMethod("expandSettingsPanel").invoke(statusBarService)
        true
    }.getOrDefault(false)

    /**
     * Pure helper determining whether a swipe-down start coordinate falls in the left
     * (Notifications) or right (Quick Settings) region of Android 17's split shade.
     */
    fun isRightShadeRegion(touchStartX: Float, screenWidthPx: Float): Boolean {
        if (screenWidthPx <= 0f) return false
        return touchStartX >= (screenWidthPx * 0.5f)
    }

    private fun startSafely(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
