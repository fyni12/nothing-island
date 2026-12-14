<p align="center">
  <img src="docs/images/banner.jpg" alt="Nothing Island Banner" width="100%" />
</p>

<h1 align="center">NOTHING ISLAND</h1>

<p align="center">
  <strong>Isla dinámica nativa para Android inspirada en Nothing OS.</strong><br/>
  100% Offline · Arquitectura Event-Driven · Cero Polling · Jetpack Compose
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-000000?style=flat-square&logo=android&logoColor=FFFFFF" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2-000000?style=flat-square&logo=kotlin&logoColor=D71921" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-000000?style=flat-square&logo=jetpackcompose&logoColor=FFFFFF" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/INTERNET%20Permission-NONE-D71921?style=flat-square" alt="100% Offline" />
  <img src="https://img.shields.io/badge/Battery-Zero%20Polling-000000?style=flat-square" alt="Zero Polling" />
</p>

<p align="center">
  <a href="#-pilares-fundamentales">Pilares</a> •
  <a href="#-modos-y-módulos-de-la-isla">Módulos</a> •
  <a href="#-temas-y-configurador">Temas y Diseño</a> •
  <a href="#-gestos-e-interacciones">Gestos</a> •
  <a href="#-arquitectura">Arquitectura</a> •
  <a href="#-compilación-y-tests">Compilación</a> •
  <a href="#-troubleshooting">Troubleshooting</a>
</p>

---

## ● Pilares Fundamentales

| 100% Offline y Privada | Eficiencia Energética Extrema | Estética Nothing OS |
| :--- | :--- | :--- |
| **Sin permiso `INTERNET`** en `AndroidManifest.xml`. Cero telemetría, cero analítica, cero peticiones de red y Auto Backup en la nube desactivado (`allowBackup="false"`). | **100% orientada a eventos**: sin *polling*, sin timers ociosos y sin notificación fija (*Foreground Service*). Al quedar inactiva, **desmonta por completo** el `ComposeView` del `WindowManager`. | Negro OLED puro (`#000000`), bordes finos sutiles, tipografía geométrica/monospace y acento **Rojo Nothing (`#D71921`)**, con soporte para modo Oscuro, Claro y **Liquid Glass**. |

---

## ● Modos y Módulos de la Isla

<p align="center">
  <img src="docs/images/island-modes.jpg" alt="Modos de Nothing Island" width="100%" />
</p>

- **Notificaciones en vivo**: previews compactos con icono + indicador y tarjeta desplegable con acciones rápidas (Responder, Marcar como leído, Abrir app) y filtro local buscable de aplicaciones ignoradas.
- **Reproductor multimedia**: observa `MediaSessionManager` con controles inline (*Anterior*, *Play/Pausa*, *Siguiente*), ecualizador animado y **carátula giratoria estilo vinilo** (pausa automática al detener la música o en modo ahorro de batería).
- **Temporizadores y cronómetros**: cuenta atrás y cronómetros en vivo (`MM:SS` / `H:MM:SS`) con compatibilidad para **Reloj de Google** y relojes OEM.
- **Llamadas**: tarjetas prioritarias para llamadas entrantes y en curso con acceso directo.
- **Carga de batería**: detección de carga normal, carga rápida e inalámbrica con porcentaje al conectar/desconectar (sin *broadcast* continuo por cada 1%).
- **Auriculares Bluetooth y por cable**: muestra nombre del dispositivo y nivel de batería de auriculares BT cuando está disponible.
- **Modo de sonido**: feedback instantáneo al alternar entre *Sonido*, *Vibración* y *Silencio*.

---

## ● Temas y Configurador

<p align="center">
  <img src="docs/images/themes-preview.jpg" alt="Temas de Nothing Island: Dark, Liquid Glass y Light" width="100%" />
</p>

La app configuradora está organizada en **4 pestañas** (`INICIO`, `DISEÑO`, `MOTOR`, `APPS`) y guarda todo localmente en **Preferences DataStore**:

- **4 Temas visuales**: `OSCURO` (OLED), `CLARO` (Nothing Light), `SISTEMA` y `LIQUID GLASS` (cristal translúcido con desenfoque nativo `FLAG_BLUR_BEHIND` en Android 12+).
- **Calibración al milímetro**: sliders de posición `X/Y`, ancho, alto y alineación respecto al recorte de cámara con **guía visual en vivo** (valores iniciales calibrados para **Nothing Phone (2a)**).
- **Modo desplegado a prueba de cámara**: margen superior configurable para que la carátula y los títulos queden siempre despejados debajo del *punch-hole*, junto con ancho desplegado y escala de texto.
- **Estética de la isla**: 6 presets de color de acento (incluida extracción dinámica del color dominante desde la carátula del álbum), estilo de borde (`SUTIL`, `GLOW`, `NINGUNO`), redondeo y opacidad.
- **Guardas de visibilidad y privacidad**: ocultado automático en **pantalla completa** (vídeos/juegos), **modo horizontal** y **pantalla de bloqueo**, además de opción para ocultar contenido sensible y bloquear acciones en pantalla bloqueada.
- **Inicio y persistencia**: interruptor manual **"Iniciar al encender el teléfono"** (desactivado por defecto) que habilita/deshabilita dinámicamente `BootCompletedReceiver`, junto con acceso guiado a la exención de optimización de batería.

