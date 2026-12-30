# Public server sources

The workflow checks every listed feed at 00:20, 06:20, 12:20 and 18:20 UTC.
[The manifest](../lists/sources.txt) gives exact paths and upstream schedules where known.
Dates below refer to the existing manifest review or the December 31 proxy documentation review.
Direct downloads were blocked on December 31. Repository licences alone do not establish permission to use individual accounts.

| Repository | Licence | Feed | Last review |
| --- | --- | --- | --- |
| [barry-far/V2ray-Config](https://github.com/barry-far/V2ray-Config) | MIT | Share links | 2026-12-29 |
| [MatinGhanbari/v2ray-configs](https://github.com/MatinGhanbari/v2ray-configs) | MIT | Share links | 2026-12-29 |
| [mahdibland/V2RayAggregator](https://github.com/mahdibland/V2RayAggregator) | GPL-3.0 | Share links | 2026-12-29 |
| [igareck/vpn-configs-for-russia](https://github.com/igareck/vpn-configs-for-russia) | GPL-3.0 | VLESS | 2026-12-29 |
| [Au1rxx/free-vpn-subscriptions](https://github.com/Au1rxx/free-vpn-subscriptions) | MIT | Share links | 2026-12-29 |
| [MahanKenway/Freedom-V2Ray](https://github.com/MahanKenway/Freedom-V2Ray) | MIT | Share links | 2026-12-29 |
| [patterniha/Free-Configs](https://github.com/patterniha/Free-Configs) | MIT | Share links | 2026-12-29 |
| [4n0nymou3/multi-proxy-config-fetcher](https://github.com/4n0nymou3/multi-proxy-config-fetcher) | MIT | Share links | 2026-12-29 |
| [0xRadikal/Free-v2ray-Configs](https://github.com/0xRadikal/Free-v2ray-Configs) | MIT | Share links | 2026-12-29 |
| [morpheusadam/v2ray-config](https://github.com/morpheusadam/v2ray-config) | MIT | Share links | 2026-12-29 |
| [Leechuihui/FreeHarbor](https://github.com/Leechuihui/FreeHarbor) | MIT | Share links | 2026-12-29 |
| [BS1388/SUB-USA](https://github.com/BS1388/SUB-USA) | GPL-3.0 | VLESS | 2026-12-29 |
| [ShatakVPN/ConfigForge-V2Ray](https://github.com/ShatakVPN/ConfigForge-V2Ray) | GPL-3.0 | Share links | 2026-12-29 |
| [ninjastrikers/Nexus-nodes](https://github.com/ninjastrikers/Nexus-nodes) | MIT | Share links | 2026-12-29 |
| [hans-thomas/v2ray-subscription](https://github.com/hans-thomas/v2ray-subscription) | MIT | Share links | 2026-12-29 |
| [MustafaBaqer/VestraNet-Nodes](https://github.com/MustafaBaqer/VestraNet-Nodes) | MIT | Share links | 2026-12-29 |
| [Firmfox/proxify](https://github.com/Firmfox/proxify) | GPL-3.0 | VLESS | 2026-12-29 |
| [YawStar/Proxy-Hunter](https://github.com/YawStar/Proxy-Hunter) | MIT | Share links | 2026-12-29 |
| [monosans/proxy-list](https://github.com/monosans/proxy-list) | MIT | SOCKS5 and HTTP CONNECT | 2026-12-31 |
| [proxifly/free-proxy-list](https://github.com/proxifly/free-proxy-list) | GPL-3.0 | SOCKS5 and HTTP CONNECT | 2026-12-31 |

## Publication

Both tunnel files require two HTTPS 204 responses through Xray. The fastest 150 go into
`fast.txt`. `all.txt` contains all successes within the run budget. SOCKS5 and HTTP CONNECT
proxies need two certificate-checked HTTPS downloads. They stay in the separate low-trust
feed, off by default. HTTP CONNECT tests HTTPS destinations. It does not establish TLS
to the proxy itself.

The collector limits each response to 8 MiB. It accepts plain or base64 links, sing-box
outbounds and simple Clash proxy maps. YAML tags, anchors, includes and complex flow
maps are unsupported. Only TCP, WebSocket, HTTP upgrade and gRPC transports are
converted. Hysteria2 and TUIC can be read but lack a live UDP check.

The release report records the first failed download or run with zero readable entries
for each URL. A readable entry resets the timer. After seven days the job summary names
the affected URLs. A run with no verified entries for a file keeps its previous release
asset. The report still advances. A retained file may contain older results.

## Not used

- mahsanet/MahsaFreeConfig has no licence in the previous review. No licence was
  confirmed for Surfboardv2ray/TGParse, ircfspace/cf2dns or ircfspace/shirokhorshid-cleanip.
  Clean-address recovery has no active input until a licensed feed is verified.
- The [manifest exclusions](../lists/sources.txt) also cover unlicensed lists,
  suspected private subscriptions, shops and stale mirrors.
- [VPN Gate](https://www.vpngate.net/en/) offers public OpenVPN profiles. The collector
  cannot verify them. No permitted, testable feed was confirmed for WireGuard,
  AmneziaWG, Psiphon or DNS tunnels. Keep WARP registration on the device.
- Use Tor's bundled transports and [official bridge distribution](https://bridges.torproject.org/).
  Never collect or republish individual bridges.

## To check

Review on 2026-12-31. Before enabling a candidate, confirm permission for public use,
a December update and readable entries absent from the existing feeds. Compare parsed
servers, ignoring labels. The web index could not establish all three conditions.

| GitHub repository | Evidence or missing check |
| --- | --- |
| mehdirzfx/v2ray-sub | Apache-2.0. Earlier review found an index of other feeds. |
| mohammadaz2/v2rayConfigsForYou | Licence and payload unconfirmed. |
| lm705/vair | GPL-3.0. Check share links and overlap. |
| linzjian666/chromego_extractor | MIT, active, but its list was empty (`proxies: []`) on 2026-12-31. |
| VPN-Subcription-Links/ClashX-V2Ray-TopFreeProxy | Licence unconfirmed. |
| Leadaxe/LxBox | GPL-3.0. Check feed paths and overlap. |
| hiddify/hiddify-app | GPL-3.0. Recheck test.configs/free_configs. Two collectors already listed. |
| MrErrorSan/free-v2ray-clash-verge-config | Recheck licence and YAML compatibility. |

Repeat the topic search for v2ray-config, free-v2ray, clash-config, sing-box-config
and hysteria2 with live GitHub access. Topic membership does not verify a feed.

### [WhiteDNS](https://github.com/WhiteDNS)

| Repository | Licence and list evidence |
| --- | --- |
| WhiteVPN | GPL-3.0-only. Built-in subscription. Public redistribution permission unconfirmed. |
| WhiteVPN-Desktop | GPL-3.0. Verify the default subscription against Android. |
| WhiteDNS-Android | Source-available only. Bundled resolver assets. No code copied. |
| iampedii/whitedns-sub | **Used.** The team's own subscription, 788 links and 8 behind Cloudflare on 2026-12-31. No licence file; links only, no code. |
| WhiteDNS-Wizard | Licence and public feed unconfirmed. |
| WhiteDNS-cleanip-finder | Scanner. No licensed static address feed confirmed. Do not scan ranges. |
| whitegame-catalog | Repository contents and licence unconfirmed. |
| CottenDNS | client_resolvers.simple is listed. MIT and Apache-2.0 notices appear in the repository. File-specific terms unconfirmed. |

The subscription URLs and complete resolver inventory still need verification.
