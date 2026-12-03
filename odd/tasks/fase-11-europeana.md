# Fase 11 — Integración de búsqueda e importación desde Europeana

- **Objetivo**: importar libros al catálogo desde la API pública de Europeana
  (`GET https://api.europeana.eu/record/v2/search.json`), con `X-Api-Key` tomada de la
  variable de entorno `EUROPEANA_API_KEY`, búsqueda paginada, vista de detalles y
  reutilización del formulario de importación existente. Docs: `AGENTS.md`/`DESIGN.md`.
- **Estrategia**: el usuario hace los commits; slices por tarea (T1 / T2 / T3 / T4 /
  T5 / T6 docs). Runner: `mvn clean test` y cierre con `mvn clean package`.
- **Riesgo esperado**: ítem 1 (formato de persistencia — campo nuevo opcional en `Libro`).
- **Nota de procedencia de specs**: L1 es la petición verbatim de apertura de fase 11;
  L2 reconstruye la petición detallada de Europeana de la sesión pre-compacción (el
  texto literal no quedó persistido — se usó el resumen compactado de la sesión, que la
  contiene completa); L3 registra la decisión de producto de hoy.

## Specs

### S1 — API y credenciales
- Integrar la API de Europeana: `GET https://api.europeana.eu/record/v2/search.json`
  (documentación: `https://europeana.atlassian.net/wiki/spaces/EF/pages/2385739812/Search`).
- Autenticación por header `X-Api-Key: ${EUROPEANA_API_KEY}` obtenido **desde variable de
  entorno**; nunca en código, archivos versionados ni logs.
- Validar la existencia de la key antes de cada petición y mostrar un mensaje
  comprensible si falta.
- Resolución de la clave (orden): (1) la **variable de entorno** del proceso
  `EUROPEANA_API_KEY` — siempre gana; (2) en su ausencia, el archivo **`.env` local**
  en la carpeta de trabajo, que la app lee automáticamente como fallback (lectura
  mínima: `NAME=value` o `export NAME=value`, comentarios `#`, comillas de extremos;
  archivo ausente o ilegible → `null`, que activa el mensaje de clave faltante ya
  existente). `.env` gitignored y nunca versionado; **sin dependencias nuevas**; la
  clave jamás aparece en código, mensajes de error ni logs. (L11 pidió el `.env`
  local vía `source`; L12 lo adaptó al aplicativo para que no requiera pasos.)

### S2 — Arquitectura por capas
- `EuropeanaApiClient`: cliente HTTP con `java.net.http.HttpClient`, timeouts, manejo de
  errores HTTP; **no debe bloquear el FX Application Thread**.
- `EuropeanaService`: búsqueda, detalle, validaciones.
- `EuropeanaMapper`: JSON → `ExternalBook`, tolerando campos ausentes y valores múltiples.
- `ExternalBook` con campos: `externalId, title, authors, description, publicationDate,
  language, coverUrl, sourceUrl, rights, provider`.
- `BookImportService`: valida, transforma a `Libro`, evita duplicados, conserva
  procedencia, persiste con los repositorios existentes. Modificar `Libro` solo si se
  justifica (ver S4).

### S3 — Búsqueda y paginación
- Parámetros: `query`, `rows`, `start`, `thumbnail`, `qf`, `profile`; `rows=20`.
- Priorizar recursos tipo TEXT con miniatura, título y autor.
- **No asumir que todo TEXT es libro**: filtrar recursos ajenos a una biblioteca (se
  presenta como recurso revisable; la decisión final la toma el admin en la vista de
  detalles antes de importar).
- **No descartar resultados por falta de autor o fecha** (se muestran como ausentes).
- Paginación con `start` (anterior/siguiente).

### S4 — Identidad y procedencia del registro importado
- Justificación para modificar `Libro`: el modelo **no permite** conservar procedencia y
  "evitar duplicados" exige una clave estable — se agrega un campo opcional `origenExterno`
  (nullable, p. ej. `europeana:<externalId>`) con `LibroConversor` compatible hacia atrás
  (escribir solo si no es nulo; leer opcional; las lecturas existentes sin la etiqueta
  siguen cargando).
- Duplicado = mismo `origenExterno` ya presente en el catálogo (no se usa título+autor:
  colisiona entre ediciones).
