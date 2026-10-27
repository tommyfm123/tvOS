<p align="center">
  <img src="docs/logo.png" alt="tvOS" width="140" height="140">
</p>

<h1 align="center">tvOS</h1>

<p align="center">
  <strong>Un launcher de vidrio para tu Android TV.</strong><br>
  Nativo, liviano y totalmente personalizable, con el estilo de Apple TV.
</p>

<p align="center">
  <img alt="Android TV 9+" src="https://img.shields.io/badge/Android%20TV-9%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin 2" src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="XML Views" src="https://img.shields.io/badge/UI-XML%20Views-0A84FF">
  <img alt="Gradle Kotlin DSL" src="https://img.shields.io/badge/Gradle-Kotlin%20DSL-02303A?logo=gradle&logoColor=white">
  <img alt="JDK 17" src="https://img.shields.io/badge/JDK-17-ED8B00?logo=openjdk&logoColor=white">
  <img alt="APK menor a 1 MB" src="https://img.shields.io/badge/APK-%3C%201%20MB-34C759">
</p>

---

Launcher personalizado para **Android TV** con una interfaz de vidrio inspirada en Apple TV: pill de secciones, desenfoque, animaciones suaves y personalización total de cada tile.

Escrito en **Kotlin** con **Views nativas en XML**, sin Compose ni librerías pesadas. El APK de release pesa menos de 1 MB y funciona fluido en hardware modesto (probado en una tele con 2 GB de RAM y CPU de 32 bits).

<p align="center">
  <img src="docs/screenshots/home.jpg" alt="Pantalla de inicio" width="49%">
  <img src="docs/screenshots/apps.jpg" alt="Sección Apps" width="49%">
</p>
<p align="center">
  <img src="docs/screenshots/settings.jpg" alt="Sección Ajustes" width="49%">
  <img src="docs/screenshots/menu.jpg" alt="Menú contextual de un tile" width="49%">
</p>

## Características

**Interfaz**
- Pill de navegación superior con tres secciones: **Inicio**, **Apps** y **Ajustes**. El selector se desliza entre pestañas sin recalcular el layout.
- Fondo con wallpaper nítido en Inicio y una versión desenfocada en las otras secciones, para dar profundidad.
- Material de vidrio solo en controles y navegación (pill y menús): desenfoque del fondo, tinte, borde uniforme de 1 px y sombra suave. Los tiles quedan sólidos.
- Animación de apertura, foco con escala sobre cada tile y transiciones entre secciones con una curva de salida tipo Apple.
- Reloj y fecha en Inicio. Borde de scroll bajo el pill para mantener la legibilidad.

**Contenido**
- **Inicio:** apps pensadas para TV más las entradas HDMI.
- **Apps:** grilla con todas las apps instaladas, incluidas las que no son de TV.
- **Ajustes:** cards de vidrio con grano e iconos propios: Red, Imagen, Inicio al encender, Elementos ocultos y Todos los ajustes.
- **Entradas HDMI:** tiles propios que cambian de entrada con el framework de TV de Android, sin depender de otra app.

