package io.github.advaithsrinivas05.banyan.ui.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.advaithsrinivas05.banyan.ui.common.BanyanLogo
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand

/**
 * The app lock's state for this process. A new process starts locked, so a restored Banyan never skips the lock; a
 * screen rotation keeps the same process and stays unlocked.
 */
object AppLock {
    /** Time away after which Banyan asks again, so a quick trip to another app doesn't. */
    const val GRACE_MS = 60_000L

    var unlocked by mutableStateOf(false)

    /** When Banyan last left the screen, from `SystemClock.elapsedRealtime`; null while it's on screen. */
    private var leftAt: Long? = null

    /** The activity on screen. */
    private var front: Any? = null

    /** Whether Banyan is locked now, given whether the lock is [on]. */
    fun locked(on: Boolean) = on && !unlocked

    /** Called when [activity] comes on screen at [now]. */
    fun returned(activity: Any, now: Long) {
        leftAt?.let { if (now - it >= GRACE_MS) unlocked = false }
        leftAt = null
        front = activity
    }

    /**
     * Called when [activity] leaves the screen at [now]. A notification tapped while Banyan is open starts it afresh, and
     * the old activity stops after the new one is up; that isn't leaving.
     */
    fun left(activity: Any, now: Long) {
        if (activity !== front) return
        leftAt = now
        front = null
    }

    /** Whether the phone has a PIN, pattern or password, which the lock needs. */
    fun available(context: Context) = context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    /** Shows the phone's own unlock prompt: fingerprint or face where set up, else the screen lock. */
    fun ask(activity: Activity, title: String = "Unlock Banyan", onUnlocked: () -> Unit) {
        val builder = BiometricPrompt.Builder(activity).setTitle(title)
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        builder.build().authenticate(
            CancellationSignal(),
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onUnlocked()
            }
        )
    }
}

/**
 * [app], under the lock screen and out of a screen reader's reach while the lock is [on] and Banyan hasn't been unlocked.
 * What was open when the lock came down stays as it was, underneath.
 */
@Composable
fun LockedApp(on: Boolean, app: @Composable () -> Unit) {
    val locked = AppLock.locked(on)
    // Opened locked, the app isn't started until the unlock: a sheet it was closed with would load and open above the lock.
    var started by remember { mutableStateOf(!locked) }
    LaunchedEffect(locked) { if (!locked) started = true }
    val focus = LocalFocusManager.current
    LaunchedEffect(locked) { if (locked) focus.clearFocus() }
    if (started || !locked) Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) { app() }
    if (locked) {
        // Hides the page until the lock's own window is up.
        Box(Modifier.fillMaxSize().background(LocalBrand.current.container))
        LockScreen()
    }
}

/**
 * Covers the app until the phone's unlock succeeds. The prompt opens by itself once; after a cancel, Unlock asks again.
 * A window of its own, as dialogs and sheets are windows above the page and would show over anything drawn in it.
 */
@Composable
private fun LockScreen() {
    val activity = LocalActivity.current ?: return
    val brand = LocalBrand.current
    val unlock = { AppLock.ask(activity) { AppLock.unlocked = true } }
    var asked by remember { mutableStateOf(false) }
    // Without a PIN, pattern or password on the phone there is nothing to unlock with.
    var available by remember { mutableStateOf(AppLock.available(activity)) }
    LifecycleResumeEffect(Unit) {
        available = AppLock.available(activity)
        if (available && !asked) {
            asked = true
            unlock()
        }
        onPauseOrDispose {}
    }
    Dialog(
        onDismissRequest = { activity.moveTaskToBack(true) },
        DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        DisposableEffect(Unit) {
            (view.parent as? DialogWindowProvider)?.window?.let {
                // Fading in would show what is underneath.
                it.setWindowAnimations(0)
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = brand.container.luminance() > 0.5f
            }
            onDispose {}
        }
        Surface(Modifier.fillMaxSize(), color = brand.container, contentColor = brand.content) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BanyanLogo(72.dp, tile = brand.content, mark = brand.container)
                Text("Banyan is locked", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                if (!available) Text("Set a screen lock on your phone to open Banyan.", textAlign = TextAlign.Center)
                Button(
                    { if (available) unlock() else activity.open(Intent(Settings.ACTION_SECURITY_SETTINGS)) },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.content, contentColor = brand.container)
                ) { Text(if (available) "Unlock" else "Open phone settings") }
            }
        }
    }
}
