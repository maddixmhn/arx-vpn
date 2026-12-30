package app.msx.analytics

import android.content.Context
import app.msx.ui.platform.AnalyticsQaConsent
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private var qaController: AnalyticsQaConsent? = null

@Synchronized
fun createAnalyticsQaConsent(context: Context): AnalyticsQaConsent? {
    if (context.packageName != "app.arx.vpn.analyticsqa") return null
    return qaController ?: FirebaseAnalyticsQa(context.applicationContext).also { qaController = it }
}

private class FirebaseAnalyticsQa(context: Context) : AnalyticsQaConsent {
    private val prefs = context.getSharedPreferences("analytics_qa_consent_v1", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(false)
    override val enabled: StateFlow<Boolean> = state.asStateFlow()
    private val gate = ConsentGate(object : ConsentGate.Store {
        override fun granted(): Boolean = prefs.getBoolean("granted", false)
        override fun save(value: Boolean): Boolean = prefs.edit().putBoolean("granted", value).commit()
    }) {
        // The QA manifest removes FirebaseInitProvider. This factory is called
        // only after the separate tester has explicitly granted consent.
        checkNotNull(FirebaseApp.initializeApp(context)) { "Missing QA Firebase configuration" }
        FirebaseBackend(FirebaseAnalytics.getInstance(context))
    }

    init {
        runCatching { gate.restore() }
        state.value = gate.isEnabled
    }

    @Synchronized
    override fun setAllowed(allow: Boolean): Result<Unit> {
        val success = runCatching { gate.setAllowed(allow) }.getOrDefault(false)
        state.value = gate.isEnabled
        return if (success) Result.success(Unit) else Result.failure(IllegalStateException("QA analytics consent change failed"))
    }
}

private class FirebaseBackend(private val analytics: FirebaseAnalytics) : ConsentGate.Backend {
    private fun consent(analyticsStorage: FirebaseAnalytics.ConsentStatus) = mapOf(
        FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to analyticsStorage,
        FirebaseAnalytics.ConsentType.AD_STORAGE to FirebaseAnalytics.ConsentStatus.DENIED,
        FirebaseAnalytics.ConsentType.AD_USER_DATA to FirebaseAnalytics.ConsentStatus.DENIED,
        FirebaseAnalytics.ConsentType.AD_PERSONALIZATION to FirebaseAnalytics.ConsentStatus.DENIED,
    )

    override fun enable() {
        analytics.setAnalyticsCollectionEnabled(false)
        analytics.setConsent(consent(FirebaseAnalytics.ConsentStatus.GRANTED))
        analytics.setAnalyticsCollectionEnabled(true)
    }

    override fun disableAndReset() {
        // Try every revocation operation, even if one fails; report no success otherwise.
        val disabled = runCatching { analytics.setAnalyticsCollectionEnabled(false) }.isSuccess
        val denied = runCatching { analytics.setConsent(consent(FirebaseAnalytics.ConsentStatus.DENIED)) }.isSuccess
        val reset = runCatching { analytics.resetAnalyticsData() }.isSuccess
        check(disabled && denied && reset) { "QA analytics revocation failed" }
    }
}
