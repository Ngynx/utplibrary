# Fase 10 — Lector digital integrado: PDF + posición de lectura

Objetivo: abrir y leer PDF y EPUB con experiencia tipo Apple Books (páginas reales en
PDF, secciones con scroll en EPUB), guardar y retomar la última posición, integrar con
`fechaUltimaLectura`, manteniendo el lector desacoplado de compras y evolucionable
hacia paginación real de EPUB sin reescribir el módulo.
Estrategia de entrega: el usuario gestora Git (no se commitea desde el agente);
slices sugeridos al final de ## Tasks. Runner: `mvn clean test` / `mvn clean package` (JUnit 5).

## Specs

### S1 — Abrir y leer PDF y EPUB

Citas verbatim de la petición:
> "Permitir abrir y leer libros en PDF y EPUB."
> "Utilizar bibliotecas especializadas para PDF y EPUB, evitando desarrollar motores de renderizado propios."
> "Reutilizar tecnologías y convenciones existentes."

- El botón "Leer ahora." de detalles abre el lector para PDF y EPUB (hoy el PDF falla
  con "Solo los libros EPUB pueden leerse por ahora.").
- PDF: dependencia especializada (Apache PDFBox, Apache-2.0) + `javafx-swing` para la
  conversión de imagen; sin motor de renderizado propio.
- EPUB: se reutiliza el pipeline existente (`ServicioLectura`/`ExtractorEpub`), ya
  especializado y probado; sin dependencia nueva.
- Validación de ruta/seguridad idéntica a `ServicioLectura` (extensión, traversal,
  archivo presente); errores en español vía `DatoInvalidoException`.
- Aplicable: `mvn clean test`.

### S2 — Navegación entre páginas y zoom (PDF)

Citas verbatim:
> "Permitir la navegación entre páginas y ajuste de zoom."
> "Mantén el PDF con paginación real independiente."

- Modo PDF: vista de una página por vez con `◀ Anterior` / `Siguiente ▶` (los
  botones existentes) y etiqueta "Página N de M".
- Zoom del 50 % al 300 % (combo "Zoom" en el panel de personalización, por defecto
  100 %); la página se re-renderiza nítida a la escala elegida.
- La barra de progreso refleja el avance de páginas.
- Aplicable: `mvn clean test`.

### S3 — Personalización y temas

Citas verbatim:
> "Permitir personalizar tipografía, tamaño de letra, márgenes y tema visual."
> "Ofrecer modos claro, oscuro y sepia."
> "Permitir personalizar al menos el tamaño de fuente y el tema visual."

- EPUB conserva los cinco combos existentes (Fuente, Tipografía, Interlineado, Tema,
  Márgenes) y los tres modos claro/oscuro/sepia (ya implementados, intactos).
- PDF aplica el tema al chrome del lector (barra superior/inferior); los controles
  tipográficos se ocultan (PDF es fijo por diseño) y se muestra Zoom.
- El tema y tamaño guardados en `Preferencias` siguen sembrando el lector.
- Aplicable: `mvn clean test`.

### S4 — Guardar y retomar la última posición

Citas verbatim:
> "Guardar automáticamente la última posición de lectura."
> "Permitir retomar la lectura desde donde se abandonó."
> "Guarda la posición mediante sección y desplazamiento."

- Registro por libro: sección/página + desplazamiento (0..1) + fecha de actualización.
- Persistencia en archivo nuevo `posiciones.xml` (RepositorioXml + Conversor, patrón
  existente): **los datos existentes no cambian**; legado = archivo ausente → sin
  posición guardada.
- Guardado automático: al navegar (sección/página), al pausar el scroll (debounce) y
  al volver a la biblioteca. Fallo de escritura → un solo aviso, nunca bloquea leer.
- Al abrir el lector se restaura índice + desplazamiento.
- Aplicable: `mvn clean test`.

### S5 — Integración con fechaUltimaLectura

Citas verbatim:
> "Integrar el evento de lectura con fechaUltimaLectura del modelo Libro."

- Apertura del lector (PDF o EPUB) → `registrarAperturaLectura` (fase 9, intacto).
- Llegar a la última página (PDF) o última sección (EPUB) → `marcarLeido`
  (estado LEIDO + `fechaUltimaLectura` = hoy), sin degradar un libro ya leído.
- Aplicable: `mvn clean test`.

### S6 — Arquitectura extensible y desacoplada (decisión del usuario)

