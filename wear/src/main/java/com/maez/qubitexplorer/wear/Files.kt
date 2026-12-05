package com.maez.qubitexplorer.wear

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Tamaño legible (1,5 MB en español, 1.5 MB en inglés). */
fun formatSize(bytes: Long, locale: Locale = Locale.getDefault()): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var i = -1
    while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
    val pattern = if (v >= 100) "0" else "0.#"
    return DecimalFormat(pattern, DecimalFormatSymbols.getInstance(locale)).format(v) + " " + units[i]
}
