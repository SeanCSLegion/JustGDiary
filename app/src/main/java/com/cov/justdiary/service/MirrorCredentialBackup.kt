package com.cov.justdiary.service

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts the update-mirror AccessKey pair for an optional field in a `.jdiary` backup.
 *
 * The backup itself is a plain ZIP, so credentials must never be written into it in
 * clear text. The user chooses a backup passphrase; only a salted, authenticated
 * ciphertext is stored in `manifest.json`. The passphrase is not persisted anywhere
 * and the plaintext key is never included in the manifest.
 *
 * Format is versioned JSON so export/import can evolve without silently accepting
 * a weaker construction. The passphrase is derived with PBKDF2-HMAC-SHA256 and the
 * payload is sealed with AES-256-GCM; the envelope parameters are authenticated as
 * additional data so tampering with them fails decryption as well.
 */
internal object MirrorCredentialBackup {
    const val MIN_PASSPHRASE_LENGTH: Int = 8

    private const val VERSION: Int = 1
    private const val KDF: String = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS: Int = 210_000
    private const val SALT_BYTES: Int = 16
    private const val NONCE_BYTES: Int = 12
    private const val TAG_BITS: Int = 128
    private const val KEY_BITS: Int = 256

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class Envelope(
        val version: Int = VERSION,
        val kdf: String = KDF,
        val iterations: Int = ITERATIONS,
        val salt: String,
        val nonce: String,
        val ciphertext: String,
    )

    @Serializable
    private data class Payload(
        val accessKeyId: String,
        val accessKeySecret: String,
    )

    /** Encrypts a non-empty credential pair with a user-supplied backup passphrase. */
    fun encrypt(credentials: OssCredentials, passphrase: String): String {
        require(credentials.accessKeyId.isNotBlank() && credentials.accessKeySecret.isNotBlank()) {
            "OSS credentials are incomplete"
        }
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Backup passphrase must be at least $MIN_PASSPHRASE_LENGTH characters"
        }
        val salt = ByteArray(SALT_BYTES).also(SecureRandom()::nextBytes)
        val nonce = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
        val plaintext = json.encodeToString(
            Payload(credentials.accessKeyId, credentials.accessKeySecret),
        ).toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(deriveKey(passphrase, salt, ITERATIONS), "AES"),
            GCMParameterSpec(TAG_BITS, nonce),
        )
        cipher.updateAAD(aad(VERSION, KDF, ITERATIONS))
        val ciphertext = cipher.doFinal(plaintext)
        val envelope = Envelope(
            salt = Base64.getEncoder().encodeToString(salt),
            nonce = Base64.getEncoder().encodeToString(nonce),
            ciphertext = Base64.getEncoder().encodeToString(ciphertext),
        )
        return json.encodeToString(envelope)
    }

    /**
     * Decrypts a credential envelope. Throws when the passphrase is wrong or any
     * authenticated byte was changed; callers decide whether to fail the import.
     */
    fun decrypt(envelopeJson: String, passphrase: String): OssCredentials {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Backup passphrase is too short"
        }
        val envelope = json.decodeFromString<Envelope>(envelopeJson)
        require(envelope.version == VERSION) { "Unsupported mirror credential format" }
        require(envelope.kdf == KDF) { "Unsupported mirror credential KDF" }
        require(envelope.iterations in 100_000..1_000_000) { "Invalid mirror credential KDF work factor" }

        val salt = Base64.getDecoder().decode(envelope.salt)
        val nonce = Base64.getDecoder().decode(envelope.nonce)
        require(salt.size in 16..64 && nonce.size == NONCE_BYTES) { "Invalid mirror credential parameters" }
        val ciphertext = Base64.getDecoder().decode(envelope.ciphertext)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(deriveKey(passphrase, salt, envelope.iterations), "AES"),
            GCMParameterSpec(TAG_BITS, nonce),
        )
        cipher.updateAAD(aad(envelope.version, envelope.kdf, envelope.iterations))
        val plaintext = cipher.doFinal(ciphertext)
        val payload = json.decodeFromString<Payload>(plaintext.decodeToString())
        require(payload.accessKeyId.isNotBlank() && payload.accessKeySecret.isNotBlank()) {
            "Mirror credential payload is incomplete"
        }
        return OssCredentials(payload.accessKeyId, payload.accessKeySecret)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun aad(version: Int, kdf: String, iterations: Int): ByteArray =
        "JustDiary/mirror-credentials:$version:$kdf:$iterations".toByteArray(Charsets.UTF_8)
}