Citas verbatim de la respuesta del usuario:
> "Mantén desacoplado el motor de renderizado EPUB de la interfaz y de la persistencia."
> "Conserva una abstracción clara para la navegación y el progreso de lectura."
> "Permita evolucionar posteriormente hacia una paginación real tipo Apple Books, sin tener que reescribir el módulo completo."
> "Mantén el PDF con paginación real independiente."
> "Evita implementar un motor de paginación propio en esta fase."
> "Prioriza funcionalidad, estabilidad, pruebas y extensibilidad sobre efectos visuales avanzados."

- Abstracción `NavegacionLectura` (navegación + progreso) con implementación lineal
  actual; una futura paginación de EPUB agrega una implementación sin reescribir el
  módulo.
- Motores de render por formato detrás de la interfaz `ModoLectura` (`ModoLecturaEpub`,
  `ModoLecturaPdf`): el controlador orquesta, no conoce el render.
- Motores (ServicioLectura/ServicioPdf) y persistencia (posiciones) no conocen la UI.
- Aplicable: `mvn clean test`.

### S7 — Desacoplamiento del módulo de alquileres

Cita verbatim:
> "Mantener el lector desacoplado del módulo de alquileres."
> "sin afectar el módulo de alquileres."

- Nota (verificado en exploración): **no existe módulo de alquileres** en el sistema;
  el más cercano es compras/carrito. La obligación operativa: el lector no depende de
  `ServicioCompras`/`CarritoModelo` ni de sus modelos — se conserva el acoplamiento
  actual (solo `ServicioLibros`, preferencias y posiciones).
- Aplicable: revisión de dependencias del lector (`mvn clean test` + inspección).

### S8 — SOLID, validación y compatibilidad

Citas verbatim:
> "Aplicar principios SOLID y separación de responsabilidades."
> "Implementar pruebas siguiendo RED → GREEN."
> "Garantizar compatibilidad con los datos existentes."
> "Implementar funcionalidades pequeñas y verificables." (AGENTS.md)

- Cada tarea observa RED antes de GREEN; la suite completa queda verde al cierre.
- `posiciones.xml` es aditivo: `usuarios/libros/compras/colecciones/preferencias.xml`
  sin cambios de formato; lectores legados siguen cargando.
- Sin datos simulados; validación antes de persistir (`indice >= 0`,
  `0 <= desplazamiento <= 1`).
- Aplicable: `mvn clean test`.

## Tasks

- T1 (S4, S8) — inline — modelo `PosicionLectura` + `PosicionLecturaConversor` +
  `ServicioPosiciones` + repo en `AppContext` — ✅ (RED 13 tests → GREEN 13/13;
  suite 209/209 BUILD SUCCESS) — commit: (usuario)
- T2 (S1, S2, S8) — inline — dependencias PDFBox/javafx-swing + `ServicioPdf`
  (páginas, render con zoom, validación) — ✅ (deps pdfbox 3.0.8 + javafx-swing 21.0.5;
  RED 10 tests → GREEN 10/10; suite 219/219 BUILD SUCCESS; fix AWT headless
  anti-SIGSEGV) — commit: (usuario)
- T3 (S1, S2, S3, S6) — inline — abstracciones `NavegacionLectura`/`ModoLectura` +
  modos EPUB/PDF en el lector + dispatch en `MainController` + combo Zoom + FXML —
  ✅ (RED → GREEN; render PDF asíncrono + classloader explícito en FXMLLoader;
  `mvn clean test` 224/224 BUILD SUCCESS sin javafx-swing) — commit: (usuario)
- T4 (S4, S5) — inline — retomar posición (ambos formatos), guardado automático
  (al navegar, debounce de scroll 500 ms, al volver); `LEIDO` en última página/sección ya
  cubierto en T3 (`registrarApertura`/`marcarLeidoSiEsUltima`) — ✅ (RED 3 tests →
  GREEN 3/3; `mvn clean test` 227/227 BUILD SUCCESS) — commit: (usuario)
- T5 (S8) — inline — README + cierre: `mvn clean package` completo + doc — ✅
  (README actualizado: 227 pruebas, "Leer ahora" EPUB+PDF, lector PDF/posición,
  `posiciones.xml`; `mvn clean package` 227/227 BUILD SUCCESS con jar) — commit:
  (usuario)
  — commit: (usuario)

Riesgo de la fase: **item 5** (dependencias nuevas: `org.apache.pdfbox:pdfbox` y
`org.openjfx:javafx-swing`) — T2 queda en su propio slice de commit.

Slices sugeridos para el usuario (~400 líneas autorizadas c/u, tests+docs junto al
comportamiento, Conventional Commits):
1. `feat(lector): posicion de lectura persistible (T1)` 
2. `feat(lector): motor PDF con paginas y zoom (T2)` ← riesgo item 5 aislado
3. `feat(lector): modos de lectura EPUB/PDF y retomar posicion (T3+T4)`
4. `docs(lector): README y cierre fase 10 (T5)`

