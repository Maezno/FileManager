package com.maez.qubitexplorer.wear

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * PIN del enlace Bluetooth: se genera al instalar, se puede cambiar desde el reloj (lo que obliga
 * a los teléfonos a volver a ingresarlo) y bloquea durante [LOCK_MS] tras [MAX_FAILS] intentos
 * fallidos seguidos, para que no se pueda adivinar probando.
 */
object PinGuard {

    enum class Result { OK, WRONG, LOCKED }

    private const val MAX_FAILS = 5
    private const val LOCK_MS = 5 * 60_000L

    private val _pin = MutableStateFlow("")
    val pin: StateFlow<String> = _pin.asStateFlow()

    private var fails = 0
    private var lockedUntil = 0L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("pin", Context.MODE_PRIVATE)

    @Synchronized
    fun load(ctx: Context): String {
        val stored = prefs(ctx).getString("pin", null) ?: return regenerate(ctx)
        _pin.value = stored
        return stored
    }

    /** Genera un PIN nuevo: los teléfonos que tenían el anterior quedan desvinculados. */
    @Synchronized
    fun regenerate(ctx: Context): String {
        val pin = (100000 + SecureRandom().nextInt(900000)).toString()
        prefs(ctx).edit().putString("pin", pin).apply()
        _pin.value = pin
        fails = 0
        lockedUntil = 0L
        return pin
    }

    @Synchronized
    fun check(ctx: Context, candidate: String): Result {
        val now = SystemClock.elapsedRealtime()
        if (now < lockedUntil) return Result.LOCKED
        val expected = _pin.value.ifEmpty { load(ctx) }
        // Comparación en tiempo constante
        val ok = MessageDigest.isEqual(expected.toByteArray(), candidate.toByteArray())
        if (ok) {
            fails = 0
            return Result.OK
        }
        fails++
        if (fails >= MAX_FAILS) {
            fails = 0
            lockedUntil = now + LOCK_MS
            return Result.LOCKED
        }
        return Result.WRONG
    }
}
