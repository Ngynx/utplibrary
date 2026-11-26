Contexto del proyecto

Desarrollar una aplicación de escritorio denominada Librería Digital UTP, utilizando JavaFX y Java 17 o superior.

La aplicación es un prototipo académico de una librería digital. No utiliza servicios externos, bases de datos ni pasarelas de pago.

Documentación obligatoria
design.md: documento principal de diseño visual y experiencia de usuario.
README.md: documentación técnica y ejecución del proyecto.

Antes de implementar cualquier interfaz, leer completamente design.md.

Tecnologías obligatorias
Java 17 o superior.
JavaFX.
Maven.
JUnit 5.
Persistencia mediante XML.
BigDecimal para operaciones monetarias.
PBKDF2WithHmacSHA256 para almacenar contraseñas.
Arquitectura

Mantener separación de responsabilidades mediante paquetes:

app
model
repository
service
security
persistence
controller
util
exception

Los controladores JavaFX no deben contener reglas de negocio ni acceder directamente a los archivos XML.

Reglas de desarrollo
Implementar funcionalidades pequeñas y verificables.
Respetar los principios SOLID cuando corresponda.
Aplicar encapsulamiento, herencia, polimorfismo, interfaces y genéricos.
Evitar código duplicado.
Utilizar nombres descriptivos en español o inglés, manteniendo consistencia.
Validar los datos antes de almacenarlos.
No utilizar datos simulados para ocultar funcionalidades incompletas.
No introducir dependencias externas innecesarias.
Mantener compatibilidad con Java 17.
No modificar el diseño establecido en design.md sin autorización.
Persistencia
Usuarios, libros y compras se almacenan en XML.
Las escrituras deben utilizar archivos temporales para evitar corrupción.
Las compras deben conservar una instantánea del título y precio de cada libro.
La eliminación de libros no debe afectar el historial de compras.
Seguridad
Las contraseñas nunca se almacenan en texto plano.
Utilizar PBKDF2 con sal aleatoria.
Aplicar autorización según el rol del usuario.
Los clientes solamente pueden consultar sus propias compras.
Los administradores pueden consultar todas las compras.
Validaciones
DNI: exactamente 8 dígitos.
Teléfono: exactamente 9 dígitos.
Contraseña: mínimo 8 caracteres.
Una compra debe contener al menos un libro.
IGV: 18%.
Redondeo monetario: dos decimales.
Pruebas

Toda funcionalidad importante debe contar con pruebas automatizadas mediante JUnit 5.

Ejecutar las pruebas antes de considerar terminada una tarea.

Criterio de finalización

Una funcionalidad se considera terminada cuando:

Está implementada.
Cumple los requisitos funcionales.
Respeta el diseño de design.md, cuando corresponda.
Cuenta con validaciones.
Tiene pruebas automatizadas cuando corresponde.
Compila correctamente.