- Decisión de producto (L3): al importar un resultado se abre **el
  `FormularioImportacion` existente, precargado** con título/autor/fecha de Europeana; el
  admin completa editorial, precio y elige formato (combo nuevo solo en este flujo, ya
  que no hay archivo del cual derivarlo). Sin archivo en el registro → sin "Leer ahora".

### S5 — Interfaz
- Punto de entrada: **en la opción existente de importar** — al activarla se elige entre
  "Desde el dispositivo" (flujo actual, sin cambios) y "Europeana".
- Pantalla de búsqueda: campo de texto + botón, indicador de carga, cuadrícula de
  resultados (portada, título, autor, fecha), paginación.
- Vista de detalle del resultado: todos los campos, enlace a Europeana (`sourceUrl`) y
  acción "Importar" → formulario precargado (S4).
- Estilo minimalista tipo Apple Books **sin copiar literalmente**; portada protagonista;
  sin exponer ids técnicos; estados vacíos y de error comprensibles; placeholder de
  portada cuando no hay miniatura; nunca bloquear el hilo FX.
- Documentar el flujo nuevo en `DESIGN.md` §9 (la sección hoy solo describe importación
  desde dispositivo; esta funcionalidad lo extiende con autorización del usuario en L1/L2).

### S6 — Portadas, rendimiento y errores
- Portadas vía `edmPreview` de forma **asíncrona**, con caché en memoria por URL (sin
  peticiones repetidas), placeholder si falla; **no descargar los originales**; usar solo
  la miniatura de preview (respetar `edmRights`: sin `edmPreview` → placeholder).
- Timeouts de conexión/petición; errores HTTP, JSON inválido y sin conexión → mensajes
  comprensibles; estados de carga; cancelación de búsquedas previas al lanzar una nueva
  (guard de generación, patrón de `ModoLecturaPdf`); caché razonable en memoria (sin
  Redis ni servicios externos).

### S7 — Pruebas (RED→GREEN)
- Cubrir: construcción de solicitudes (URL + headers, incluida `X-Api-Key`), validación
  de API key, deserialización del JSON, mapper (campos ausentes y múltiples), errores
  HTTP (401/500), duplicados al importar, persistencia y compatibilidad del campo nuevo.
- **JSON simulado, nunca la API real**: fixtures locales; el HTTP real se prueba con el
  servidor JDK `com.sun.net.httpserver` (sin dependencias nuevas de test).

### S8 — Dependencias y cierre
- `jackson-databind` como dependencia de JSON: justificación — parsear JSON de un API de
  terceros sin librería no es viable a mano en este alcance; es la dependencia
  mínima necesaria (no hay otra nueva).
- Cierre: `mvn clean package` completo, README actualizado (funcionalidad + variable de
  entorno), doc y espejo de Engram actualizados.

## Tasks

- T1 (S1, S7) — inline — `EuropeanaApiClient` + validación de `EUROPEANA_API_KEY` +
  construcción de URL (`query/rows/start/thumbnail/qf/profile`) + timeouts/errores HTTP;
  tests con `HttpServer` JDK y JSON simulado — ✅ (RED 8/8 → GREEN 8/8; `mvn clean test`
  235/235 BUILD SUCCESS) — commit: (usuario)
- T2 (S2, S3, S7) — inline — `ExternalBook` + `EuropeanaMapper` (campos ausentes/
  múltiples, filtro TEXT+título, sin descartar por autor/fecha) + `EuropeanaService` de
  búsqueda con paginación; tests con fixtures JSON — ✅ (RED 16/16 → GREEN 17/17;
  `mvn clean test` 253/253 BUILD SUCCESS) — commit: (usuario)
- T3 (S4, S7) — inline — campo `origenExterno` en `Libro` + `LibroConversor` compatible
  hacia atrás + `BookImportService` (dedup por `origenExterno`, validación, conversión,
  persistencia); tests de duplicados/compatibilidad/persistencia — ✅ (RED 8/11 →
  GREEN 11/11; `mvn clean test` 261/261 BUILD SUCCESS) — commit: (usuario)
