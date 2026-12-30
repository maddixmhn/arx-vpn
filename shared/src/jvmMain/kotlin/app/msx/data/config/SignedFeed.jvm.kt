package app.msx.data.config

import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.bouncycastle.util.encoders.Base64

// Raw 32-byte Ed25519 public key in base64. The private half is with the owner, never here.
private const val PUBLIC_PIN = "laCrIvE5UzAYUj7rk66Cmos6MJlGQP2BK8kYZ96QrPE="

internal actual fun verifiedFeed(envelope: String): String? = runCatching {
    require(PUBLIC_PIN.isNotBlank() && envelope.length <= 131072)
    val (body, signature) = envelope.trim().split('.', limit = 2)
    val bytes = Base64.decode(body)
    val verifier = Ed25519Signer()
    verifier.init(false, Ed25519PublicKeyParameters(Base64.decode(PUBLIC_PIN), 0))
    verifier.update(bytes, 0, bytes.size)
    require(verifier.verifySignature(Base64.decode(signature)))
    bytes.decodeToString(throwOnInvalidSequence = true)
}.getOrNull()
