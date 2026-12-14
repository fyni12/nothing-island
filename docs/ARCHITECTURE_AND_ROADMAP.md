# Nothing Island — Arquitectura, Decisiones de Diseño y Hoja de Ruta

Documento vivo que recoge los pilares del proyecto, las decisiones técnicas acordadas y el progreso por hitos/PRs de **Nothing Island**.

---

## 1. Pilares Fundamentales

1. **100% Offline (Privacidad por diseño)**
   - La app **no declara el permiso `INTERNET`** en `AndroidManifest.xml`.
   - Cero llamadas a APIs externas, cero telemetría, cero analítica y cero carga remota de fuentes o assets.
   - Todo el procesamiento de notificaciones, multimedia y eventos ocurre localmente en el dispositivo.

2. **Eficiencia Energética Extrema**
   - Arquitectura **100% orientada a eventos** (`AccessibilityService` + `NotificationListenerService` + `BroadcastReceiver`s dinámicos/del sistema).
   - **Cero *polling*** (sin bucles periódicos ni timers en segundo plano cuando no hay eventos activos).
   - Sin servicio en primer plano (*Foreground Service*) permanente ni notificación fija.
   - **Desmontado completo del overlay** en `WindowManager` cuando la isla está inactiva (coste cero de Compose/SurfaceFlinger).
   - Pausa de animaciones continuas con pantalla apagada (`ACTION_SCREEN_OFF`) y modo ahorro de animaciones configurable.

3. **Estética Nothing OS (Jetpack Compose)**
   - Isla en **negro OLED puro (`#000000`)** con bordes finos sutiles, alto contraste en blanco (`#FFFFFF`) y acento **Rojo Nothing (`#D71921`)**.
   - Estética *dot-matrix* / monospace geométrica para títulos, estados y métricas + tipografía sans-serif limpia para cuerpo y previews.
   - App configuradora **dark-first** con soporte completo para **modo claro Nothing** (superficies blanco/gris claro, texto negro, acento rojo `#D71921`).

---

## 2. Decisiones de Arquitectura

### 2.1 Mecanismo de Superposición (Overlay) y Servicios
- **`AccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`)**:
  - Permite dibujar sobre la barra de estado y alrededor del recorte de cámara (*punch-hole*).
  - No requiere notificación persistente y se mantiene vivo de forma eficiente gestionado por el sistema.
  - Proporciona contexto de ventanas para ocultar automáticamente la isla en **pantalla completa / modo horizontal** (vídeos, juegos) y **pantalla bloqueada**.
- **`NotificationListenerService`**:
  - Escucha notificaciones entrantes y descartadas, aplicando el filtro local de **aplicaciones ignoradas**.
  - Acceso a sesiones multimedia activas (`MediaSessionManager`), llamadas entrantes/en curso y temporizadores/cronómetros del reloj.
- **Eventos de Sistema (Broadcasts)**:
  - Carga de batería (`ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED`, nivel % y detección de carga rápida).
  - Auriculares Bluetooth y por cable (conexión/desconexión, nombre del dispositivo y nivel de batería si está disponible).
  - Cambio de modo de sonido (`RINGER_MODE_CHANGED_ACTION`: Sonido / Vibración / Silencio).

### 2.2 Comportamiento de la Isla e Interacciones
- **Inactividad**: Al terminar un evento o tras el tiempo de ocultado configurado, la isla se contrae y se **desmonta completamente del `WindowManager`**.
- **Multimedia activa**: Mientras haya un reproductor multimedia activo, la isla permanece como una píldora compacta mínima (con opción configurable en ajustes para ocultarla también tras X segundos de inactividad). Al cerrarse/detenerse la sesión, se desmonta.
- **Gestos**:
  - **Toque corto**: Expandir / contraer la isla.
  - **Toque en tarjeta expandida**: Abrir la aplicación de origen (además de botones inline de control multimedia o acciones rápidas).
  - **Deslizamiento lateral (*swipe*)**: Descartar la notificación actual o alternar entre eventos activos simultáneos (p. ej., música + notificación).

