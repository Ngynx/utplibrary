# Fase 6 — Interfaz principal

Objetivo: pantalla de inicio de sesión/registro y armazón principal (barra lateral, barra
superior, área de contenido), pantalla de Biblioteca con cuadrícula de tarjetas, estados
vacíos, búsqueda/orden y tema claro/oscuro, conforme a DESIGN.md.
Git: lo gestiona el usuario (esta tarea no hace commits). Runner: `mvn test` (JUnit 5).

## Specs

### S1 — Inicio de sesión y registro
- AGENTS.md: "Aplicar autorización según el rol del usuario."
- AGENTS.md: "DNI: exactamente 8 dígitos.", "Teléfono: exactamente 9 dígitos.", "Contraseña: mínimo 8 caracteres."
- La app inicia en una pantalla de inicio de sesión con DNI y contraseña; el servicio es
  `ServicioAutenticacion.iniciarSesion` y un fallo muestra el mensaje "Credenciales inválidas."
- Existe alternativa a registro con DNI, nombre, teléfono y contraseña usando
  `ServicioAutenticacion.registrar`.
- Decisión L2: el selector de rol (CLIENTE/ADMINISTRADOR) solo se muestra mientras el
  repositorio de usuarios esté vacío; la primera cuenta creada es ADMINISTRADOR y todo
  registro posterior crea CLIENTE.
- Credenciales correctas → armazón principal con el usuario autenticado.

### S2 — Estructura principal
- DESIGN.md §3: "1. Barra lateral de navegación. 2. Barra superior de herramientas. 3. Área principal de contenido."
- DESIGN.md §3.1: "Debe permanecer visible durante la navegación por la biblioteca." "Ancho aproximado de 230 px."
- DESIGN.md §3.2: "Altura aproximada de 64 px." con "Título de la sección actual.",
  "Campo de búsqueda.", "Opciones de visualización", "Menú de opciones adicionales".
  (El "Botón para importar libros" de §3.2 se difiere: ver Log L4.)

### S3 — Sección Biblioteca de la barra lateral
- DESIGN.md §3.1: "**Sección Biblioteca** - Todos los libros. - Recientes. - Favoritos. - Descargados."
- "Elemento seleccionado con fondo resaltado." "Bordes redondeados en elementos seleccionados."

### S4 — Sección Colecciones de la barra lateral
- DESIGN.md §3.1: "- Colección personalizada. - Botón para crear colección."
- DESIGN.md §7: "Cada colección debe mostrar: - Nombre. - Cantidad de libros. - Representación visual mediante portadas."
- Crear colección usa `ServicioColecciones.crear`. Al seleccionar una colección, el área de
  contenido muestra sus libros en la cuadrícula, con estado vacío (S8).
  (Editar/eliminar/agregar/quitar libros de §7 se difieren: ver Log L4.)

### S5 — Pantalla Biblioteca
- DESIGN.md §4.1: Título "Biblioteca", "Cantidad de libros.", "Opciones de ordenamiento."
- DESIGN.md §4.2: "Cada tarjeta debe mostrar: - Portada del libro. - Título. - Autor. - Indicador de progreso de lectura, cuando corresponda."
- "La portada debe ser el elemento visual predominante." "Cuadrícula adaptable al tamaño de la ventana."
- DESIGN.md §4.3: "Al pasar el cursor: Aplicar una ligera elevación visual." y "Selección visual al hacer clic."
  (Abrir detalles al seleccionar se difiere: ver Log L4.)

### S6 — Portada
- DESIGN.md §9: "Cuando no exista una portada disponible, mostrar una portada genérica elegante."

### S7 — Búsqueda y ordenamiento
- DESIGN.md §8: "Debe permitir buscar por: - Título. - Autor. - Editorial." (vía `ServicioLibros.buscarPorTexto`).
- DESIGN.md §8 ordenamiento: "Título. - Autor. - Fecha de incorporación." El ítem "Última lectura"
  se difiere porque el modelo no tiene ese campo (Log L4).
- Las vistas de la barra lateral filtran sobre el catálogo: Todos (todo el catálogo),
  Recientes (fecha de incorporación descendente), Favoritos (`favorito`), Descargados (`descargado`).

### S8 — Estados vacíos
- DESIGN.md §10: "Tu biblioteca está vacía" con texto secundario explicativo; y
  "No se encontraron libros" con "Sugerencia para modificar la búsqueda."
- DESIGN.md §10 colección vacía: mensaje "indicando que todavía no existen libros en la colección".
- El "Botón para importar libros" del estado vacío se difiere con la importación (Log L4).

### S9 — Tema claro/oscuro
- DESIGN.md §2.2: "Implementar dos temas: - Modo claro. - Modo oscuro." "El usuario debe poder cambiar entre ambos."
  "El tema debe aplicarse consistentemente a toda la aplicación."
