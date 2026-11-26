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
├── controller/    # Controladores JavaFX (sin lógica de negocio)
├── util/          # Utilidades reutilizables
└── exception/     # Excepciones de la aplicación

src/main/resources/
├── pe/edu/utp/libreriadigital/view/   # Vistas FXML
└── styles/app.css                     # Estilos globales
```

## Ejecutar las pruebas

```bash
mvn test
```

## Ejecutar la aplicación

```bash
mvn javafx:run
```

Debe abrirse la ventana inicial *Librería Digital UTP*, que muestra la versión de Java/JavaFX
y un botón **Verificar JavaFX** que confirma que la interfaz recibe eventos.

## Compilar

```bash
mvn package
```
