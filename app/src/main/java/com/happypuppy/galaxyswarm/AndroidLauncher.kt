package com.happypuppy.galaxyswarm

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.happypuppy.galaxyswarm.ui.AppBuildInfo
import com.happypuppy.galaxyswarm.ui.SafeAreaInsetsPx

class AndroidLauncher : AndroidApplication() {
    @Volatile
    private var firstFrameRendered: Boolean = false

    @Volatile
    private var cachedSystemReducedMotion: Boolean = false

    private val safeAreaInsetsPx = SafeAreaInsetsPx()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)
        refreshSystemReducedMotion()
        configureEdgeToEdgeSystemBars()
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = true
        }
        initialize(
            GalaxySwarmGdxGame(
                buildInfo = readBuildInfo(),
                safeAreaInsetsPx = safeAreaInsetsPx,
                onOpenPrivacyPolicy = { openExternalUrl(GalaxySwarmGdxGame.PRIVACY_POLICY_URL) },
                onRateApp = { openPlayStore() },
                onFirstFrameRendered = { firstFrameRendered = true },
            ),
            config,
        )
        attachWindowInsetsObserver()
    }

    override fun onResume() {
        super.onResume()
        refreshSystemReducedMotion()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            refreshSystemReducedMotion()
            configureEdgeToEdgeSystemBars()
            window.decorView.requestApplyInsets()
        }
    }

    private fun attachWindowInsetsObserver() {
        val decor = window.decorView
        decor.setOnApplyWindowInsetsListener { view, insets ->
            updateSafeInsets(insets)
            view.onApplyWindowInsets(insets)
        }
        decor.rootWindowInsets?.let(::updateSafeInsets)
        decor.requestApplyInsets()
    }

    private fun updateSafeInsets(insets: WindowInsets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
            val visibleBars = insets.getInsets(WindowInsets.Type.systemBars())
            val gestures = insets.getInsets(WindowInsets.Type.mandatorySystemGestures())
            safeAreaInsetsPx.set(
                topPx = maxOf(cutout.top, visibleBars.top),
                bottomPx = maxOf(cutout.bottom, visibleBars.bottom, gestures.bottom),
                leftPx = maxOf(cutout.left, visibleBars.left),
                rightPx = maxOf(cutout.right, visibleBars.right),
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutout = insets.displayCutout
            @Suppress("DEPRECATION")
            safeAreaInsetsPx.set(
                topPx = maxOf(cutout?.safeInsetTop ?: 0, insets.systemWindowInsetTop),
                bottomPx = maxOf(cutout?.safeInsetBottom ?: 0, insets.systemWindowInsetBottom),
                leftPx = maxOf(cutout?.safeInsetLeft ?: 0, insets.systemWindowInsetLeft),
                rightPx = maxOf(cutout?.safeInsetRight ?: 0, insets.systemWindowInsetRight),
            )
        } else {
            @Suppress("DEPRECATION")
            safeAreaInsetsPx.set(
                topPx = insets.systemWindowInsetTop,
                bottomPx = insets.systemWindowInsetBottom,
                leftPx = insets.systemWindowInsetLeft,
                rightPx = insets.systemWindowInsetRight,
            )
        }
    }

    private fun configureEdgeToEdgeSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                setSystemBarsAppearance(
                    0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                )
        }
    }

    private fun openPlayStore() {
        runOnUiThread {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                openExternalUrl("https://play.google.com/store/apps/details?id=$packageName")
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runOnUiThread {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                // No browser installed; ignore safely.
            }
        }
    }

    private fun readBuildInfo(): AppBuildInfo {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        val vName = pkgInfo.versionName ?: "1.0.0"
        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        return AppBuildInfo(
            versionName = vName,
            versionCode = vCode,
            systemReducedMotion = cachedSystemReducedMotion,
            systemReducedMotionProvider = { cachedSystemReducedMotion },
        )
    }

    private fun refreshSystemReducedMotion() {
        cachedSystemReducedMotion = readSystemReducedMotion()
    }

    private fun readSystemReducedMotion(): Boolean {
        val animScale = try {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            )
        } catch (_: Exception) {
            1.0f
        }
        return animScale == 0f
    }

    companion object {
        private const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
