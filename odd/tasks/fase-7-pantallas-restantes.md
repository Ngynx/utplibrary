# Fase 7 — Pantallas restantes

Objetivo: completar las pantallas pendientes de DESIGN.md (detalles, colecciones,
importación, configuración, lector) y el flujo de compras decidido por el usuario
(carrito + historial), exigido por AGENTS.md, sin botones muertos.
Git: lo gestiona el usuario (sin commits desde esta tarea). Runner: `mvn test`.

## Specs

### S1 — Modelo extendido (descripción y archivo)
- AGENTS.md: "Los administradores pueden consultar todas las compras." / requisitos de persistencia: "Usuarios, libros y compras se almacenan en XML." "Las escrituras deben utilizar archivos temporales para evitar corrupción."
- DESIGN.md §5 exige mostrar "Descripción" y §9/§6 requieren importar/leer archivos EPUB/PDF,
  por lo que el modelo debe poder conservar una descripción y la ruta del archivo importado.
- `Libro` gana `descripcion` y `rutaArchivo` como campos opcionales. `LibroConversor` es
  tolerante: archivos XML legados sin esos elementos cargan con valores vacíos/nulos
  (compatibilidad hacia atrás verificada con prueba sobre XML legado).
- **Risk: item 1 (cambio de formato persistido, tolerante hacia atrás)** → tras sus propias
  comprobaciones, esta tarea recibe verificador independiente.

### S2 — Pantalla de detalles (§5)
- DESIGN.md §5: "Portada en tamaño grande. Título. Autor. Descripción. Editorial. Fecha de publicación. Formato del archivo. Estado de lectura." "Portada ubicada a la izquierda. Información a la derecha."
- Botones: "Leer ahora.", "Marcar como favorito.", "Agregar a colección.", "Más opciones."
- Mientras cada acción no tenga pantalla propia, el botón NO se muestra (sin botones muertos,
  DESIGN §15); "Marcar como favorito" y "Agregar a colección" se muestran desde T2 porque los
  servicios existen; "Agregar al carrito" llega con T4; "Leer ahora" con T9.
- Selección de tarjeta en la Biblioteca abre sus detalles (§4.3).

### S3 — Carrito de compras
- Decisión L6 (usuario): "Cart + history (Recommended)" — "Book details get an 'Add to cart'
  button; a cart view shows items, subtotal + 18% IGV, and confirms the purchase (multi-book)."
- AGENTS.md: "IGV: 18%." "Redondeo monetario: dos decimales." "Una compra debe contener al
  menos un libro." "No utilizar datos simulados para ocultar funcionalidades incompletas."
- El estado del carrito es lógica de presentación pura (sin JavaFX) con pruebas JUnit; los
  totales se reutilizan desde `Compra` (nunca se recalculan con lógica duplicada).
- Confirmar carrito → `ServicioCompras.registrarCompra(usuario, solicitudes)` con snapshot de
  título/precio; carrito vacío no permite confirmar.

### S4 — Pantalla de detalles con compra + acceso al carrito
- "Agregar al carrito" en detalles (agrega el libro con cantidad 1) y botón de carrito en la
  barra superior con el número de artículos; al confirmar desde el carrito se registra la compra.

### S5 — Historial de compras (sección "Compras")
- AGENTS.md: "Los clientes solamente pueden consultar sus propias compras." "Los
  administradores pueden consultar todas las compras." "Las compras deben conservar una
  instantánea del título y precio de cada libro."
- Sección en la barra lateral (abajo) que lista las compras visibles según rol, mostrando
  fecha, artículos con su título/precio de instantánea, subtotal, IGV y total.
  (DESIGN.md no define pantalla de compras: ubicación en barra lateral es decisión propia,
  registrada en Log.)

### S6 — Gestión de colecciones (§7)
- DESIGN.md §7: "Debe existir una opción para: Crear colección. Editar colección. Eliminar
  colección. Agregar libros. Quitar libros."
- Desde la vista de colección: renombrar, eliminar, agregar libros (selector desde catálogo)
  y quitar libros. Servicios ya existen (`ServicioColecciones`).

