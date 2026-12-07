# Matriz de trazabilidad

Historias de usuario (HU) 1 a 11, con el commit que implementa cada una, sus pruebas automáticas y su estado.

Fuente de las HU y de las pruebas de aceptación: `Propuesta_proyecto_tienda_tia_Cap1a4_corregido.pdf`, Capítulo 4.
Corte: tag `v0.2-sprint2` (68 pruebas automáticas, sin fallos).

## HU → commit → pruebas → estado

La columna **Aceptación** indica la prueba de aceptación del documento. La columna **Pruebas automáticas** indica la clase y cuántas pruebas tiene de esa HU.

| HU | Historia | Sprint | Commit | Aceptación | Pruebas automáticas | Estado |
|---:|---|:---:|---|---|---|---|
| 1 | Iniciar sesión en el sistema | 1 | `1897c7a` | 1 y 2 | `AutenticacionTest` (3) | Terminada |
| 2 | Cerrar sesión | 1 | `220a62d` | **Falta** | `AutenticacionTest` (1) | Terminada |
| 3 | Registrar un nuevo producto | 1 | `d7b4aa6` | 3 y 4 | `ProductoTest` (6) | Terminada |
| 4 | Editar un producto existente | 1 | `d757b0f` | **Falta** | `ProductoTest` (5) | Terminada |
| 5 | Dar de baja un producto (baja lógica) | 1 | `09c2317` | **Falta** | `ProductoTest` (5) | Terminada |
| 6 | Consultar el catálogo de productos con buscador | 1 | `7700ccc` | 5 y 6 | `ProductoTest` (4) | Terminada |
| 7 | Clasificar productos por categoría | 1 | `ba2fc7c` | **Falta** | `ProductoTest` (5) | Terminada |
| 8 | Registrar una venta (punto de venta) | 2 | `363c28d` | 7 y 9 | `VentaServiceTest` (5), `VentaTest` (7) | Terminada |
| 9 | Actualizar automáticamente el inventario al vender | 2 | `ac12ec3` | 8 | `VentaServiceTest` (5), `VentaTest` (2) | Terminada |
| 10 | Visualizar alerta de stock bajo | 2 | `3500e78` | 10 | `ProductoTest` (2) | Terminada |
| 11 | Consultar el historial de ventas del día | 2 | `2fa6e88` | **Falta** | `VentaServiceTest` (1), `VentaTest` (4) | Terminada |

**Terminada:** la HU tiene su commit y sus pruebas en verde, y está integrada en `main`. La revisión de otro integrante y la presentación a la propietaria son pendientes del equipo y no se registran en esta matriz.

El proyecto base (`884dd3c`) ya incluía parte del modelo y de los servicios. El commit de cada HU es el que la completa, no necesariamente todo su código.

## Pruebas de aceptación faltantes

El documento tiene 10 pruebas de aceptación, y las 10 son automáticas. Estas HU no tienen una propia; sus pruebas automáticas salen del criterio de Validación de la historia. Falta agregarlas al documento.

| HU | Historia | Sprint |
|---:|---|:---:|
| 2 | Cerrar sesión | 1 |
| 4 | Editar un producto existente | 1 |
| 5 | Dar de baja un producto (baja lógica) | 1 |
| 7 | Clasificar productos por categoría | 1 |
| 11 | Consultar el historial de ventas del día | 2 |

## Pruebas que no pertenecen a una sola HU

Las 55 pruebas de la tabla principal más estas 13 suman las 68.

| Clase | Pruebas | Qué cubren |
|---|---:|---|
| `AutenticacionTest` | 3 | Acceso sin sesión y menú según el rol |
| `DatosInicialesTest` | 4 | Categorías y usuarios iniciales, contraseñas con BCrypt |
| `ProductoRepositoryTest` | 3 | Consultas de productos activos |
| `RecursosLocalesTest` | 2 | Estilos y scripts servidos sin internet |
| `MiscelaneaSandyApplicationTests` | 1 | Arranque de la aplicación |

## Otros commits de cada sprint

### Sprint 1 (tag `v0.1-sprint1`)

| Commit | Descripción |
|---|---|
| `884dd3c` | chore: proyecto base Kotlin + Spring Boot con modelo, servicios y schema |
| `f80fc25` | chore: configuración inicial del proyecto |
| `5f199e7` | chore: ignorar archivos |
| `7f25fde` | style(ui): rediseño visual y Bootstrap local |
| `ac61bee` | docs: anotar pendiente de la página para el error 403 |
| `b2ca747` | chore: integrar el sprint 1 en main (HU 1 a HU 7) |

### Sprint 2 (tag `v0.2-sprint2`)

| Commit | Descripción |
|---|---|
| `8796730` | fix(config): quitar useSSL=false para MySQL 9 |
| `a22a2c9` | chore: integrar el sprint 2 en main (HU 8 a HU 11) |
