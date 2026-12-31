package app.msx

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.svg.SvgDecoder
import app.msx.core.XrayController
import app.msx.core.platform.LocaleManager
import app.msx.data.settings.SettingsRepository
import app.msx.di.AppContainer

class MsxApp : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base, SettingsRepository.readLanguageTag(base)))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        LocaleManager.reassert(SettingsRepository.readLanguageTag(this))
    }

    override fun onCreate() {
        super.onCreate()
        if (app.msx.core.TunnelWatch.isOwnProcess()) return   // the watcher needs nothing of the app
        app.msx.core.PlatformHttpGuard.install()

        container = AppContainer(this)
        app.msx.core.KeepAlive.readLastExit(this)

        app.msx.core.MsxWidgetProvider.follow(this)

        XrayController.warmUp(this)
        runCatching {
            getSystemService(android.app.NotificationManager::class.java)
                ?.cancel(app.msx.core.VpnNotifications.NOTIFICATION_ID)
        }
        runCatching { app.msx.core.Ikev2Controller.reconcileAtLaunch(this) }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .build()
}
