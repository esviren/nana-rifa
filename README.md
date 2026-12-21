# RIFAPP

Gestor de rifas para Android (antes NANA RIFA): crea rifas (00–99, 000–999 o rango manual), asigna números, controla pagos, exporta CSV, genera la imagen para el estado de WhatsApp la boleta de cada comprador y el anuncio del ganador del sorteo.

## Descargar la app
Ve a **Releases** (columna derecha del repositorio) y descarga el archivo `RIFAPP-v1.0.X.apk` más reciente.

## Cómo está hecho
- `web/nana-rifa.html` — la app completa en un solo archivo (también funciona en el navegador).
- `www/` — versión empaquetada para la app (fuentes y animaciones locales, funciona sin internet). Se genera con `python3 tools/build_web.py`.
- `www/native.js` — puente con Android: WhatsApp directo al chat con la boleta adjunta, guardar en galería, Descargas, compartir y botón atrás.
- `android/app/src/main/java/com/nanarifa/app/NanaNativePlugin.java` — plugin nativo propio.
- `.github/workflows/build-apk.yml` — compila y publica el APK en cada cambio a `main`.

## Compilar en tu computador (opcional)
Requiere Node 24, JDK 21 y Android SDK.
```bash
npm ci
python3 tools/build_web.py
npx cap sync android
cd android && ./gradlew assembleRelease
```

> La llave de firma (`android/app/nanarifa-release.jks`) está en el repositorio para que todas las versiones se puedan instalar una encima de otra. Este repositorio es público por decisión del dueño.
