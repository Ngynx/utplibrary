# Librería Digital UTP

Prototipo académico de una librería de escritorio construido con **Java 17+**, **JavaFX**, **Maven** y **JUnit 5**.
No usa servicios externos, bases de datos ni pasarelas de pago.

> Documentación de diseño visual y experiencia de usuario: [`DESIGN.md`](DESIGN.md).
> Reglas del proyecto: [`AGENTS.md`](AGENTS.md).

## Requisitos

- JDK 17 o superior (verificar con `java -version`).
- Maven 3.9 o superior (verificar con `mvn -v`).

## Estructura

```
src/main/java/pe/edu/utp/libreriadigital/
├── app/           # Punto de entrada JavaFX (MainApp)
├── model/         # Entidades del dominio
├── repository/    # Acceso a colecciones de datos
├── service/       # Casos de uso y reglas de negocio
├── security/      # Hash de contraseñas y autorización
├── persistence/   # Carga/guardado XML atómico
├── controller/    # Controladores JavaFX y modelos de presentación (sin lógica de negocio)
├── util/          # Utilidades reutilizables
└── exception/     # Excepciones de la aplicación

src/main/resources/
├── pe/edu/utp/libreriadigital/view/   # Vistas FXML
└── styles/app.css                     # Estilos globales
```

## Ejecutar las pruebas

```bash
mvn clean test
```

La suite completa (279 pruebas JUnit 5) debe pasar sin fallos.

## Ejecutar la aplicación

```bash
mvn javafx:run
```

Debe abrirse la pantalla de inicio de sesión *Librería Digital UTP*. La primera cuenta creada
se registra como ADMINISTRADOR; los registros siguientes crean cuentas CLIENTE. Tras iniciar
sesión se muestra el armazón principal: barra lateral con Biblioteca, colecciones, Compras,
Configuración e Información; barra superior con búsqueda, contador del carrito, cambio de
tema (claro/oscuro) y menú de opciones con Información y Cerrar sesión; y la pantalla de
Biblioteca con la cuadrícula de tarjetas, ordenamiento y estados vacíos.

## Funcionalidades

- **Detalles del libro** (DESIGN §5): portada, información completa, marcar favorito,
  agregar a colección, "Agregar al carrito." y "Leer ahora." (visible para EPUB y PDF
  importados).
- **Carrito** (botón en la barra superior): cantidades, subtotal + IGV 18 % y
  confirmación de la compra con instantánea de título y precio.
- **Compras**: historial visible según rol — el cliente consulta solo las suyas y el
  administrador todas.
- **Cerrar sesión** (menú `···` de la barra superior): termina la sesión y vuelve a la
  pantalla de inicio; ningún estado del usuario anterior sobrevive al cambio de pantalla.
- **Colecciones**: crear, renombrar, eliminar, agregar y quitar libros.
- **Importación** (solo administrador): dos fuentes — EPUB o PDF desde el dispositivo
  mediante un formulario de metadatos (el archivo se copia al directorio de datos), o
  metadatos desde **Europeana** (DESIGN §9.1): búsqueda paginada en la API pública,
  portadas en segundo plano y el mismo formulario precargado con título, autor y
  fecha; el administrador completa editorial, precio y formato. Los registros de
  Europeana quedan como metadatos sin archivo local y con su procedencia
  (`europeana:<id>`), que evita duplicados.
- **Configuración**: tema visual, tamaño de fuente, tipografía de lectura, barra de
  progreso en las tarjetas y vista inicial; los cambios se guardan automáticamente.
- **Lector** (DESIGN §6): EPUB con secciones y scroll, y PDF con paginación real
  (Apache PDFBox) — navegación `◀ Anterior` / `Siguiente ▶`, indicador "Página/Sección
  N de M" y barra de progreso. Personalización: tamaño de fuente, tipografía,
  interlineado, tema (claro/oscuro/sepia) y márgenes en EPUB; tema y zoom (50–300 %)
  en PDF. La última posición (sección/página y desplazamiento) se guarda y se retoma
  automáticamente al volver a leer, y llegar al final registra el estado LEIDO con su
  `fechaUltimaLectura`.

## Datos

Usuarios, libros, compras, colecciones, preferencias y posiciones de lectura se almacenan
en XML dentro de `~/.libreria-digital-utp/`; los archivos importados se copian a la
subcarpeta `libros/` y en el catálogo solo se guarda la ruta relativa. Los libros
importados desde Europeana no tienen archivo y conservan su procedencia en el campo
opcional `origenExterno` (clave `europeana:<id>`). Las escrituras
usan archivos temporales para evitar corrupción. La posición de lectura usa un archivo
nuevo `posiciones.xml` (aditivo: su ausencia significa que el libro nunca se abrió).

## Europeana (opcional)

La búsqueda e importación desde Europeana resuelve la clave `EUROPEANA_API_KEY` en
este orden:

1. **Variable de entorno del proceso** (siempre gana sobre el archivo).
2. **Archivo `.env`** en la carpeta desde la que se lanza la aplicación — la app lo
   lee automáticamente al hacer cada consulta, sin `source` ni pasos extra.

El `.env` está en `.gitignore`, así que nunca se versiona. Créalo una vez en la raíz
del proyecto con tu clave:

```bash
cat > .env <<'EOF'
export EUROPEANA_API_KEY="tu-clave"
EOF
```

Y arranca con normalidad:

```bash
mvn javafx:run
```

Sin la clave (ni variable ni archivo), la pantalla de búsqueda muestra un mensaje
claro al intentar consultar y el resto de la aplicación funciona con normalidad.
La clave nunca aparece en el código, en los mensajes de error ni en los logs.

## Compilar

```bash
mvn package
```