- DESIGN.md §2.3 define colores de cada modo (claro: fondo "#f5f5f7"-equivalente gris muy claro,
  paneles blanco, acento rojo coral; oscuro: fondo gris oscuro, paneles gris carbón, texto blanco,
  acento rojo coral). El cambio se hace desde "Opciones de visualización" de la barra superior.

### S10 — Arquitectura y reglas
- AGENTS.md: "Los controladores JavaFX no deben contener reglas de negocio ni acceder directamente a los archivos XML."
- AGENTS.md: "No utilizar datos simulados para ocultar funcionalidades incompletas."
- DESIGN.md §15: "No dejar botones visuales sin una interacción definida." "Mantener una separación clara entre presentación y lógica de negocio."
- El filtrado/orden/mensajes de la Biblioteca viven en clases de presentación puras (sin JavaFX)
  con pruebas JUnit; los controladores solo coordinan vista y servicios.

## Tasks

- T1 (inline, ✅) — `AppContext` (composition root) + pantalla de login/registro. Specs: S1, S10.
  RED: `ModeloRegistroTest`, `AppContextTest`, `MainAppTest` actualizado → GREEN 114/114 (ver L5).
- T2 (inline, ✅) — Armazón principal: barra lateral, barra superior, tema, pantalla Biblioteca
  con cuadrícula y colecciones en la barra lateral. Specs: S2–S9, S10.
  RED: `ModeloBibliotecaTest`, `TemaVisualTest`, `MainAppTest` con vistas → GREEN 129/129 (ver L6).
- T3 (✅) — Verificación final: `mvn clean test` = 129/129 + arranque real `mvn javafx:run`
  40 s sin excepciones + `ViewLoadingTest` (carga de las 3 vistas FXML) (ver L7). Cierre Risk line.

Ruta elegida: inline en ambos; gatillo de delegación de escritor no aplica (unidades dependientes
y secuenciales, no paralelas).

## Log

- L1 (2026-11-26, usuario): "Continue if you have next steps, or stop and ask for clarification if you are unsure how to proceed." — continúa el plan de fases 1–8; fases 1–5 completadas con suite 105/105 verde.
- L2 (2026-11-26, decisión de producto): pregunta "How should administrator accounts be created from the registration UI?" → respuesta: "First user becomes admin (Recommended)" — "The registration form offers a role selector only while the user store is completely empty. That first account becomes ADMINISTRADOR; every later registration creates CLIENTE accounts only."
- L3 (2026-11-26) evidencia: Fase 5 cerró en GREEN con `mvn clean test` = 105/105 (81 previos + 24 nuevos). En este entorno un fallo de compilación de pruebas a veces aparece como errores ECJ en tiempo de ejecución en lugar de fallar la build: usar siempre `mvn clean test` para RED/GREEN reales.
- L4 (2026-11-26, diferidos documentados de DESIGN.md hacia Fase 7): botón "Importar libros" (§3.2, §9, §10) porque el modelo no vincula archivos y §9 no especifica el flujo de metadatos con roles; pantalla de detalles al hacer clic en tarjeta (§4.3/§5); pantalla de Configuración (§11, controlada por el menú de visualización de la barra superior en esta fase); gestión de colecciones agregar/quitar/editar/eliminar (§7, la creación y visualización sí están); orden "Última lectura" (§8, el modelo no tiene el campo); lector (§6); compra/checkout (no aparece en DESIGN.md, requiere decisión de diseño al llegar a la Fase 7).
- L5 (2026-11-26) T1 GREEN: `mvn clean test` = 114/114. Nuevos: `ModeloRegistro` (regla L2 con prueba de que un selector oculto nunca escala a ADMINISTRADOR), `AppContext` (composition root sobre directorio de datos temporal en pruebas), `LoginController` + `login-view.fxml`; se eliminó `InitialViewController` + `initial-view.fxml` (artefacto de la Fase 1 superado) y `MainAppTest` se actualizó.
- L6 (2026-11-26) T2 GREEN: `mvn clean test` = 129/129. Nuevos: `VistaBiblioteca`, `OrdenBiblioteca`, `TemaVisual`, `ModeloBiblioteca` (filtros/orden/mensajes textuales de DESIGN §10/progreso sin porcentaje inventado), `MainController` + `main-view.fxml`, `BibliotecaController` + `biblioteca-view.fxml`, CSS con modo oscuro.
- L7 (2026-11-26) T3 verificación: `ViewLoadingTest` (nueva prueba estructural) detectó dos defectos reales de FXML que la ejecución manual no mostró: `alignment="CENTER_CENTER"` inválido en `login-view.fxml` (no existe en `Pos`) y `fx:id="raiz"` tipado como `VBox` en `MainController` cuando la raíz es `BorderPane`; ambos corregidos. Suite final 129/129 y arranque real `mvn javafx:run` con la ventana abierta 40 s y cero excepciones. README actualizado (describe login/registro y armazón).
