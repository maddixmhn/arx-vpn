#!/usr/bin/env python3
"""Turns the ZedSecure source in app/ into ARX VPN. The build runs it on a fresh checkout, so app/ itself stays
close to upstream and new releases merge cleanly. It stops when upstream moved something it relies on."""
import pathlib, re, shutil, subprocess, sys

HERE = pathlib.Path(__file__).resolve().parent
APP = HERE.parent / "app"
REPO, KT = "maddixmhn/archadex", "dev/cluvex/zedsecure"
TOWER = ("M136,132 h56 v44 h36 v-44 h56 v44 h36 v-44 h56 v116 l-24,28 v104 h-60 v-60 a36,36 0 0 0 -72,0 v60 h-60 "
         "v-104 l-24,-28 Z")


def edit(path, *pairs):
    file = APP / path
    text = file.read_text(encoding="utf8")
    for old, new in pairs:
        if old not in text:
            sys.exit(f"{path}: '{old}' is gone; adjust brand/apply.py")
        text = text.replace(old, new)
    file.write_text(text, encoding="utf8")


if "--anywhere" not in sys.argv and subprocess.run(["git", "diff", "--quiet", "HEAD", "--", str(APP)]).returncode:
    sys.exit("app/ has uncommitted changes")

for file in APP.glob("*/src/**/values*/strings.xml"):
    text = file.read_text(encoding="utf8")
    file.write_text(re.sub(r"ZedSecure(?: VPN)?", "ARX VPN", text), encoding="utf8")

edit("app/build.gradle.kts", ('applicationId = "com.zedsecure.vpn"', 'applicationId = "ir.maddix.arxvpn"'))
edit("desktop/build.gradle.kts", ('packageName = "ZedSecure"', 'packageName = "ARX VPN"'), ('"ZedSecure VPN client"', '"ARX VPN client"'),
     ("ZEDSECURE_", "ARXVPN_"), ('packageName = "zedsecure"', 'packageName = "arx-vpn"'), ('menuGroup = "ZedSecure"', 'menuGroup = "ARX VPN"'))
common, desktop = f"shared/src/commonMain/kotlin/{KT}", f"desktop/src/main/kotlin/{KT}/desktop"
edit(f"{common}/data/update/UpdateChecker.kt", ('"com.zedsecure.vpn"', '"ir.maddix.arxvpn"'), ('"CluvexStudio/ZedSecure"', f'"{REPO}"'),
     ('"ZedSecure-$version-', '"ARX-VPN-$version-'))
edit(f"{desktop}/platform/WindowsUpdater.kt", ('"ZedSecure-$version-', '"ARX-VPN-$version-'))
edit(f"{desktop}/Gui.kt", ('"ZedSecure $BUILD_VERSION"', '"ARX VPN $BUILD_VERSION"'), ('"ZedSecure is already', '"ARX VPN is already'),
     ('"ZedSecure"', '"ARX VPN"'), ('"ZedSecure · "', '"ARX VPN · "'))
edit(f"{desktop}/TrayMenu.kt", ("zedsecure-ZedSecure", "arx-vpn-ARX VPN"), ("--app-name=ZedSecure", "--app-name=ARX VPN"))
# Own folders and adapters, so both apps can live on one computer.
for path in (f"{desktop}/platform/DesktopKeyValueStore.kt", f"{desktop}/core/DesktopGeoAssets.kt"):
    edit(path, ('Roaming", "ZedSecure"', 'Roaming", "ARX VPN"'), ("Application Support/ZedSecure", "Application Support/ARX VPN"))
for path in ("HevWindowsTun.kt", "ZeptunTun.kt"):
    edit(f"{desktop}/core/{path}", ('ADAPTER = "ZedSecure"', 'ADAPTER = "ARX VPN"'))

android = f"app/src/main/java/{KT}"
for path in ("core/ZedVpnService.kt", "core/SingBoxEngine.kt"):
    edit(f"{android}/{path}", ('ifBlank { "ZedSecure" }', 'ifBlank { "ARX VPN" }'))
edit(f"{android}/platform/AndroidPlatform.kt", ('newPlainText("ZedSecure"', 'newPlainText("ARX VPN"'))