- T4 (S5, S6, S7) — inline — `europeana-view` + `EuropeanaController` (búsqueda async,
  cancelación, cuadrícula, paginación, detalle con enlace e importar, portadas
  `edmPreview` con caché/placeholder) + entrada en la opción de importar + precarga de
  `FormularioImportacion`; tests de carga de vista y patrón async — ✅ (RED 5 UOE + 2
  estructurales → GREEN 7/7; `mvn clean test` 268/268 BUILD SUCCESS) — commit: (usuario)
- T5 (S5, S8) — inline — `DESIGN.md` §9 y README actualizados (flujo Europeana +
  `EUROPEANA_API_KEY`) — ✅ (DESIGN §9.1 nuevo; README: 268 pruebas, importación con
  dos fuentes, sección "Europeana (opcional)" con `export EUROPEANA_API_KEY`, datos con
  `origenExterno`) — commit: (usuario)
- T6 (S8) — inline — cierre: `mvn clean package` completo + doc/espejo — ✅ (268/268
  BUILD SUCCESS + `libreria-digital-utp-1.0-SNAPSHOT.jar`) — commit: (usuario)
- T7 (S1) — inline — `EnvFile` (lector `.env` sin dependencias, fallos → `null`) +
  fallback en `EuropeanaApiClient.desdeEntorno` (entorno > archivo, seam
  `construirDesde`) + README/DESIGN §9.1 actualizados — ✅ (RED 9/9 `EnvFileTest` + 1
  cliente → GREEN 20/20 en las dos clases; `mvn clean test` 279/279 BUILD SUCCESS;
  verificado independientemente, L13) — commit: (usuario)

## Log

- L1 (verbatim): "pasemos con la implementacion Europeana, para ello abre una fase 11"
- L2 (reconstruido del resumen compactado de la sesión pre-compacción — la petición
  literal no se persistió): integrar API de Europeana (`GET
  https://api.europeana.eu/record/v2/search.json`, doc
  `https://europeana.atlassian.net/wiki/spaces/EF/pages/2385739812/Search`) con
  `X-Api-Key: ${EUROPEANA_API_KEY}` desde variable de entorno (nunca en código/archivos/
  logs; validar antes de peticiones; mensaje claro si falta; `.env.example` solo si el
  proyecto ya soporta `.env` — no lo hace → env del SO, sin dependencias nuevas);
  arquitectura `EuropeanaApiClient` (HttpClient con timeouts, no bloquear FX) /
  `EuropeanaService` / `EuropeanaMapper` (JSON→modelos, campos ausentes/múltiples) /
  `ExternalBook` (`externalId, title, authors, description, publicationDate, language,
  coverUrl, sourceUrl, rights, provider`) / `BookImportService` (validar, transformar,
  evitar duplicados, conservar procedencia si el modelo lo permite, persistir con
  repositorios existentes, no modificar `Book` sin justificar); búsqueda
  `query/rows/start/thumbnail/qf/profile`, rows=20, priorizar TEXT con
  miniatura/título/autor, no asumir que todo TEXT es libro, no descartar por falta de
  autor/fecha, paginación; UI en la opción existente de importar, estilo Apple Books sin
  copiar literal (campo+botón+loading+cuadrícula+paginación; detalle con todos los
  campos+enlace+importar; minimalista, portada protagonista, sin ids técnicos, estados
  vacíos/errores comprensibles, placeholder, sin bloqueos FX); portadas `edmPreview`
  async sin repeticiones, placeholder si falla, sin descargar originales, respetar
  `edmRights`; rendimiento/errores async+timeouts+HTTP/JSON/sin conexión+loading+
  cancelación de búsquedas previas+caché sin Redis; pruebas de solicitudes, key de env,
  deserialización, mapper, campos ausentes, errores HTTP, duplicados y persistencia con
  **JSON simulado, no API real**.
- L3 (decisión de producto, hoy): ante la pregunta de cómo quedar en el catálogo un
  registro Europeana (sin archivo/precio/formato y con editorial frecuentemente ausente,
  mientras `Libro` exige editorial no vacía, formato `EPUB|PDF` y precio ≥ 0), el usuario
  eligió: **"Formulario existente precargado (Recomendado)"** — al tocar "Importar" se
  abre el `FormularioImportacion` actual precargado con título/autor/fecha de Europeana;
  el admin completa editorial, precio y elige formato (combo nuevo solo en este flujo).
