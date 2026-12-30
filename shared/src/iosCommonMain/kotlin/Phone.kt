package arx

internal expect fun preferredPersian(): Boolean

internal enum class Page(val en: String, val fa: String) {
    Home("Home", "خانه"), Servers("Servers", "سرورها"),
    Sources("Sources", "منابع"), Settings("Settings", "تنظیمات");

    fun label(persian: Boolean) = if (persian) fa else en
}

interface Phone {
    fun state(): String
    fun servers(): String
    fun sources(): String
    fun selected(): Int
    fun killSwitch(): Boolean
    fun perform(action: String, value: String)
}
