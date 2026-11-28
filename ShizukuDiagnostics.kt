package com.ultravolume.global

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object ShizukuDiagnostics {
    fun status(): String = try {
        when {
            !Shizuku.pingBinder() -> "Shizuku no está iniciado."
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "Shizuku activo; permiso concedido."
            else -> "Shizuku activo; falta conceder permiso."
        }
    } catch (_: Throwable) { "Shizuku no disponible." }
}
