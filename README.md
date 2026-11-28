# UltraVolume Global 2.4.0

## Cambios
- Perfiles seleccionables: Equilibrado, Música, Películas, Gaming, Voces, Auriculares, Altavoz y Bluetooth.
- Cambio automático de perfil según la salida que Android notifica (altavoz/cable/USB/Bluetooth).
- Modo automático configurable y perfil manual.
- Preferencias persistentes para perfil, modo automático, ganancia, EQ y Bass Boost.
- Reproducción propiedad del servicio enlazado y notificación con acción pausar/reanudar.
- Revisión del flujo de carga: listener de preparación/error/completado, liberación defensiva del reproductor y control de estado.
- Se conserva diagnóstico de Shizuku, pero no se ejecutan comandos privilegiados.

## Límites
- No es un amplificador global. El procesamiento de efectos se asocia al audioSessionId del reproductor interno.
- El modo automático detecta la ruta de salida; no detecta qué app (TikTok, YouTube, juegos, etc.) reproduce audio.
- El ecualizador expone las bandas reales del firmware, no fuerza 10 bandas.
- La compatibilidad de Equalizer/BassBoost/LoudnessEnhancer depende del fabricante y puede no estar disponible.
- La función de 400% no garantiza 4 veces el volumen acústico y puede provocar clipping/distorsión.
- Shizuku no desbloquea el mezclador global de Android.

## Revisión técnica realizada
- `compileSdk/targetSdk 35`, Java 17 y Kotlin 2.0.21.
- Servicio declara `mediaPlayback` y permisos foreground requeridos para Android 14+.
- Servicio no arranca en boot y no intenta reproducir automáticamente.
- `MediaPlayer` se libera en cambios de pista y al destruir el servicio.
- Rutas se actualizan con `AudioDeviceCallback` y callback registrado/desregistrado en `onStart/onStop`.
- Preferencias restauradas antes de conectar el motor.
- Estados de reproducción y efectos actualizados con llamadas defensivas.

## Compilar
Abrir la carpeta raíz en Android Studio (JDK 17, SDK 35), sincronizar Gradle y ejecutar Build > Build APK(s).
El APK debug queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Validación pendiente
Este paquete es código fuente. No se ha ejecutado Gradle ni se ha instalado en un Honor 90 Lite en este entorno; por tanto, no debe describirse como compilación verificada. La validación final requiere compilar y probar en dispositivo.

## Referencias oficiales
- https://developer.android.com/about/versions/14/changes/fgs-types-required
- https://developer.android.com/reference/android/media/AudioManager
- https://developer.android.com/reference/android/media/audiofx/Equalizer
- https://developer.android.com/reference/android/media/MediaPlayer
- https://github.com/RikkaApps/Shizuku-API
