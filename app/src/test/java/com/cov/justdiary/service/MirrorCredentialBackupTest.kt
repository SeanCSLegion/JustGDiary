package com.cov.justdiary.service

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class MirrorCredentialBackupTest {
    private val credentials = OssCredentials(
        accessKeyId = "test-access-key-id",
        accessKeySecret = "test-access-key-secret",
    )
    private val passphrase = "correct horse battery staple"

    @Test
    fun `encrypt then decrypt round trips the credential pair`() {
        val envelope = MirrorCredentialBackup.encrypt(credentials, passphrase)

        assertEquals(credentials, MirrorCredentialBackup.decrypt(envelope, passphrase))
        assertFalse("the secret must not appear in plaintext", envelope.contains(credentials.accessKeySecret))
        assertFalse("the access key id must not appear in plaintext", envelope.contains(credentials.accessKeyId))
    }

    @Test
    fun `a wrong passphrase cannot decrypt`() {
        val envelope = MirrorCredentialBackup.encrypt(credentials, passphrase)

        assertThrows(Exception::class.java) {
            MirrorCredentialBackup.decrypt(envelope, "another long passphrase")
        }
    }

    @Test
    fun `tampering with the ciphertext is rejected`() {
        val envelope = MirrorCredentialBackup.encrypt(credentials, passphrase)
        val obj = Json.parseToJsonElement(envelope).jsonObject
        val ciphertext = obj["ciphertext"]!!.jsonPrimitive.content
        val flipped = ciphertext.replaceFirst(ciphertext.first(), if (ciphertext.first() == 'A') 'B' else 'A')
        val tampered = JsonObject(obj + ("ciphertext" to JsonPrimitive(flipped))).toString()

        assertThrows(Exception::class.java) {
            MirrorCredentialBackup.decrypt(tampered, passphrase)
        }
    }

    @Test
    fun `a short passphrase is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            MirrorCredentialBackup.encrypt(credentials, "short")
        }
    }
}
