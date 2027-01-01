package com.worloncode.papervault.core.data

import android.content.Context
import android.util.Base64
import com.worloncode.papervault.core.model.SecretCipher
import com.worloncode.papervault.core.model.Signature
import com.worloncode.papervault.core.model.SignatureStore
import java.io.File

class RoomSignatures(context: Context, private val dao: DocumentDao, private val cipher: SecretCipher) : SignatureStore {
    private val folder = File(context.filesDir, "signature")
    private val p12 = File(folder, "own.p12")
    private val certificate = File(folder, "own.cer")

    override suspend fun drawn() = dao.signatures().mapNotNull { row ->
        cipher.decrypt(row.locked)?.let { Signature(row.id, row.name, Base64.decode(it, Base64.NO_WRAP), row.createdAt) }
    }

    override suspend fun addDrawn(signature: Signature) = dao.putSignature(
        SignatureRow(signature.id, signature.name, cipher.encrypt(Base64.encodeToString(signature.png, Base64.NO_WRAP)), signature.createdAt),
    )

    override suspend fun deleteDrawn(id: String) = dao.deleteSignature(id)

    override suspend fun own() = if (p12.isFile && certificate.isFile) p12.readBytes() to certificate.readBytes() else null

    override suspend fun setOwn(p12: ByteArray, certificate: ByteArray) {
        folder.mkdirs()
        this.p12.writeBytes(p12)
        this.certificate.writeBytes(certificate)
    }

    override suspend fun deleteOwn() {
        p12.delete()
        certificate.delete()
    }
}
