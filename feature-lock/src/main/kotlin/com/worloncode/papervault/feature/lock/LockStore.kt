package com.worloncode.papervault.feature.lock

import com.worloncode.papervault.core.model.SecretCipher
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale

/** Where the lock keeps its values. A write is on disk before it returns. */
internal interface Values {
    fun get(key: String): String?
    /** A null value removes the key. All of them are written together. */
    fun put(vararg values: Pair<String, String?>)
}

/** Argon2id with a random salt, as "salt:hash". Slow on purpose: never call it on the main thread. */
internal class Hasher(private val memoryKb: Int = 19 * 1024, private val passes: Int = 2) {
    fun hash(secret: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val encoder = Base64.getEncoder()
        return encoder.encodeToString(salt) + ":" + encoder.encodeToString(derive(secret, salt))
    }

    fun matches(secret: String, record: String): Boolean = runCatching {
        val (salt, hash) = record.split(":").map { Base64.getDecoder().decode(it) }
        MessageDigest.isEqual(hash, derive(secret, salt))
    }.getOrDefault(false)

    private fun derive(secret: String, salt: ByteArray): ByteArray {
        val generator = Argon2BytesGenerator()
        generator.init(
            Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withSalt(salt).withMemoryAsKB(memoryKb).withIterations(passes).withParallelism(1).build(),
        )
        return ByteArray(32).also { generator.generateBytes(secret.toByteArray(), it) }
    }
}

/** What a typed PIN or answer came to. */
internal sealed interface Check {
    data object Right : Check
    data class Wrong(val triesLeft: Int) : Check
    /** Nothing was checked: too many wrong tries. */
    data class Wait(val millis: Long) : Check
    /** This phone's key can no longer read the record. */
    data object Unreadable : Check
}

private const val TRIES = 5
private const val FIRST_WAIT = 30_000L
private const val LONGEST_WAIT = 15 * 60_000L

/**
 * Counts the wrong tries at one secret. Every fifth starts a wait, twice as long each time.
 * [clock] is the time since the phone started, and [boot] tells one start from the next.
 */
internal class Limiter(
    private val values: Values,
    private val name: String,
    private val clock: () -> Long,
    private val boot: () -> Int,
) {
    private val failures get() = values.get("$name.failures")?.toIntOrNull() ?: 0

    /** How long until the next try is allowed, or 0. */
    fun waitLeft(): Long {
        val until = values.get("$name.until")?.toLongOrNull() ?: return 0
        if (values.get("$name.boot")?.toIntOrNull() != boot()) {
            // The phone was restarted, and its clock with it: the wait starts again.
            start(failures)
            return length(failures)
        }
        val left = until - clock()
        if (left <= 0) values.put("$name.until" to null, "$name.boot" to null)
        return left.coerceAtLeast(0)
    }

    val triesLeft: Int get() = TRIES - failures % TRIES

    fun failed() {
        val count = failures + 1
        values.put("$name.failures" to count.toString())
        if (count % TRIES == 0) start(count)
    }

    fun clear() = values.put("$name.failures" to null, "$name.until" to null, "$name.boot" to null)

    private fun length(count: Int) = (FIRST_WAIT shl (count / TRIES - 1).coerceIn(0, 10)).coerceAtMost(LONGEST_WAIT)

    private fun start(count: Int) =
        values.put("$name.until" to (clock() + length(count)).toString(), "$name.boot" to boot().toString())
}

/** The app PIN, the security question and the lock's switches. */
internal class LockStore(
    private val values: Values,
    private val cipher: SecretCipher,
    private val hasher: Hasher,
    clock: () -> Long,
    boot: () -> Int,
) {
    val pinTries = Limiter(values, "pin", clock, boot)
    val answerTries = Limiter(values, "answer", clock, boot)

    /** Run when the PIN or the fingerprint switch changes, even if the screen that asked has gone. */
    var changed: () -> Unit = {}

    var fingerprint: Boolean
        get() = values.get(FINGERPRINT) == "on"
        set(on) {
            values.put(FINGERPRINT to if (on) "on" else null)
            changed()
        }

    var firstStartSeen: Boolean
        get() = values.get(SEEN) != null
        set(seen) = values.put(SEEN to if (seen) "yes" else null)

    /** Known without reading it, so that the app is locked from its first moment. */
    val hasPin: Boolean get() = values.get(PIN) != null
    val pinReadable: Boolean get() = open(PIN) != null
    val hasQuestion: Boolean get() = values.get(QUESTION) != null

    /** Null when there is none, or this phone cannot read it. */
    fun question(): String? = open(QUESTION)

    fun isPin(pin: String) = pin.length == 4 && pin.all { it in '0'..'9' }

    /** False when nothing was saved; the old PIN then stays. */
    @Synchronized
    fun setPin(pin: String): Boolean {
        if (!isPin(pin)) return false
        val record = seal(pin) ?: return false
        values.put(PIN to record)
        pinTries.clear()
        changed()
        return true
    }

    @Synchronized
    fun removePin() {
        values.put(PIN to null)
        pinTries.clear()
        changed()
    }

    fun checkPin(pin: String): Check = check(PIN, pin, pinTries)

    @Synchronized
    fun setQuestion(question: String, answer: String): Boolean {
        val asked = question.trim()
        val given = normal(answer)
        if (asked.isEmpty() || given.length < 2) return false
        val sealed = runCatching { cipher.encrypt(asked) }.getOrNull() ?: return false
        val record = seal(given) ?: return false
        values.put(QUESTION to sealed, ANSWER to record)
        answerTries.clear()
        return true
    }

    fun checkAnswer(answer: String): Check = check(ANSWER, normal(answer), answerTries)

    private fun normal(answer: String) = answer.trim().lowercase(Locale.ROOT)

    @Synchronized
    private fun check(key: String, secret: String, tries: Limiter): Check {
        val wait = tries.waitLeft()
        if (wait > 0) return Check.Wait(wait)
        val record = open(key) ?: return Check.Unreadable
        if (hasher.matches(secret, record)) {
            tries.clear()
            return Check.Right
        }
        tries.failed()
        val next = tries.waitLeft()
        return if (next > 0) Check.Wait(next) else Check.Wrong(tries.triesLeft)
    }

    /** The record to save, checked to read back before anything is replaced. */
    private fun seal(secret: String): String? = runCatching {
        val sealed = cipher.encrypt(hasher.hash(secret))
        sealed.takeIf { cipher.decrypt(it)?.let { record -> hasher.matches(secret, record) } == true }
    }.getOrNull()

    private fun open(key: String): String? = values.get(key)?.let { cipher.decrypt(it) }

    private companion object {
        const val PIN = "pin"
        const val QUESTION = "question"
        const val ANSWER = "answer.record"
        const val FINGERPRINT = "fingerprint"
        const val SEEN = "first.seen"
    }
}
