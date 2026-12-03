# Requerimientos de diseño - Aplicación de biblioteca digital

## 1. Descripción general

Desarrollar una aplicación de escritorio de biblioteca digital inspirada visualmente en Apple Books.

La aplicación debe ofrecer una experiencia visual elegante, minimalista, moderna y organizada, enfocada en la gestión y lectura de libros digitales.

La referencia principal de diseño es Apple Books para macOS.

IMPORTANTE:
- No copiar logotipos ni elementos de marca de Apple.
- Utilizar Apple Books únicamente como referencia visual y de experiencia de usuario.
- Priorizar una interfaz limpia, intuitiva y consistente.
- El diseño debe sentirse como una aplicación de escritorio profesional.

## 2. Identidad visual

### 2.1 Estilo general

La interfaz debe cumplir las siguientes características:

- Diseño minimalista.
- Apariencia moderna y elegante.
- Esquinas ligeramente redondeadas.
- Espaciado generoso entre elementos.
- Sombras sutiles.
- Tipografía limpia y legible.
- Uso moderado de colores.
- Transiciones y animaciones suaves.
- Jerarquía visual clara.

### 2.2 Tema visual

Implementar dos temas:

- Modo claro.
- Modo oscuro.

El usuario debe poder cambiar entre ambos.

El tema debe aplicarse consistentemente a toda la aplicación.

### 2.3 Colores

Modo claro:
- Fondo principal: gris muy claro.
- Paneles: blanco.
- Texto principal: gris oscuro o negro.
- Texto secundario: gris medio.
- Color de acento: rojo coral o rojo suave.
- Bordes: gris muy claro.

Modo oscuro:
- Fondo principal: gris oscuro.
- Paneles: gris carbón.
- Texto principal: blanco.
- Texto secundario: gris claro.
- Color de acento: rojo coral.
- Bordes: gris oscuro.

Evitar colores excesivamente saturados.

## 3. Estructura principal de la aplicación

La aplicación debe contar con tres áreas visuales principales:

1. Barra lateral de navegación.
2. Barra superior de herramientas.
3. Área principal de contenido.

### 3.1 Barra lateral

Debe permanecer visible durante la navegación por la biblioteca.

Debe contener:

**Sección Biblioteca**
- Todos los libros.
- Recientes.
- Favoritos.
- Descargados.

**Sección Colecciones**
- Colección personalizada.
- Botón para crear colección.

**Sección inferior**
- Configuración.
- Información de la aplicación.

Características visuales:
- Ancho aproximado de 230 px.
- Fondo ligeramente diferenciado del contenido principal.
- Iconos minimalistas.
- Elemento seleccionado con fondo resaltado.
- Bordes redondeados en elementos seleccionados.
- Texto secundario para elementos no activos.

### 3.2 Barra superior

Debe incluir:

- Título de la sección actual.
- Campo de búsqueda.
- Botón para importar libros.
- Opciones de visualización.
- Menú de opciones adicionales.

Características:
- Altura aproximada de 64 px.
- Diseño limpio.
- Elementos alineados horizontalmente.
- Búsqueda con bordes redondeados.

## 4. Pantalla principal: Biblioteca

Es la pantalla más importante de la aplicación.

Debe mostrar una colección visual de libros mediante tarjetas con portadas.

### 4.1 Encabezado

Mostrar:
- Título "Biblioteca".
- Cantidad de libros.
- Descripción secundaria opcional.
- Opciones de ordenamiento.

### 4.2 Cuadrícula de libros

Los libros deben organizarse en una cuadrícula adaptable al tamaño de la ventana.

Cada tarjeta debe mostrar:

- Portada del libro.
- Título.
- Autor.
- Indicador de progreso de lectura, cuando corresponda.

Características visuales:
- Portadas con proporciones verticales.
- Bordes ligeramente redondeados.
- Sombras suaves.
- Separación uniforme.
- Animación sutil al pasar el cursor.
- Selección visual al hacer clic.

La portada debe ser el elemento visual predominante.

