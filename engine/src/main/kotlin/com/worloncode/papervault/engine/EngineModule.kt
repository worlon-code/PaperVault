package com.worloncode.papervault.engine

import android.content.Context
import com.worloncode.papervault.core.model.engine.OfficeEngine
import com.worloncode.papervault.core.model.engine.PdfEngine
import java.io.File

object EngineModule {
    private var engine: RustPdfEngine? = null

    // One engine session for the app, shared by both contracts.
    @Synchronized
    private fun shared(context: Context): RustPdfEngine =
        engine ?: RustPdfEngine(File(context.applicationContext.cacheDir, "engine")).also { engine = it }

    fun pdf(context: Context): PdfEngine = shared(context)

    fun office(context: Context): OfficeEngine = shared(context).office
}