---

## ● Gestos e Interacciones

| Gesto | Comportamiento |
| :--- | :--- |
| **Toque corto (compacto)** | Expande la isla mostrando controles y detalles completos. |
| **Toque en tarjeta expandida** | Abre la aplicación de origen (bloqueado si la privacidad en pantalla de bloqueo está activa). |
| **Toque fuera (expandido)** | Colapsa automáticamente la isla sin consumir toques de las apps subyacentes. |
| **Pulsación larga (compacto)** | Configurable: *Abrir app*, *Descartar* o *Desactivado*. |
| **Deslizamiento horizontal (*swipe*)** | Configurable: *Alternar entre eventos / Descartar*, *Solo descartar* o *Desactivado*. |

---

## ● Permisos y Privacidad

| Permiso | Obligatorio | Uso |
| :--- | :---: | :--- |
| **Servicio de Accesibilidad** (`TYPE_ACCESSIBILITY_OVERLAY`) | Sí | Dibuja la isla sobre la barra de estado y alrededor de la cámara sin notificación fija. `canRetrieveWindowContent="false"` (nunca lee texto de tu pantalla). |
| **Acceso a Notificaciones** (`NotificationListenerService`) | Sí | Procesa localmente notificaciones, sesiones multimedia, llamadas y temporizadores. |
| **Ejecución sin restricciones (Batería)** | Opcional | Evita que el sistema cierre la isla en segundo plano o tras reiniciar el dispositivo. |
| **Dispositivos Bluetooth** (`BLUETOOTH_CONNECT`, Android 12+) | Opcional | Muestra el nombre y el porcentaje de batería de tus auriculares conectados. |
| **Arranque del sistema** (`RECEIVE_BOOT_COMPLETED`) | Opcional | Solo actúa si activas manualmente **"Iniciar al encender el teléfono"** en `MOTOR` y la isla está habilitada. |

---

## ● Arquitectura

```mermaid
flowchart LR
    NLS["NotificationListenerService\n(Notificaciones · Llamadas · Reloj)"] --> SM["IslandStateManager\n(Máquina de estados pura)"]
    MSO["MediaSessionObserver\n(Carátula · Controles)"] --> SM
    SEM["SystemEventsMonitor\n(Carga · Audio · Timbre)"] --> SM
    DS["DataStore Preferences\n(100% Offline)"] --> SM
    SM --> WC["IslandWindowController\n(TYPE_ACCESSIBILITY_OVERLAY)"]
    WC --> UI["IslandOverlayContent\n(Jetpack Compose)"]
```

Para consultar todas las decisiones de arquitectura y el registro completo de hitos (PR 1 – PR 9), revisa [`docs/ARCHITECTURE_AND_ROADMAP.md`](docs/ARCHITECTURE_AND_ROADMAP.md).

---

## ● Compilación y Tests

### Requisitos
- Android Studio (Koala / Ladybug / Meerkat o superior)
- JDK 11+
- Android SDK 37 (`minSdk = 24`)

### Comandos
```powershell
# Ejecutar suite de tests unitarios JVM
.\gradlew.bat testDebugUnitTest

# Compilar APK de depuración
.\gradlew.bat assembleDebug

# Compilar APK de release
.\gradlew.bat assembleRelease
```

---

## ● Troubleshooting

<details>
<summary><strong>¿Cómo ocultar las burbujas flotantes por defecto de Android cuando uso el modo Peek?</strong></summary>

<br/>

La opción para desactivar los banners emergentes de Android **no aparece en la pantalla principal de notificaciones de cada app**: hay que entrar dentro de una **categoría/canal** concreta.

1. Abre los ajustes de notificaciones de la app (puedes usar el acceso directo en la pestaña **APPS → PEEK** dentro de Nothing Island).
2. Baja hasta la lista de categorías/canales y **toca sobre el nombre del canal** (no sobre el interruptor), por ejemplo en WhatsApp:
   - *Notificaciones de mensajes* / **Message notifications**
   - *Notificaciones de grupos* / **Group notifications**
3. Dentro de ese canal, desactiva **"Mostrar en pantalla"** (en inglés: **"Pop on screen"** o **"Floating notifications"**).
   - *Nota:* asegúrate de mantener el canal en **Predeterminado / Default** (y no en *Silencio / Silent*) si quieres que siga sonando o vibrando normalmente.

</details>

---

<p align="center">
  <sub>Hecho para sentirse nativo en Nothing OS · 100% Offline</sub>
</p>