## Log

- L1 (petición original): "Implementa un módulo de lectura digital integrado en el
  sistema de biblioteca existente, tomando como referencia la experiencia de lectura
  de Apple Books.

  Antes de desarrollar:

  Explora la arquitectura actual, el modelo Libro, la interfaz JavaFX y la persistencia.
  Identifica cómo están organizados los archivos digitales y cómo se relacionan con los
  libros existentes.
  Propón una implementación compatible con la arquitectura actual, sin afectar el
  módulo de alquileres.
  Funcionalidades principales:

  Permitir abrir y leer libros en PDF y EPUB.
  Diseñar una interfaz de lectura elegante, minimalista y cómoda, inspirada en Apple Books.
  Incorporar navegación entre páginas y ajuste de zoom.
  Permitir personalizar tipografía, tamaño de letra, márgenes y tema visual.
  Ofrecer modos claro, oscuro y sepia.
  Guardar automáticamente la última posición de lectura.
  Permitir retomar la lectura desde donde se abandonó.
  Integrar el evento de lectura con fechaUltimaLectura del modelo Libro.
  Criterios técnicos:

  Reutilizar tecnologías y convenciones existentes.
  Utilizar bibliotecas especializadas para PDF y EPUB, evitando desarrollar motores de renderizado propios.
  Mantener el lector desacoplado del módulo de alquileres.
  Aplicar principios SOLID y separación de responsabilidades.
  Implementar pruebas siguiendo RED → GREEN.
  Garantizar compatibilidad con los datos existentes."
- L2 (decisión de producto, respuesta verbatim del usuario a la pregunta de estilo
  EPUB): "Seleccionamos la opción 1: secciones con scroll para EPUB.
  El objetivo es implementar un MVP funcional, sencillo y estable, priorizando la
  reutilización del lector actual y minimizando riesgos.
  Sin embargo, quiero que la arquitectura permita evolucionar posteriormente hacia una
  paginación real tipo Apple Books, sin tener que reescribir el módulo completo.
  Por tanto:
  Mantén desacoplado el motor de renderizado EPUB de la interfaz y de la persistencia.
  Conserva una abstracción clara para la navegación y el progreso de lectura.
  Guarda la posición mediante sección y desplazamiento.
  Permite personalizar al menos el tamaño de fuente y el tema visual.
  Mantén el PDF con paginación real independiente.
  Evita implementar un motor de paginación propio en esta fase.
  Prioriza funcionalidad, estabilidad, pruebas y extensibilidad sobre efectos visuales avanzados."
- L3 (exploración previa): sin módulo de alquileres en el código (grep 0); deps actuales
  solo OpenJFX+JUnit; lector fase 7 EPUB-only con 5 combos de personalización; fase 9
  ya integra fechaUltimaLectura; `MainController.abrirLector` carga secciones EPUB a
  ciegas (deberá despachar por formato); `registrarImportado` ya clasifica PDF/EPUB
  por extensión; el PDF real del usuario (`Attention is all you need`) ya está
  importado y hoy lanza "Solo los libros EPUB pueden leerse por ahora."
- L4 (T1, evidencia): RED observado (compile: `cannot find symbol PosicionLectura/
  ServicioPosiciones/PosicionLecturaConversor`); GREEN con 3 clases nuevas
  (`model/PosicionLectura.java` inmutable con `para`/`desdeValores` tolerante,
  `persistence/PosicionLecturaConversor.java` raíz `<posiciones>`,
  `service/ServicioPosiciones.java` upsert `obtener`/`guardar`/`contar`) + wiring en
  `AppContext` (`posiciones.xml` aditivo). Tests nuevos: 13
  (model 5, conversor 3, servicio 5) → suite completa **209/209 BUILD SUCCESS**.
  Nota: legado = archivo ausente → `obtener` vacío, sin error (S8).
- L5 (T2, evidencia + gotcha): deps nuevas en `pom.xml` (pdfbox **3.0.8** release
  actual verificado en Maven Central; javafx-swing `${javafx.version}`) + propiedad
  `pdfbox.version`. RED observado (falta `ServicioPdf` + `PDDocument.save(Path)`
  no existe en 3.0.8 → fixture usa `save(File)`). GREEN con
  `service/ServicioPdf.java` (stateless, `Loader.loadPDF(File)`,
  `PDFRenderer.renderImage(pagina, escala)` 1=72 DPI, escala (0,4], misma
  validación de ruta que ServicioLectura) + wiring `AppContext.getServicioPdf()`.
  Tests nuevos: 10 → **219/219**.
  **Gotcha (descubierto solo en la suite completa):** el fork JVM crasheó con
  SIGSEGV en `libglass.dylib` vía `libosxapp runAWTLoopWithApp` — conflicto
  NSApplication AWT↔JavaFX en macOS: los tests de vista (FX) corrían primero y
  `ServicioPdfTest` inicializaba AWT después (aislado el test era verde).
  Fix en dos capas: `-Djava.awt.headless=true` en `argLine` de surefire (tests)
  y `System.setProperty("java.awt.headless", "true")` en `MainApp.main()`
  (producción: AWT solo rasteriza BufferedImage, nunca crea ventanas).
  Crash logs `hs_err_pid*.log` eliminados del worktree.
