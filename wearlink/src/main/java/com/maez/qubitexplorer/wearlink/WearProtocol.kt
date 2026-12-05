package com.maez.qubitexplorer.wearlink

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

/**
 * Protocolo entre Qubit Explorer (teléfono) y su agente de Wear OS.
 *
 * Cada operación abre un canal de la Data Layer ([ChannelClient]) hacia el otro equipo:
 *  1. El que pide escribe una trama con la cabecera JSON de la petición (y, si sube un archivo,
 *     a continuación los bytes crudos del archivo).
 *  2. El que responde escribe una trama con la cabecera JSON de la respuesta (y, si se pidió
 *     leer, a continuación los bytes crudos).
 *
 * Una trama es un entero de 4 bytes con la longitud seguido de esa cantidad de bytes UTF-8.
 * Este archivo se compila dentro de los dos módulos (`app` y `wear`).
 */
object WearProtocol {
    /** Capacidad que anuncia el reloj con el agente instalado. */
    const val CAPABILITY_WATCH = "qubit_explorer_wear"

    /** Capacidad que anuncia el teléfono con Qubit Explorer instalado. */
    const val CAPABILITY_PHONE = "qubit_explorer_phone"

    /** Canal de operaciones del teléfono sobre el almacenamiento del reloj. */
    const val PATH_RPC = "/qubit/rpc"

    /** Canal por el que el reloj envía un archivo al teléfono. */
    const val PATH_PUSH = "/qubit/push"

    const val OP_LIST = "list"
    const val OP_READ = "read"
    const val OP_WRITE = "write"
    const val OP_MKDIR = "mkdir"
    const val OP_RENAME = "rename"
    const val OP_DELETE = "delete"
    const val OP_INFO = "info"

    /** Raíz virtual: lista los almacenamientos accesibles del reloj. */
    const val ROOT = "/"

    /** Error que el reloj devuelve cuando no tiene permiso para el almacenamiento compartido. */
    const val ERR_NO_ACCESS = "no_access"

    /** Error del enlace por Wi-Fi cuando el PIN no coincide con el que muestra el reloj. */
    const val ERR_AUTH = "auth"

    /** Servicio mDNS que anuncia el reloj en la red local (enlace por Wi-Fi). */
    const val NSD_TYPE = "_qubitwear._tcp."

    /** Puerto preferido del enlace por Wi-Fi (si está ocupado se usa otro). */
    const val LAN_PORT = 47321

    /** Servicio RFCOMM del enlace por Bluetooth clásico. */
    val BT_UUID: java.util.UUID = java.util.UUID.fromString("8f0c6a1e-5d2b-4c7e-9a41-3b6f2e9d7c15")

    private const val MAX_FRAME = 8 * 1024 * 1024

    fun writeFrame(out: OutputStream, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val data = DataOutputStream(out)
        data.writeInt(bytes.size)
        data.write(bytes)
        data.flush()
    }

    fun readFrame(input: InputStream): String {
        val data = DataInputStream(input)
        val len = data.readInt()
        if (len < 0 || len > MAX_FRAME) throw java.io.IOException("Trama inválida ($len bytes)")
        val buf = ByteArray(len)
        data.readFully(buf)
        return String(buf, Charsets.UTF_8)
    }

    /**
     * Copia exactamente [count] bytes (o hasta el final si es -1) informando el avance.
     * Devuelve los bytes copiados. Lanza [EOFException] si el flujo termina antes de tiempo.
     */
    fun copy(
        input: InputStream,
        out: OutputStream,
        count: Long,
        onProgress: ((Long) -> Unit)? = null,
        isCancelled: (() -> Boolean)? = null
    ): Long {
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (count < 0 || total < count) {
            if (isCancelled?.invoke() == true) throw java.util.concurrent.CancellationException("Cancelado")
            val want = if (count < 0) buf.size.toLong() else minOf(buf.size.toLong(), count - total)
            val r = input.read(buf, 0, want.toInt())
            if (r < 0) {
                if (count >= 0) throw EOFException("Faltan ${count - total} bytes")
                break
            }
            out.write(buf, 0, r)
            total += r
            onProgress?.invoke(r.toLong())
        }
        out.flush()
        return total
    }

    /** Une una carpeta y un nombre con barras de Unix. */
    fun join(parent: String, name: String): String =
        if (parent.isEmpty() || parent == ROOT) "/$name" else "${parent.trimEnd('/')}/$name"
}
