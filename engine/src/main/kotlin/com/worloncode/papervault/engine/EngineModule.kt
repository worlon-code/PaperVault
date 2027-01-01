package com.worloncode.papervault.engine

import android.content.Context
import com.worloncode.papervault.core.model.engine.PdfEngine

object EngineModule {
    fun pdf(context: Context): PdfEngine = RustPdfEngine(context.applicationContext.cacheDir)
}
