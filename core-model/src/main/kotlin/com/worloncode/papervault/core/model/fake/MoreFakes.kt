package com.worloncode.papervault.core.model.fake

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeSettings : SettingsStore {
    private val state = MutableStateFlow(AppSettings())
    private val own = mutableMapOf<String, String>()
    override val settings: StateFlow<AppSettings> = state
    override suspend fun update(change: (AppSettings) -> AppSettings) { state.value = change(state.value) }
    override fun getString(key: String) = own[key]
    override fun putString(key: String, value: String?) { if (value == null) own.remove(key) else own[key] = value }
}

class FakeLock : AppLock {
    private val state = MutableStateFlow(false)
    override val locked: StateFlow<Boolean> = state
    override val protection = MutableStateFlow(LockProtection())
    var exempted = false
    override fun exemptNextPause() { exempted = true }
    override fun lockNow() { state.value = true }
    override fun unlocked() { state.value = false }
    override fun paused() { if (!exempted) state.value = true; exempted = false }
    override fun resumed() = Unit
}

class FakeIdentity(var answer: Boolean = true) : IdentityGate {
    override suspend fun confirm(reason: String, askSecurityQuestion: Boolean) = answer
}

class FakeSignatures : SignatureStore {
    private val kept = mutableListOf<Signature>()
    private var mine: Pair<ByteArray, ByteArray>? = null
    override suspend fun drawn() = kept.toList()
    override suspend fun addDrawn(signature: Signature) { kept.removeAll { it.id == signature.id }; kept.add(signature) }
    override suspend fun deleteDrawn(id: String) { kept.removeAll { it.id == id } }
    override suspend fun own() = mine
    override suspend fun setOwn(p12: ByteArray, certificate: ByteArray) { mine = p12 to certificate }
    override suspend fun deleteOwn() { mine = null }
}

class FakePlaces : PlaceStore {
    private val kept = mutableMapOf<String, ReadingPlace>()
    override suspend fun get(path: String) = kept[path] ?: ReadingPlace()
    override suspend fun set(path: String, place: ReadingPlace) { kept[path] = place }
}
