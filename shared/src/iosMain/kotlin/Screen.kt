package arx

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.delay
import platform.Foundation.*
import platform.UIKit.UIViewController

internal actual fun preferredPersian() = NSLocale.preferredLanguages.firstOrNull().toString().startsWith("fa")

fun root(phone: Phone, start: String, language: String): UIViewController = ComposeUIViewController {
    var fa by remember { mutableStateOf(if (language.isEmpty()) preferredPersian() else language == "fa") }
    var page by remember { mutableStateOf(Page.entries.find { it.name == start } ?: Page.Home) }
    var status by remember { mutableStateOf(phone.state()) }
    var input by remember { mutableStateOf("") }
    var serverList by remember { mutableStateOf(phone.servers()) }
    var sourceList by remember { mutableStateOf(phone.sources()) }
    var selection by remember { mutableIntStateOf(phone.selected()) }
    var kill by remember { mutableStateOf(phone.killSwitch()) }
    LaunchedEffect(Unit) {
        while (true) {
            status = phone.state()
            serverList = phone.servers()
            sourceList = phone.sources()
            selection = phone.selected()
            kill = phone.killSwitch()
            delay(400)
        }
    }
    fun t(en: String, persian: String) = if (fa) persian else en
    CompositionLocalProvider(LocalLayoutDirection provides if (fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = darkColorScheme(primary = Color.White, onPrimary = Color.Black,
            background = Color.Black, surface = Color.Black, onSurface = Color.White)) {
            Column(Modifier.fillMaxSize().background(Color.Black).safeContentPadding().imePadding().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(42.dp)) {
                        val p = Path()
                        val s = size.width / 512
                        val xy = listOf(116,92,182,92,182,138,223,138,223,92,289,92,289,138,330,138,
                            330,92,396,92,396,188,352,236,404,420,306,420,256,300,206,420,108,420,160,236,116,188)
                        p.moveTo(116*s,92*s)
                        for (i in 2 until xy.size step 2) p.lineTo(xy[i]*s,xy[i+1]*s)
                        p.close()
                        drawPath(p, Color.White)
                    }
                    Text("ARX VPN", fontWeight = FontWeight.Black, fontSize = 23.sp, color = Color.White)
                }
                val message = when (status) {
                    "on" -> t("Connected", "متصل")
                    "busy" -> t("Please wait", "کمی صبر کنید")
                    "error" -> t("Could not complete this action", "انجام این کار ممکن نشد")
                    "device" -> t("VPN needs a real device", "اتصال به دستگاه واقعی نیاز دارد")
                    "unsupported" -> t("Not on iPhone yet", "هنوز در آیفون در دسترس نیست")
                    else -> t("Disconnected", "قطع")
                }
                Text(message, color = Color.LightGray, modifier = Modifier.padding(10.dp))
                val names = serverList.lines().filter { it.isNotBlank() }
                val current = names.getOrNull(selection)
                if (page == Page.Home) {
                    Text(t("ARX collects no data. Your VPN provider can see your traffic.",
                        "آرکس داده‌ای جمع نمی‌کند. ارائه‌دهندهٔ VPN می‌تواند ترافیک شما را ببیند."),
                        color = Color.LightGray, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    val active = status == "on"
                    val pick = current == null && !active
                    Box(Modifier.size(174.dp).border(2.dp, Color.White, CircleShape)
                        .clickable(enabled = pick || status !in listOf("device","busy")) {
                            if (pick) page = Page.Sources else phone.perform("toggle","")
                        }, contentAlignment = Alignment.Center) {
                        Text(if (pick) t("Add a server","افزودن سرور") else if (active) t("Disconnect","قطع اتصال")
                            else if (status == "device") t("Simulator","شبیه‌ساز") else t("Connect","اتصال"),
                            color = Color.White, fontSize = 20.sp)
                    }
                    Text(current.orEmpty(), Modifier.padding(12.dp), color = Color.White, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                } else key(page) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Text(page.label(fa), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        when (page) {
                            Page.Servers -> {
                                if (names.isEmpty()) Text(t("No servers yet", "هنوز سروری ندارید"), color = Color.LightGray)
                                if (names.isEmpty()) TextButton(onClick = { page = Page.Sources }) { Text(t("Add a server","افزودن سرور")) }
                                names.forEachIndexed { i, name ->
                                    TextButton(onClick = { phone.perform("select",i.toString()); page = Page.Home }) {
                                        Text((if (i == selection) "✓ " else "") + name)
                                    }
                                }
                            }
                            Page.Sources -> {
                                Text(t("Server link or HTTPS subscription","پیوند سرور یا اشتراک HTTPS"), color = Color.White)
                                BasicTextField(input, { input = it }, Modifier.fillMaxWidth().border(1.dp,Color.Gray).padding(14.dp),
                                    textStyle = TextStyle(color = Color.White), singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(), cursorBrush = SolidColor(Color.White))
                                if (names.isNotEmpty()) TextButton(onClick = { page = Page.Servers }) {
                                    Text(t("View servers","مشاهدهٔ سرورها") + " (" + names.size + ")")
                                }
                                if (input.isNotBlank()) Button(onClick = { phone.perform("add",input.trim()); input = "" }) {
                                    Text(t("Import","وارد کردن"))
                                }
                                Text(t("Public servers can see which sites you visit.","سرورهای عمومی می‌توانند سایت‌هایی را که می‌بینید تشخیص دهند."), color = Color.LightGray)
                                TextButton(onClick = { phone.perform("feed","") }) { Text(t("Load signed sources","دریافت منابع امضاشده")) }
                                sourceList.lines().filter { it.isNotBlank() }.forEachIndexed { i, name ->
                                    TextButton(onClick = { phone.perform("source",i.toString()) }) { Text(name) }
                                }
                            }
                            Page.Settings -> {
                                TextButton(onClick = { fa = !fa; phone.perform("language",if (fa) "fa" else "en") }) { Text(if (fa) "English" else "فارسی") }
                                TextButton(onClick = { phone.perform("kill","") }) {
                                    Text(t("Kill switch","قطع اینترنت هنگام اختلال") + if (kill) " ✓" else " ○")
                                }
                                Text(t("Kill switch changes apply on the next connection.",
                                    "تغییر قطع خودکار از اتصال بعدی اعمال می‌شود."), color = Color.LightGray)
                                Text(t("VLESS, VMess, Trojan and Shadowsocks. Other protocols are not on iPhone yet.",
                                    "VLESS، VMess، Trojan و Shadowsocks. پروتکل‌های دیگر هنوز در آیفون در دسترس نیستند."), color = Color.LightGray)
                            }
                            else -> Unit
                        }
                    }
                }
                HorizontalDivider(color = Color.DarkGray)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Page.entries.forEach { item ->
                        Text(item.label(fa), Modifier.clickable { page = item }.padding(vertical = 16.dp),
                            color = if (page == item) Color.White else Color.LightGray,
                            fontWeight = if (page == item) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}
