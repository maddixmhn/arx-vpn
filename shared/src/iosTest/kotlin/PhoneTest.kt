package arx

import kotlin.test.*

class PhoneTest {
    @Test fun navigation() {
        assertEquals(listOf("Home", "Servers", "Sources", "Settings"), Page.entries.map { it.label(false) })
        assertEquals(listOf("خانه", "سرورها", "منابع", "تنظیمات"), Page.entries.map { it.label(true) })
    }
}