**Personalización (mantené OK sobre cualquier tile)**
- Abrir, mover a la izquierda o a la derecha, cambiar nombre, cambiar imagen, ocultar, ver información de la app y desinstalar (solo apps de usuario).
- Los elementos ocultos se restauran desde **Ajustes → Elementos ocultos**.
- Imágenes incluidas para PlayStation, Xbox, HBO Max, Spotify y Netflix. HBO Max, Spotify y Netflix se aplican automáticamente a su app.
- Imágenes propias: cualquier PNG, JPG o WebP que copies a la carpeta de arte aparece en **Cambiar imagen** (ver [Imágenes propias](#imágenes-propias)).

## Stack

| | |
|---|---|
| Lenguajes | **Kotlin** (lógica y UI), **XML** (layouts y recursos), **Kotlin DSL** (Gradle) |
| UI | Views nativas con `RecyclerView`. Sin Compose |
| Dependencias | Solo `androidx.recyclerview` |
| Build | Gradle 8.14, Android Gradle Plugin 8.7, Kotlin 2.0 |
| SDK | `minSdk` 28, `targetSdk` 34, `compileSdk` 35 |

## Requisitos

| | |
|---|---|
| Dispositivo | Android TV con Android 9 (API 28) o superior |
| Probado en | Philips 50PUD7408/77, Android TV 14 |
| Compilar | JDK 17 y Android SDK con plataforma 35 y build-tools 35.0.0 |

## Compilar

```bash
./gradlew assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`. El build de release se firma con la clave de debug, pensada para uso personal.

Crea un `local.properties` con la ruta de tu SDK si Gradle no lo encuentra:

```properties
sdk.dir=/ruta/al/Android/sdk
```

## Instalar en la tele

1. En la tele, abrí **Ajustes → Preferencias del dispositivo → Acerca de** y tocá **Compilación** siete veces para activar el modo desarrollador.
2. En **Opciones de desarrollador**, activá **Depuración inalámbrica** y elegí **Vincular dispositivo con código**.
3. Desde tu computadora, en la misma red:

```bash
adb pair IP:PUERTO_DE_VINCULACION
adb connect IP:PUERTO_DE_CONEXION
adb install -r app/build/outputs/apk/release/app-release.apk
```

4. Abrilo desde la lista de apps de la tele.

## Abrirlo con Home y al encender la tele

En muchas teles con Google TV, el botón **Home** abre el launcher de Google TV aunque otro launcher sea el predeterminado, y al despertar de la espera la tele vuelve a la última app. Para que este launcher tome ambos casos, el proyecto incluye un servicio de accesibilidad (`HomeRedirectService`) que:

- abre este launcher cuando aparece la pantalla de inicio de Google TV (botón **Home**, arranque en frío);
- lo abre cuando la pantalla se enciende al volver de la espera.

No lee el contenido de la pantalla ni ningún dato: solo mira cuándo aparece la ventana de inicio de Google TV y cuándo se enciende la pantalla.

Para activarlo, abrí **Ajustes → Inicio al encender** dentro de la app y activá **tvOS · Inicio al encender**. También podés hacerlo por adb:

```bash
adb shell settings put secure enabled_accessibility_services dev.tommy.tvlauncher/dev.tommy.tvlauncher.HomeRedirectService
adb shell settings put secure accessibility_enabled 1
```

Para revertirlo, desactivá el servicio en los ajustes de accesibilidad o ejecutá:

```bash
adb shell settings delete secure enabled_accessibility_services
```

Si tenías otros servicios de accesibilidad activos, no uses el comando anterior: quitá solo este desde los ajustes.

### Cómo se descartó otro camino

Marcar la app como predeterminada con `cmd role add-role-holder ... android.app.role.HOME` no alcanza en el firmware probado: el botón Home sigue abriendo Google TV. Desactivar el launcher de Google TV (`com.google.android.apps.tv.launcherx`) **tampoco es una opción**: al apretar Home el sistema cae en una pantalla de recuperación. Si lo desactivaste, revertilo con:

```bash
adb shell pm enable com.google.android.apps.tv.launcherx
```

## Imágenes propias

Copiá las imágenes a la carpeta de arte de la app. Se recomienda formato 16:9, por ejemplo 640×360.

```bash
adb push mi-logo.png /sdcard/Android/data/dev.tommy.tvlauncher/files/art/
```

Después mantené OK sobre un tile, elegí **Cambiar imagen** y seleccioná el archivo.

## Estructura del proyecto

```
app/src/main/java/dev/tommy/tvlauncher/
├── MainActivity.kt          Secciones, foco, animación de apertura y menú
├── AppRepository.kt         Apps, entradas HDMI, orden, nombres y arte
├── AppAdapter.kt            Tiles y tarjetas de Ajustes
├── GlassFrameLayout.kt      Material de vidrio: fondo desenfocado, tinte y borde
├── GlassTabBar.kt           Pill de secciones con selector deslizante
├── GlassBackdrop.kt         Mapeo del fondo desenfocado a cada superficie
├── TileMenu.kt              Menú contextual y entrada de texto
├── Customization.kt         Preferencias: ocultos, orden, imágenes y nombres
├── ArtRepository.kt         Imágenes incluidas y carpeta de arte del usuario
├── PortRepository.kt        Entradas HDMI desde TvInputManager
├── PortArtFactory.kt        Imagen por defecto de los tiles HDMI
├── HomeRedirectService.kt   Abre el launcher con Home y al encender la tele
└── Motion.kt                Curva de animación compartida
```

### Decisiones de rendimiento

- El wallpaper desenfocado es un asset precalculado: no hay blur en tiempo de ejecución.
- El selector del pill se anima moviendo sus límites directamente, sin pedir un nuevo layout en cada cuadro.
- Las tres secciones permanecen medidas aunque estén ocultas, para que cambiar de una a otra no dispare un layout pesado.
- La única dependencia es `androidx.recyclerview`.

## Hoja de ruta

- Detección automática de consolas por HDMI-CEC para asignar su logo.
- Selector de wallpaper dentro de la app.
- Traducciones.

## Créditos y avisos

- Iconos de navegación y menús: [Lucide](https://lucide.dev), licencia ISC.
- Los logos de PlayStation, Xbox, HBO Max, Spotify y Netflix son marcas registradas de sus respectivos dueños y se incluyen solo para uso personal. Reemplazalos si publicás un fork.
- Proyecto personal e independiente. No está afiliado ni respaldado por Apple, Google, Philips ni ninguna de las marcas mencionadas. El diseño toma como referencia las [pautas de Liquid Glass](https://developer.apple.com/documentation/technologyoverviews/liquid-glass) de Apple.

## Licencia

Sin definir todavía. Hasta que se agregue un archivo `LICENSE`, todos los derechos quedan reservados.