### S7 — Importación de libros (§9)
- DESIGN.md §9: "Incluir un botón para importar libros desde el dispositivo." "Formatos
  previstos: EPUB. PDF." "Cuando no exista una portada disponible, mostrar una portada
  genérica elegante." §3.2/§10: botón también en barra superior y en estado vacío.
- Flujo: seleccionar archivo → formulario de metadatos (título, autor, editorial, fecha de
  publicación, precio, descripción) → `ServicioLibros.registrar` (solo ADMINISTRADOR; el
  botón no se muestra a clientes) + copia del archivo al directorio de datos y `rutaArchivo`.
  (§9 no especifica el flujo de metadatos; el formulario es la decisión propia, en Log.)

### S8 — Configuración (§11)
- DESIGN.md §11: "Tema visual. Tamaño predeterminado de fuente. Tipografía de lectura.
  Preferencias de visualización. Configuración de biblioteca."
- Preferencias persistidas en XML (`preferencias.xml` en el directorio de datos) siguiendo las
  reglas de persistencia. Tema y tamaño de fuente afectan a toda la aplicación.

### S9 — Lector (§6)
- DESIGN.md §6: "Barra superior con el título del libro.", "Botón para regresar a la biblioteca.",
  "Navegación entre páginas o secciones.", "Área central de lectura.", "Indicador de progreso.";
  personalización: "Cambiar tamaño de fuente. Cambiar tipografía. Ajustar interlineado.
  Cambiar entre tema claro, oscuro y sepia. Ajustar márgenes."
- EPUB: extracción con `java.util.zip` + parseo DOM del JDK y limpieza de etiquetas (sin
  dependencias externas). PDF: requiere decisión sobre dependencia de extracción de texto
  (abierta, ver Log L8) — hasta entonces el lector no se muestra para PDF sin texto.
- Botón "Leer ahora" en detalles se activa en esta tarea.

### S10 — Arquitectura (igual que Fase 6)
- Controladores sin reglas de negocio ni acceso a XML; lógica de presentación pura testeada;
  sin datos simulados; sin botones con interacción sin definir.

## Tasks

- ~~T1 (inline) — `descripcion` + `rutaArchivo` en `Libro` y `LibroConversor` tolerante.~~
  Specs: S1. RED observado (símbolos inexistentes) → GREEN 133/133; verificador independiente
  **PASS** (sin bloqueos, advisories A1–A3 no causados por el cambio); probes adoptados como
  `LibroConversorCompatibilidadTest` → suite final **136/136**. Risk: item 1 (formato persistido,
  tolerante hacia atrás) — verificado.
- ~~T2 (inline) — Pantalla de detalles con favorito y agregar a colección; selección de tarjeta.~~
  Specs: S2. RED observado (falta `alAbrirLibro` + `detalles-view.fxml`) → GREEN **138/138**
  (incluye pruebas estructurales nuevas `cargaVistaDetalles` y
  `clicEnTarjetaAbreLaVistaDeDetalles`). Refactor: portada compartida `Portadas` (sin
  duplicación con BibliotecaController). Risk: none.
- ~~T2b (inline) — Viewport por defecto 600×1000 + detalles responsive.~~
  Specs: S2 (viewport: decisión del usuario, fuera de S1–S10). RED observado (3 pruebas:
  constantes inexistentes, `VBox.getOrientation` inexistente, clases FXML rotas) → GREEN
  **140/140**; smoke 40 s exit=124 con 0 excepciones. Corrige además el split de `styleClass`
  en 3 FXML (ver L13). Risk: none.
- ~~T3 (inline) — Modelo de carrito puro + vista de carrito con totales IGV + confirmación de
  compra.~~ Specs: S3. RED observado (`CarritoModelo`/`CarritoController` inexistentes) →
  GREEN **154/154**; smoke 40 s exit=124 con 0 excepciones. Totales vía nuevo
  `Compra.totalesDe` (fuente única, constructor delega). Risk: none.