### 2.3 App Configuradora (Jetpack Compose + Preferences DataStore)
- **Estado y permisos guiados**: Panel principal para verificar y activar Accesibilidad, Acceso a Notificaciones y permisos opcionales (Bluetooth en Android 12+).
- **Posición y tamaño**: Ajustes de offset X/Y, ancho/alto y alineación respecto al recorte de cámara, con vista previa en vivo.
- **Animaciones**: Selección de perfil (Fluida/Resorte, Snappy, Minimalista/Ahorro) y velocidad.
- **Tiempos de ocultado**: Duración de previews de notificaciones, eventos de sistema y auto-ocultado opcional de música.
- **Aplicaciones ignoradas**: Lista buscable de apps instaladas para excluirlas de la isla.
- **Interruptores por módulo**: Activar/desactivar independientemente notificaciones, música, carga, auriculares, sonido, llamadas, temporizadores y auto-ocultado en pantalla completa / horizontal / bloqueo.

---

## 3. Hoja de Ruta y Seguimiento de Hitos

| Hito | Rama / PR | Estado | Resumen |
| :--- | :--- | :--- | :--- |
| **PR 1 — Base Compose, Tema Nothing, DataStore y Permisos** | `feat/compose-nothing-foundation` | Completado | Configuración de Jetpack Compose, tema Nothing OS (oscuro/claro), modelo de preferencias con DataStore, `MainActivity` y panel guiado de estado/permisos. |
| **PR 2 — Motor de Overlay e Isla Compose** | `feat/island-overlay-engine` | Completado | `AccessibilityService` (`TYPE_ACCESSIBILITY_OVERLAY`), ciclo de vida Compose en `WindowManager`, máquina de estados (desmontado/compacto/expandido), animaciones, gestos y detección de pantalla completa/horizontal/bloqueo. |
| **PR 3 — Notificaciones, Multimedia, Llamadas y Temporizadores** | `feat/notifications-and-media` | Completado | `NotificationListenerService`, previews de notificaciones con filtro de apps ignoradas, controles de reproducción multimedia, llamadas y temporizadores/cronómetros. |
| **PR 4 — Eventos de Sistema y Configurador Completo** | `feat/system-events-and-configurator` | Completado | Eventos de carga, auriculares BT/cable y modo de sonido + pantallas completas del configurador (posición/tamaño con vista previa, animaciones, tiempos, apps ignoradas e interruptores por módulo). |
| **PR 8 — Endurecimiento de Batería, Privacidad Offline y Seguridad** | `fix/battery-privacy-security-hardening` | Completado | Desactivación de Auto Backup en nube, `RECEIVER_NOT_EXPORTED`, restricción de `RemoteViews` solo a relojes sin `CONTEXT_IGNORE_SECURITY`, bloqueo de `PendingIntent` con privacidad en bloqueo, rotación de vinilo sin recomposición por fotograma (y pausa en ahorro de batería), caché/firma temprana en `MediaSessionObserver` y filtro temprano en servicios. |
| **PR 9 — Arranque Manual al Reiniciar y Persistencia de Servicios** | `feat/boot-autostart-and-always-active` | Completado | Opción manual `autoStartOnBoot` (desactivada por defecto) en la pestaña `MOTOR` con activación dinámica de `BootCompletedReceiver`, hidratación temprana en `NothingIslandApplication`, `stopWithTask="false"`, reconexión automática de `NotificationListenerService` solo si la isla está activa, pausa de monitores al desactivar la isla y acceso guiado a exención de optimización de batería. |

---

## 4. Registro de Cambios por Hito

