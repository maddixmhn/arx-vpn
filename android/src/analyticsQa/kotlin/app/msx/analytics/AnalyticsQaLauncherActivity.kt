package app.msx.analytics

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import app.msx.MainActivity

/** Test-only ingress; never forward external URI data, extras, referrers, or clip data. */
class AnalyticsQaLauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        setIntent(Intent(Intent.ACTION_MAIN))
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onNewIntent(intent: Intent) {
        val cleanIntent = Intent(Intent.ACTION_MAIN)
        setIntent(cleanIntent)
        super.onNewIntent(cleanIntent)
    }
}
