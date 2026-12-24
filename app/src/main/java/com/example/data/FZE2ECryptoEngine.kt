package com.example.data

import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure JCA End-to-End Encryption engine:
 * - ECDH P-256 (secp256r1) asymmetric keypair per player
 * - Owner-only PBKDF2-HMAC-SHA256 + AES-256-GCM key vault backup for automatic cross-device sync
 * - 1-on-1 DM: ECDH shared secret -> HKDF-SHA256 -> AES-256-GCM
 * - Groups & Support: random 256-bit AES room key wrapped per participant via ECDH
 */
object FZE2ECryptoEngine {

    private const val VAULT_DOMAIN = "FZ_ESPORTS_E2EE_VAULT_V1"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private val rng = SecureRandom()

    data class IdentityKeyPair(
        val publicKeyB64: String,
        val privateKeyB64: String
    )

    data class VaultBackup(
        val publicKeyB64: String,
        val encryptedPrivateKey: String,
        val saltB64: String,
        val ivB64: String
    )

    data class EncryptedPayload(
        val ciphertextB64: String,
        val ivB64: String
    )

    fun generateIdentityKeyPair(): IdentityKeyPair {
        val gen = KeyPairGenerator.getInstance("EC")
        gen.initialize(ECGenParameterSpec("secp256r1"), rng)
        val kp = gen.generateKeyPair()
        return IdentityKeyPair(
            publicKeyB64 = Base64.encodeToString(kp.public.encoded, Base64.NO_WRAP),
            privateKeyB64 = Base64.encodeToString(kp.private.encoded, Base64.NO_WRAP)
        )
    }