### PR 1 — Base Compose, Tema Nothing, DataStore y Permisos *(Completado)*
- Documentación de arquitectura y hoja de ruta inicial en `docs/ARCHITECTURE_AND_ROADMAP.md`.
- Creación de skills del proyecto (`git-pr-workflow` y `roadmap-tracker`).
- Configuración de Jetpack Compose (BOM `2025.09.01` + Material 3 + Material Icons), Kotlin Compose Compiler plugin (`2.2.10`) y Jetpack DataStore Preferences (`1.1.4`).
- Implementación del sistema de diseño Nothing OS (`NothingIslandTheme`, paleta oscuro/claro, tipografía estilo dot-matrix/geométrica y componentes reutilizables en `ui/components/NothingComponents.kt`).
- Modelo de configuración (`IslandSettings`) y repositorio persistente offline con `DataStore<Preferences>` (`DataStoreIslandSettingsRepository`) + tests unitarios en `DataStoreIslandSettingsRepositoryTest`.
- `MainActivity`, `PermissionStatusChecker` y `HomeScreen` con panel guiado de permisos, vista previa de la píldora OLED, selector de tema e interruptores por módulo.
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug` ejecutado con éxito (sin permiso `INTERNET` en `AndroidManifest.xml`).

### PR 2 — Motor de Overlay e Isla Compose *(Completado)*
- Capa de dominio pura y 100% orientada a eventos (`island/IslandEvent.kt`, `island/IslandState.kt`, `island/IslandStateManager.kt`, `IslandRuntime`): prioridades de eventos, persistencia de sesiones multimedia con auto-ocultado opcional, temporizadores cancelables de auto-ocultado, filtrado por módulo/paquetes ignorados y cambio/descarte de eventos simultáneos.
- Suite de tests unitarios deterministas en `IslandStateManagerTest.kt` (7 escenarios: auto-ocultado, persistencia multimedia con retorno tras notificación, auto-ocultado opcional de música, filtrado, expansión/ciclo entre múltiples eventos, supresión por guardas y descarte).
- Motor de overlay Compose en `WindowManager` (`overlay/OverlayLifecycleOwner.kt`, `overlay/IslandWindowController.kt`) usando `TYPE_ACCESSIBILITY_OVERLAY` con soporte para recorte de cámara (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` / `SHORT_EDGES`) y **desmontado completo del `ComposeView` y su lifecycle cuando pasa a reposo (`HIDDEN`) o queda suprimido**.
- `NothingIslandAccessibilityService` + `res/xml/accessibility_service_config.xml` (con `canRetrieveWindowContent="false"` por privacidad): escucha `ACTION_SCREEN_OFF`/`ON`/`USER_PRESENT`, cambios de orientación (`landscape`), bloqueo (`KeyguardManager`) y heurística ligera de pantalla completa por ventanas del sistema.
- Interfaz Compose de la isla en `overlay/ui/IslandOverlayContent.kt` con estética Nothing OS (negro OLED `#000000`, acento `#D71921`, tipografía monospace/dot-matrix), soporte de estilos de animación (`FLUID_SPRING`, `SNAPPY`, `MINIMAL_POWER_SAVE`), acciones inline y gestos (tap para expandir/abrir/colapsar y swipe horizontal para alternar o descartar).
- Controles locales de prueba (`PROBAR AVISO`, `PROBAR MÚSICA`, `OCULTAR ISLA`) integrados en `HomeScreen` y `HomeViewModel`.
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` ejecutado con éxito (0 advertencias, todos los tests unitarios en verde, sin permiso `INTERNET`).

### PR 3 — Notificaciones, Multimedia, Llamadas y Temporizadores *(Completado)*
- Capa pura de parseo y clasificación de notificaciones (`service/notification/NotificationEventMapper.kt`) con tests unitarios JVM deterministas (`NotificationEventMapperTest.kt`): filtra notificaciones propias, paquetes ignorados, resúmenes de grupo (`FLAG_GROUP_SUMMARY`), ruido persistente del sistema no descartable y notificaciones `MediaStyle` (para evitar duplicados con `MediaSessionObserver`); clasifica llamadas (`CATEGORY_CALL`), temporizadores/cronómetros (`CATEGORY_ALARM`/`CATEGORY_STOPWATCH`/`EXTRA_SHOW_CHRONOMETER`/relojes conocidos) y notificaciones estándar con acciones inferidas.
- Observador multimedia 100% orientado a eventos (`service/media/MediaSessionObserver.kt`) sobre `MediaSessionManager.OnActiveSessionsChangedListener` y `MediaController.Callback`: selecciona la sesión activa (reproduciendo/buffering o pausada con metadatos), expone controles inline (`Anterior`, `Play/Pausa`, `Siguiente`), abre la app origen con `PendingIntentLauncher` y elimina el evento `"media"` al detenerse o destruirse la sesión para desmontar el overlay.
- `NothingIslandNotificationListenerService` registrado en `AndroidManifest.xml` con `BIND_NOTIFICATION_LISTENER_SERVICE` (manteniendo cero permiso `INTERNET`): conecta `MediaSessionObserver`, sincroniza llamadas/temporizadores en curso al reconectar, usa caché en memoria para nombres de aplicaciones y publica/elimina eventos en `IslandRuntime.manager`.
- Utilidad compartida `service/PendingIntentLauncher.kt` compatible con las restricciones de inicio en segundo plano de Android 14–16+.
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` ejecutado con éxito (0 advertencias de Kotlin, todos los tests unitarios en verde, sin permiso `INTERNET`).

