import NetworkExtension
import Engine

final class PacketTunnelProvider: NEPacketTunnelProvider {
    private let queue = DispatchQueue(label: "arx.provider")
    private var stopped = false
    private enum Failure: Error { case unavailable }

    override func startTunnel(options: [String: NSObject]?, completionHandler: @escaping (Error?) -> Void) {
        guard let data = Vault.read("active") else { completionHandler(Failure.unavailable); return }
        let settings = NEPacketTunnelNetworkSettings(tunnelRemoteAddress: "198.18.0.2")
        let v4 = NEIPv4Settings(addresses: ["198.18.0.1"], subnetMasks: ["255.255.255.252"])
        v4.includedRoutes = [.default()]
        settings.ipv4Settings = v4
        let v6 = NEIPv6Settings(addresses: ["fd00:18::1"], networkPrefixLengths: [64])
        v6.includedRoutes = [.default()]
        settings.ipv6Settings = v6
        let dns = NEDNSSettings(servers: ["1.1.1.1", "1.0.0.1"])
        dns.matchDomains = [""]
        settings.dnsSettings = dns
        settings.mtu = 1280
        setTunnelNetworkSettings(settings) { error in
            self.queue.async {
                guard error == nil, !self.stopped else { completionHandler(Failure.unavailable); return }
                do {
                    try EngineStart(data)
                    completionHandler(nil)
                } catch { completionHandler(Failure.unavailable) }
            }
        }
    }

    override func stopTunnel(with reason: NEProviderStopReason, completionHandler: @escaping () -> Void) {
        queue.async {
            self.stopped = true
            EngineStop()
            completionHandler()
        }
    }
}