### 4.3 Interacciones

Al seleccionar un libro:
- Abrir su pantalla de detalles.
- Permitir iniciar o continuar la lectura.

Al pasar el cursor:
- Aplicar una ligera elevación visual.
- Mostrar acciones adicionales si corresponde.

## 5. Pantalla de detalles del libro

Debe mostrar información ampliada del libro seleccionado.

Elementos:

- Portada en tamaño grande.
- Título.
- Autor.
- Descripción.
- Editorial.
- Fecha de publicación.
- Formato del archivo.
- Estado de lectura.

Botones:
- Leer ahora.
- Marcar como favorito.
- Agregar a colección.
- Más opciones.

Diseño:
- Portada ubicada a la izquierda.
- Información a la derecha.
- Distribución limpia y equilibrada.
- Fondo neutro.
- Espaciado generoso.

## 6. Pantalla del lector

Debe ofrecer una experiencia de lectura cómoda y sin distracciones.

### 6.1 Estructura

Elementos:
- Barra superior con el título del libro.
- Botón para regresar a la biblioteca.
- Navegación entre páginas o secciones.
- Área central de lectura.
- Indicador de progreso.

### 6.2 Personalización

Permitir:
- Cambiar tamaño de fuente.
- Cambiar tipografía.
- Ajustar interlineado.
- Cambiar entre tema claro, oscuro y sepia.
- Ajustar márgenes.

### 6.3 Experiencia visual

- Fondo limpio.
- Texto centrado y legible.
- Ancho de lectura controlado.
- Controles discretos.
- Transiciones suaves.
- Minimizar elementos que distraigan.

## 7. Colecciones

Permitir organizar libros en colecciones personalizadas.

Cada colección debe mostrar:
- Nombre.
- Cantidad de libros.
- Representación visual mediante portadas.

Debe existir una opción para:
- Crear colección.
- Editar colección.
- Eliminar colección.
- Agregar libros.
- Quitar libros.

## 8. Búsqueda y filtros

Implementar un buscador general.

Debe permitir buscar por:
- Título.
- Autor.
- Editorial.

Agregar filtros:
- Favoritos.
- Recientes.
- Leídos.
- No leídos.
- Descargados.

Agregar ordenamiento:
- Título.
- Autor.
- Fecha de incorporación.
- Última lectura.

Los resultados deben actualizarse visualmente de forma clara.

## 9. Importación de libros

Incluir un botón para importar libros desde el dispositivo.

La interfaz debe permitir seleccionar archivos y mostrar los libros incorporados en la biblioteca.

Formatos previstos:
- EPUB.
- PDF.

Cuando no exista una portada disponible, mostrar una portada genérica elegante.

### 9.1 Importación desde Europeana

La opción de importar ofrece una elección de fuente antes de continuar:

- **Desde el dispositivo**: el flujo actual, sin cambios (EPUB/PDF con formulario de metadatos).
- **Europeana**: búsqueda en la API pública de Europeana. La clave se resuelve en este
  orden: variable de entorno `EUROPEANA_API_KEY` (siempre gana) y, en su ausencia,
  el archivo local `.env` de la carpeta de trabajo, que la aplicación lee
  automáticamente (sin pasos extra al arrancar). El archivo está ignorado por git y
  la clave nunca aparece en el código ni en los mensajes de error.

Pantalla de búsqueda:

- Campo de texto + botón *Buscar*, indicador de carga mientras consulta y mensajes
  de error en línea (sin bloquear la interfaz).
- Cuadrícula de resultados con portada (o placeholder con la inicial), título, autor
  y fecha. Los resultados sin autor o fecha se muestran igual, sin inventar valores.
- Paginación anterior/siguiente, 20 resultados por página.
- Estado vacío: "Sin resultados para «consulta»."

Detalle del resultado:

- Portada, título, autor, fecha e idioma, proveedor, descripción, derechos de uso y
  enlace *Ver en Europeana* (abre el navegador en la página del registro).
