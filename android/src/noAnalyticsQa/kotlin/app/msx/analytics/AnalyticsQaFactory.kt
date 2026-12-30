package app.msx.analytics

import android.content.Context
import app.msx.ui.platform.AnalyticsQaConsent

// No Firebase dependency, configuration or runtime consent control in normal builds.
fun createAnalyticsQaConsent(context: Context): AnalyticsQaConsent? = null