- ~~T4 (inline) — Botón "Agregar al carrito" en detalles + botón de carrito en barra superior
  con contador y navegación.~~ Specs: S4. RED observado (`cantidadArticulos`/`setAlCambiar`
  inexistentes) → GREEN **157/157**; smoke 40 s exit=124 con 0 excepciones. Incluye test E2E
  (tarjeta → detalles → agregar → contador → abrir carrito). Risk: none.
- ~~T5 (inline) — Sección "Compras" (historial por rol con snapshot).~~ Specs: S5.
  RED observado (compilación `ComprasController` + assertion de navegación) → GREEN
  **159/159**; smoke 40 s exit=124 con 0 excepciones. Incluye fix de navegación (el cambio
  de sección de la barra lateral no devolvía el contenido). Risk: none.
- ~~T6 (inline) — Gestión de colecciones (renombrar/eliminar/agregar/quitar).~~ Specs: S6.
  RED observado (compilación: métodos de gestión inexistentes) → GREEN **160/160**; smoke
  40 s exit=124 con 0 excepciones Java (4 avisos nativos macOS CVDisplayLink -6661, sin
  stack trace, ruido conocido del SO). Risk: none.
- ~~T7 (inline) — Importación (formulario + copia de archivo + botones).~~ Specs: S7.
  RED observado (compilación: `registrarImportado` inexistente) → GREEN **163/163**;
  smoke 40 s exit=124 con 0 excepciones. Risk: none.
- ~~T8 (inline) — Configuración con preferencias XML (los 5 grupos de §11).~~ Specs: S8.
  RED observado (compilación: `Preferencias`/`ServicioPreferencias`/`ConfiguracionController`
  inexistentes) → GREEN **171/171**; smoke 40 s exit=124 con 0 excepciones. Incluye pin del
  toggle de tema de la barra superior (ahora persiste). Risk: none.
- ~~T9 (inline) — Lector EPUB + "Leer ahora".~~ Specs: S9 (PDF pendiente de L8).
  RED observado (compilación: `SeccionEpub`/`ExtractorEpub`/`ServicioLectura`/
  `LectorController` inexistentes + `DetalleController.preparar` sin6º argumento) →
  GREEN **182/182**; smoke 40 s exit=124 con 0 excepciones. Incluye helper
  `EpubsDePrueba` (EPUB mínimo en zip, sin binarios) y gotcha de skin del ScrollPane
  tras el swap (ver L20). Risk: none.

Ruta: inline (sin agente de escritura disponible en este runtime; backstop de contexto →
pausar y dejar tarea siguiente pendiente en el documento, no abandonar sin registrar).

## Log