for file in APP.glob("*/src/**/drawable/ic_launcher_*.xml"):
    text = file.read_text(encoding="utf8")
    if "background" in file.name:
        text = text.replace("#C7F24E", "#0A0A0A")
    else:
        text = re.sub(r'pathData="[^"]*"', f'pathData="{TOWER}"', text, count=1).replace("#15170B", "#FAFAFA")
    file.write_text(text, encoding="utf8")
res = APP / "app/src/main/res"
for size in ("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"):
    for name in ("ic_launcher", "ic_launcher_round"):
        (res / f"mipmap-{size}/{name}.webp").unlink()
        shutil.copy(HERE / f"icons/mipmap/{name}-{size}.png", res / f"mipmap-{size}/{name}.png")
for kind in ("svg", "png", "ico", "icns"):
    shutil.copy(HERE / f"icons/arx-vpn.{kind}", APP / f"desktop/icons/zedsecure.{kind}")

# The look: our mark, black and white, and the Noir design first.
ui = f"{common}/ui"
edit(f"{ui}/glass/GlassIcons.kt", ("M161 111 L413.5 111 L174.75 331 L351 331 L413.5 401 L98.5 401 L98.5 298.5 L226 181 L98.5 181 Z", TOWER))
edit(f"{ui}/glass/GlassZ.kt", ("ZX = 98.5f", "ZX = 136f"), ("ZY = 111f", "ZY = 132f"), ("ZW = 315f", "ZW = 240f"), ("ZH = 290f", "ZH = 248f"))
drawables = APP / "shared/src/commonMain/composeResources/drawable"
for file in [APP / "app/src/main/res/drawable/ic_tile_zed.xml", *drawables.glob("ic_zed_*.xml"), *drawables.glob("ic_tray_*.xml")]:
    text, n = re.subn(r'pathData="M(?:161,111|180,140|174\.45,131\.53) [^"]*"', f'pathData="{TOWER}"', file.read_text(encoding="utf8"))
    if n != 1:
        sys.exit(f"{file.name}: the mark is gone; adjust brand/apply.py")
    file.write_text(text, encoding="utf8")
shutil.copy(HERE / "tv_banner.xml", APP / "app/src/main/res/drawable/tv_banner.xml")
edit(f"{common}/domain/model/AppSettings.kt", ("appDesign: AppDesign = AppDesign.Bento", "appDesign: AppDesign = AppDesign.Noir"))
edit(f"{common}/domain/model/NoirPrefs.kt", ("accent: NoirAccent = NoirAccent.Lime", "accent: NoirAccent = NoirAccent.Chalk"))
edit(f"{android}/data/settings/SettingsRepository.kt", ('putString("app_design", AppDesign.Bento.name)', 'putString("app_design", AppDesign.Noir.name)'))
SHADES = {"C7F24E": "F2F2EF", "DDFB86": "FFFFFF", "B6E23B": "D9D9D4", "15170B": "0A0A0A", "1A2200": "0A0A0A"}

# The brand palette: neutral greys. Green, amber and red stay, because they carry meaning.
def palette(name, **colors):
    path = APP / f"{ui}/bento/BentoPalette.kt"
    text = path.read_text(encoding="utf8")
    start = text.index(f"val {name} = BentoColors(")
    end = text.index("\n    )\n", start)
    block = text[start:end]
    for key, value in colors.items():
        value = f"BentoTone(Color(0xFF{value[0]}), Color(0xFF{value[1]}))" if isinstance(value, tuple) else f"Color(0x{value})" if len(value) == 8 else f"Color(0xFF{value})"
        block, n = re.subn(rf"(\n\s+{key} = ).*,", lambda m: m.group(1) + value + ",", block)
        if n != 1:
            sys.exit(f"BentoPalette.{name}.{key} is gone; adjust brand/apply.py")
    path.write_text(text[:start] + block + text[end:], encoding="utf8")


palette("BrandDark", ground="0A0A0A", surface="151515", surface2="202020", line="383838", ink="FAFAFA", muted="A8A8A8", stage="1B1B1B", onStage="FAFAFA",
        lime="F2F2EF", onLime="0A0A0A", blue=("1C1F22", "DDE3E8"), violet=("232323", "E8E8E8"), cyan=("1A2120", "DCE6E4"), pink=("262122", "ECE2E4"),
        coral=("27211E", "ECE4DF"), selected="2C2C2C", dock="171717")