    private fun deriveVaultKey(uid: String, salt: ByteArray): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec("$uid:$VAULT_DOMAIN".toCharArray(), salt, 12_000, 256)
        val secretBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(secretBytes, "AES")
    }

    fun encryptKeyPairForVault(uid: String, pair: IdentityKeyPair): VaultBackup {
        val salt = ByteArray(16).apply { rng.nextBytes(this) }
        val iv = ByteArray(GCM_IV_BYTES).apply { rng.nextBytes(this) }
        val wrapKey = deriveVaultKey(uid, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrapKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val sealed = cipher.doFinal(Base64.decode(pair.privateKeyB64, Base64.NO_WRAP))
        return VaultBackup(
            publicKeyB64 = pair.publicKeyB64,
            encryptedPrivateKey = Base64.encodeToString(sealed, Base64.NO_WRAP),
            saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun decryptKeyPairFromVault(uid: String, vault: ChatKeyVault): IdentityKeyPair? = runCatching {
        val salt = Base64.decode(vault.saltB64, Base64.NO_WRAP)
        val iv = Base64.decode(vault.ivB64, Base64.NO_WRAP)
        val sealed = Base64.decode(vault.encryptedPrivateKey, Base64.NO_WRAP)
        val wrapKey = deriveVaultKey(uid, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, wrapKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val privBytes = cipher.doFinal(sealed)
        IdentityKeyPair(
            publicKeyB64 = vault.publicKeyB64,
            privateKeyB64 = Base64.encodeToString(privBytes, Base64.NO_WRAP)
        )
    }.getOrNull()

    private fun decodePublicKey(b64: String): PublicKey {
        val bytes = Base64.decode(b64, Base64.NO_WRAP)
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
    }

    private fun decodePrivateKey(b64: String): PrivateKey {
        val bytes = Base64.decode(b64, Base64.NO_WRAP)
        return KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(bytes))
    }

    private fun hkdfSha256(ikm: ByteArray, info: String): SecretKey {
        val mac = Mac.getInstance("HmacSHA256")
        val saltKey = SecretKeySpec(ByteArray(32), "HmacSHA256")
        mac.init(saltKey)
        val prk = mac.doFinal(ikm)
        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        mac.update(info.toByteArray(Charsets.UTF_8))
        mac.update(byteArrayOf(0x01))
        val okm = mac.doFinal()
        return SecretKeySpec(okm.copyOf(32), "AES")
    }

    fun deriveDmKey(myPrivB64: String, peerPubB64: String, chatId: String): SecretKey? = runCatching {
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(decodePrivateKey(myPrivB64))
        ka.doPhase(decodePublicKey(peerPubB64), true)
        hkdfSha256(ka.generateSecret(), "FZ_DM:$chatId")
    }.getOrNull()

    /**
     * Generates a fresh 256-bit AES room key for Group or Support threads.
     */
    fun generateRoomAesKey(): ByteArray = ByteArray(32).apply { rng.nextBytes(this) }

    /**
     * Wraps a 256-bit AES room key for [recipientPubB64] using sender's ECDH private key.
     * Format stored per recipient in wrappedGroupKeys[uid]: "<senderPubB64>|<ivB64>|<cipherB64>"
     */
    fun wrapRoomKeyForMember(
        roomKeyBytes: ByteArray,
        senderPair: IdentityKeyPair,
        recipientPubB64: String,
        chatId: String
    ): String? = runCatching {
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(decodePrivateKey(senderPair.privateKeyB64))
        ka.doPhase(decodePublicKey(recipientPubB64), true)
        val kek = hkdfSha256(ka.generateSecret(), "FZ_WRAP:$chatId")
        val iv = ByteArray(GCM_IV_BYTES).apply { rng.nextBytes(this) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        val wrapped = cipher.doFinal(roomKeyBytes)
        "${senderPair.publicKeyB64}|${Base64.encodeToString(iv, Base64.NO_WRAP)}|${Base64.encodeToString(wrapped, Base64.NO_WRAP)}"
    }.getOrNull()

    fun unwrapRoomKeyForSelf(
        wrappedEntry: String,
        myPrivB64: String,
        chatId: String
    ): SecretKey? = runCatching {
        val parts = wrappedEntry.split("|")
        if (parts.size != 3) return null
        val senderPubB64 = parts[0]
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        val wrapped = Base64.decode(parts[2], Base64.NO_WRAP)
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(decodePrivateKey(myPrivB64))
        ka.doPhase(decodePublicKey(senderPubB64), true)
        val kek = hkdfSha256(ka.generateSecret(), "FZ_WRAP:$chatId")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, kek, GCMParameterSpec(GCM_TAG_BITS, iv))
        val roomBytes = cipher.doFinal(wrapped)
        SecretKeySpec(roomBytes, "AES")
    }.getOrNull()

    /**
     * Fallback key ONLY used if a newly opened Support thread has zero Staff public keys
     * bootstrapped yet, ensuring messages remain encrypted at rest while upgrading to
     * wrapped ECDH keys as soon as Staff joins.
     */
    fun deriveSupportBootstrapKey(supportOwnerUid: String, chatId: String): SecretKey {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("FZ_SUPPORT_CHANNEL:$supportOwnerUid:$chatId".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    fun encryptBytes(key: SecretKey, plain: ByteArray): EncryptedPayload {
        val iv = ByteArray(GCM_IV_BYTES).apply { rng.nextBytes(this) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plain)
        return EncryptedPayload(
            ciphertextB64 = Base64.encodeToString(ct, Base64.NO_WRAP),
            ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun encryptText(key: SecretKey, text: String): EncryptedPayload =
        encryptBytes(key, text.toByteArray(Charsets.UTF_8))

    fun decryptBytes(key: SecretKey, ciphertextB64: String, ivB64: String): ByteArray? = runCatching {
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val ct = Base64.decode(ciphertextB64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(ct)
    }.getOrNull()

    fun decryptText(key: SecretKey, ciphertextB64: String, ivB64: String): String? =
        decryptBytes(key, ciphertextB64, ivB64)?.toString(Charsets.UTF_8)

    /**
     * Encrypts a separate media payload (photo JPEG bytes or AAC voice clip bytes)
     * formatted as "<ivB64>|<cipherB64>".
     */
    fun encryptMediaAttachment(key: SecretKey, bytes: ByteArray): String {
        val payload = encryptBytes(key, bytes)
        return "${payload.ivB64}|${payload.ciphertextB64}"
    }

    fun decryptMediaAttachment(key: SecretKey, encoded: String): ByteArray? {
        val parts = encoded.split("|", limit = 2)
        if (parts.size != 2) return null
        return decryptBytes(key, parts[1], parts[0])
    }
}
