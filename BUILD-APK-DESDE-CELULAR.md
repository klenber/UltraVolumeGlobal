# Compilar el APK desde el celular usando GitHub Actions

No necesitas instalar Android Studio ni compilar en el teléfono. GitHub ejecuta Gradle en la nube.

1. En el navegador del celular entra a https://github.com y crea una cuenta/inicia sesión.
2. Crea un repositorio nuevo, por ejemplo `UltraVolumeGlobal`.
3. Sube el CONTENIDO de esta carpeta al repositorio (no solo el ZIP). Deben quedar `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, la carpeta `app/` y `.github/workflows/build-apk.yml` en la raíz.
4. Abre la pestaña **Actions** del repositorio. Si GitHub pregunta si deseas habilitar workflows, acéptalo.
5. Selecciona **Build UltraVolume Global APK** y pulsa **Run workflow**. También puede iniciarse automáticamente al subir los archivos.
6. Espera a que termine. Verde = compilación completada; rojo = hubo error.
7. Entra en la ejecución terminada, baja hasta **Artifacts** y descarga `UltraVolumeGlobal-2.4.0-debug-apk`.
8. Extrae ese ZIP en el teléfono y abre `app-debug.apk`. Si Android lo solicita, permite instalar aplicaciones desde el navegador o gestor de archivos que usaste.

Si falla, abre la ejecución, copia el primer bloque de error rojo de Gradle y compártelo para corregirlo.

Nota: el APK debug es de prueba, no una versión publicada. Android puede mostrar una advertencia al instalarlo. Si ya hay otra app instalada con el mismo applicationId y distinta firma, podría ser necesario desinstalarla; haz copia de seguridad de sus datos antes.