palette("BrandLight", ground="F7F7F5", surface="ECECE9", surface2="DEDEDA", line="C4C4BF", ink="0A0A0A", muted="565656", stage="E0E0DC", onStage="0A0A0A",
        chipOnStage="14000000", goodOnStage="16803F", lime="0A0A0A", onLime="FAFAFA", blue=("E0E5E9", "26313A"), violet=("E4E4E2", "2A2A2A"),
        cyan=("DFE7E5", "24332F"), pink=("EBE1E3", "3B282C"), coral=("EBE3DE", "3B2D26"), selected="D6D6D1", dock="FFFFFF")
edit(f"{ui}/theme/Color.kt", ("0xFFFF5FA2", "0xFFBDBDB8"), ("0xFF7A5CFF", "0xFF6E6E6E"), ("0xFF2A1361", "0xFF1A1A1A"), ("0xFF37E0D8", "0xFFD9D9D4"))
edit(f"{ui}/theme/Personalization.kt", ("Color(0xFF1B7A3C) else ZedLime", "Color(0xFF1B7A3C) else Color(0xFF7BE495)"))
edit(f"{ui}/servers/AutoSelectUi.kt", ("AutoSelect.Phase.Ok -> ZedLime", "AutoSelect.Phase.Ok -> androidx.compose.ui.graphics.Color(0xFF7BE495)"))
edit(f"{common}/domain/model/AppSettings.kt", ("themeMode: ThemeMode = ThemeMode.System", "themeMode: ThemeMode = ThemeMode.Dark"))

# Gone, not hidden: donations to the upstream author, its store pages and rating prompts, and the update check,
# which has no public address of ours to ask yet.
def cut(path, start):
    file = APP / path
    text = file.read_text(encoding="utf8")
    if text.count(start) != 1:
        sys.exit(f"{path}: '{start[:70]}' is there {text.count(start)} times; adjust brand/apply.py")
    begin = i = text.index(start)
    depth = 0
    while depth or text[i] != "\n":
        depth += {"(": 1, "{": 1, ")": -1, "}": -1}.get(text[i], 0)
        i += 1
    file.write_text(text[:begin] + text[i + 1:], encoding="utf8")


noir, screen = f"{ui}/noir/NoirSettingsRoot.kt", f"{ui}/settings/SettingsScreen.kt"
rate, support, update = "stringResource(if (fromPlay) Res.string.rate_title", "stringResource(Res.string.support_title)", "stringResource(Res.string.update_check_title)"
for name in (rate, update):
    cut(noir, " " * 16 + "NoirSettingsEntry(\n" + " " * 20 + name)
    cut(screen, " " * 12 + "SettingsMenuRow(\n" + " " * 16 + name)
    cut(screen, " " * 12 + "GlassEntry(\n" + " " * 16 + name)
cut(noir, " " * 8 + "NoirSettingsEntry(\n" + " " * 12 + support)
cut(noir, " " * 12 + "NoirSettingsGroup(\n" + " " * 16 + "title = null,\n" + " " * 16 + "modifier = Modifier.tourTargetInPage(TourTargets.SETTINGS_SUPPORT)")
cut(screen, " " * 8 + "SettingsGroup(modifier = Modifier.tourTargetInPage(TourTargets.SETTINGS_SUPPORT)) {")
cut(screen, " " * 12 + "GlassEntry(" + support)
for key in ("support", "rate", "update"):
    cut(screen, " " * 8 + "add(dev.cluvex.zedsecure.ui.bento.BentoHubEntry(\n" + " " * 12 + f'key = "{key}"')
cut(f"{ui}/onboarding/TourSteps.kt", " " * 4 + "TourStep(\n" + " " * 8 + "target = TourTargets.SETTINGS_SUPPORT")
edit(screen, ("SettingsPage.Support -> SupportPage(contentPadding, modifier)", "SettingsPage.Support -> {}"))
(APP / f"{ui}/settings/SupportPage.kt").unlink()
edit(f"{common}/domain/model/AppSettings.kt", ("rateNeverAsk: Boolean = false", "rateNeverAsk: Boolean = true"))
version = (HERE / "VERSION").read_text().strip()
properties = APP / "gradle.properties"
properties.write_text(re.sub(r"(?m)^zedsecure\.versionName=.*$", f"zedsecure.versionName={version}", properties.read_text(encoding="utf8")), encoding="utf8")