### PR 4 — Eventos de Sistema y Configurador Completo *(Completado)*
- Capa pura de mapeo de eventos de sistema (`service/system/SystemEventMapper.kt`) con tests unitarios JVM deterministas (`SystemEventMapperTest.kt`): mapeo de carga de batería (normal, rápida, inalámbrica y desconexión con porcentaje), dispositivos de audio (auriculares Bluetooth con batería opcional y auriculares por cable) y cambios de perfil de timbre (`NORMAL`, `VIBRATE`, `SILENT`).
- Monitor 100% orientado a eventos (`service/system/SystemEventsMonitor.kt`) integrado en `NothingIslandAccessibilityService`: escucha `ACTION_POWER_CONNECTED`/`DISCONNECTED` leyendo la instantánea *sticky* de batería una sola vez (sin receiver continuo de `ACTION_BATTERY_CHANGED`), `BluetoothDevice.ACTION_ACL_CONNECTED`/`DISCONNECTED` (con guarda de permiso `BLUETOOTH_CONNECT` en Android 12+ y lectura segura de nivel de batería), `ACTION_HEADSET_PLUG` y `RINGER_MODE_CHANGED_ACTION` ignorando *broadcasts* iniciales *sticky*.
- Proveedor offline de aplicaciones instaladas (`system/InstalledAppsProvider.kt`) respaldado por `<queries>` de `ACTION_MAIN`/`CATEGORY_LAUNCHER` en `AndroidManifest.xml` (sin `QUERY_ALL_PACKAGES` y manteniendo cero permiso `INTERNET`).
- Configurador completo en Jetpack Compose con estética Nothing OS (`ui/home/ConfiguratorSections.kt`, `ui/home/HomeScreen.kt`, `ui/home/HomeViewModel.kt`) organizado en 4 pestañas (`INICIO`, `DISEÑO`, `MOTOR`, `APPS`): vista previa interactiva de posición/tamaño/alineación con sliders y reset, perfiles de animación (`FLUID_SPRING`, `SNAPPY`, `MINIMAL_POWER_SAVE`) y velocidad, tiempos de auto-ocultado, guardas de visibilidad (pantalla completa, horizontal, bloqueo), botón de restablecer todo y buscador local de aplicaciones ignoradas.
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` ejecutado con éxito (0 advertencias de Kotlin, todos los tests unitarios en verde, sin permiso `INTERNET`).

### PR 5 — Pulido UX: Animación sin parpadeo ni saltos, Portada Giratoria, Cronómetros/Temporizadores, Calibración Punto Azul, Liquid Glass y Defaults Nothing Phone (2a) *(Completado)*
- **Animación fluida sin parpadeo ni pop lateral (`overlay/IslandWindowController.kt`, `overlay/ui/IslandOverlayContent.kt`)**: ancho de ventana fijo en `WindowManager` (`352 dp`) durante todo el ciclo de vida del overlay para que el origen horizontal nunca salte al colapsar; solo se ajusta el alto (`192 dp` expandido -> compacto tras `420 ms`), con animaciones directas `animateDpAsState` + `animateFloatAsState` sin `AnimatedContent`/`SizeTransform`.
- **Modo compacto a prueba de cámara frontal (`overlay/ui/IslandOverlayContent.kt`)**: el centro de la cápsula queda libre para no ser tapado por el *punch-hole*; izquierda reservada para icono/carátula giratoria y derecha para indicador minimalista (ecualizador, `MM:SS`, `%` o punto de estado), reservando títulos y acciones para la vista expandida.
- **Portada de álbum giratoria (`service/media/MediaSessionObserver.kt`, `overlay/ui/IslandOverlayContent.kt`)**: extracción y escalado eficiente (`96×96 px`) de carátulas desde `MediaMetadata` con renderizado circular estilo vinilo girando suavemente mientras reproduce (se pausa al detener la música o en modo `MINIMAL_POWER_SAVE`).
- **Cronómetros y temporizadores en vivo (`island/IslandEvent.kt`, `service/notification/NotificationEventMapper.kt`, `NothingIslandNotificationListenerService.kt`)**: soporte completo para `EXTRA_SHOW_CHRONOMETER`, `EXTRA_CHRONOMETER_COUNT_DOWN`, `notification.when` y extracción segura de `<Chronometer>` y textos dentro de `RemoteViews` personalizados (Google Clock / Nothing OS / OEMs), detección de estado en pausa, formateador `ChronometerFormatter` (`MM:SS` / `H:MM:SS`) con tick de 1s solo mientras el overlay es visible, más tests unitarios en `NotificationEventMapperTest.kt`.
- **Calibración con halo azul y presets Nothing Phone (2a) (`IslandSettings.kt`, `ConfiguratorSections.kt`, `HomeScreen.kt`, `NothingComponents.kt`)**: activación automática de la guía real en pantalla al entrar en `DISEÑO` con círculo azul ampliado (`pillHeightDp - 4 dp`, `24–34 dp`) y cruceta para centrar un halo azul uniforme alrededor de la lente; corrección de alineación del estado de la isla y valores predeterminados calibrados para Nothing Phone (2a) (`125×29 dp`, `X=0`, `Y=7`, `CENTER`).
- **Tema Liquid Glass (`AppThemeMode.LIQUID_GLASS`)**: estilo translúcido tipo cristal esmerilado con bordes especulares en la app configuradora y en la isla flotante (con `FLAG_BLUR_BEHIND` nativo por hardware en Android 12+ al expandir).
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` ejecutado con éxito (0 advertencias de Kotlin, todos los tests unitarios en verde, sin permiso `INTERNET`).

