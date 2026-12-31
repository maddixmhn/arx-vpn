import Foundation
import CryptoKit

let id = UUID().uuidString
let base = "vless://\(id)@example.org:443"
let link = base + "?type=xhttp&security=reality&pbk=fixture&flow=xtls-rprx-vision&path=%2Fa"
let profile = try Profile.parse(link)
let json = String(decoding: profile.config, as: UTF8.self)
for field in ["xhttpSettings","realitySettings","xtls-rprx-vision","tun"] { precondition(json.contains(field)) }
let secret = UUID().uuidString
let ss = Data("aes-256-gcm:\(secret)".utf8).base64EncodedString()
let vm = try JSONSerialization.data(withJSONObject: ["id":id,"add":"example.org","port":"443","net":"ws","tls":"tls"]).base64EncodedString()
let list = [link,"ss://\(ss)@example.org:1234","trojan://\(secret)@example.org:443","vmess://\(vm)"].joined(separator:"\n")
let profiles = try Profile.subscription(Data(list.utf8).base64EncodedString())
precondition(profiles.count == 4 && profiles.allSatisfy { !$0.name.contains(secret) })
for bad in [base+"?security=reality",base+"?type=unknown","vless://bad","ssh://a@example.org:22"] {
    precondition((try? Profile.parse(bad)) == nil)
}
precondition(secureURL("http://example.org") == nil)
let file = try String(contentsOfFile: "content/feed.signed", encoding: .utf8)
let root = URL(fileURLWithPath: "shared/src/jvmMain")
let files = FileManager.default.enumerator(at: root, includingPropertiesForKeys: nil)!
let fileURL = files.compactMap { $0 as? URL }.first { $0.lastPathComponent == "SignedFeed.jvm.kt" }!
let source = try String(contentsOf: fileURL, encoding: .utf8)
let pin = Data(base64Encoded: source.components(separatedBy: "PUBLIC_PIN = \"")[1].components(separatedBy: "\"")[0])!
let sources = try verified(file, pin: pin)
precondition(!sources.isEmpty && (try? verified("X"+file, pin: pin)) == nil)
precondition(secureURL("https://user@example.org") == nil)
precondition(secureURL("https:///missing") == nil)
precondition((try? Profile.parse(base + "?security=tls&security=none")) == nil)
precondition((try? Profile.parse(base + "?security=reality&pbk=")) == nil)
precondition((try? Profile.parse(base + "?type=grpc")) == nil)
let mixed = try Profile.subscription("unsupported://invalid\r\n" + link + "\r\n")
precondition(mixed == [profile])
print("Profile and signed feed checks passed")
