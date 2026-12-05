package com.maez.qubitexplorer.wear

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Permisos que se piden desde la propia app del reloj (sin adb). El acceso a todos los archivos
 * no tiene pantalla de ajustes en muchos relojes (p. ej. Galaxy Watch), así que como alternativa
 * se piden los permisos de fotos, videos y audio, que dan acceso a esos archivos del almacenamiento.
 */
object Permissions {

    val bluetooth: Array<String> =
        if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_CONNECT) else emptyArray()

    val media: Array<String> =
        if (Build.VERSION.SDK_INT >= 33) arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        ) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    private fun granted(ctx: Context, perms: Array<String>) =
        perms.all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    fun hasBluetooth(ctx: Context) = granted(ctx, bluetooth)
    fun hasMedia(ctx: Context) = granted(ctx, media)

    /** Lo que falta pedir al abrir la app. */
    fun missing(ctx: Context): Array<String> =
        (bluetooth + media).filter { ctx.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }.toTypedArray()
}
