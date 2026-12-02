package cz.halfscreen.photolauncher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * AccessibilityService zajistí přepnutí telefonu do režimu rozdělené obrazovky
 * (horní polovina = naše fotka) a následně spustí cílovou aplikaci do spodní poloviny
 * pomocí Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT.
 */
class SplitScreenAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: SplitScreenAccessibilityService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Není nutné zpracovávat události na pozadí
    }

    override fun onInterrupt() {
        // Žádná akce při přerušení
    }

    fun enterSplitAndLaunchBottom(packageName: String) {
        // Krok 1: Přepnutí aktuální aktivity (fotky) do horní poloviny rozdělené obrazovky
        val toggled = performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        if (!toggled) return

        // Krok 2: Po krátkém zpoždění (dokončení animace rozdělení) spustíme druhou aplikaci do spodní poloviny
        handler.postDelayed({
            val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return@postDelayed
            intent.addFlags(
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            )
            startActivity(intent)
        }, 550L)
    }
}
