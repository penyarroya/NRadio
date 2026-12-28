package es.jlrn.miradio.core.audio.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import java.security.MessageDigest

internal object CallerSecurityValidator {

    private val paquetesSistemaPermitidos = setOf(
        "com.android.systemui",
        "com.google.android.projection.gearhead" // Android Auto oficial
    )

    fun esLlamadaAutorizada(context: Context, callerPackage: String?, callerUid: Int): Boolean {
        // 1. Si es nuestro propio proceso (UID), permitir siempre
        if (callerUid == Process.myUid()) return true
        if (callerPackage.isNullOrBlank()) return false

        // 2. Permitir controles nativos del sistema (Notificaciones / Pantalla bloqueo)
        if (callerPackage in paquetesSistemaPermitidos && esAppDeSistema(context, callerPackage)) {
            return true
        }

        // 3. Verificar que el paquete llamante tenga exactamente la misma firma SHA-256 que nuestra app
        return tienenMismaFirma(context, context.packageName, callerPackage)
    }

    private fun esAppDeSistema(context: Context, packageName: String): Boolean {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (e: Exception) {
            false
        }
    }

    private fun tienenMismaFirma(context: Context, pkgA: String, pkgB: String): Boolean {
        val firmasA = obtenerFirmasSha256(context, pkgA)
        val firmasB = obtenerFirmasSha256(context, pkgB)
        return firmasA.isNotEmpty() && firmasA == firmasB
    }

    private fun obtenerFirmasSha256(context: Context, packageName: String): Set<String> {
        return try {
            val pm = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }

            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures
            } ?: return emptySet()

            signatures.map { sig ->
                val md = MessageDigest.getInstance("SHA-256")
                md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }
}
