package com.pixelglass.launcher.system

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.atomic.AtomicReference

/**
 * Minimal-privilege optional Accessibility Service used strictly for global actions:
 * - Double-tap empty home space -> lock screen
 * - Swipe down left/right -> Android 17 split Notifications / Quick Settings shade
 *
 * `canRetrieveWindowContent` is explicitly false in `accessibility_service_config.xml`.
 */
class ScreenLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef.set(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no-op: this service never reads screen content or UI events.
    }

    override fun onInterrupt() {
        // No-op.
    }

    override fun onDestroy() {
        instanceRef.compareAndSet(this, null)
        super.onDestroy()
    }

    companion object {
        private val instanceRef = AtomicReference<ScreenLockAccessibilityService?>(null)

        fun isEnabled(): Boolean = instanceRef.get() != null

        fun lockScreen(): Boolean {
            val service = instanceRef.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }

        fun openNotifications(): Boolean {
            val service = instanceRef.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }

        fun openQuickSettings(): Boolean {
            val service = instanceRef.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
        }
    }
}
