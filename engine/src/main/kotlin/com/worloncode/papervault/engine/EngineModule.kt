package com.worloncode.papervault.engine

import android.content.Context
import com.worloncode.papervault.core.model.engine.PdfEngine
import java.io.File

object EngineModule {
    fun pdf(context: Context): PdfEngine = RustPdfEngine(File(context.applicationContext.cacheDir, "engine"))
}
