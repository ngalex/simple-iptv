# Simple IPTV — Android TV (ARMv7 / `armeabi-v7a`)

Aplicación nativa para **Android TV 8.0+ (`minSdk 26`)** optimizada para dispositivos **ARMv7 (`armeabi-v7a`)**, construida con **Kotlin + Jetpack Compose for TV + Media3 (ExoPlayer)**.

## Funcionalidades
- Importación y guardado de múltiples listas locales `.m3u` / `.m3u8` (desde selector SAF/USB o escaneando la carpeta local para `adb push`).
- Soporte de listas `#EXTINF` (con logos y `group-title`) y manifests HLS directos (`.m3u8`).
- Listado de canales navegable con D-pad: filtros por categoría, **Favoritos** (pulsación larga en el canal o botón en el reproductor) y búsqueda simple.
- Reproductor a pantalla completa con decodificación por **hardware (`MediaCodec`)** y fallback automático a software.
- Control de **Pausa / Reanudar** desde el OSD.
- **Audio Normalizado (On/Off, activado por defecto)** mediante un `AudioProcessor` PCM 16-bit propio (AGC RMS + limitador suave) que evita picos altos y bajos de volumen de forma consistente en cualquier TV ARMv7.
- Diálogo modal al abrir la app: ***"¿Deseas continuar viendo?"*** cuando existe una última transmisión guardada.

## Maquetas HTML interactivas
Abrí [mockups/index.html](mockups/index.html) en cualquier navegador. Podés recorrer las 4 pantallas con clic o con las flechas del teclado (`←↑↓→`, `Enter`, `Esc`):
1. `mockups/resume-dialog.html` — Diálogo Reanudar
2. `mockups/playlists.html` — Listas locales / Importar
3. `mockups/channels.html` — Listado de canales (con filtro y favoritos interactivos)
4. `mockups/player.html` — Reproductor con OSD (toggle Pausa y Audio Normalizado ON/OFF)

## Compilación e instalación por ADB

### Opción A — GitHub Actions (sin instalar SDK local)
El workflow `.github/workflows/build-apk.yml` corre automáticamente los tests unitarios y compila el APK filtrado para `armeabi-v7a`, dejándolo disponible como artifact `simple-iptv-armv7-debug`.

Una vez descargado `app-debug.apk`:
```powershell
adb install -r app-debug.apk
```

### Opción B — Compilación local (requiere JDK 17 + Android SDK)
```powershell
.\scripts\build-and-install.ps1
```

## Cómo cargar listas `.m3u` / `.m3u8` al TV
1. **Desde la app:** elegí **"+ Importar archivo (.m3u / .m3u8)"** (SAF / pendrive USB).
2. **Por ADB:**
   ```powershell
   adb push mi_lista.m3u /sdcard/Android/data/com.simpleiptv.tv/files/playlists/
   ```
   Luego en la app presioná **"↻ Escanear carpeta local (ADB)"**.
