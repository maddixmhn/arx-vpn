import SwiftUI
import ArxUI
import NetworkExtension

@main
struct ArxApp: App {
    var body: some Scene { WindowGroup { Screen().ignoresSafeArea() } }
}

struct Screen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let defaults = UserDefaults.standard
        return ScreenKt.root(phone: Controller(), start: defaults.string(forKey: "page") ?? "",
                             language: defaults.string(forKey: "language") ?? "")
    }
    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}

private final class HTTPSOnly: NSObject, URLSessionTaskDelegate {
    func urlSession(_ session: URLSession, task: URLSessionTask, willPerformHTTPRedirection response: HTTPURLResponse,
                    newRequest request: URLRequest, completionHandler: @escaping (URLRequest?) -> Void) {
        completionHandler(request.url?.scheme == "https" ? request : nil)
    }
}

private func download(_ value: String, limit: Int) async throws -> String {
    guard let url = secureURL(value) else { throw ImportFailure.invalid }
    let session = URLSession(configuration: .ephemeral, delegate: HTTPSOnly(), delegateQueue: nil)
    defer { session.invalidateAndCancel() }
    let (bytes, response) = try await session.bytes(from: URLRequest(url: url, timeoutInterval: 20))
    guard (response as? HTTPURLResponse)?.statusCode == 200, response.expectedContentLength <= Int64(limit)
    else { throw ImportFailure.invalid }
    var data = Data()
    for try await byte in bytes {
        guard data.count < limit else { throw ImportFailure.invalid }
        data.append(byte)
    }
    guard let text = String(data: data, encoding: .utf8) else { throw ImportFailure.invalid }
    return text
}

final class Controller: NSObject, Phone {
    private let defaults = UserDefaults.standard
    private var profiles = (try? JSONDecoder().decode([Profile].self, from: Vault.read("profiles") ?? Data())) ?? []
    private var catalog = [Source]()
    private var manager: NETunnelProviderManager?
    private var notice = ""

    override init() {
        super.init()
        #if !targetEnvironment(simulator)
        notice = "busy"
        Task { @MainActor in
            do {
                let identifier = Bundle.main.bundleIdentifier! + ".Tunnel"
                manager = try await NETunnelProviderManager.loadAllFromPreferences().first {
                    ($0.protocolConfiguration as? NETunnelProviderProtocol)?.providerBundleIdentifier == identifier
                }
                notice = ""
            } catch { notice = "error" }
        }
        #endif
    }

    func servers() -> String { profiles.map(\.name).joined(separator: "\n") }
    func sources() -> String { catalog.map(\.name).joined(separator: "\n") }
    func selected() -> Int32 { Int32(defaults.integer(forKey: "selected")) }
    func killSwitch() -> Bool { defaults.bool(forKey: "kill") }
    func state() -> String {
        switch manager?.connection.status {
        case .connected, .reasserting: return "on"
        case .connecting, .disconnecting: return "busy"
        default:
            if !notice.isEmpty { return notice }
            #if targetEnvironment(simulator)
            return "device"
            #else
            return "off"
            #endif
        }
    }

    func perform(action: String, value: String) {
        guard notice != "busy" else { return }
        if action == "language" { defaults.set(value, forKey: action); return }
        if action == "kill" { defaults.set(!killSwitch(), forKey: "kill"); return }
        if action == "select", let i = Int(value), profiles.indices.contains(i) {
            defaults.set(i, forKey: "selected")
            notice = ""
            return
        }
        notice = "busy"
        Task { @MainActor in
            do {
                switch action {
                case "toggle": try await toggle()
                case "feed":
                    let text = try await download("https://raw.githubusercontent.com/maddixmhn/arx-vpn/main/content/feed.signed", limit: 131072)
                    guard let path = Bundle.main.url(forResource: "Feed", withExtension: "der") else { throw ImportFailure.invalid }
                    catalog = try verified(text, pin: Data(contentsOf: path))
                case "source", "add":
                    var raw = value
                    if action == "source" {
                        guard let i = Int(value), catalog.indices.contains(i) else { throw ImportFailure.invalid }
                        raw = catalog[i].url
                    }
                    if secureURL(raw) != nil { raw = try await download(raw, limit: 2_097_152) }
                    let incoming = try Profile.subscription(raw)
                    var next = profiles
                    var seen = Set(profiles.map(\.config))
                    for profile in incoming where seen.insert(profile.config).inserted { next.append(profile) }
                    guard next.count <= 500 else { throw ImportFailure.invalid }
                    try Vault.write("profiles", JSONEncoder().encode(next))
                    profiles = next
                default: throw ImportFailure.invalid
                }
                notice = ""
            } catch ImportFailure.unsupported { notice = "unsupported" }
            catch { notice = "error" }
        }
    }

    @MainActor private func toggle() async throws {
        #if targetEnvironment(simulator)
        throw ImportFailure.unsupported
        #else
        let vpn = manager ?? NETunnelProviderManager()
        if vpn.connection.status == .connected || vpn.connection.status == .reasserting {
            vpn.connection.stopVPNTunnel()
            return
        }
        let i = Int(selected())
        guard profiles.indices.contains(i) else { throw ImportFailure.invalid }
        try Vault.write("active", profiles[i].config)
        let configuration = NETunnelProviderProtocol()
        configuration.providerBundleIdentifier = Bundle.main.bundleIdentifier! + ".Tunnel"
        configuration.serverAddress = "ARX VPN"
        configuration.includeAllNetworks = killSwitch()
        vpn.protocolConfiguration = configuration
        vpn.localizedDescription = "ARX VPN"
        vpn.isEnabled = true
        try await vpn.saveToPreferences()
        try await vpn.loadFromPreferences()
        manager = vpn
        try vpn.connection.startVPNTunnel()
        #endif
    }
}