### PR 6 — Personalización Avanzada, Cierre al Tocar Fuera y Extracción de Tiempo en Reloj de Google *(Completado)*
- **Modelo de ajustes ampliado (`data/model/IslandSettings.kt`, `data/preferences/IslandSettingsRepository.kt`)**: nuevos enums y preferencias persistidas 100% offline en DataStore (`AccentColorPreset`, `IslandBorderStyle`, `expandedCornerRadiusDp`, `islandOpacity`, `MediaVisualStyle`, `showMediaVisualizer`, `collapseOnOutsideTouch`, `hapticFeedbackEnabled`, `CompactLongPressAction`, `HorizontalSwipeAction`, `expandedAutoCollapseSec`, `hideSensitiveOnLockScreen`, `CompactRightIndicator`).
- **Reloj de Google (`service/NothingIslandNotificationListenerService.kt`, `service/notification/NotificationEventMapper.kt`)**: inflado de `RemoteViews` (`contentView`/`bigContentView`/`headsUpContentView`) mediante `createPackageContext` para leer `<Chronometer>` y textos del paquete de Google Clock en Android 14/15, fallback de temporizadores por `notification.when` futuro, y extracción de tokens `MM:SS`/`H:MM:SS` para mostrar el tiempo restante/transcurrido tanto en modo compacto como expandido.
- **Tocar fuera para cerrar y gestos (`overlay/IslandWindowController.kt`, `island/IslandStateManager.kt`, `overlay/ui/IslandOverlayContent.kt`)**: uso de `FLAG_WATCH_OUTSIDE_TOUCH` exclusivamente en modo expandido para colapsar al pulsar fuera sin consumir toques de apps subyacentes, vibración háptica opcional, pulsación larga configurable en modo compacto, swipe horizontal configurable y temporizador cancelable de auto-colapso expandido.
- **Estética y privacidad en la isla (`overlay/ui/IslandOverlayContent.kt`, `service/media/MediaSessionObserver.kt`)**: paleta de 6 acentos (incluyendo extracción rápida de color vibrante desde la carátula del álbum sin librerías externas), estilos de borde (`SUTIL`, `GLOW`, `NINGUNO`), redondeo expandido y opacidad configurables, modos visuales de música (`VINILO`, `PORTADA`, `ICONO`), indicador compacto configurable y ocultación de contenido sensible en pantalla de bloqueo (`isDeviceLocked`).
- **Configurador Nothing OS ampliado (`ui/home/ConfiguratorSections.kt`, `HomeViewModel.kt`, `HomeScreen.kt`)**: nuevas tarjetas `Estética de la Isla` en `DISEÑO` y `Gestos e Interacción` + privacidad en bloqueo en `MOTOR`.
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` ejecutado con éxito (0 advertencias de Kotlin, todos los tests unitarios en verde, sin permiso `INTERNET`).

### PR 7 — Despeje de Cámara y Personalización del Modo Desplegado *(Completado)*
- **Margen superior a prueba de cámara frontal (`IslandOverlayContent.kt`, `IslandWindowController.kt`)**: el contenido de la tarjeta expandida aplica un despeje superior configurable (`expandedTopPaddingDp`, predeterminado `34 dp` para Nothing Phone 2a) para que el título y la carátula queden siempre por debajo del *punch-hole*, con altura dinámica y ventana expandida ampliada (`376×228 dp`) sin recortes.
- **Personalización del modo desplegado (`IslandSettings.kt`, `IslandSettingsRepository.kt`, `ConfiguratorSections.kt`, `HomeViewModel.kt`, `HomeScreen.kt`)**: nueva tarjeta `Modo Desplegado` en la pestaña `DISEÑO` con sliders de margen superior (`12–56 dp`), ancho desplegado (`260–360 dp`) y escala de texto (`0.85x–1.25x`), además de interruptores para botones de acción rápida y texto de ayuda inferior.
- Verificación: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` ejecutado con éxito (0 advertencias de Kotlin, todos los tests unitarios en verde, sin permiso `INTERNET`).