- Botón **Importar**: abre el formulario de metadatos existente precargado con
  título, autor y fecha (solo cuando Europeana entrega una fecha completa); el
  administrador completa editorial, precio y elige el formato (EPUB/PDF), ya que el
  registro no tiene archivo del cual derivarlo.
- Los registros importados desde Europeana son metadatos sin archivo local: no
  ofrecen *Leer ahora* y conservan su procedencia (`europeana:<id>`), que además
  evita duplicados en el catálogo.

Portadas: se cargan en segundo plano desde la miniatura `edmPreview` con caché en
memoria por URL; sin miniatura o si falla la descarga, permanece el placeholder.

## 10. Estados visuales

Todas las pantallas deben contemplar estados vacíos.

Ejemplos:

Biblioteca vacía:
- Ilustración o icono representativo.
- Mensaje: "Tu biblioteca está vacía".
- Texto secundario explicativo.
- Botón para importar libros.

Búsqueda sin resultados:
- Mensaje: "No se encontraron libros".
- Sugerencia para modificar la búsqueda.

Colección vacía:
- Mensaje indicando que todavía no existen libros en la colección.

También deben contemplarse:
- Indicadores de carga.
- Mensajes de error.
- Confirmaciones de acciones.
- Notificaciones discretas.

## 11. Configuración

Crear una pantalla de preferencias con:

- Tema visual.
- Tamaño predeterminado de fuente.
- Tipografía de lectura.
- Preferencias de visualización.
- Configuración de biblioteca.

Mantener el mismo lenguaje visual del resto de la aplicación.

## 12. Diseño adaptable

La interfaz debe adaptarse al tamaño de la ventana.

Requisitos:
- Reorganizar la cuadrícula según el espacio disponible.
- Mantener proporciones de las portadas.
- Evitar elementos superpuestos.
- Mantener una navegación accesible.
- Permitir redimensionar la ventana.
- Mantener una experiencia consistente en diferentes resoluciones.

## 13. Experiencia de usuario

La aplicación debe priorizar:

- Navegación intuitiva.
- Interacciones rápidas.
- Animaciones discretas.
- Consistencia visual.
- Accesibilidad.
- Contraste adecuado.
- Textos legibles.
- Controles fáciles de identificar.

Evitar:
- Interfaces recargadas.
- Exceso de colores.
- Bordes innecesarios.
- Sombras fuertes.
- Animaciones excesivas.
- Elementos decorativos sin utilidad.

## 14. Componentes reutilizables

Diseñar componentes visuales reutilizables:

- Sidebar.
- Topbar.
- BookCard.
- BookGrid.
- BookDetails.
- SearchBar.
- CollectionCard.
- PrimaryButton.
- SecondaryButton.
- IconButton.
- EmptyState.
- ConfirmationDialog.
- SettingsPanel.

Todos deben mantener consistencia visual.

## 15. Consideraciones para el agente de código

Antes de implementar:

1. Analizar la estructura actual del proyecto.
2. Identificar las tecnologías existentes.
3. Proponer una estructura organizada de componentes.
4. Definir los estilos globales.
5. Implementar primero la estructura visual principal.
6. Desarrollar las pantallas de forma progresiva.
7. Mantener consistencia entre todas las vistas.

IMPORTANTE:

- No cambiar arbitrariamente la identidad visual definida.
- No introducir tecnologías innecesarias.
- No duplicar componentes.
- Mantener una arquitectura organizada.
- Priorizar la calidad visual.
- Utilizar datos de ejemplo cuando todavía no exista integración funcional.
- No dejar botones visuales sin una interacción definida.
- Mantener una separación clara entre presentación y lógica de negocio.

## 16. Resultado esperado

El resultado debe ser una aplicación de biblioteca digital con una experiencia visual inspirada en Apple Books.

Debe transmitir:
- Elegancia.
- Simplicidad.
- Modernidad.
- Organización.
- Comodidad de lectura.

La biblioteca debe ser visualmente atractiva, con portadas protagonistas, navegación lateral intuitiva y una experiencia de usuario coherente en todas sus pantallas.
