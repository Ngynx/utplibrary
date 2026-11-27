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
- T5 — Sección "Compras" (historial por rol con snapshot). Specs: S5.
- T6 — Gestión de colecciones (renombrar/eliminar/agregar/quitar). Specs: S6.
- T7 — Importación (formulario + copia de archivo + botones). Specs: S7.
- T8 — Configuración con preferencias XML. Specs: S8.
- T9 — Lector EPUB + "Leer ahora". Specs: S9 (PDF pendiente de L8).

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