- L4 (exploración): el flujo actual es `MainController.importar()` → `FileChooser` →
  `FormularioImportacion.mostrar(Window,String)` (Dialog programático, sin FXML) →
  `ServicioLibros.registrarImportado` (copia el archivo a `<datos>/libros/` con prefijo
  UUID y guarda ruta relativa). `Libro` no tiene campo de procedencia; `Portadas` solo
  lee archivos locales   (sin URL); el proyecto no tiene HTTP client ni librería JSON
  (deps actuales: javafx-controls, javafx-fxml, pdfbox, junit-jupiter); `sePuedeLeer`
  exige `rutaArchivo != null` (un registro sin archivo no ofrece "Leer ahora").
- L5 (T1, evidencia): `jackson-databind` 2.18.2 agregado al pom (única dependencia
  nueva, S8). RED con 8 tests (`EuropeanaApiClientTest`: URL con
  query/rows/start/thumbnail/qf/profile, header `X-Api-Key` y clave ausente de la URL,
  rechazo de key nula/blanco sin petición, errores HTTP 500/401 sin filtrar la clave,
  JSON devuelto, JSON inválido) → 8/8 fallan. GREEN: `EuropeanaApiClient` con
  `HttpClient` (timeout conexión 10 s / petición 15 s), supplier de key inyectable
  (`desdeEntorno()` lee `System.getenv`), mensajes en español sin la clave, y
  `EuropeanaException` (checked, nueva en `exception/`). `mvn clean test`
  **235/235 BUILD SUCCESS**.
- L6 (T1 extra + T2, evidencia): de la doc oficial de Europeana se confirmó que
  **`start` es base-1** (primer item = 1), que `edmPreview` es el campo de miniaturas y
  que los errores pueden llegar como `success:false` con HTTP 200 — caso agregado al
  cliente con su test (T1 queda 9/9). T2: RED 16 tests (mapper 8 + servicio 8) → 16/16
  fallan → GREEN con `ExternalBook` (record en `model/`), `EuropeanaMapper` (tolerante a
  cadena-vs-arreglo, ausentes, `edmRights` string/objeto `rdflib`; descarta items sin
  `id`, sin título o que no son TEXT — sin descartar por autor/fecha) y
  `EuropeanaService` (paginación `start=(pagina-1)*20+1`, `rows=20`, priorización
  estable miniatura→autor, validación de página≥1 y consulta no vacía).
  `mvn clean test` **253/253 BUILD SUCCESS**.
- L7 (T3, evidencia): RED 11 tests (7 `BookImportServiceTest` + 4
  `LibroConversorCompatibilidadTest`) → 8 fallan → GREEN. `Libro.origenExterno`
  (nullable, `europeana:<id>`), `LibroConversor` escribe la etiqueta solo si no es nula
  (XML idéntico para libros locales — aserto con test) y la lee opcional (legados →
  null); `BookImportService.importarDesdeEuropeana` valida rol con `ReglasAcceso`,
  rechaza duplicado por procedencia con mensaje claro antes de construir nada, y
  persiste con `RepositorioXml.agregar` — un fallo de escritura propaga
  `PersistenciaException` sin registros a medias (test con directorio de solo lectura).
  Actualizado el round-trip de 15→16 campos. `mvn clean test` **261/261 BUILD SUCCESS**.
- L8 (T4, evidencia): RED 7 tests (`EuropeanaControllerTest` en el paquete `controller`
  para acceder a los seams package-private) → 5 con `UnsupportedOperationException:
  pendiente T4` + 2 estructurales. GREEN: `AppContext` cablea `EuropeanaService`
  (`desdeEntorno()`) + `BookImportService`; `MainController.importar()` ahora ofrece
  "Desde el dispositivo" / "Europeana" / Cancelar y `abrirEuropeana()` carga la vista
  transitoria (sin marcar sidebar, `volverABiblioteca` refresca); `FormularioImportacion`
  acepta precarga + combo de formato (solo flujo Europeana; flujo dispositivo idéntico);
  `europeana-view.fxml` (búsqueda, indicador, error inline, cuadrícula, paginación,
  detalle con enlace) y `EuropeanaController` (búsqueda async con guard de generación,
  portadas `edmPreview` con caché por URL y placeholder inicial detrás, detalle,
  importar → formulario precargado → `importarConfirmado`). Dos gotchas: (1) sin
  `Scene`+`applyCss()` el `ScrollPane` no crea skin y su contenido queda fuera del árbol
  — el helper del test crea la Scene; (2) el `@AfterAll Platform.exit()` copiado en la
  nueva clase mató el toolkit antes de `view/*` (orden surefire) → se quitó (solo
  `ViewLoadingTest` cierra) y se agregó `<runOrder>alphabetical</runOrder>` para
  determinismo. Enlace externo con `ProcessBuilder` (`open`/`rundll32`/`xdg-open`), no
  `java.awt.Desktop` (riesgo AWT↔Glass de fase 10). `mvn clean test` **268/268 BUILD
  SUCCESS**.