### PR 8 — Endurecimiento de Batería, Privacidad Offline y Seguridad *(Completado)*
- **100% Offline reforzado (`AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`)**: `android:allowBackup="false"` y exclusión explícita de `root` en `cloud-backup` y `device-transfer` para impedir que Android Auto Backup suba preferencias locales o listas de apps ignoradas a Google Drive.
- **Seguridad en servicios y pantalla de bloqueo (`SystemEventsMonitor.kt`, `NothingIslandNotificationListenerService.kt`, `IslandOverlayContent.kt`)**: registro de `BroadcastReceiver` del sistema con `Context.RECEIVER_NOT_EXPORTED`, restricción del inflado de `RemoteViews` exclusivamente a paquetes de reloj conocidos sin `Context.CONTEXT_IGNORE_SECURITY`, y bloqueo de `event.onOpen` (`PendingIntent`) en click/long-press cuando `redactSensitive` está activo en pantalla de bloqueo.
- **Optimización de batería y CPU (`IslandOverlayContent.kt`, `MediaSessionObserver.kt`, `NothingIslandAccessibilityService.kt`, `IslandStateManager.kt`)**: lectura diferida de la rotación del vinilo dentro de `graphicsLayer` (cero recomposiciones de Compose por fotograma) y pausa automática en modo ahorro de batería del sistema (`PowerManager.isPowerSaveMode`); evaluación de firma ligera y caché de nombres de app en `MediaSessionObserver` antes de escalar bitmaps o analizar píxeles; pre-filtro lock-free (`shouldProcessNotificationPackage`) en `NotificationListenerService` y salida rápida sin IPC de `windows` en `AccessibilityService` con pantalla apagada o isla desactivada.
- **Tests**: cobertura unitaria de `shouldProcessNotificationPackage` en `IslandStateManagerTest.kt` y verificación completa con `.\gradlew.bat test assembleDebug`.

