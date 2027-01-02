package com.worloncode.papervault.engine

import android.content.Context
import com.worloncode.papervault.core.model.engine.OfficeDocument
import com.worloncode.papervault.core.model.engine.OfficeEngine
import com.worloncode.papervault.core.model.engine.CertificateFile
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.model.engine.PdfInput
import java.io.OutputStream

object EngineModule {
    /** Track 02: return Artefact's engine behind [PdfEngine]. */
    @Suppress("UNUSED_PARAMETER")
    fun pdf(context: Context): PdfEngine = object : PdfEngine {
        override suspend fun open(path: String, password: String?, certificate: CertificateFile?): PdfDocument =
            throw UnsupportedOperationException("The engine is not built yet")

        override suspend fun combine(inputs: List<PdfInput>, to: OutputStream, allowUnlocked: Boolean): Unit =
            throw UnsupportedOperationException("The engine is not built yet")

        override suspend fun createCertificate(
            file: CertificateFile,
            name: String,
            email: String?,
            organization: String?,
            years: Int,
        ): Unit = throw UnsupportedOperationException("The engine is not built yet")
    }

    /** Track 02: the engine behind [OfficeEngine]. */
    @Suppress("UNUSED_PARAMETER")
    fun office(context: Context): OfficeEngine = object : OfficeEngine {
        override suspend fun open(path: String, password: String?): OfficeDocument =
            throw UnsupportedOperationException("The engine is not built yet")
    }
}