# About: our page. The licences of the base and the engines stay one tap away, as AGPL-3.0 and GPL-3.0 require.
about = f"{ui}/settings/AboutSheet.kt"
text = (APP / about).read_text(encoding="utf8")
start = text.index("            SettingsMenuRow(\n                title = stringResource(Res.string.about_telegram)")
end = text.index("            SettingsMenuRow(\n                title = stringResource(Res.string.about_github)")
text = text[:start] + text[end:]
for old, new in (('subtitle = "github.com/CluvexStudio",', 'subtitle = "github.com/maddixmhn",'), ('GITHUB_URL = "https://github.com/CluvexStudio"', 'GITHUB_URL = "https://github.com/maddixmhn"'),
                 ('subtitle = "github.com/CluvexStudio/ZedSecure",', 'subtitle = "AGPL-3.0",'), ('subtitle = "github.com/CluvexStudio/Xray-core",', 'subtitle = "MPL-2.0",'),
                 ('subtitle = "github.com/CluvexStudio/AndroidLibXrayLite",', 'subtitle = "LGPL-3.0",'), ('private const val TELEGRAM_URL = "https://t.me/CluvexStudio"\n', "")):
    if old not in text:
        sys.exit(f"{about}: '{old}' is gone; adjust brand/apply.py")
    text = text.replace(old, new)
(APP / about).write_text(text, encoding="utf8")

# Privacy: the card that opened the upstream policy goes; the page itself says what the app does.
privacy = f"{ui}/settings/PrivacyPage.kt"
text = (APP / privacy).read_text(encoding="utf8")
start = text.rindex("        Surface(\n", 0, text.index("platform.openUri(POLICY_URL)"))
depth, i = 0, text.index(") {\n", text.index("platform.openUri(POLICY_URL)")) + 2
while True:
    depth += {"{": 1, "}": -1}.get(text[i], 0)
    i += 1
    if depth == 0:
        break
text = re.sub(r"private const val POLICY_URL = .*\n", "", text[:start] + text[i:].lstrip("\n"))
(APP / privacy).write_text(text, encoding="utf8")

# Every other name a person or a network can see: adapters, profiles, folders, file names, links, user agents.
LITERAL = re.compile(r'"(?:[^"\\\n]|\\.)*"')
KEEP = re.compile(r"dev[./]cluvex|zedsecureBackup|https://github\.com/CluvexStudio/")


def rename(match):
    word = match.group(0)
    if KEEP.search(word):
        return word
    word = word.replace("User-Agent: ZedSecure", "User-Agent: ARX-VPN").replace("ZedSecure/$", "ARX-VPN/$").replace("ZedSecure-", "ARX-VPN-")
    return word.replace("ZedSecure", "ARX VPN").replace("zedsecure", "arxvpn").replace("ZEDSECURE_", "ARXVPN_").replace('"Cluvex"', '"ARX"')


left = []
for file in [f for f in APP.glob("*/src/**/*") if f.suffix in (".kt", ".xml")]:
    text = old = file.read_text(encoding="utf8")
    if file.suffix == ".kt":
        text = re.sub(r'((?:userAgent(?:: String)? = |"User-Agent", |USER_AGENT = )")ZedSecure"', r'\1ARX-VPN"', text)
        text = "\n".join(line if line.lstrip().startswith(("import ", "package ")) else LITERAL.sub(rename, line) for line in text.split("\n"))
        text = text.replace('LAN_DEFAULT_USER = "zed"', 'LAN_DEFAULT_USER = "arx"')
    else:
        text = text.replace(">ZedLime<", ">ARX<").replace('android:scheme="zedsecure"', 'android:scheme="arxvpn"')
    text = "\n".join(line if "NoirAccent.Lime to" in line else re.sub("|".join(SHADES), lambda m: SHADES[m.group(0)], line) for line in text.split("\n"))
    if text != old:
        file.write_text(text, encoding="utf8")
    seen = LITERAL.findall("\n".join(l for l in text.split("\n") if not l.lstrip().startswith(("import ", "package ")))) if file.suffix == ".kt" else re.findall(r">[^<@]*<", text)
    left += [f"{file.relative_to(APP)}: {w}" for w in seen if re.search(r"zed ?secure|zedlime|cluvex", w, re.I) and not KEEP.search(w)]
if left:
    sys.exit("The old name is still visible:\n" + "\n".join(left))
print("ARX VPN")
