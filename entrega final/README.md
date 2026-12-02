# EzBox — Entrega final

Esta carpeta reúne todos los entregables del proyecto.

| Archivo | Contenido |
|---|---|
| `EzBox - Entrega Final.pdf` | Documento final del proyecto |
| `apk/EzBox-emulador.apk` | App compilada para el emulador de Android Studio (servidor en `http://10.0.2.2:8080/`) |
| `apk/EzBox-telefono-usb.apk` | App compilada para un teléfono conectado por USB (servidor en `http://127.0.0.1:8080/` vía `adb reverse`) |

La URL del servidor queda fija al compilar la app. Por eso hay dos APK: elegir la que corresponda al dispositivo.
Ambas son compilaciones *debug* (versión 1.0, `com.boxco.ezbox`), firmadas con la clave de depuración.

## 1. Requisitos

| Para | Instalar |
|---|---|
| Servidor y base de datos | Docker Desktop (Windows/macOS) o Docker Engine con el plugin Compose (Linux) |
| Instalar la APK | `adb` (Android SDK Platform-Tools) |
| Teléfono físico | Android 8.0 o superior, con Opciones de desarrollador → Depuración USB activada |

**Windows**: clonar con finales de línea LF (`git config --global core.autocrlf input`) para que `init.sql`
funcione dentro de Docker.

## 2. Levantar el servidor

La app necesita el servidor y la base de datos en ejecución en el mismo equipo.

```bash
git clone https://github.com/JUANITOsvg/EzBox.git
cd EzBox/app/EzBox
cp .env.example .env              # completar EZBOX_DB_PASSWORD y EZBOX_JWT_SECRETO (32 caracteres o más)
docker compose up --build --wait  # espera a que la base y el servidor estén "healthy"
```

El servidor queda en `http://localhost:8080`. Para comprobarlo, abrir `http://localhost:8080/auth/login` en el
navegador: un error 401 vacío es la respuesta correcta.

## 3. Instalar la app

Los comandos de `adb install` se ejecutan desde la raíz del repositorio (`EzBox/`).

### Opción A: emulador

1. Encender un emulador desde Android Studio (Device Manager).
2. Instalar la APK:

   ```bash
   adb install -r "entrega final/apk/EzBox-emulador.apk"
   ```

   También se puede arrastrar el archivo sobre la ventana del emulador.

El emulador accede al servidor del equipo en `10.0.2.2`, así que no hace falta configurar nada más.

### Opción B: teléfono por USB

1. Conectar el teléfono por USB y aceptar la autorización de depuración. `adb devices` debe listarlo como `device`.
2. Redirigir el puerto 8080 del teléfono al equipo:

   ```bash
   adb reverse tcp:8080 tcp:8080
   ```

3. Instalar la APK:

   ```bash
   adb install -r "entrega final/apk/EzBox-telefono-usb.apk"
   ```

- La redirección de `adb reverse` se pierde al desconectar el cable o reiniciar `adb`. Si la app no conecta,
  repetir el paso 2.
- Con más de un dispositivo conectado, elegir uno con `adb -s <serial>` o `ANDROID_SERIAL=<serial>`.
- Si Android rechaza la instalación por una versión previa firmada con otra clave, desinstalarla primero:
  `adb uninstall com.boxco.ezbox`.

### Otra red o servidor

Para usar el teléfono por Wi-Fi o apuntar a otro servidor hay que compilar la app con esa URL:

```bash
cd EzBox/app/EzBox/android
./gradlew :app:assembleDebug -Pezbox.apiUrl=http://<IP>:8080/ -Pezbox.hostLan=<IP>
# APK resultante: app/build/outputs/apk/debug/app-debug.apk
```

Compilar requiere JDK 17 y el Android SDK (`ANDROID_HOME` apuntando al SDK). El firewall del equipo debe aceptar
conexiones entrantes al puerto 8080. Ver [`app/EzBox/README.md`](../app/EzBox/README.md) para el detalle.

## 4. Usar la app

Ingresar con cualquiera de los usuarios de prueba. La contraseña de todos es `ezbox123`.

| Usuario | Email |
|---|---|
| Juan Pérez | juan.perez@ezbox.com |
| Pedro Gómez | pedro.gomez@ezbox.com |
| Laura Díaz | laura.diaz@ezbox.com |

`inactivo@ezbox.com` es un usuario inactivo: sirve para comprobar que no puede iniciar sesión.

Códigos para escanear: `app/EzBox/docs/codigos-prueba/codigos-prueba.html` (imprimir al 100 % o mostrar en otra
pantalla). En el emulador se puede ingresar el código a mano:

| Artículo | Código |
|---|---|
| Caja de cartón 40x30x30 | 7790001000019 |
| Monitor Samsung 24” | 7798123456783 |
| Teclado Logitech K120 | 5099206020870 |
| Mouse inalámbrico M280 | 5099206027299 |
| Notebook Lenovo V15 | 0196800411204 |
| Cable HDMI 2 m | 7798000210200 |
| Soporte monitor Ergo | EZBOX-SP-ERG1 |

Para volver a cargar los datos iniciales: `docker compose down -v && docker compose up --build --wait`.