- L9 (T5, evidencia): `DESIGN.md` gana la sección **9.1 Importación desde Europeana**
  (elección de fuente, pantalla de búsqueda, detalle, formulario precargado,
  metadatos sin archivo, portadas async) — extensión autorizada por S5/L1-L2. `README.md`:
  recuento 227→268 pruebas, funcionalidad de importación con las dos fuentes, nueva
  sección **Europeana (opcional)** con `export EUROPEANA_API_KEY` y línea en Datos sobre
  `origenExterno`/`europeana:<id>`.
- L10 (T6, cierre): `mvn clean package` → **268/268 BUILD SUCCESS** +
  `target/libreria-digital-utp-1.0-SNAPSHOT.jar`. Fase 11 completa (T1–T6 ✅); sin
  `hs_err_pid*` ni archivos residuales. Slices sin commitear para el usuario:
  fase-10 T4+T5 (README, LectorController, PosicionLectura, LectorPosicionTest) y
  fase-11 completa (pom, AppContext, MainController, FormularioImportacion,
  europeana-view.fxml, EuropeanaController, EuropeanaApiClient/Service/Mapper,
  ExternalBook, BookImportService, Libro, LibroConversor, EuropeanaException,
  tests T1–T6, DESIGN.md, README, odd/tasks/fase-11-europeana.md).
- L11 (decisión de usuario, verbatim): "procedemos con la opcion .env, y se actualizara
  el .gitignore previamente" — `.gitignore` creado **primero** con solo `.env`;
  `git check-ignore -v .env` confirmó el blindaje antes de crear el archivo. La creación
  del `.env` en sí la ejecuta el usuario: el runtime bloquea al agente crear/editar
  archivos de secretos (política de permisos `**/.env`). README §Europeana actualizado
  con `source .env && mvn javafx:run`.
- L12 (decisión de usuario, verbatim): "procede con la creacion del .env y la
  adaptacion del env en el aplicativo, yo me encargare del gitignore" — la creación del
  `.env` sigue en el usuario (misma política de runtime de L11; se le dejó el comando
  `cat > .env`) y el `.gitignore` queda bajo su gestión (ya existía con `.env`).
  Adaptación implementada (T7): `util/EnvFile` — 9 tests (export/plan, comillas,
  comentarios, otras variables, archivo ausente, valor vacío, `=` en el valor,
  espacios) — y seam `EuropeanaApiClient.construirDesde` con prioridad **entorno >
  `.env`** — 2 tests (la variable gana / sin ella se lee el archivo). RED 10 errores
  → GREEN 20/20; `mvn clean test` **279/279 BUILD SUCCESS**. README (279 pruebas,
  flujo sin `source`) y DESIGN §9.1 actualizados.
- L13 (verificación): riesgo del cambio **ítem 2** (resolución de credenciales) →
  verificador independiente `gentle-ai-verify` sobre el diff de T7 → **VERIFIED sin
  bloqueos**: checks A–E PASS (sin fuga de la clave en mensajes/excepciones; prioridad
  entorno > `.env`; usuarios sin `.env` con idéntico camino de "clave faltante"; sin
  dependencias nuevas; tests no tautológicos), sonda
  `mvn test -Dtest='EnvFileTest,EuropeanaApiClientTest'` 20/20 en copia scratch.
  Advisory resuelto: eliminado `EnvFile.leer(String)` (0 llamadores, cubierto por
  grep). Re-cierre `mvn clean package` **279/279 + jar**; scratch del verificador
  eliminado.
