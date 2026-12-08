package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.ui.theme.DashboardThemePreset
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
data class AdMobUiState(
    val isConsentChecked: Boolean = false,
    val canRequestAds: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false,
    val isSdkInitialized: Boolean = false,
    val isRewardedAdReady: Boolean = false,
    val isRewardedAdLoading: Boolean = false
)

object AdMobManager {
    private const val TAG = "KasKUAdMob"
    private const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    // Frequency / retry pacing constants so ad requests never spam the network
    private const val PRELOAD_RETRY_COOLDOWN_MS = 25_000L
    private const val REWARDED_SHOW_COOLDOWN_MS = 10_000L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initializeStarted = AtomicBoolean(false)

    private val _state = MutableStateFlow(AdMobUiState())
    val state: StateFlow<AdMobUiState> = _state.asStateFlow()

    private var cachedRewardedAd: RewardedAd? = null
    private var lastRewardedLoadAttemptMs: Long = 0L
    private var lastRewardedShownMs: Long = 0L

    val bannerAdUnitId: String
        get() = BuildConfig.ADMOB_BANNER_UNIT_ID.trim().ifBlank { TEST_BANNER_UNIT_ID }

    val rewardedAdUnitId: String
        get() = BuildConfig.ADMOB_REWARDED_UNIT_ID.trim().ifBlank { TEST_REWARDED_UNIT_ID }

    fun isRobolectricEnvironment(): Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true) ||
            Build.HARDWARE.equals("robolectric", ignoreCase = true)

    private fun ensureWebViewCacheDirs(appContext: Context) {
        runCatching {
            val cacheRoot = appContext.cacheDir ?: return
            val codeCacheDir = File(cacheRoot, "WebView/Default/HTTP Cache/Code Cache")
            File(codeCacheDir, "js").mkdirs()
            File(codeCacheDir, "wasm").mkdirs()
        }
    }

    fun gatherConsentAndInitialize(activity: Activity) {
        if (isRobolectricEnvironment()) {
            _state.update { it.copy(isConsentChecked = true, canRequestAds = false) }
            return
        }

        val appContext = activity.applicationContext
        ioScope.launch {
            ensureWebViewCacheDirs(appContext)
            withContext(Dispatchers.Main) {
                if (activity.isFinishing || activity.isDestroyed) return@withContext
                runCatching {
                    val params = ConsentRequestParameters.Builder()
                        .setTagForUnderAgeOfConsent(false)
                        .build()
                    val consentInformation = UserMessagingPlatform.getConsentInformation(activity)

                    consentInformation.requestConsentInfoUpdate(
                        activity,
                        params,
                        {
                            _state.update {
                                it.copy(
                                    isConsentChecked = true,
                                    isPrivacyOptionsRequired =
                                        consentInformation.privacyOptionsRequirementStatus ==
                                            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                                )
                            }
                            if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                                if (formError != null) {
                                    Log.w(TAG, "UMP consent form warning: ${formError.message}")
                                }
                                _state.update {
                                    it.copy(
                                        canRequestAds = consentInformation.canRequestAds(),
                                        isPrivacyOptionsRequired =
                                            consentInformation.privacyOptionsRequirementStatus ==
                                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                                    )
                                }
                                if (consentInformation.canRequestAds()) {
                                    initializeMobileAds(appContext)
                                }
                            }
                        },
                        { requestError ->
                            Log.w(TAG, "UMP consent info error: ${requestError.message}")
                            val canRequest = runCatching { consentInformation.canRequestAds() }.getOrDefault(false)
                            _state.update {
                                it.copy(
                                    isConsentChecked = true,
                                    canRequestAds = canRequest,
                                    isPrivacyOptionsRequired =
                                        runCatching {
                                            consentInformation.privacyOptionsRequirementStatus ==
                                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                                        }.getOrDefault(false)
                                )
                            }
                            if (canRequest) {
                                initializeMobileAds(appContext)
                            }
                        }
                    )

                    if (consentInformation.canRequestAds()) {
                        _state.update { it.copy(canRequestAds = true) }
                        initializeMobileAds(appContext)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "UMP initialization skipped: ${err.message}")
                    _state.update { it.copy(isConsentChecked = true) }
                }
            }
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onFinished: (String?) -> Unit) {
        if (isRobolectricEnvironment()) {
            onFinished(null)
            return
        }
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            val consentInfo = runCatching { UserMessagingPlatform.getConsentInformation(activity) }.getOrNull()
            if (consentInfo != null) {
                val canRequest = consentInfo.canRequestAds()
                _state.update {
                    it.copy(
                        canRequestAds = canRequest,
                        isPrivacyOptionsRequired =
                            consentInfo.privacyOptionsRequirementStatus ==
                                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    )
                }
                if (canRequest) {
                    initializeMobileAds(activity.applicationContext)
                }
            }
            onFinished(formError?.message)
        }
    }

    private fun initializeMobileAds(appContext: Context) {
        if (!initializeStarted.compareAndSet(false, true)) return
        ioScope.launch {
            ensureWebViewCacheDirs(appContext)
            withContext(Dispatchers.Main) {
                runCatching {
                    MobileAds.initialize(appContext) {
                        _state.update { it.copy(isSdkInitialized = true) }
                        preloadRewardedAd(appContext, force = true)
                    }
                }.onFailure { err ->
                    initializeStarted.set(false)
                    Log.w(TAG, "MobileAds.initialize failed: ${err.message}")
                }
            }
        }
    }

    fun preloadRewardedAd(context: Context, force: Boolean = false) {
        if (isRobolectricEnvironment()) return
        val current = _state.value
        if (!current.canRequestAds || !current.isSdkInitialized) return
        if (cachedRewardedAd != null || current.isRewardedAdLoading) return

        val now = System.currentTimeMillis()
        if (!force && now - lastRewardedLoadAttemptMs < PRELOAD_RETRY_COOLDOWN_MS) {
            return
        }
        lastRewardedLoadAttemptMs = now
        _state.update { it.copy(isRewardedAdLoading = true) }

        RewardedAd.load(
            context.applicationContext,
            rewardedAdUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    cachedRewardedAd = ad
                    _state.update { it.copy(isRewardedAdReady = true, isRewardedAdLoading = false) }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    cachedRewardedAd = null
                    Log.w(TAG, "RewardedAd failed to load: ${loadAdError.message}")
                    _state.update { it.copy(isRewardedAdReady = false, isRewardedAdLoading = false) }
                }
            }
        )
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        if (isRobolectricEnvironment()) {
            onUnavailable("Mode pengujian lokal: Rewarded Ad hanya tersedia di perangkat Android nyata.")
            return
        }

        val current = _state.value
        if (!current.canRequestAds) {
            gatherConsentAndInitialize(activity)
            onUnavailable("Izin privasi iklan sedang disiapkan. Coba lagi sebentar.")
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastRewardedShownMs < REWARDED_SHOW_COOLDOWN_MS) {
            val waitSeconds = ((REWARDED_SHOW_COOLDOWN_MS - (now - lastRewardedShownMs)) / 1000L).coerceAtLeast(1L)
            onUnavailable("Tunggu $waitSeconds detik sebelum menonton iklan berikutnya.")
            return
        }

        val readyAd = cachedRewardedAd
        if (readyAd != null) {
            presentRewardedAd(activity, readyAd, onRewardEarned, onUnavailable)
            return
        }

        _state.update { it.copy(isRewardedAdLoading = true) }
        RewardedAd.load(
            activity.applicationContext,
            rewardedAdUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    cachedRewardedAd = ad
                    _state.update { it.copy(isRewardedAdReady = true, isRewardedAdLoading = false) }
                    presentRewardedAd(activity, ad, onRewardEarned, onUnavailable)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    cachedRewardedAd = null
                    _state.update { it.copy(isRewardedAdReady = false, isRewardedAdLoading = false) }
                    onUnavailable("Iklan belum tersedia saat ini. Pastikan koneksi internet aktif.")
                }
            }
        )
    }

    private fun presentRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        var rewarded = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                cachedRewardedAd = null
                _state.update { it.copy(isRewardedAdReady = false) }
                preloadRewardedAd(activity.applicationContext, force = true)
                if (!rewarded) {
                    onUnavailable("Tonton iklan sampai selesai untuk membuka tema premium.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                cachedRewardedAd = null
                _state.update { it.copy(isRewardedAdReady = false) }
                onUnavailable("Gagal menampilkan iklan: ${adError.message}")
            }
        }
        lastRewardedShownMs = System.currentTimeMillis()
        ad.show(activity) { _ ->
            rewarded = true
            onRewardEarned()
        }
    }
}

