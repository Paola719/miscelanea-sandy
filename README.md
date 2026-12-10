# Miscelánea Sandy

Sistema web para el control de ventas e inventario de Miscelánea Sandy.

## Funciones

| Ruta | Qué hace | Roles |
|---|---|---|
| `/login` | Iniciar sesión | Todos |
| `/productos` | Catálogo con buscador, categorías y alerta de stock bajo | `ADMIN`, `OPERADOR` |
| `/productos/nuevo`, `/productos/{id}/editar` | Alta y edición de productos (con baja lógica desde el catálogo) | `ADMIN` |
| `/ventas/nueva` | Punto de venta | `ADMIN`, `OPERADOR` |
| `/ventas/{id}/nota` | Nota de venta imprimible | `ADMIN`, `OPERADOR` |
| `/ventas/hoy` | Ventas del día | `ADMIN` |
| `/ventas/corte` | Corte de caja por método de pago (`?fecha=AAAA-MM-DD`) | `ADMIN` |
| `/entradas/nueva` | Registrar entrada de mercancía | `ADMIN` |
| `/proveedores` | Listado, alta y edición de proveedores | `ADMIN` |

Los reportes y la administración de usuarios todavía no existen (el enlace "Reportes" no abre ninguna pantalla).

## Requisitos

- JDK 21
- MySQL en `localhost:3306`
- Maven no es obligatorio: el proyecto incluye el Maven Wrapper (`mvnw.cmd`)

## Variables de entorno

| Variable | Uso | Si falta |
|---|---|---|
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_PASSWORD` | Contraseña de MySQL | vacía |
| `ADMIN_PASSWORD` | Contraseña de `sandy.admin`, que se crea si no hay usuarios | no se crea la administradora |
| `OPERADOR_PASSWORD` | Contraseña de `cajero` (rol `OPERADOR`, para pruebas) | no se crea el cajero |

`cajero` solo se crea si ya existe algún usuario (por ejemplo, `sandy.admin`). Cambiar una variable no cambia la contraseña de un usuario ya creado.

En PowerShell, para la sesión actual:

```powershell
$env:DB_USER = "root"
$env:DB_PASSWORD = "<contraseña de MySQL>"
$env:ADMIN_PASSWORD = "<contraseña para sandy.admin>"
$env:OPERADOR_PASSWORD = "<contraseña para cajero>"
```

## Cómo correr la app

La base de datos se crea una sola vez; las tablas se crean al arrancar con `schema.sql`.

```powershell
mysql -u root -p -e "CREATE DATABASE miscelanea_sandy CHARACTER SET utf8mb4;"
.\mvnw.cmd spring-boot:run
```

La app queda en http://localhost:8080.

## Cómo correr las pruebas

No necesitan MySQL ni variables de entorno: usan H2 en memoria (perfil `test`).

```powershell
.\mvnw.cmd test
```