- L6 (T3, bug raíz AWT↔Glass + fix): la suite completa (view.* ANTES que service.*)
  reveló un segundo, más profundo conflicto AWT↔Glass en macOS: cualquier uso de
  natives AWT (`Toolkit.getDefaultToolkit()` o Java2D vía `PDFRenderer.renderImage`)
  mientras Glass vive imprime `[JRSAppKitAWT markAppIsDaemon]` y termina ejecutando
  `Platform.runLater` en `AppKit Thread` con `contextClassLoader=null` (vía
  `InvokeLaterDispatcher`); `FXMLLoader.getClassLoader()` devuelve null, falla
  `processImport`/`fx:controller`, `MainController.abrirCompras` solo captura
  `IOException`, `mostrarError` abre un modal `showAndWait` que bloquea la cola y
  toda la suite muere con timeouts `enHiloFx`. Ambos órdenes quedaban rotos
  (AWT pre-Glass: `Screen.getMainScreen` AIOOBE 0 pantallas y `Platform.startup`
  cuelga en `createResourceFactory`). Headless no lo previene
  (`isHeadless=true`, `HeadlessToolkit`, igual el nativo JRS).
  Fix en dos partes: (1) render PDF **asíncrono** — `ModoLecturaPdf.pintar` hace
  `renderizar`+`getRGB` en executor daemon estático `pintado-pdf` (single-thread),
  con guard de `generación` anti-stale; `WritableImage`+`setPixels`+`setImage` en
  FX; fallos vía `Consumer<Throwable> alFallar` → `LectorController.avisarFalloEstado`.
  (2) **classloader explícito** en los 7 sitios `new FXMLLoader`
  (`loader.setClassLoader(getClass().getClassLoader())`; JavaFX 21 no tiene
  constructor `(URL, ClassLoader)`). Tests de lectura usan waits
  `esperarImagenPresente`/`esperarAnchoImagen` (poll vía `enHiloFx`, 5s).
  Dep `javafx-swing` eliminada del pom (sin referencias). Resultado:
  **`mvn clean test` 224/224 BUILD SUCCESS**.
- L7 (T4, evidencia): RED con 3 tests nuevos (`LectorPosicionTest`: sección EPUB
  guardada+retomada, scroll con debounce+retomado, página PDF guardada+retomada;
  3/3 fallan como se esperaba). GREEN en `LectorController`: `restaurarPosicion()`
  en `preparar` (índice con clamp a `total-1` + `desplazamientoPendiente`),
  `aplicarDesplazamiento()` en `pintar` (restaura una vez y luego vuelve a 0),
  `guardarPosicion()` en `siguiente`/`anterior`/`volver` (volver cancela el
  aplazamiento y guarda síncrono), debounce de scroll con
  `ScheduledExecutorService` daemon compartido de 500 ms → `Platform.runLater`
  (sin depender de pulses de FX), listener adjunto DESPUÉS de la primera pintura
  (abrir solo no escribe — aserto en el test), aviso único de fallo de escritura
  (`avisoPosicionFallido` separado de `avisoEstadoFallido`). Sin cambios en
  `ServicioPosiciones` (T1 intacto). `mvn clean test` **227/227 BUILD SUCCESS**.
- L8 (T5, cierre fase 10): README.md actualizado en 4 puntos — suite 196→227,
  "Leer ahora." ahora visible para EPUB y PDF importados, bullet del Lector reescrito
  (EPUB secciones+scroll, PDF paginado PDFBox con zoom 50–300 %, posición automática,
  LEIDO+fechaUltimaLectura al llegar al final) y sección Datos con `posiciones.xml`
  aditivo. `mvn clean package` → **227/227 + jar `libreria-digital-utp-1.0-SNAPSHOT.jar`,
  BUILD SUCCESS**. Sin `hs_err_pid*` residuales. Fase 10 completa (T1–T5 ✅); queda el
  commit del usuario (HEAD sigue en `f44dd92` con cambios sin commitear, decisión propia).
