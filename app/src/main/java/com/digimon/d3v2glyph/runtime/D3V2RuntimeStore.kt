package com.digimon.d3v2glyph.runtime

import android.content.Context

object D3V2RuntimeStore {
    @Volatile
    private var runtime: D3V2PreviewRuntime? = null

    fun get(context: Context): D3V2PreviewRuntime {
        val existing = runtime
        if (existing != null) return existing
        return synchronized(this) {
            runtime ?: D3V2PreviewRuntime(context).also { runtime = it }
        }
    }
}