- L1 (2026-11-26, usuario): "Continue if you have next steps, or stop and ask for clarification if you are unsure how to proceed."
- L2 (2026-11-26, producto): "First user becomes admin (Recommended)" — selector de rol solo con store vacío.
- L3 (2026-11-26): Fase 5 GREEN 105/105; gotcha ECJ → siempre `mvn clean test`.
- L4 (2026-11-26): diferidos de Fase 6 hacia esta fase: importar (§3.2/§9/§10), detalles (§4.3/§5), Configuración (§11), gestión de colecciones (§7), orden "Última lectura" (§8), lector (§6), compra/checkout.
- L5 (2026-11-26): Fase 6 T1 GREEN 114/114 (`ModeloRegistro`, `AppContext`, `LoginController`+`login-view.fxml`; eliminado `InitialViewController`+`initial-view.fxml`).
- L6 (2026-11-26, decisión de producto): pregunta "How should buying work in the UI?" → respuesta: "Cart + history (Recommended)" — carrito con subtotal + IGV 18% y confirmación multi-libro, más sección "Compras" de historial (cliente propias / admin todas).
- L7 (2026-11-26): Fase 6 T2–T3 GREEN 129/129; `ViewLoadingTest` detectó `CENTER_CENTER` inválido y `raiz` VBox vs BorderPane (corregidos); arranque real limpio 40 s; README actualizado.
- L8 (2026-11-26, decisión propia registrada): compras se ubican en la barra lateral (sección "Compras" abajo) y el carrito como botón en la barra superior, porque DESIGN.md no define pantalla de compras; §9 no especifica flujo de importación → formulario de metadatos propio; PDF del lector queda abierto hasta decidir dependencia de extracción de texto (JDK puro no extrae PDF).
- L9 (2026-11-26): plantillas de acciones en detalles: los botones cuya pantalla aún no existe no se muestran (regla sin-botones-muertos de DESIGN §15); aparecen en T4/T9.
- L10 (2026-11-26): T1 completa — verificador independiente PASS (por Risk item 1); adoptó sus probes como `LibroConversorCompatibilidadTest` (3 tests, verdes en workspace: 136/136). Advisory notable del verificador: el baseline `2bd770a` solo contiene el esqueleto de Fase 1 (todo el código posterior está sin commitear; el usuario gestiona Git). No existe `.atl/skill-registry.md` (skill_resolution `fallback-registry`) → sin estándares de skill del proyecto.
- L11 (2026-11-26): T2 completa (138/138). Diseño: precios se muestran como número de 2 decimales sin símbolo (DESIGN.md no define moneda); "Volver a la biblioteca" agregado en detalles (DESIGN §5 no define botón de retorno; coherente con §6); clic en tarjeta abre detalles siempre (§4.3) — el deselect de doble clic de Fase 6 se reemplazó. Hallazgo técnico: `ScrollPane` no materializa su content como hijo del árbol de nodos hasta que su skin existe (necesita `Scene`), por eso el test de tarjeta crea `Scene` + `applyCss` antes de `lookup`; `maxWidth="Double.MAX_VALUE"` no es válido en FXML (NumberFormat) → se fija en el controlador.
- L12 (2026-11-26, decisión del usuario): viewport por defecto 600×1000 (respondió "600 × 1000 (tal cual)" cuando se le ofrecieron opciones; DESIGN.md no especifica tamaño de ventana). En 600 px el contenido útil queda ~290 px → `detalles-view` cuerpo pasa de `HBox` a `FlowPane` (wrap = colapso), con listener de ancho en `DetalleController.ajustarAlAncho` para decidir lado-a-lado (≥380 px útiles para la columna) vs apilado.
- L13 (2026-11-26, hallazgo técnico): **FXMLLoader separa `styleClass` por COMA, no por espacio** — `styleClass="a b"` produce UNA clase rota `"a b"` (verificado con sonda: `"a b"`→size 1; `"a, b"`→size 2). 3 FXMLs estaban afectados (`detalles-view`, `main-view` campo de búsqueda, `biblioteca-view` combo de orden): su CSS (`.book-cover`, `.search-field`) nunca se aplicó. Corregidos con coma + pruebas de regresión (aserciones de clase en `cargaVistaPrincipal`/`cargaVistaBiblioteca`, lookup `.detalle-portada` en la prueba de viewport). `.detalle-portada` ahora fija pref 220×308 (antes la portada tomaba tamaño de contenido y se veía chica en el placeholder). Prueba de viewport requiere `Scene` + `stylesheets.add(app.css)`, no solo `applyCss()`.
- L14 (2026-11-26): T3 completa (154/154). Decisiones de diseño del carrito: (a) agregar el mismo libro dos veces **incrementa la cantidad** de la línea (no crea duplicado); (b) carrito vacío **oculta** el bloque de resumen/confirmación en vez de deshabilitarlo (sin botones muertos ni chrome inerte); (c) los totales salen de `Compra.totalesDe` — método nuevo del que el constructor de `Compra` también delega (cálculo único del dinero, carrito y compra real idénticos por construcción); (d) la vista de carrito **aún no es navegable** — T4 agrega los puntos de entrada (botón en topbar y "Agregar al carrito" en detalles), mientras tanto solo se cubre con prueba estructural. Al confirmar, el servicio re-captura precios del catálogo: la instantánea del carrito es de presentación, la de la compra es la persistida.
- L15 (2026-11-26): T4 completa (157/157). Decisiones: (a) el `CarritoModelo` de la sesión lo posee `MainController` y se pasa a detalle y carrito (un solo estado compartido); (b) contador "Carrito (0)" siempre visible en topbar, se actualiza vía `setAlCambiar` (notificación simple, sin JavaFX en el modelo); (c) jerarquía visual en detalles: "Agregar al carrito." es el primary rojo, "Marcar como favorito." baja a nuevo estilo `.boton-secundario` (píldora gris — con tres acciones el doble rojo queda peor; usuario puede vetar en el smoke); (d) "Volver" del carrito regresa a la biblioteca, reusando el mismo retorno que detalles (`volverABiblioteca` extraído, sin duplicación) — incluso si el carrito se abrió desde detalles; (e) gocha repetida: la tarjeta `.book-card` requiere `Scene`+`applyCss` (L11) también en el test E2E.
- L16 (2026-11-26): T5 completa (159/159). Decisiones: (a) "Compras" como item de la barra lateral (abajo, antes de "Información"), patrón transitorio igual que el carrito — cambia título y contenido, sin tocar `seccionActual`; (b) **bug de navegación encontrado y corregido**: `seleccionarVista`/`abrirColeccion` cambiaban título y estado de la biblioteca pero **nunca devolvían `areaContenido` a la biblioteca** — desde detalles/carrito/compras un clic en la barra lateral dejaba el contenido viejo; fix = `areaContenido.getChildren().setAll(vistaBiblioteca)` + test que lo pincha (RED observado); (c) selección: marcar "Compras" al abrirla y restaurar el item de biblioteca anterior (`itemBiblioteca`) al volver, así el highlight no queda huérfano; (d) render de fila de dinero extraído a `LineasItem.fila(item, clase)` compartido por carrito e historial (evita duplicación; el contenedor de carrito sigue siendo `.carrito-item`, las clases de texto ahora genéricas `.linea-titulo`/`.linea-importe`); (e) cards espejo de `.book-card` (blanco, radius 12, sombra suave) y fecha `dd/MM/yyyy HH:mm` con patrón locale-independiente;   (f) el filtro de rol vive en `ServicioCompras.consultarCompras` — la vista solo pinta lo que el servicio devuelve (prueba: cliente ve 1, admin ve 2).
- L17 (2026-11-26): T6 completa (160/160). Decisiones: (a) barra de gestión en `biblioteca-view` como fila `FlowPane` (wraps en anchos chicos, viewport 600) visible solo con `coleccionActual != null`, con 4 acciones: "Agregar libros…", "Quitar libros…", "Renombrar", "Eliminar" — estilo `.boton-secundario`; "Quitar libros…" se oculta además cuando la colección está vacía (sin botones muertos); (b) las operaciones puras son públicas (`renombrarColeccion`, `agregarLibrosA`, `quitarLibrosDe`, `eliminarColeccion`) y los `@FXML` solo arman diálogos — testables sin TestFX (mismo patrón que `crearColeccion`, que no testea su diálogo); (c) selector de libros = `Dialog<List<Libro>>` con `ListView` selección múltiple (catálogo menos los ya incluidos / los de la colección), Cancelar ⇒ `List.of()` ⇒ no-op sin notificación; (d) callback `alCambiarColeccion(Consumer<Coleccion>)`: recibe la colección actualizada o `null` tras eliminar; `MainController` refresca el sidebar y, si es `null`, vuelve a biblioteca con `seleccionarVista(TODOS)` (reusa el fix de navegación de L16, restaurando selección y título); (e) repositorio con instancias compartidas (`RepositorioXml.buscarPorId` = misma referencia en el mapa): `crear` devuelve la instancia almacenada, mutaciones por servicio visibles en la vista sin refetch;   (f) aviso "Todos los libros… ya están en esta colección" cuando el selector quedaría vacío.
- L18 (2026-11-26): T7 completa (163/163). Decisiones: (a) flujo = FileChooser nativo (filtros EPUB/PDF) → `FormularioImportacion` (GridPane: Título*/Autor*/Editorial*/Fecha `dd/MM/yyyy` opcional/Precio*/Descripción; `Libro` valida título, autor y editorial, así que el formulario los exige; precio acepta coma o punto decimal y rechaza negativos); (b) el diálogo de metadatos **no cierra con campos inválidos**: `addEventFilter(ACTION)` consume el evento y muestra Alert (receta estándar de JavaFX; mismo precedente de no-testear diálogos que `crearColeccion`); (c) `ServicioLibros` ahora recibe `directorioDatos` en el constructor (call sites: `AppContext` + `ServicioLibrosTest`), método `registrarImportado(solicitante, archivoOrigen, ...)` admin-only: valida extensión→`FormatoLibro`, `new Libro` valida datos **antes** de copiar, copia a `libros/<uuid8>-<nombre>` (nombre único, nunca sobreescribe), guarda **ruta relativa** al directorio de datos (portable TempDir↔producción; el lector T9 resolverá con `directorioDatos.resolve(ruta)`), rollback del copy si el registro falla (best-effort); (d) botones: topbar "Importar" (icono) + estado vacío "Importar un libro…" (primary), ambos solo ADMINISTRADOR; el estado vacío solo muestra el botón cuando el catálogo está **realmente vacío** (no en "sin resultados" ni en vista de colección); (e) `BibliotecaController` delega el flujo al shell vía callback `alImportar` (mismo patrón que `alAbrirLibro`) y refresca con `biblioteca.actualizar()` tras registrar.
- L19 (2026-11-29): T8 completa (171/171). Decisiones: (a) `TemaVisual` y `VistaBiblioteca` se movieron de `controller` a `model` — al ser estado persistido, `Preferencias` (modelo inmutable con fijo `ID_UNICA` y copias `con*`) no debe depender del paquete de controladores (movieron también `TemaVisualTest` a `model`); (b) persistencia = singleton `Preferencias` vía `RepositorioXml` + `PreferenciasConversor` sobre `preferencias.xml` (reusa escritura atómica existente; lectura tolerante: enum desconocido/faltante → default campo a campo, archivo sin `<preferencia>` hijo también se lee); (c) `ServicioPreferencias.obtener()` devuelve defaults sin crear archivo, `guardar()` hace upsert; (d) los 5 grupos de §11: tema visual (aplica a TODA la app incl. login), tamaño de fuente (4 presets 13/15/17/19 px → `-fx-font-size` inline en la raíz, a TODA la app), tipografía de lectura (SERIF/SANS/MONO con familia CSS — la consumirá el lector T9), preferencias de visualización (checkbox "Mostrar progreso de lectura en las tarjetas" → gate en `crearTarjeta`), configuración de biblioteca (vista inicial al arrancar: `seleccionarVista` con el pref en `preparar`); (e) cada cambio persiste automáticamente (sin botón Guardar) y tema/tamaño aplican en vivo vía callbacks `Consumer` al shell; (f) `MainController.aplicarTema` trabaja sobre el nodo raíz (no `scene.getRoot()`) porque `MainApp` llama `preparar` ANTES de crear la `Scene`; `MainApp.aplicarEscena` solo agrega la clase tema por defecto si la raíz no tiene una `tema-*` (si no, pisaría el pref guardado con claro); el login también aplica tema+tamaño guardados; (g) pantalla nueva `configuracion-view.fxml` + `ConfiguracionController` con label↔enum en los combos y guard flag `cargando` para que el seed no dispare guardados; botón "Configuración" en el sidebar entre Compras e Información (§3.1), patrón transitorio igual que Compras (no toca `itemBiblioteca`); (h) el toggle de la barra superior ahora también persiste el tema (antes solo aplicaba en memoria).
- L20 (2026-11-29): T9 completa (182/182) — **Fase 7 cerrada**. Decisiones: (a) arquitectura en 3 piezas sin dependencias externas: `SeccionEpub` (record `titulo`/`texto`) + `ExtractorEpub.extraer(Path)` estático (`ZipFile` → `META-INF/container.xml` vía DOM → manifest/spine del OPF → por href resuelto relativo al OPF con `Path.normalize`, sin parsear metadata `dc:title` — el título del libro sale de `libro.getTitulo()`) + `ServicioLectura` (ctor con `directorioDatos`; `cargarSecciones` valida ruta no nula, extensión `.epub`, defensa contra `..` con `normalize().startsWith`, archivo presente; errores = `DatoInvalidoException` con mensajes en español); cableado nuevo `AppContext.getServicioLectura()`; (b) limpieza de HTML: se descarta `<head>` completo, scripts/styles, block tags → salto de línea, strip de etiquetas, entidades numéricas primero y `&amp;` al final (decodificación de un solo nivel), colapso de espacios; título de sección = primer `h1–h3` o "Sección N"; secciones con texto vacío tras limpiar se omiten — gotcha: `<title>` del head dejaba "x" como texto legible y la "página vacía" no se omitía (fijo quitando el head); (c) UI del lector: `lector-view.fxml` BorderPane (barra superior: "Volver a la biblioteca" + `#tituloLibro` + `ProgressBar`; centro: `ScrollPane fitToWidth` → `VBox alignment=CENTER` → `TextFlow` → `Text`; barra inferior: "◀ Anterior" / "Sección N de M" / "Siguiente ▶" / "Personalizar" que togglea `#controlesPersonalizacion` con los 5 combos de §6.2) + `LectorController.preparar(contexto, libro, secciones, alVolver)`; `TextFlow`/`Text` en lugar de `Label` porque solo `Text` soporta `-fx-line-spacing`; ancho de columna por `maxWidth` (Estrecho 760 / Medio 640 / Amplio 520, sin `prefWidth` para no desbordar el viewport); tema claro/oscuro/sepia = clases `.lector-*` en la raíz (sepia solo existe en el lector); fade 150 ms al cambiar de sección (§6.3 "transiciones suaves"); (d) controles del lector = **solo sesión** (no persisten): seed inicial desde preferencias guardadas (tamaño y tipografía de S8, tema = tema de la app, sepia nunca inicial; interlineado "Normal (1.5)" y márgenes "Medio" son defaults de sesión); reutiliza `ConfiguracionController.etiquetaTamano/tamanoDe/etiquetaTipografia/tipografiaDe` pasados a package-private para no duplicar labels; (e) "Leer ahora." en `detalles-view` como primer botón de la fila con `visible/managed=false` por defecto; `pintar()` lo muestra solo si `formato == EPUB && ruta != null` (PDF queda oculto, L8); `DetalleController.preparar` gana6º param `alLeer` (call sites: `MainController.abrirDetalles` + tests); `MainController.abrirLector` carga secciones vía servicio y en `DatoInvalidoException`/`IOException` muestra Alert quedando en detalles; título shell "Lector"; pantalla transitoria (no toca `itemBiblioteca` ni `seccionActual`) → "Volver" = `volverABiblioteca` (§6.1 regresa a la biblioteca, no a detalles); (f) gotchas nuevos: tras el swap de contenido el `ScrollPane` del lector aún no tiene skin → `lookup("#textoLectura")` devuelve `null` hasta `vista.applyCss()` (misma familia L11/L13 — pincho con aserción en el E2E); y faltaba `<?import javafx.scene.text.Text?>` en el FXML → `LoadException` → `mostrarError` con `showAndWait` bloqueaba el hilo FX y el `enHiloFx` hacía timeout; (g) nota cosmética abierta: "Leer ahora." y "Agregar al carrito." quedan ambos `primary-button` (doble rojo posible); DESIGN §5 lista "Leer ahora." primero sin estipular estilo y "Agregar al carrito" no se tocó por instrucción — si el usuario lo señala, el fix de una línea es bajar uno a `.boton-secundario`; (h) tests: `EpubsDePrueba` (helper que construye EPUB en zip: mimetype + container + OPF generado con manifest/spine + capítulos, más `paginaVacia()`), `ExtractorEpubTest` (4: orden del spine + entidades, secciones vacías omitidas, no-zip, sin container), `ServicioLecturaTest` (4: ruta relativa, formato no-EPUB, archivo faltante, libro sin archivo), `ViewLoadingTest` +3 (E2E tarjeta→detalles→"Leer ahora."→lector con nav/progreso/volver; personalización con los 5 cambios en vivo; visibilidad del botón EPUB/sin-archivo/PDF) → **182/182**, smoke 40 s exit=124 con 0 excepciones.
