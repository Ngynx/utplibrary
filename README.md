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

La suite completa (196 pruebas JUnit 5) debe pasar sin fallos.

## Ejecutar la aplicación

```bash
mvn javafx:run
```

Debe abrirse la pantalla de inicio de sesión *Librería Digital UTP*. La primera cuenta creada
se registra como ADMINISTRADOR; los registros siguientes crean cuentas CLIENTE. Tras iniciar
sesión se muestra el armazón principal: barra lateral con Biblioteca, colecciones, Compras,
Configuración e Información; barra superior con búsqueda, contador del carrito y cambio de
tema (claro/oscuro); y la pantalla de Biblioteca con la cuadrícula de tarjetas, ordenamiento
y estados vacíos.

## Funcionalidades

- **Detalles del libro** (DESIGN §5): portada, información completa, marcar favorito,
  agregar a colección, "Agregar al carrito." y "Leer ahora." (visible solo para EPUB
  importados).
- **Carrito** (botón en la barra superior): cantidades, subtotal + IGV 18 % y
  confirmación de la compra con instantánea de título y precio.
- **Compras**: historial visible según rol — el cliente consulta solo las suyas y el
  administrador todas.
- **Colecciones**: crear, renombrar, eliminar, agregar y quitar libros.
- **Importación** (solo administrador): EPUB o PDF desde el dispositivo mediante un
  formulario de metadatos; el archivo se copia al directorio de datos.
- **Configuración**: tema visual, tamaño de fuente, tipografía de lectura, barra de
  progreso en las tarjetas y vista inicial; los cambios se guardan automáticamente.
- **Lector** (EPUB, DESIGN §6): navegación entre secciones con indicador de progreso y
  personalización de tamaño de fuente, tipografía, interlineado, tema
  (claro/oscuro/sepia) y márgenes. Los PDF aún no se pueden leer: falta decidir la
  dependencia de extracción de texto (ver `AGENTS.md`/bitácora del proyecto).

## Datos

Usuarios, libros, compras, colecciones y preferencias se almacenan en XML dentro de
`~/.libreria-digital-utp/`; los archivos importados se copian a la subcarpeta `libros/`
y en el catálogo solo se guarda la ruta relativa. Las escrituras usan archivos
temporales para evitar corrupción.

## Compilar

```bash
mvn package
```
