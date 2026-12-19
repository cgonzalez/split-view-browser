# Split View Browser

[English](README.md) | [Español](README.es.md)

Un pequeño navegador para teléfonos, tabletas y televisores Android que muestra dos WebViews independientes simultáneamente.

Utiliza Android System WebView para mostrar los sitios web. Las funciones web disponibles y la compatibilidad dependen de la versión de WebView instalada en el dispositivo. Tú eliges los sitios que abres; esos sitios tienen sus propias prácticas de privacidad. Consulta [PRIVACY.md](PRIVACY.md) para conocer los detalles.

## Características

- Dos WebViews nativas con URLs independientes
- Distribución superior/inferior en orientación vertical e izquierda/derecha en horizontal
- Barra divisoria arrastrable para cambiar el tamaño de las vistas
- La segunda vista se cierra con su botón X para usar la primera a pantalla completa
- Controles de la barra translúcida que se pueden arrastrar
- Acceso desde el inicio de Android TV y cursor para el control remoto que se oculta tras tres segundos de inactividad
- Desplazamiento con el D-pad en los bordes de la página y arrastre de la barra con el control remoto
- Contorno visible para el foco en los diálogos de configuración
- Encabezados personalizados por URL, agrupados con cada sitio en el editor
- Modo inmersivo de pantalla completa
- Compatibilidad con JavaScript, almacenamiento DOM, cookies, HTTP y HTTPS
- Mantiene la pantalla encendida
- Recuerda las vistas seleccionadas y la posición de la barra divisoria

## Configurar sitios

La lista de sitios se gestiona directamente desde la aplicación:

En una instalación nueva, las dos vistas comienzan con el mismo tamaño. La primera abre la [página del proyecto](https://cgonzalez.github.io/split-view-browser/) y la segunda el [repositorio de código](https://github.com/cgonzalez/split-view-browser). Son las únicas dos entradas iniciales de la lista de URLs.

- Pulsa el botón de configuración y abre **Gestionar lista de URLs**.
- Usa **Añadir URL** para registrar un sitio indicando su nombre y una dirección HTTP o HTTPS válida.
- Cada sitio tiene una tarjeta con su nombre, URL y una sección plegable de **Encabezados**. Añade pares nombre/valor cuando un sitio requiera encabezados personalizados. Se envían al cargar la página por primera vez.
- Edita el nombre, la dirección o los encabezados de una entrada, o usa **Eliminar** para quitarla. La lista debe conservar al menos una URL.
- Usa **Importar JSON** o **Escanear QR** para recibir una lista compartida. Antes de importarla, la aplicación permite reemplazar la lista actual o añadir solamente las nuevas entradas.
- Usa **Exportar JSON** para guardar o compartir la lista completa como archivo, o **Mostrar QR** para transferirla rápidamente a otro dispositivo. Si la lista no cabe en un código QR, expórtala como JSON.

Después de cerrar el diálogo, los sitios estarán disponibles en los selectores de las dos vistas. La aplicación recuerda tanto la lista como los sitios seleccionados.

Los encabezados personalizados se guardan localmente y se incluyen en los archivos JSON y códigos QR exportados. La aplicación pide confirmación al exportarlos porque sus valores pueden contener credenciales. Comparte esos datos solo con destinatarios de confianza.

## Control remoto de Android TV

La aplicación aparece en el lanzador de TV con su propio banner. Usa las flechas para mover el cursor y **OK/Enter** para seleccionar. El cursor desaparece tras tres segundos sin actividad del control. En el borde superior o inferior de una página desplazable, sigue pulsando la flecha correspondiente para desplazar esa WebView. Cada vista se desplaza de forma independiente.

Para mover una barra flotante, sitúa el cursor sobre ella, mantén pulsado **OK** hasta que comience el arrastre, muévela con **Izquierda/Derecha** y suelta **OK**. Pulsa **Atrás** durante el arrastre para cancelarlo. Los diálogos de configuración muestran un contorno azul alrededor del control enfocado.

Para cambiar el tamaño de las vistas, sitúa el cursor en la barra divisoria, mantén pulsado **OK** y usa **Izquierda/Derecha** en horizontal o **Arriba/Abajo** en vertical. Suelta **OK** para conservar el tamaño, o pulsa **Atrás** para cancelar.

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

Para compilar la variante de publicación, ejecuta `./gradlew assembleRelease` con JDK 17. El proyecto no incluye una clave de firma de publicación; el APK generado por Gradle no está firmado y debe firmarse con una clave propia antes de instalarlo o distribuirlo.

## Nota de seguridad

El tráfico HTTP sin cifrar está habilitado porque muchos dispositivos locales exponen sus interfaces web mediante HTTP. Añade únicamente URLs de confianza. Evita exportar o compartir listas con encabezados sensibles salvo que el destinatario los necesite.

## Autor y licencia

Copyright (C) 2026 Christian González G.  
Contacto: chgonzalezg@gmail.com

Split View Browser es software libre distribuido bajo la licencia GPL-3.0-or-later. Consulta `LICENSE` para leer la licencia completa, `NOTICE` para conocer los componentes de terceros y `PRIVACY.md` para obtener información de privacidad.

Enlaces del proyecto:

- Página web: https://cgonzalez.github.io/split-view-browser/
- Código fuente: https://github.com/cgonzalez/split-view-browser

El proyecto utiliza únicamente dependencias libres para códigos QR, de modo que la misma compilación pueda distribuirse mediante GitHub, F-Droid y Google Play.

## Patrocinar

Puedes apoyar el desarrollo de Split View Browser mediante [GitHub Sponsors](https://github.com/sponsors/cgonzalez).
