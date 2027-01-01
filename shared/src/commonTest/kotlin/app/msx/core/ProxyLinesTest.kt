package app.msx.core

import app.msx.domain.config.ProxyLines
import kotlin.test.Test
import kotlin.test.assertEquals

class ProxyLinesTest {
    private val list = "# renewed today\n203.0.113.5:1080\n\nproxy.example.com:8080\n"

    @Test fun socksListGetsItsScheme() = assertEquals(
        "socks://203.0.113.5:1080#203.0.113.5:1080\nsocks://proxy.example.com:8080#proxy.example.com:8080",
        ProxyLines.read(list, "https://example.com/lists/socks5.txt"),
    )

    @Test fun httpListIsReadFromThePathNotTheAddress() {
        assertEquals("http://203.0.113.5:80#203.0.113.5:80", ProxyLines.read("203.0.113.5:80", "https://example.com/http/data.txt"))
        assertEquals("203.0.113.5:80", ProxyLines.read("203.0.113.5:80", "https://example.com/data.txt"))
    }

    @Test fun linksStayAsTheyAre() {
        val links = "vless://id@203.0.113.5:443#a\ntrojan://p@203.0.113.6:443#b"
        assertEquals(links, ProxyLines.read(links, "https://example.com/socks5-and-more.txt"))
    }

    @Test fun mixedListsDoNotLoseExistingLinks() {
        val explicit = "vless://fixture@192.0.2.10:443#existing"
        val mixed = "203.0.113.5:1080\n$explicit\nproxy.example.com:8080"
        val expected = "socks://203.0.113.5:1080#203.0.113.5:1080\n$explicit\nsocks://proxy.example.com:8080#proxy.example.com:8080"
        assertEquals(expected, ProxyLines.read(mixed, "https://example.com/lists/socks5.txt"))
    }

    @Test fun queryAndFragmentDoNotSupplyAProtocol() {
        val bare = "203.0.113.5:1080"
        assertEquals(bare, ProxyLines.read(bare, "https://example.com/data.txt?format=socks5"))
        assertEquals(bare, ProxyLines.read(bare, "https://example.com/data.txt#http"))
    }

    @Test fun badPortsAndSocks4AreNotTurnedIntoServers() {
        assertEquals("203.0.113.5:99999", ProxyLines.read("203.0.113.5:99999", "https://example.com/socks5.txt"))
        assertEquals("203.0.113.5:1080", ProxyLines.read("203.0.113.5:1080", "https://example.com/socks4.txt"))
    }
}
