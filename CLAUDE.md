# Miscelánea Sandy

Sistema web de ventas e inventario para Miscelánea Sandy.

## Stack y arquitectura

- Kotlin 1.9, Spring Boot 3.3, Spring MVC + Thymeleaf + Bootstrap 5, Spring Security (BCrypt, roles `ADMIN` y `OPERADOR`), Spring Data JPA, MySQL y Maven.
- Arquitectura en capas: `controller` → `service` → `repository` → `model`.

## Reglas

- La documentación en `docs/` es la fuente de verdad (`docs/Propuesta_proyecto_tienda_tia_Cap1a4_corregido.pdf`, sobre todo el Capítulo 4). Las tablas deben coincidir con el diccionario de datos y con `src/main/resources/schema.sql`.
- No cambies el esquema ni los nombres de clases sin preguntar.
- Código, nombres y mensajes en español.
- Las entidades JPA son `class` normal (nunca `data class`).
- El dinero siempre se maneja con `BigDecimal`.
- Las contraseñas se guardan con BCrypt y nunca van escritas en el código.
- Cada historia de usuario (HU) se implementa junto con sus pruebas de aceptación del documento convertidas en pruebas automáticas (JUnit 5, MockMvc y `@DataJpaTest`).

## Definición de Terminado

1. Compila.
2. `mvn test` en verde.
3. Criterios de validación de la HU cumplidos.
4. Commit hecho.

Pendientes del equipo (los pide el documento y se hacen fuera del código): revisión de otro integrante y presentación a la propietaria en la Revisión del Sprint.

## Git

- Commits pequeños con Conventional Commits en español que mencionen la HU, por ejemplo: `feat(productos): registrar producto (HU 3)`.
- En ningún commit ni mensaje (incluidos los de pull request) se agregan líneas `Co-Authored-By`, `Generated with Claude Code` ni ninguna mención a Claude o Anthropic. Los commits son solo de la autora, con su `user.name` y `user.email` de git.
- Una rama por sprint (`sprint-1`, `sprint-2`...) que se integra a `main` al terminar el sprint.

## Entorno

Windows con PowerShell. Maven está instalado (`mvn`); el Maven Wrapper se usa con `.\mvnw.cmd`.

```powershell
.\mvnw.cmd compile          # compilar
.\mvnw.cmd test             # pruebas
.\mvnw.cmd spring-boot:run  # ejecutar (requiere MySQL)
```

## Pruebas

- Toda prueba que use Spring lleva `@ActiveProfiles("test")` (H2 en modo MySQL); sin él intentaría conectarse a MySQL.
- Con `@DataJpaTest` agrega `@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)` para respetar el modo MySQL.

## Pendientes conocidos

No corregirlos fuera de su momento:

- **Capítulo 4 desactualizado:** con las HU 3 a 7 cambió el código de `Producto`, `ProductoService` y `ProductoController`; hay que actualizarlo en el documento.
- **Mensajes del catálogo:** hay que reflejar en el documento los mensajes "No se encontraron productos que coincidan con ..." (HU 6) y "No hay productos en esta categoría" (HU 7).
- **Existencia editable:** al editar un producto se puede cambiar la existencia sin dejar registro. Ya existen las entradas de mercancía (HU 12), pero en el Sprint 3 se decidió dejarlo así.
- **Nota de venta por id (HU 14):** el `OPERADOR` puede abrir la nota de cualquier venta cambiando el id en `/ventas/{id}/nota`. Se decidió dejarlo así por ahora.
- **Capítulo 4 y Sprint 3 (HU 12 a 15):** el documento solo desarrolla las iteraciones 1 y 2. Falta documentar el código nuevo (`EntradaController`, `EntradaService`, `EntradaFormulario`, `ProveedorController`, `ProveedorService`, `CorteCaja`), las pantallas (sin maqueta) y los cambios al código existente: validaciones en `Proveedor`, `/ventas/corte` solo para `ADMIN` en `SecurityConfig`, el botón "Ver nota" y la barra. `docs/codigo_cap4_actualizado.md` y `docs/trazabilidad.md` llegan hasta la HU 11.
- **Capítulo 4 y ventas del día:** la consulta por fecha cambió a `findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraDesc`, porque la anterior contaba en dos días una venta hecha exactamente a las 00:00.
- **HU 12 a 15 sin prueba de aceptación:** el documento no tiene pruebas para ellas. Las pruebas automáticas salen de los criterios acordados al planear el Sprint 3; falta agregarlas al documento.
- **Costo de una entrada (HU 12):** si se deja vacío se guarda el precio de compra del producto, y un costo distinto no cambia ese precio. Falta reflejarlo en el documento.
- **Casilla "Recordar sesión":** la maqueta del login la incluye, pero se omitió porque ninguna HU la pide. Hay que quitarla de la figura en el documento, o agregarla como HU nueva si el equipo la quiere.
- **Capítulo 4 y ventas:** con la HU 8 cambió el código que muestra el documento. `VentaController` ya no usa `UsuarioRepository` (busca al cajero con `VentaService`), ofrece solo productos activos y con existencia, ya no descarta las líneas con cantidad 0 (rechaza la venta) y avisa si una cantidad no es un número. `VentaService` recibe además `UsuarioRepository` y tiene `buscarCajero`. `ProductoService` tiene `disponiblesParaVenta`. Hay que actualizarlo en el documento.
- **Capítulo 4 y ventas (HU 9):** además, `VentaService.registrarVenta` bloquea los productos con `ProductoRepository.buscarParaVender` (en orden de id) para que dos cajas no vendan las mismas piezas, y `VentaController` conserva la venta capturada tras un error de stock. Hay que actualizarlo en el documento.
- **Capítulo 4 y HU 10 y 11:** `SecurityConfig` ahora deja `/ventas/hoy` solo a `ADMIN`; existe la pantalla `ventas/hoy` (el documento no tiene maqueta), el punto de venta tiene un botón "Ventas del día" para la administradora y el catálogo marca "¡Bajo!". Hay que actualizarlo en el documento.
- **HU 11 sin prueba de aceptación:** el documento no tiene una propia para "Consultar el historial de ventas del día". Las pruebas automáticas salen de su criterio de Validación; falta agregarla al documento.
- **Enlace "Reportes" sin pantalla:** el menú de la administradora apunta a `/reportes`, que todavía no existe. Se resuelve con las HU de reportes.
- **Pruebas de aceptación:** el documento marca las 10 como "Aprobada". Las 10 ya son automáticas.
- **HU 4 sin prueba de aceptación:** el documento no tiene una propia para "Editar un producto existente" (las pruebas 3 y 4 son de la HU 3). Las pruebas automáticas salen de su criterio de Validación; falta agregarla al documento.
- **HU 5 sin prueba de aceptación:** el documento no tiene una propia para "Dar de baja un producto (baja lógica)". Las pruebas automáticas salen de su criterio de Validación; falta agregarla al documento.
- **HU 7 sin prueba de aceptación:** el documento no tiene una propia para "Clasificar productos por categoría". Las pruebas automáticas salen de su criterio de Validación; falta agregarla al documento.
- **HU 2 sin prueba de aceptación:** el documento no tiene una propia para "Cerrar sesión" (las pruebas 1 y 2 son de la HU 1). Las pruebas automáticas salen de su criterio de Validación; falta agregarla al documento.
