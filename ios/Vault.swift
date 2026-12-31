import Foundation
import Security

enum Vault {
    static func query(_ item: String) -> [String: Any] {
        var query: [String: Any] = [kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: Bundle.main.object(forInfoDictionaryKey: "VaultService") as! String,
            kSecAttrAccount as String: item]
        #if !targetEnvironment(simulator)
        query[kSecAttrAccessGroup as String] = Bundle.main.object(forInfoDictionaryKey: "VaultGroup")
        #endif
        return query
    }

    static func read(_ item: String) -> Data? {
        var request = query(item)
        request[kSecReturnData as String] = true
        var result: CFTypeRef?
        guard SecItemCopyMatching(request as CFDictionary, &result) == errSecSuccess else { return nil }
        return result as? Data
    }

    static func write(_ item: String, _ data: Data) throws {
        let request = query(item)
        let fields: [String: Any] = [kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly]
        var status = SecItemUpdate(request as CFDictionary, fields as CFDictionary)
        if status == errSecItemNotFound {
            status = SecItemAdd(request.merging(fields) { _, new in new } as CFDictionary, nil)
        }
        guard status == errSecSuccess else { throw VaultError.failed }
    }

    enum VaultError: Error { case failed }
}
