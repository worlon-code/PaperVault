package com.worloncode.papervault.core.backup

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class BackupMemoryError : Exception("Not enough memory to process this backup")

class BackupFiles : BackupCodec {
    private companion object {
        val random = SecureRandom()
        val lock = Mutex()
        const val tagSize = 16
        const val cloudMagic = "PPDFCLOUD"
    }

    private class Parameters(
        val memory: Int,
        val passes: Int,
        val lanes: Int,
        val salt: ByteArray,
        val nonce: ByteArray,
    ) {
        fun crypt(mode: Int, phrase: String, bytes: ByteArray, header: ByteArray? = null): ByteArray {
            val parameters = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withMemoryAsKB(memory)
                .withIterations(passes)
                .withParallelism(lanes)
                .withSalt(salt)
                .build()
            val key = ByteArray(32)
            val password = phrase.encodeToByteArray()
            try {
                val generator = Argon2BytesGenerator()
                generator.init(parameters)
                generator.generateBytes(password, key)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                if (header != null) cipher.updateAAD(header)
                return cipher.doFinal(bytes)
            } finally {
                password.fill(0)
                key.fill(0)
                parameters.clear()
            }
        }
    }

    private fun fresh(memory: Int) = Parameters(
        memory, 3, 1, ByteArray(16).also(random::nextBytes), ByteArray(12).also(random::nextBytes),
    )

    private suspend fun <T> process(block: () -> T): T = withContext(Dispatchers.Default) {
        try {
            lock.withLock { block() }
        } catch (_: OutOfMemoryError) {
            throw BackupMemoryError()
        }
    }

    private suspend fun <T> read(file: ByteArray, block: () -> T): T = process {
        try {
            require(file.size in 1..MAX_BACKUP_BYTES)
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            throw BackupUnreadable()
        } catch (_: StackOverflowError) {
            throw BackupUnreadable()
        }
    }

    override suspend fun seal(
        kind: BackupKind, json: String, count: Map<String, Int>, passphrase: String,
    ): ByteArray = process {
        require(passphrase.isNotBlank() && (kind == BackupKind.Passwords || passphrase.length >= 8))
        val params = fresh(32768)
        val encrypted = params.crypt(Cipher.ENCRYPT_MODE, passphrase, json.encodeToByteArray())
        val split = encrypted.size - tagSize
        buildJsonObject {
            put("magic", kind.magic)
            put("format", 1)
            putJsonObject("kdf") {
                put("name", "argon2id")
                put("memory", params.memory)
                put("iterations", params.passes)
                put("parallelism", params.lanes)
                put("salt", params.salt.base64())
            }
            put("cipher", "aes-256-gcm")
            put("nonce", params.nonce.base64())
            put("mac", encrypted.copyOfRange(split, encrypted.size).base64())
            put("ciphertext", encrypted.copyOfRange(0, split).base64())
            val keys = if (kind == BackupKind.Passwords) listOf("count") else listOf("documentCount", "recentCount")
            for (key in keys) put(key, count.getValue(key))
            put("createdAt", Instant.now().toString())
        }.bytes()
    }

    override suspend fun open(file: ByteArray, passphrase: String): OpenedBackup = read(file) {
        val root = file.parseObject()
        val kind = BackupKind.entries.single { it.magic == root.string("magic") }
        require(root.number("format") == 1 && root.string("cipher") == "aes-256-gcm")
        val kdf = root.getValue("kdf").jsonObject
        require(kdf.string("name") == "argon2id")
        val params = Parameters(
            kdf.number("memory").also { require(it in 8192..262144) },
            kdf.number("iterations").also { require(it in 1..10) },
            kdf.number("parallelism").also { require(it in 1..4) },
            kdf.data("salt").also { require(it.size in 8..64) },
            root.data("nonce").also { require(it.size == 12) },
        )
        val tag = root.data("mac").also { require(it.size == tagSize) }
        val clear = params.crypt(Cipher.DECRYPT_MODE, passphrase, root.data("ciphertext") + tag)
        OpenedBackup(kind, clear.decodeToString(throwOnInvalidSequence = true))
    }

    override suspend fun sealDrive(parts: BackupParts, passphrase: String): ByteArray = process {
        require(passphrase.length >= 12)
        val params = fresh(49152)
        val header = buildJsonObject {
            put("magic", cloudMagic)
            put("format", 1)
            put("memory", params.memory)
            put("passes", params.passes)
            put("salt", params.salt.base64())
            put("nonce", params.nonce.base64())
        }.bytes() + 10.toByte()
        val clear = buildJsonObject {
            parts.documents?.let { put("documents", it.base64()) }
            parts.passwords?.let { put("passwords", it.base64()) }
            parts.signature?.let { put("signature", it.base64()) }
            parts.certificate?.let { put("certificate", it.base64()) }
            parts.drawn?.let { put("drawn", it.base64()) }
        }.bytes()
        require(header.size + clear.size + tagSize <= MAX_BACKUP_BYTES)
        header + params.crypt(Cipher.ENCRYPT_MODE, passphrase, clear, header)
    }

    override suspend fun openDrive(file: ByteArray, passphrase: String): BackupParts = read(file) {
        val end = file.indexOf(10)
        require(end in 1..1024 && file.size - end - 1 >= tagSize)
        val header = file.copyOfRange(0, end + 1)
        val root = header.parseObject()
        require(root.string("magic") == cloudMagic && root.number("format") == 1)
        val params = Parameters(
            root.number("memory").also { require(it in 8..262144) },
            root.number("passes").also { require(it in 1..10) },
            1,
            root.data("salt").also { require(it.size in 8..64) },
            root.data("nonce").also { require(it.size == 12) },
        )
        val clear = params.crypt(Cipher.DECRYPT_MODE, passphrase, file.copyOfRange(end + 1, file.size), header)
        val payload = clear.parseObject()
        fun part(key: String) = if (payload[key] == null || payload[key] == JsonNull) null else payload.data(key)
        BackupParts(part("documents"), part("passwords"), part("signature"), part("certificate"), part("drawn"))
    }
}

const val MAX_BACKUP_BYTES = 32 * 1024 * 1024

internal fun ByteArray.base64(): String = Base64.getEncoder().encodeToString(this)
internal fun ByteArray.parseObject() = Json.parseToJsonElement(decodeToString(throwOnInvalidSequence = true)).jsonObject
internal fun JsonObject.string(key: String) = getValue(key).jsonPrimitive.also { require(it.isString) }.content
internal fun JsonObject.number(key: String) = getValue(key).jsonPrimitive.also { require(!it.isString) }.int
internal fun JsonObject.data(key: String): ByteArray {
    val text = string(key)
    require(text.length % 4 == 0)
    return Base64.getDecoder().decode(text)
}
private fun JsonObject.bytes() = toString().encodeToByteArray().also { require(it.size <= MAX_BACKUP_BYTES) }