### PR 9 — Arranque Manual al Reiniciar y Persistencia de Servicios *(Completado)*
- **Inicio al encender opt-in (`BootCompletedReceiver.kt`, `ServiceStartupCoordinator.kt`, `NothingIslandApplication.kt`, `AndroidManifest.xml`)**: nueva preferencia `autoStartOnBoot` (desactivada por defecto) en `IslandSettings` / DataStore y control dinámico del componente `BootCompletedReceiver` (`android:enabled="false"` por defecto) mediante `PackageManager`. Tras reiniciar o actualizar la app, solo reanuda/reconecta `NotificationListenerService` si el usuario activó manualmente la opción **y** la isla está habilitada (`islandEnabled == true`).
- **Persistencia siempre activa y pausa limpia (`NothingIslandAccessibilityService.kt`, `NothingIslandNotificationListenerService.kt`, `AndroidManifest.xml`)**: `android:stopWithTask="false"` en ambos servicios para evitar cierres al deslizar la app desde Recientes, reconexión automática en `onListenerDisconnected()` si la isla sigue activa, y detención completa de `SystemEventsMonitor` y `MediaSessionObserver` cuando `islandEnabled` se desactiva.
- **Exención de batería y configurador (`PermissionStatusChecker.kt`, `HomeScreen.kt`, `ConfiguratorSections.kt`, `HomeViewModel.kt`)**: nueva tarjeta `Inicio y Persistencia` en `MOTOR` con el interruptor manual **"Iniciar al encender el teléfono"**, más fila guiada **"Ejecución sin restricciones"** en `Permisos del Sistema` (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) para evitar cierres agresivos del sistema.
- **Tests y verificación**: `ServiceStartupPolicyTest.kt` y ampliación de `DataStoreIslandSettingsRepositoryTest.kt`; verificación con `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain --offline` en verde (sin permiso `INTERNET`).

