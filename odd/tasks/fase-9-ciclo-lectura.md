# Fase 9 — Ciclo de vida del estado de lectura

Objetivo: cerrar §4.2/§5/§8 de DESIGN.md — estado de lectura vivo (automático en el
lector, manual en detalles), filtros Leídos/No leídos y orden "Última lectura" con
campo persistido.
Estrategia de entrega: el usuario gestiona Git (no se commitea desde el agente);
rama por decidir por el usuario. Runner: `mvn clean test` / `mvn clean package` (JUnit 5).

## Specs

### S1 — Ciclo de vida automático en el lector

Alcance aceptado por el usuario (verbatim, opción "P1 completo (Recomendado)"):

> "Estado de lectura automático al abrir el lector (EN_LECTURA) y al llegar a la
> última sección (LEIDO), más botón manual en detalles; filtros Leídos/No leídos y
> orden Última lectura con campo persistido. Es el hueco con más impacto y deja §8
> completo."

- Al abrir el lector: `fechaUltimaLectura` = hoy; si el estado es SIN_LEER pasa a
  EN_LECTURA; si ya era LEIDO permanece LEIDO (nunca degradar).
- Al mostrar la última sección (incluida la inicial cuando el libro tiene una sola
  sección): estado → LEIDO y `fechaUltimaLectura` = hoy.
- Un fallo de persistencia al actualizar el estado no impide leer: se informa con un
  diálogo de error y el lector queda usable.
- Aplicable: `mvn clean test`.

### S2 — Botón manual en detalles

Cita del alcance aceptado: "más botón manual en detalles".

- Junto al campo "Estado de lectura" de la pantalla de detalles hay un botón que
  alterna entre "Marcar como leído." (estado distinto de LEIDO) y
  "Marcar como sin leer." (estado LEIDO).
- "Marcar como leído." → estado LEIDO + `fechaUltimaLectura` = hoy.
  "Marcar como sin leer." → SIN_LEER; la fecha se conserva como historial.
- Cualquier usuario autenticado (misma regla que favoritos).
- Tras la acción se actualizan en pantalla la etiqueta de estado, la barra de
  progreso y el texto del botón.
- Aplicable: `mvn clean test`.

### S3 — Filtros Leídos / No leídos (DESIGN §8)

Citas verbatim de DESIGN.md §8: "Leídos.", "No leídos.".

- Nuevas vistas en el sidebar de Biblioteca, tras "Descargados":
  - "Leídos": estado == LEIDO.
  - "No leídos": estado != LEIDO (SIN_LEER o EN_LECTURA).
- Se combinan con la búsqueda y el orden igual que las vistas existentes.
- Títulos de sección: "Leídos" y "No leídos".
- El combo "vista inicial" de Configuración ofrece las dos opciones nuevas.
- Aplicable: `mvn clean test`.

### S4 — Orden "Última lectura" con campo persistido

Cita verbatim de DESIGN.md §8: "Última lectura.".

- Campo nuevo en `Libro`: `fechaUltimaLectura` (`LocalDate`, nullable = nunca leído),
  persistido en XML como campo opcional (patrón de `rutaPortada`).
- Los archivos XML legados sin el campo se cargan con `null`, sin errores y sin
  modificar el archivo (patrón de `LibroConversorCompatibilidadTest`).
- El combo de orden de la biblioteca gana la opción "Última lectura": más reciente
  primero; los nunca leídos al final.
- Aplicable: `mvn clean test`.

### S5 — Servicios de estado (autorización y persistencia)

- `ServicioLibros` expone las operaciones de S1 y S2 con
  `ReglasAcceso.exigirAutenticado` y persistencia vía repositorio, siguiendo el
  patrón de `marcarFavorito`/`setEstadoLectura` existentes.
- Estado no nulo; la fecha se estampa según la operación (hoy en apertura y en
  "leído"; se conserva en "sin leer").
- Aplicable: `mvn clean test`.

## Tasks

- T1 (S4) — inline — RED→GREEN — ✅ completado (compilación RED observada; focused GREEN exit=0) — commit: (usuario)
- T2 (S5, S1) — inline — RED→GREEN — ✅ completado (compilación RED observada; focused GREEN exit=0) — commit: (usuario)
- T3 (S3) — inline — RED→GREEN — ✅ completado (compilación RED observada; GREEN exit=0; test existente del combo de configuración actualizado al alcance aprobado) — commit: (usuario)
- T4 (S4) — inline — RED→GREEN — ✅ completado (compilación RED observada; GREEN exit=0) — commit: (usuario)
- T5 (S1, S2) — inline — RED→GREEN — ✅ completado (2 assertions RED observadas; GREEN exit=0 en 5 tests focales) — commit: (usuario)
- T6 — verificación: `mvn clean package` completo + verificador independiente
  (riesgo item 1: cambio de formato persistido) — ✅ completado (suite 196/196
  BUILD SUCCESS; verificador independiente: S1–S5 COVERED, 0 blockers; advisory
  README corregido y sonda S1 promovida a test `LectorFalloPersistenciaTest`)

Riesgo de la fase: item 1 (nuevo campo en el formato XML persistido, con lectura
tolerante para archivos legados).

## Log

- L1 (petición original): "procede con el planeamiento"
- L2 (alcance): el usuario eligió la opción "P1 completo (Recomendado)" con la
  descripción: "Estado de lectura automático al abrir el lector (EN_LECTURA) y al
  llegar a la última sección (LEIDO), más botón manual en detalles; filtros
  Leídos/No leídos y orden Última lectura con campo persistido. Es el hueco con más
  impacto y deja §8 completo."
- L3 (continuación): "Continue if you have next steps, or stop and ask for
  clarification if you are unsure how to proceed."
- Análisis previo (planeamiento): brechas verificadas — `setEstadoLectura` sin
  llamadas desde UI (estado congelado en "Sin leer"), vista "Descargados" siempre
  vacía (flag `descargado` nunca seteado), "Más opciones." sin interacción definida,
  portadas de colecciones ausentes, lector PDF con dependencia pendiente (L8),
  cosmético del doble botón rojo. El usuario eligió abordar solo P1 en esta fase.
- L4 (verificación, 2026-11-30): verificador independiente (`gentle-ai-verify`)
  con baseline `08186d3` y probes en scratch → S1–S5 **COVERED**, **0 blockers**
  (suite baseline 182/182 verde; suite candidata 195/195 verde; hash XML legado
  idéntico antes/después; ciclo EN_LECTURA→LEIDO sin degradación; combinación
  búsqueda+vista+orden correcta). Advisories: (1) README decía "182 pruebas" →
  corregido a 196; (2) memoria adelantada al disco en fallo de escritura — patrón
  preexistente de `marcarFavorito`, fuera de alcance; (3) cláusula de fallo de
  persistencia de S1 sin test automatizado → sonda promovida a
  `view/LectorFalloPersistenciaTest.java` (chmod 555 + diálogo + disco intacto).
  Tras la corrección: `mvn clean package` **196/196 BUILD SUCCESS**, 0 fallos.