@Composable
fun AdMobBannerBar(
    isOnline: Boolean,
    adState: AdMobUiState,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    if (isPreview || AdMobManager.isRobolectricEnvironment()) return
    if (!isOnline || !adState.canRequestAds || !adState.isSdkInitialized) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isBannerLoaded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_banner_container")
    ) {
        val widthDp = maxWidth.value.toInt().coerceIn(320, 728)
        val adSize: AdSize = remember(widthDp, context) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        }
        val adView = remember(adSize) {
            AdView(context).apply {
                setAdSize(adSize)
                adUnitId = AdMobManager.bannerAdUnitId
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isBannerLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isBannerLoaded = false
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }

        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                adView.destroy()
            }
        }

        AnimatedVisibility(
            visible = isBannerLoaded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun PremiumThemeUnlockDialog(
    preset: DashboardThemePreset,
    isLoadingAd: Boolean,
    onWatchAdClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(preset.primaryDeep, preset.primary, preset.heroGradientEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = "Buka Tema ${preset.displayName}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tonton 1 iklan singkat untuk membuka tema warna dashboard ${preset.displayName} (${preset.subtitle}) secara permanen di perangkat ini.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    color = preset.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, preset.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(preset.primaryDeep, preset.primary, preset.heroGradientEnd)
                                    )
                                )
                        )
                        Column {
                            Text(
                                text = "Tema ${preset.displayName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = preset.onPrimaryContainer
                            )
                            Text(
                                text = "Gratis selamanya setelah iklan selesai",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onWatchAdClick,
                enabled = !isLoadingAd,
                modifier = Modifier.testTag("watch_rewarded_ad_button")
            ) {
                if (isLoadingAd) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Menyiapkan...")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Tonton Iklan")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoadingAd,
                modifier = Modifier.testTag("dismiss_unlock_theme_button")
            ) {
                Text("Nanti Saja")
            }
        }
    )
}
