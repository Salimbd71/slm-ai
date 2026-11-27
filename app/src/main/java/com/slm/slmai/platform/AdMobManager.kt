package com.slm.slmai.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.slm.slmai.BuildConfig
import com.slm.slmai.ui.theme.LocalSlmColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "AdMobManager"

object AdMobManager {
    // Official Google AdMob Test Ad Unit IDs (Android)
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var isInitialized = false

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var navigationCounter = 0
    private var lastInterstitialShownAtMs = 0L

    fun initialize(context: Context) {
        if (!BuildConfig.ENABLE_ADMOB || isInitialized) return
        isInitialized = true
        val appContext = context.applicationContext
        ioScope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    mainHandler.post {
                        preloadInterstitial(appContext)
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "MobileAds initialization skipped or failed", e)
            }
        }
    }

    fun preloadInterstitial(context: Context) {
        if (!BuildConfig.ENABLE_ADMOB) return
        val appContext = context.applicationContext
        mainHandler.post {
            if (isLoadingInterstitial || interstitialAd != null) return@post
            isLoadingInterstitial = true
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                appContext,
                TEST_INTERSTITIAL_AD_UNIT_ID,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoadingInterstitial = false
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingInterstitial = false
                        interstitialAd = null
                        Log.w(TAG, "Interstitial failed to load: ${error.message}")
                    }
                },
            )
        }
    }

    fun maybeShowInterstitial(
        activity: Activity?,
        actionsThreshold: Int = 2,
        cooldownMs: Long = 45_000L,
        onProceed: () -> Unit,
    ) {
        if (!BuildConfig.ENABLE_ADMOB || activity == null || activity.isFinishing || activity.isDestroyed) {
            onProceed()
            return
        }

        navigationCounter += 1
        val now = System.currentTimeMillis()
        val cooldownPassed = lastInterstitialShownAtMs == 0L || (now - lastInterstitialShownAtMs) >= cooldownMs
        val readyAd = interstitialAd

        if (navigationCounter >= actionsThreshold && cooldownPassed && readyAd != null) {
            interstitialAd = null
            lastInterstitialShownAtMs = now
            navigationCounter = 0

            readyAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadInterstitial(activity.applicationContext)
                    onProceed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Interstitial failed to show: ${adError.message}")
                    preloadInterstitial(activity.applicationContext)
                    onProceed()
                }
            }
            readyAd.show(activity)
        } else {
            if (readyAd == null) {
                preloadInterstitial(activity.applicationContext)
            }
            onProceed()
        }
    }
}

@Composable
fun AdMobBannerBar(
    applyNavBarPadding: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!BuildConfig.ENABLE_ADMOB) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val slmColors = LocalSlmColors.current
    var adViewRef by remember { mutableStateOf<AdView?>(null) }

    DisposableEffect(lifecycleOwner, adViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { adViewRef?.resume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { adViewRef?.pause() }
                Lifecycle.Event.ON_DESTROY -> runCatching { adViewRef?.destroy() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { adViewRef?.destroy() }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(slmColors.glassFill)
            .then(if (applyNavBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(vertical = 2.dp)
            .heightIn(min = 50.dp)
            .testTag("admob_banner_bar"),
        contentAlignment = Alignment.Center,
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { ctx ->
                    AdView(ctx).apply {
                        val adaptiveSize = runCatching {
                            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, adWidthDp)
                        }.getOrDefault(AdSize.BANNER)
                        setAdSize(adaptiveSize)
                        adUnitId = AdMobManager.TEST_BANNER_AD_UNIT_ID
                        loadAd(AdRequest.Builder().build())
                        adViewRef = this
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
