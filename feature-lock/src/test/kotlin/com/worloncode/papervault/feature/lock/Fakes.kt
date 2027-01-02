package com.worloncode.papervault.feature.lock

import com.worloncode.papervault.core.model.SecretCipher

internal class MemoryValues : Values {
    val map = mutableMapOf<String, String>()
    override fun get(key: String) = map[key]
    override fun put(vararg values: Pair<String, String?>) {
        for ((key, value) in values) if (value == null) map.remove(key) else map[key] = value
    }
}

/** "Encrypts" by marking, and can lose its key or stop writing what it can read back. */
internal class TestCipher : SecretCipher {
    var key = "k1"
    var broken = false
    override fun encrypt(clear: String) = (if (broken) "gone" else key) + "|" + clear
    override fun decrypt(locked: String) = locked.substringAfter('|').takeIf { locked.substringBefore('|') == key }
}

internal class Phone0 {
    var now = 1_000_000L
    var boot = 1
    val values = MemoryValues()
    val cipher = TestCipher()
    fun store() = LockStore(values, cipher, Hasher(memoryKb = 32, passes = 1), { now }, { boot })
}
