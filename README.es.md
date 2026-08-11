# Split View Browser

[English](README.md) | [Español](README.es.md)

Un pequeño navegador para Android que muestra dos WebViews independientes simultáneamente.

## Características

- Dos WebViews nativas con URLs independientes
- Distribución superior/inferior en orientación vertical e izquierda/derecha en horizontal
- División ajustable entre 25 % y 75 %
- Botón de configuración translúcido y desplazable
- Modo inmersivo de pantalla completa
- Compatibilidad con JavaScript, almacenamiento DOM, cookies, HTTP y HTTPS
- Mantiene la pantalla encendida
- Recuerda las vistas seleccionadas y el porcentaje de división

## Configurar sitios

La lista de sitios se gestiona directamente desde la aplicación:

- Pulsa el botón de configuración y abre **Gestionar lista de URLs**.
- Usa **Añadir URL** para registrar un sitio indicando su nombre y una dirección HTTP o HTTPS válida.
- Pulsa una entrada existente para editar su nombre o dirección, o utiliza **Eliminar** para quitarla. La lista debe conservar al menos una URL.
- Usa **Importar JSON** o **Escanear QR** para recibir una lista compartida. Antes de importarla, la aplicación permite reemplazar la lista actual o añadir solamente las nuevas entradas.
- Usa **Exportar JSON** para guardar o compartir la lista completa como archivo, o **Mostrar QR** para transferirla rápidamente a otro dispositivo. Si la lista no cabe en un código QR, expórtala como JSON.

Después de cerrar el diálogo, los sitios estarán disponibles en los selectores de las dos vistas. La aplicación recuerda tanto la lista como los sitios seleccionados.

## Compilación

Requisitos:

- Android Studio con JDK 17
- Android SDK 36
- Acceso a Internet para la primera sincronización de Gradle

Abre el proyecto en Android Studio y ejecuta la configuración `app`.

Para compilar desde la línea de comandos, una vez disponibles el wrapper de Gradle y Android SDK:

```sh
./gradlew assembleDebug
```

El APK de depuración se genera en:

`app/build/outputs/apk/debug/app-debug.apk`

## Nota de seguridad

El tráfico HTTP sin cifrar está habilitado porque muchos dispositivos locales exponen sus interfaces web mediante HTTP. Añade únicamente URLs de confianza.

## Autor y licencia

Copyright (C) 2026 Christian González G.  
Contacto: chgonzalezg@gmail.com

Split View Browser es software libre distribuido bajo la licencia GPL-3.0-or-later. Consulta `LICENSE` para leer la licencia completa, `NOTICE` para conocer los componentes de terceros y `PRIVACY.md` para obtener información de privacidad.

Enlaces provisionales del proyecto:

- Página web: https://example.com/split-view-browser
- Código fuente: https://github.com/USERNAME/split-view-browser

Estos marcadores provisionales deben sustituirse antes de publicar el proyecto. Las donaciones permanecen deshabilitadas hasta que se configure una página oficial. El proyecto utiliza únicamente dependencias libres para códigos QR, de modo que la misma compilación pueda distribuirse mediante GitHub, F-Droid y Google Play.