### PR 10 — Modo Peek para Notificaciones, Protección de Foco y Modo Juego *(En progreso)*
- **Modo Peek y corrección de foco (`IslandState.kt`, `IslandEvent.kt`, `IslandStateManager.kt`, `IslandSettings.kt`, `IslandSettingsRepository.kt`)**: nuevo estado intermedio `IslandDisplayMode.PEEK` con duración personalizable (`peekDurationSec`, `1–8 s`, predeterminado `2 s`) y conjunto de paquetes `peekNotificationPackages`. Al llegar una notificación de ese grupo, la isla interrumpe temporalmente música/temporizadores (respetando llamadas activas), evita que actualizaciones rutinarias de eventos persistentes roben el foco a notificaciones visibles, y al agotarse el tiempo descarta la notificación y restaura el evento persistente anterior (o se oculta).
- **Overlay Peek sin robar foco (`IslandWindowController.kt`, `IslandOverlayContent.kt`)**: nuevo `PeekIslandBody` compacto debajo del recorte de cámara (icono, remitente, etiqueta de app y 1–2 líneas de texto sin botones ni pie), respetando `hideSensitiveOnLockScreen`, manteniendo `FLAG_NOT_FOCUSABLE`/`FLAG_NOT_TOUCH_MODAL` y desactivando `FLAG_WATCH_OUTSIDE_TOUCH` para que los toques fuera no interrumpan al usuario; tocar el Peek abre directamente la notificación y lo descarta.
- **Modo Juego automático y manual (`GameModeDetector.kt`, `NothingIslandAccessibilityService.kt`, `IslandState.kt`)**: nueva guarda `hideInGameMode` (activada por defecto) + `gameModePackages`. Detección ligera y cacheada en `NothingIslandAccessibilityService` mediante `ApplicationInfo.CATEGORY_GAME`/`FLAG_IS_GAME` sobre la app en primer plano (ignorando paquetes transitorios de sistema) que suprime la isla por completo (compacto, expandido y Peek) al jugar.
- **Configurador ampliado (`ConfiguratorSections.kt`, `HomeScreen.kt`, `HomeViewModel.kt`, `InstalledAppsProvider.kt`, `PermissionStatusChecker.kt`)**: sub-pestañas `PEEK | JUEGOS | IGNORADAS` en `APPS` con botón rápido **"MARCAR MENSAJERÍA"**, botón **"PROBAR"**, atajo por app hacia `ACTION_APP_NOTIFICATION_SETTINGS` (para desactivar *"Mostrar en pantalla"* y quitar burbujas por defecto de Android), etiqueta `AUTO` para juegos detectados por Android, y controles de duración Peek y Modo Juego en `MOTOR`.
- **Tests y verificación**: nuevos tests en `IslandStateManagerTest.kt`, `DataStoreIslandSettingsRepositoryTest.kt` y `GameModePolicyTest.kt`; verificación con `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain --offline` en verde (sin permiso `INTERNET`).

### PR 11 — Tema Personalizado y Selector Visual de Color *(En progreso)*
- **Preferencias y motor de contraste (`IslandSettings.kt`, `IslandSettingsRepository.kt`, `CustomThemePalette.kt`)**: nuevo `AppThemeMode.CUSTOM` con `customBackgroundColorArgb` y `customAccentColorArgb` persistidos 100% offline en DataStore, más utilidades puras `CustomColorUtils` (conversión HSV↔ARGB, formato/validación `#RRGGBB`, luminancia WCAG y derivación automática de superficies, bordes y texto legible).
- **Tema dinámico en app e isla (`Theme.kt`, `MainActivity.kt`, `IslandOverlayContent.kt`)**: generación automática de `ColorScheme` (claro u oscuro según luminancia del fondo) y adaptación de fondo, texto, chips, bordes y acento en la cápsula de la isla (compacta, Peek y expandida).
- **Selector visual de color (`ColorPickerCard.kt`, `HomeScreen.kt`, `HomeViewModel.kt`)**: opción **`COLOR`** en la barra de temas que despliega un selector interactivo 100% nativo en Compose (panel 2D saturación/brillo, barra de espectro de tono, entrada HEX validada, muestras rápidas y vista previa en vivo de la cápsula) para editar **FONDO** y **ACENTO**.
- **Tests y verificación**: `CustomColorUtilsTest.kt` y ampliación de `DataStoreIslandSettingsRepositoryTest.kt`; verificación con `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain --offline` en verde.
