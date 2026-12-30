import Foundation
import CryptoKit

enum ImportFailure: Error { case invalid, unsupported }

func decoded(_ text: String) -> Data? {
    let value = text.replacingOccurrences(of: "-", with: "+").replacingOccurrences(of: "_", with: "/")
    return Data(base64Encoded: value + String(repeating: "=", count: (4 - value.utf8.count % 4) % 4))
}

struct Source: Codable {
    let name: String
    let url: String
    let lowTrust: Bool?
}

func secureURL(_ value: String) -> URL? {
    guard let url = URL(string: value), url.scheme == "https", url.host?.isEmpty == false,
          url.user == nil, url.password == nil else { return nil }
    return url
}

func verified(_ envelope: String, pin: Data) throws -> [Source] {
    struct Feed: Decodable { let sources: [Source] }
    let parts = envelope.trimmingCharacters(in: .whitespacesAndNewlines).split(separator: ".", maxSplits: 1)
    guard envelope.utf8.count <= 131072, parts.count == 2,
          let body = decoded(String(parts[0])), let signature = decoded(String(parts[1])),
          try Curve25519.Signing.PublicKey(rawRepresentation: pin).isValidSignature(signature, for: body)
    else { throw ImportFailure.invalid }
    let sources = try JSONDecoder().decode(Feed.self, from: body).sources
    guard sources.allSatisfy({ secureURL($0.url) != nil && !$0.name.isEmpty && !$0.name.contains(where: \.isNewline) })
    else { throw ImportFailure.invalid }
    return sources.filter { $0.lowTrust != true }
}

struct Profile: Codable, Equatable {
    let name: String
    let config: Data

    static func subscription(_ raw: String) throws -> [Profile] {
        let text = raw.contains("://") ? raw : String(data: decoded(raw.filter { !$0.isWhitespace }) ?? Data(), encoding: .utf8) ?? ""
        let profiles = text.split(whereSeparator: \.isNewline).prefix(500).compactMap { try? parse(String($0)) }
        guard !profiles.isEmpty else { throw ImportFailure.unsupported }
        return profiles
    }

    static func parse(_ link: String) throws -> Profile {
        typealias Object = [String: Any]
        var fields = [String: String]()
        var host: String, credential: String, proto: String
        var port: Int
        if link.hasPrefix("vmess://") {
            guard let data = decoded(String(link.dropFirst(8)).components(separatedBy: "#")[0]),
                  let json = try JSONSerialization.jsonObject(with: data) as? Object else { throw ImportFailure.invalid }
            fields = json.mapValues { String(describing: $0) }
            host = fields["add"] ?? ""
            port = Int(fields["port"] ?? "") ?? 0
            credential = fields["id"] ?? ""
            proto = "vmess"
            fields["type"] = fields["net"]
            fields["security"] = fields["tls"]
        } else {
            var value = link.components(separatedBy: "#")[0]
            if value.hasPrefix("ss://"), !value.contains("@"),
               let data = decoded(String(value.dropFirst(5))), let plain = String(data: data, encoding: .utf8) {
                value = "ss://" + plain
            }
            guard let url = URLComponents(string: value), let scheme = url.scheme, let server = url.host,
                  let number = url.port, let user = url.user else { throw ImportFailure.invalid }
            proto = scheme == "ss" ? "shadowsocks" : scheme
            host = server.trimmingCharacters(in: CharacterSet(charactersIn: "[]"))
            port = number
            credential = user + (url.password.map { ":" + $0 } ?? "")
            for item in url.queryItems ?? [] {
                guard fields[item.name] == nil else { throw ImportFailure.invalid }
                fields[item.name] = item.value ?? ""
            }
        }
        guard !host.isEmpty, !host.contains(where: \.isWhitespace), (1...65535).contains(port),
              !credential.isEmpty, fields["plugin"] == nil else { throw ImportFailure.invalid }
        var server: Object = ["address": host, "port": port]
        var settings: Object
        switch proto {
        case "vless", "vmess":
            guard UUID(uuidString: credential) != nil else { throw ImportFailure.invalid }
            var user: Object = ["id": credential]
            if proto == "vless" {
                user["encryption"] = fields["encryption"] ?? "none"
                user["flow"] = fields["flow"] ?? ""
            } else {
                user["security"] = fields["scy"] ?? "auto"
                user["alterId"] = Int(fields["aid"] ?? "") ?? 0
            }
            server["users"] = [user]
            settings = ["vnext": [server]]
        case "trojan":
            server["password"] = credential
            settings = ["servers": [server]]
        case "shadowsocks":
            let pair = credential.contains(":") ? credential : String(data: decoded(credential) ?? Data(), encoding: .utf8) ?? ""
            let parts = pair.split(separator: ":", maxSplits: 1)
            guard parts.count == 2 else { throw ImportFailure.invalid }
            server["method"] = String(parts[0])
            server["password"] = String(parts[1])
            settings = ["servers": [server]]
        default: throw ImportFailure.unsupported
        }
        let network = fields["type"].flatMap { $0.isEmpty ? nil : $0 } ?? "tcp"
        let security = fields["security"].flatMap { $0.isEmpty ? nil : $0 } ?? (proto == "trojan" ? "tls" : "none")
        guard ["tcp","ws","xhttp"].contains(network), ["none","tls","reality"].contains(security)
        else { throw ImportFailure.unsupported }
        var stream: Object = ["network": network, "security": security]
        var tls = ["serverName": fields["sni"].flatMap { $0.isEmpty ? nil : $0 } ?? fields["host"] ?? host,
                   "fingerprint": fields["fp"] ?? "chrome"]
        if security == "reality" {
            guard let pin = fields["pbk"], !pin.isEmpty else { throw ImportFailure.invalid }
            tls["publicKey"] = pin
            tls["shortId"] = fields["sid"] ?? ""
            stream["realitySettings"] = tls
        } else if security == "tls" { stream["tlsSettings"] = tls }
        if network != "tcp" {
            var transport = ["path": fields["path"] ?? "/", "host": fields["host"] ?? host]
            if network == "xhttp" { transport["mode"] = fields["mode"] ?? "auto" }
            stream[network + "Settings"] = transport
        }
        let outbound: Object = ["protocol": proto, "settings": settings, "streamSettings": stream]
        let inbound: Object = ["protocol": "tun", "settings": ["name": "utun", "mtu": 1280] as Object]
        let config: Object = ["log": ["loglevel": "none"], "inbounds": [inbound], "outbounds": [outbound]]
        return Profile(name: "\(proto) · \(host):\(port)", config: try JSONSerialization.data(withJSONObject: config, options: .sortedKeys))
    }
}
